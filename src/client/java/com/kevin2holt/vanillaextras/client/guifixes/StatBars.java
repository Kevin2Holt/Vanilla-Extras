package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.mixin.HudAccessor;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

// The HUD bar fixes:
//
//     Stacked Stat Bars	= health, absorption, armor, and toughness past 20 stack in one row as
//     						  new-colored layers (StatIcons), with a "x2" count, instead of piling
//     						  up rows. Lost extra hearts flash in place before they go. Adds a
//     						  toughness bar above the armor bar. Empty armor and toughness icons
//     						  aren't drawn.
//     Mount HUD fix		= your food bar stays where it is while riding, with the mount's hearts
//     						  above it, then air bubbles (HudMixin keeps the food bar and handles the
//     						  jump bar). In Creative there's no food bar, so the hearts stay in
//     						  vanilla's place, just above the jump bar's.
//
// Vanilla bars are swapped through Fabric's HUD registry, which positions them. Replaced vanilla
// bars draw where vanilla would (Fabric shifts them); new bars draw where Fabric says.
public final class StatBars {
	public static final BooleanSetting SHOW_LAYER_COUNT = new BooleanSetting(ModFeatures.GUI_FIXES.configKey(), "statBarLayerCount", true);

	private static final Identifier TOUGHNESS_BAR = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "toughness_bar");
	private static final Identifier MOUNT_HEARTS_ABOVE_FOOD = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "mount_hearts_above_food");

	private static final int ICONS_PER_ROW = 10;
	private static final int POINTS_PER_ICON = 2;
	private static final int POINTS_PER_LAYER = ICONS_PER_ROW * POINTS_PER_ICON;
	private static final int ICON_SPACING = 8;
	private static final int ROW_HEIGHT = 10;
	private static final int HOTBAR_HALF_WIDTH = 91;
	private static final int VANILLA_HEALTH_Y_FROM_BOTTOM = 39;
	private static final int COUNT_TEXT_GAP = 2;
	private static final int COUNT_TEXT_Y_OFFSET = 1;
	private static final int COUNT_TEXT_COLOR = 0xFFFFFFFF;

	private static final LossFlash HEALTH_LOSS = new LossFlash();
	private static final LossFlash ABSORPTION_LOSS = new LossFlash();
	private static Player trackedPlayer;


	private StatBars() {
	}


	public static void register() {

		ClientTickEvents.END_CLIENT_TICK.register(client -> trackLosses(getHudPlayer()));

		HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, original -> graphics -> {
			if (!isStackingActive() || !drawStackedHealth(graphics)) {
				original.extractRenderState(graphics);
			}
		});
		HudStatusBarHeightRegistry.replaceLeft(VanillaHudElements.HEALTH_BAR, original -> player -> {
			if (!isStackingActive() || !needsStackedHealth(player)) {
				return original.getStatusBarHeight(player);
			}
			return ABSORPTION_LOSS.getSpan(getAbsorption(player)) > 0 ? ROW_HEIGHT * 2 : ROW_HEIGHT;
		});

		HudElementRegistry.replaceElement(VanillaHudElements.ARMOR_BAR, original -> graphics -> {
			if (!isStackingActive() || !drawStackedArmor(graphics)) {
				original.extractRenderState(graphics);
			}
		});

		HudStatusBarHeightRegistry.addLeft(TOUGHNESS_BAR, player -> isStackingActive() && getToughness(player) > 0 ? ROW_HEIGHT : 0);
		HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, TOUGHNESS_BAR, StatBars::drawToughness);

		registerMountHearts();
	}



	// The mount's row gives up its place under the food bar and takes one above it. The new
	// element only reserves the space; the hearts themselves are vanilla's, drawn shifted.
	private static void registerMountHearts() {

		HudStatusBarHeightRegistry.replaceRight(VanillaHudElements.MOUNT_HEALTH, original -> player -> isMountAboveFood() ? 0 : original.getStatusBarHeight(player));
		HudStatusBarHeightRegistry.replaceRight(VanillaHudElements.FOOD_BAR, original -> player -> isMountAboveFood() ? ROW_HEIGHT : original.getStatusBarHeight(player));
		HudStatusBarHeightRegistry.addRight(MOUNT_HEARTS_ABOVE_FOOD, player -> isMountAboveFood() ? getMountHeartRows() * ROW_HEIGHT : 0);
		HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, MOUNT_HEARTS_ABOVE_FOOD, graphics -> {
		});

		HudElementRegistry.replaceElement(VanillaHudElements.MOUNT_HEALTH, original -> graphics -> {
			if (!isMountAboveFood()) {
				original.extractRenderState(graphics);
				return;
			}
			int yFromBottom = HudStatusBarHeightRegistry.getHeight(MOUNT_HEARTS_ABOVE_FOOD) - (getMountHeartRows() - 1) * ROW_HEIGHT;
			drawShifted(graphics, original, VANILLA_HEALTH_Y_FROM_BOTTOM - yFromBottom);
		});

		// Vanilla already leaves room for the mount's hearts under the bubbles, so take back the
		// extra food row Fabric adds to that
		HudElementRegistry.replaceElement(VanillaHudElements.AIR_BAR, original -> graphics -> drawShifted(graphics, original, isMountAboveFood() ? ROW_HEIGHT : 0));
	}


	private static void drawShifted(GuiGraphicsExtractor graphics, HudElement element, int yOffset) {

		graphics.pose().pushMatrix();
		graphics.pose().translate(0, yOffset);
		element.extractRenderState(graphics);
		graphics.pose().popMatrix();
	}


	private static boolean isStackingActive() {

		return FeatureGate.isActive(GuiFixes.STACKED_STAT_BARS);
	}


	private static Player getHudPlayer() {

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getCameraEntity() instanceof Player player && minecraft.gameMode != null && minecraft.gameMode.canHurtPlayer()) {
			return player;
		}

		return null;
	}


	private static float getMaxHealth(Player player) {

		return (float) player.getAttributeValue(Attributes.MAX_HEALTH);
	}


	private static int getAbsorption(Player player) {

		return Mth.ceil(player.getAbsorptionAmount());
	}


	// Vanilla keeps showing lost health for about a second, and would give it extra rows
	private static int getVanillaShownHealth() {

		return ((HudAccessor) Minecraft.getInstance().gui.hud).vanillaExtras$getDisplayHealth();
	}


	private static boolean needsStackedHealth(Player player) {

		return getMaxHealth(player) > POINTS_PER_LAYER
			|| HEALTH_LOSS.getSpan(Mth.ceil(player.getHealth())) > POINTS_PER_LAYER
			|| ABSORPTION_LOSS.getSpan(getAbsorption(player)) > 0
			|| getVanillaShownHealth() > POINTS_PER_LAYER;
	}


	private static void trackLosses(Player player) {

		if (player == null) {
			trackedPlayer = null;
			return;
		}

		int health = Mth.ceil(player.getHealth());
		if (player != trackedPlayer) {
			trackedPlayer = player;
			HEALTH_LOSS.reset(health);
			ABSORPTION_LOSS.reset(getAbsorption(player));
		}
		HEALTH_LOSS.update(health);
		ABSORPTION_LOSS.update(getAbsorption(player));
	}


	private static int getToughness(Player player) {

		return Mth.ceil(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
	}


	// Returns false to let vanilla draw (nothing worth stacking)
	private static boolean drawStackedHealth(GuiGraphicsExtractor graphics) {

		Player player = getHudPlayer();
		if (player == null || !needsStackedHealth(player)) {
			return false;
		}

		boolean isHardcore = player.level().getLevelData().isHardcore();
		StatIcons.HeartState heartState = getHeartState(player);
		int xLeft = graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH;
		int yHealth = graphics.guiHeight() - VANILLA_HEALTH_Y_FROM_BOTTOM;

		int health = Mth.ceil(player.getHealth());
		int containers = Math.min(ICONS_PER_ROW, Mth.ceil(Math.max(getMaxHealth(player), HEALTH_LOSS.getSpan(health)) / POINTS_PER_ICON));
		drawContainers(graphics, xLeft, yHealth, containers, isHardcore);
		drawLayeredRow(graphics, xLeft, yHealth, HEALTH_LOSS.getShownPoints(health), containers, (layer, isHalf) -> StatIcons.getHeart(layer, heartState, isHardcore, isHalf));

		int absorption = getAbsorption(player);
		int absorptionSpan = ABSORPTION_LOSS.getSpan(absorption);
		if (absorptionSpan > 0) {
			int yAbsorption = yHealth - ROW_HEIGHT;
			int absorptionIcons = Math.min(ICONS_PER_ROW, Mth.ceil(absorptionSpan / (float) POINTS_PER_ICON));
			boolean isWithered = heartState == StatIcons.HeartState.WITHERED;
			drawContainers(graphics, xLeft, yAbsorption, absorptionIcons, isHardcore);
			drawLayeredRow(graphics, xLeft, yAbsorption, ABSORPTION_LOSS.getShownPoints(absorption), absorptionIcons, (layer, isHalf) -> StatIcons.getAbsorptionHeart(layer, isWithered, isHardcore, isHalf));
		}

		return true;
	}


	private static boolean drawStackedArmor(GuiGraphicsExtractor graphics) {

		Player player = getHudPlayer();
		if (player == null) {
			return false;
		}

		int armor = player.getArmorValue();
		if (armor <= 0) {
			return true;
		}

		// Where vanilla would put the armor row (above its own health rows); Fabric then moves it
		// down to sit right above the stacked health
		float maxHealth = Math.max(getMaxHealth(player), Math.max(getVanillaShownHealth(), Mth.ceil(player.getHealth())));
		int absorption = getAbsorption(player);
		int vanillaHealthRows = Mth.ceil((maxHealth + absorption) / POINTS_PER_ICON / ICONS_PER_ROW);
		int vanillaRowHeight = Math.max(ROW_HEIGHT - (vanillaHealthRows - 2), 3);
		int xLeft = graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH;
		int yArmor = graphics.guiHeight() - VANILLA_HEALTH_Y_FROM_BOTTOM - (vanillaHealthRows - 1) * vanillaRowHeight - ROW_HEIGHT;

		drawLayeredRow(graphics, xLeft, yArmor, armor, ICONS_PER_ROW, StatIcons::getArmor);

		return true;
	}


	private static void drawToughness(GuiGraphicsExtractor graphics) {

		Player player = getHudPlayer();
		if (!isStackingActive() || player == null) {
			return;
		}

		int toughness = getToughness(player);
		if (toughness <= 0) {
			return;
		}

		int xLeft = graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH;
		int y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(TOUGHNESS_BAR);
		drawLayeredRow(graphics, xLeft, y, toughness, ICONS_PER_ROW, StatIcons::getToughness);
	}


	// Riding something with hearts, with a food bar on screen for them to go above (not in Creative)
	public static boolean isMountAboveFood() {

		return FeatureGate.isActive(GuiFixes.MOUNT_HUD) && getHudPlayer() != null && getMountHeartRows() > 0;
	}


	private static int getMountHeartRows() {

		HudAccessor hud = (HudAccessor) Minecraft.getInstance().gui.hud;
		LivingEntity vehicle = hud.vanillaExtras$getPlayerVehicleWithHealth();
		return Mth.ceil(hud.vanillaExtras$getVehicleMaxHearts(vehicle) / (float) ICONS_PER_ROW);
	}



	private static void drawContainers(GuiGraphicsExtractor graphics, int xLeft, int y, int count, boolean isHardcore) {

		for (int icon = 0; icon < count; icon++) {
			graphics.blitSprite(GuiPipeline.TEXTURED, StatIcons.getHeartContainerSprite(isHardcore), xLeft + icon * ICON_SPACING, y, PixelIcon.ICON_SIZE, PixelIcon.ICON_SIZE);
		}
	}


	private interface LayerIcons {

		PixelIcon get(int layer, boolean isHalf);
	}


	// Draws `points` (2 per icon) as one row: the top layer as far as it reaches, and the layer under
	// it over the rest. A "xN" count shows when there are 2+ layers.
	private static void drawLayeredRow(GuiGraphicsExtractor graphics, int xLeft, int y, int points, int iconCount, LayerIcons icons) {

		if (points <= 0) {
			return;
		}

		int topLayer = (points - 1) / POINTS_PER_LAYER;
		int topLayerPoints = points - topLayer * POINTS_PER_LAYER;

		for (int icon = 0; icon < iconCount; icon++) {
			int x = xLeft + icon * ICON_SPACING;
			int pointsLeft = topLayerPoints - icon * POINTS_PER_ICON;

			if (topLayer > 0 && pointsLeft < POINTS_PER_ICON) {
				icons.get(topLayer - 1, false).draw(graphics, x, y);
			}
			if (pointsLeft > 0) {
				icons.get(topLayer, pointsLeft < POINTS_PER_ICON).draw(graphics, x, y);
			}
		}

		if (topLayer > 0 && SHOW_LAYER_COUNT.get()) {
			Minecraft minecraft = Minecraft.getInstance();
			String countText = "x" + (topLayer + 1);
			int textX = xLeft - minecraft.font.width(countText) - COUNT_TEXT_GAP;
			graphics.text(minecraft.font, countText, textX, y + COUNT_TEXT_Y_OFFSET, COUNT_TEXT_COLOR, true);
		}
	}


	private static StatIcons.HeartState getHeartState(Player player) {

		if (player.hasEffect(MobEffects.POISON)) {
			return StatIcons.HeartState.POISONED;
		}
		if (player.hasEffect(MobEffects.WITHER)) {
			return StatIcons.HeartState.WITHERED;
		}

		return player.isFullyFrozen() ? StatIcons.HeartState.FROZEN : StatIcons.HeartState.NORMAL;
	}
}
