package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.guifixes.FoodStatsPayload;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

// Food Stats Preview:
//
//     Tooltips		= food items list the hunger and saturation they restore
//     Saturation	= a gold outline tracing the hunger icons your saturation covers
//     Exhaustion	= a faint bar behind the hunger icons that fills toward the next point lost
//     Preview		= holding food flashes the hunger icons and saturation outline it would add
//
// Exact saturation and exhaustion come from the server mod. Vanilla only updates the client's
// saturation now and then, so on other servers saturation shows only if "approximate" is on,
// and exhaustion doesn't show.
public final class FoodStatsPreview {
	public static final BooleanSetting APPROXIMATE_SATURATION = new BooleanSetting(ModFeatures.GUI_FIXES.configKey(), "foodApproximateSaturation", false);

	private static final Identifier SATURATION_OVERLAY = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "food_saturation");
	private static final Identifier EXHAUSTION_UNDERLAY = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "food_exhaustion");
	private static final Identifier FOOD_FULL_SPRITE = Identifier.withDefaultNamespace("hud/food_full");
	private static final Identifier FOOD_HALF_SPRITE = Identifier.withDefaultNamespace("hud/food_half");
	private static final Identifier FOOD_FULL_HUNGER_SPRITE = Identifier.withDefaultNamespace("hud/food_full_hunger");
	private static final Identifier FOOD_HALF_HUNGER_SPRITE = Identifier.withDefaultNamespace("hud/food_half_hunger");

	private static final int ICONS = 10;
	private static final int POINTS_PER_ICON = 2;
	private static final int MAX_FOOD = 20;
	private static final int ICON_SIZE = 9;
	private static final int ICON_SPACING = 8;
	private static final int HOTBAR_HALF_WIDTH = 91;
	private static final float EXHAUSTION_PER_POINT = 4.0F;
	private static final int BAR_WIDTH = ICONS * ICON_SPACING + 1;

	private static final int SATURATION_COLOR = 0xFFFFC21A;
	private static final int EXHAUSTION_COLOR = 0x50FFFFFF;
	private static final int BLINK_PERIOD_MS = 1000;
	private static final float BLINK_MIN_ALPHA = 0.1F;
	private static final float BLINK_ALPHA_RANGE = 0.9F;
	private static final int HALF_ICON_FIRST_COLUMN = 4;// hunger icons empty from the left

	// The empty icon is the full silhouette behind every hunger icon
	private static final SpriteOutline FOOD_OUTLINE = new SpriteOutline(Identifier.withDefaultNamespace("hud/food_empty"));

	private static volatile float serverSaturation;
	private static volatile float serverExhaustion;
	private static volatile boolean hasServerStats;


	private FoodStatsPreview() {
	}


	public static void register() {

		ClientPlayNetworking.registerGlobalReceiver(FoodStatsPayload.TYPE, (payload, context) -> {
			serverSaturation = payload.saturation();
			serverExhaustion = payload.exhaustion();
			hasServerStats = true;
		});
		ClientPlayConnectionEvents.INIT.register((handler, client) -> hasServerStats = false);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> hasServerStats = false);

		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> addFoodTooltip(stack, lines));
		HudElementRegistry.attachElementBefore(VanillaHudElements.FOOD_BAR, EXHAUSTION_UNDERLAY, FoodStatsPreview::drawExhaustion);
		HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, SATURATION_OVERLAY, FoodStatsPreview::drawSaturationAndPreview);
	}



	private static boolean isActive() {

		return FeatureGate.isActive(GuiFixes.FOOD_STATS_PREVIEW);
	}


	private static void addFoodTooltip(ItemStack stack, java.util.List<Component> lines) {

		FoodProperties food = stack.get(DataComponents.FOOD);
		if (!isActive() || food == null) {
			return;
		}

		lines.add(Component.literal("Hunger +" + food.nutrition() + "  Saturation +" + String.format(Locale.ROOT, "%.1f", food.saturation())).withStyle(ChatFormatting.GRAY));
	}


	// Vanilla only draws food when the player isn't riding something with hearts, so this
	// follows the same rule by checking the food bar's own height
	private static Player getFoodBarPlayer() {

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.getCameraEntity() instanceof Player player && minecraft.gameMode != null && minecraft.gameMode.canHurtPlayer()
			&& HudStatusBarHeightRegistry.getElementHeight(VanillaHudElements.FOOD_BAR) > 0) {
			return player;
		}

		return null;
	}


	private static void drawExhaustion(GuiGraphicsExtractor graphics) {

		Player player = getFoodBarPlayer();
		if (!isActive() || player == null || !hasServerStats) {
			return;
		}

		int xRight = graphics.guiWidth() / 2 + HOTBAR_HALF_WIDTH;
		int y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(VanillaHudElements.FOOD_BAR);
		int width = Math.round(Math.clamp(serverExhaustion / EXHAUSTION_PER_POINT, 0.0F, 1.0F) * BAR_WIDTH);
		if (width > 0) {
			graphics.fill(xRight - width, y, xRight, y + ICON_SIZE, EXHAUSTION_COLOR);
		}
	}


	private static void drawSaturationAndPreview(GuiGraphicsExtractor graphics) {

		Player player = getFoodBarPlayer();
		if (!isActive() || player == null) {
			return;
		}

		int xRight = graphics.guiWidth() / 2 + HOTBAR_HALF_WIDTH;
		int y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(VanillaHudElements.FOOD_BAR);

		boolean isSaturationKnown = hasServerStats || APPROXIMATE_SATURATION.get();
		float saturation = hasServerStats ? serverSaturation : player.getFoodData().getSaturationLevel();

		// The flashing preview goes first, so the current saturation's solid outline stays on top
		FoodProperties heldFood = getEdibleHeldFood(player);
		if (heldFood != null) {
			int currentFood = player.getFoodData().getFoodLevel();
			int newFood = Math.min(MAX_FOOD, currentFood + heldFood.nutrition());
			drawAddedFood(graphics, player, currentFood, newFood, xRight, y);
			if (isSaturationKnown) {
				float newSaturation = Math.min(newFood, saturation + heldFood.saturation());
				drawSaturationOutline(graphics, newSaturation, xRight, y, ARGB.color(getBlinkAlpha(), SATURATION_COLOR));
			}
		}
		if (isSaturationKnown) {
			drawSaturationOutline(graphics, saturation, xRight, y, SATURATION_COLOR);
		}
	}


	// Traces the icons that `saturation` covers, with half an outline for the last point or less
	private static void drawSaturationOutline(GuiGraphicsExtractor graphics, float saturation, int xRight, int y, int color) {

		for (int icon = 0; icon < ICONS && saturation > icon * POINTS_PER_ICON; icon++) {
			boolean isFull = saturation - icon * POINTS_PER_ICON > 1;
			FOOD_OUTLINE.draw(graphics, xRight - icon * ICON_SPACING - ICON_SIZE, y, isFull ? 0 : HALF_ICON_FIRST_COLUMN, color);
		}
	}


	// What the player would eat right now, main hand first, or null
	private static FoodProperties getEdibleHeldFood(Player player) {

		FoodProperties food = player.getMainHandItem().get(DataComponents.FOOD);
		if (food == null) {
			food = player.getOffhandItem().get(DataComponents.FOOD);
		}

		return food != null && (food.canAlwaysEat() || player.getFoodData().needsFood()) ? food : null;
	}


	// The time is wrapped before it becomes a float, which can't hold a full timestamp precisely
	private static float getBlinkAlpha() {

		float phase = (float) (System.currentTimeMillis() % BLINK_PERIOD_MS) / BLINK_PERIOD_MS;
		return BLINK_MIN_ALPHA + BLINK_ALPHA_RANGE * (0.5F + 0.5F * Mth.sin(phase * Mth.TWO_PI));
	}


	private static void drawAddedFood(GuiGraphicsExtractor graphics, Player player, int currentFood, int newFood, int xRight, int y) {

		boolean isHungry = player.hasEffect(MobEffects.HUNGER);
		int color = ARGB.white(getBlinkAlpha());

		for (int icon = currentFood / POINTS_PER_ICON; icon < ICONS; icon++) {
			int iconPoints = icon * POINTS_PER_ICON;
			if (iconPoints + 1 > newFood) {
				break;
			}

			boolean isHalf = iconPoints + 1 == newFood;
			Identifier sprite = isHungry ? (isHalf ? FOOD_HALF_HUNGER_SPRITE : FOOD_FULL_HUNGER_SPRITE) : (isHalf ? FOOD_HALF_SPRITE : FOOD_FULL_SPRITE);
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, xRight - icon * ICON_SPACING - ICON_SIZE, y, ICON_SIZE, ICON_SIZE, color);
		}
	}
}
