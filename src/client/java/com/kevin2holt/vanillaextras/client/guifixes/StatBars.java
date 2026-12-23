package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.mixin.HudAccessor;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

// The HUD bar fixes:
//
//     Stacked Stat Bars	= health, absorption, armor, and toughness past 20 stack in one row as
//     						  new-colored layers with a "x2" count, instead of piling up rows.
//     						  Adds a toughness bar on the right, above food.
//     Mount HUD fix		= your food bar stays visible while riding, stacked above the mount's
//     						  hearts (the jump bar half lives in HudMixin)
//
// Vanilla bars are swapped through Fabric's HUD registry, which positions them. Replaced vanilla
// bars draw where vanilla would (Fabric shifts them); new bars draw where Fabric says.
public final class StatBars {
	private static final Identifier TOUGHNESS_BAR = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "toughness_bar");
	private static final Identifier MOUNT_FOOD_BAR = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "mount_food_bar");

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

	// One color per extra layer, repeating after the last
	private static final int[] LAYER_COLORS = {
		0xFFFF8C1A,
		0xFFF5E033,
		0xFF4CD964,
		0xFF33CCE6,
		0xFF4D7CFF,
		0xFFB05CFF,
		0xFFFF66CC,
		0xFFF0F0F0
	};
	private static final int TOUGHNESS_COLOR = 0xFF5FD3C7;
	private static final int EMPTY_TOUGHNESS_COLOR = 0xFF3A3A3A;

	private static final Identifier ARMOR_EMPTY_SPRITE = Identifier.withDefaultNamespace("hud/armor_empty");
	private static final Identifier ARMOR_HALF_SPRITE = Identifier.withDefaultNamespace("hud/armor_half");
	private static final Identifier ARMOR_FULL_SPRITE = Identifier.withDefaultNamespace("hud/armor_full");


	private StatBars() {
	}


	public static void register() {

		HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, original -> (graphics, deltaTracker) -> {
			if (!isStackingActive() || !drawStackedHealth(graphics)) {
				original.extractRenderState(graphics, deltaTracker);
			}
		});
		HudStatusBarHeightRegistry.replaceLeft(VanillaHudElements.HEALTH_BAR, original -> player -> {
			if (!isStackingActive() || !needsStackedHealth(player)) {
				return original.getStatusBarHeight(player);
			}
			return player.getAbsorptionAmount() > 0 ? ROW_HEIGHT * 2 : ROW_HEIGHT;
		});

		HudElementRegistry.replaceElement(VanillaHudElements.ARMOR_BAR, original -> (graphics, deltaTracker) -> {
			if (!isStackingActive() || !drawStackedArmor(graphics)) {
				original.extractRenderState(graphics, deltaTracker);
			}
		});

		HudStatusBarHeightRegistry.addRight(TOUGHNESS_BAR, player -> isStackingActive() && getToughness(player) > 0 ? ROW_HEIGHT : 0);
		HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, TOUGHNESS_BAR, StatBars::drawToughness);

		HudStatusBarHeightRegistry.addRight(MOUNT_FOOD_BAR, player -> isMountFoodShown() ? ROW_HEIGHT : 0);
		HudElementRegistry.attachElementAfter(VanillaHudElements.MOUNT_HEALTH, MOUNT_FOOD_BAR, StatBars::drawMountFood);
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


	private static boolean needsStackedHealth(Player player) {

		return getMaxHealth(player) > POINTS_PER_LAYER || player.getAbsorptionAmount() > 0;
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
		String heartType = getHeartType(player);
		int xLeft = graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH;
		int yHealth = graphics.guiHeight() - VANILLA_HEALTH_Y_FROM_BOTTOM;

		int containers = Math.min(ICONS_PER_ROW, Mth.ceil(getMaxHealth(player) / POINTS_PER_ICON));
		for (int icon = 0; icon < containers; icon++) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, getHeartSprite("container", isHardcore, false), xLeft + icon * ICON_SPACING, yHealth, PixelIcons.ICON_SIZE, PixelIcons.ICON_SIZE);
		}
		int health = Mth.ceil(player.getHealth());
		drawLayeredRow(graphics, xLeft, yHealth, health, containers, (x, y, layer, isHalf) -> drawHeart(graphics, x, y, layer, isHalf, heartType, isHardcore));

		int absorption = Mth.ceil(player.getAbsorptionAmount());
		if (absorption > 0) {
			int yAbsorption = yHealth - ROW_HEIGHT;
			int absorptionIcons = absorption > POINTS_PER_LAYER ? ICONS_PER_ROW : Mth.ceil(absorption / (float) POINTS_PER_ICON);
			for (int icon = 0; icon < absorptionIcons; icon++) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, getHeartSprite("container", isHardcore, false), xLeft + icon * ICON_SPACING, yAbsorption, PixelIcons.ICON_SIZE, PixelIcons.ICON_SIZE);
			}
			String absorptionType = heartType.equals("withered") ? heartType : "absorbing";
			drawLayeredRow(graphics, xLeft, yAbsorption, absorption, absorptionIcons, (x, y, layer, isHalf) -> drawHeart(graphics, x, y, layer, isHalf, absorptionType, isHardcore));
		}

		return true;
	}


	private static boolean drawStackedArmor(GuiGraphicsExtractor graphics) {

		Player player = getHudPlayer();
		if (player == null) {
			return false;
		}

		int armor = player.getArmorValue();
		if (armor <= POINTS_PER_LAYER && !needsStackedHealth(player)) {
			return false;
		}
		if (armor <= 0) {
			return true;
		}

		// Where vanilla would put the armor row (above its own health rows); Fabric then moves it
		// down to sit right above the stacked health
		float maxHealth = Math.max(getMaxHealth(player), Mth.ceil(player.getHealth()));
		int absorption = Mth.ceil(player.getAbsorptionAmount());
		int vanillaHealthRows = Mth.ceil((maxHealth + absorption) / POINTS_PER_ICON / ICONS_PER_ROW);
		int vanillaRowHeight = Math.max(ROW_HEIGHT - (vanillaHealthRows - 2), 3);
		int xLeft = graphics.guiWidth() / 2 - HOTBAR_HALF_WIDTH;
		int yArmor = graphics.guiHeight() - VANILLA_HEALTH_Y_FROM_BOTTOM - (vanillaHealthRows - 1) * vanillaRowHeight - ROW_HEIGHT;

		for (int icon = 0; icon < ICONS_PER_ROW; icon++) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_EMPTY_SPRITE, xLeft + icon * ICON_SPACING, yArmor, PixelIcons.ICON_SIZE, PixelIcons.ICON_SIZE);
		}
		drawLayeredRow(graphics, xLeft, yArmor, armor, ICONS_PER_ROW, (x, y, layer, isHalf) -> {
			if (layer == 0) {
				graphics.blitSprite(RenderPipelines.GUI_TEXTURED, isHalf ? ARMOR_HALF_SPRITE : ARMOR_FULL_SPRITE, x, y, PixelIcons.ICON_SIZE, PixelIcons.ICON_SIZE);
			} else {
				PixelIcons.drawIcon(graphics, PixelIcons.CHESTPLATE, x, y, getLayerColor(layer), isHalf);
			}
		});

		return true;
	}


	private static void drawToughness(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {

		Player player = getHudPlayer();
		if (!isStackingActive() || player == null) {
			return;
		}

		int toughness = getToughness(player);
		if (toughness <= 0) {
			return;
		}

		int xRight = graphics.guiWidth() / 2 + HOTBAR_HALF_WIDTH;
		int y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(TOUGHNESS_BAR);
		int firstX = xRight - ICONS_PER_ROW * ICON_SPACING - 1;

		for (int icon = 0; icon < ICONS_PER_ROW; icon++) {
			PixelIcons.drawOutline(graphics, PixelIcons.SHIELD, firstX + icon * ICON_SPACING, y, EMPTY_TOUGHNESS_COLOR);
		}
		drawLayeredRow(graphics, firstX, y, toughness, ICONS_PER_ROW, (x, iconY, layer, isHalf) -> {
			PixelIcons.drawIcon(graphics, PixelIcons.SHIELD, x, iconY, layer == 0 ? TOUGHNESS_COLOR : getLayerColor(layer), isHalf);
		}, true);
	}


	private static boolean isMountFoodShown() {

		Minecraft minecraft = Minecraft.getInstance();
		if (!FeatureGate.isActive(GuiFixes.MOUNT_HUD) || getHudPlayer() == null) {
			return false;
		}

		HudAccessor hud = (HudAccessor) minecraft.gui.hud;
		LivingEntity vehicle = hud.vanillaExtras$getPlayerVehicleWithHealth();
		return vehicle != null && hud.vanillaExtras$getVehicleMaxHearts(vehicle) > 0;
	}


	// Vanilla skips the food bar while the mount's hearts are showing; draw it above them
	private static void drawMountFood(GuiGraphicsExtractor graphics, net.minecraft.client.DeltaTracker deltaTracker) {

		if (!isMountFoodShown()) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		int xRight = graphics.guiWidth() / 2 + HOTBAR_HALF_WIDTH;
		int y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(MOUNT_FOOD_BAR);
		((HudAccessor) minecraft.gui.hud).vanillaExtras$extractFood(graphics, getHudPlayer(), y, xRight);
	}



	private interface IconDrawer {

		void draw(int x, int y, int layer, boolean isHalf);
	}


	private static void drawLayeredRow(GuiGraphicsExtractor graphics, int xLeft, int y, int points, int iconCount, IconDrawer drawer) {

		drawLayeredRow(graphics, xLeft, y, points, iconCount, drawer, false);
	}


	// Draws `points` (2 per icon) as one row: the layer under the top one fills the row, and the
	// top layer covers it as far as it reaches. A "xN" count shows when there are 2+ layers.
	// Right-side bars fill from the right, like food.
	private static void drawLayeredRow(GuiGraphicsExtractor graphics, int xLeft, int y, int points, int iconCount, IconDrawer drawer, boolean isRightSide) {

		if (points <= 0) {
			return;
		}

		int topLayer = (points - 1) / POINTS_PER_LAYER;
		int topLayerPoints = points - topLayer * POINTS_PER_LAYER;

		for (int icon = 0; icon < iconCount; icon++) {
			int x = isRightSide ? xLeft + (iconCount - 1 - icon) * ICON_SPACING : xLeft + icon * ICON_SPACING;
			int iconPoints = icon * POINTS_PER_ICON;

			if (topLayer > 0) {
				drawer.draw(x, y, topLayer - 1, false);
			}
			if (iconPoints + 1 < topLayerPoints) {
				drawer.draw(x, y, topLayer, false);
			} else if (iconPoints + 1 == topLayerPoints) {
				drawer.draw(x, y, topLayer, true);
			}
		}

		if (topLayer > 0) {
			Minecraft minecraft = Minecraft.getInstance();
			String countText = "x" + (topLayer + 1);
			int textX = isRightSide
				? xLeft + iconCount * ICON_SPACING + 1 + COUNT_TEXT_GAP
				: xLeft - minecraft.font.width(countText) - COUNT_TEXT_GAP;
			graphics.text(minecraft.font, countText, textX, y + COUNT_TEXT_Y_OFFSET, COUNT_TEXT_COLOR, true);
		}
	}


	private static void drawHeart(GuiGraphicsExtractor graphics, int x, int y, int layer, boolean isHalf, String heartType, boolean isHardcore) {

		// Status hearts (poison, wither, frozen) and absorption keep their own look on every layer
		if (layer == 0 || !heartType.isEmpty()) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, getHeartSprite(heartType, isHardcore, isHalf), x, y, PixelIcons.ICON_SIZE, PixelIcons.ICON_SIZE);
		} else {
			PixelIcons.drawIcon(graphics, PixelIcons.HEART, x, y, getLayerColor(layer), isHalf);
		}
	}


	private static int getLayerColor(int layer) {

		return LAYER_COLORS[(layer - 1) % LAYER_COLORS.length];
	}


	// "" for normal hearts, otherwise the vanilla sprite prefix
	private static String getHeartType(Player player) {

		if (player.hasEffect(MobEffects.POISON)) {
			return "poisoned";
		}
		if (player.hasEffect(MobEffects.WITHER)) {
			return "withered";
		}
		if (player.isFullyFrozen()) {
			return "frozen";
		}

		return "";
	}


	private static Identifier getHeartSprite(String heartType, boolean isHardcore, boolean isHalf) {

		if (heartType.equals("container")) {
			return Identifier.withDefaultNamespace("hud/heart/container" + (isHardcore ? "_hardcore" : ""));
		}

		String prefix = heartType.isEmpty() ? "" : heartType + "_";
		return Identifier.withDefaultNamespace("hud/heart/" + prefix + (isHardcore ? "hardcore_" : "") + (isHalf ? "half" : "full"));
	}
}
