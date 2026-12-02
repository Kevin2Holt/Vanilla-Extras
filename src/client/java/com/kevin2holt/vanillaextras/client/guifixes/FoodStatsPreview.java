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
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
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
//     Saturation	= a gold outline around the hunger icons your saturation covers
//     Exhaustion	= a faint bar behind the hunger icons that fills toward the next point lost
//     Preview		= holding food makes the hunger icons it would restore blink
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
	private static final float BLINK_SPEED = 0.006F;
	private static final float BLINK_MIN_ALPHA = 0.25F;
	private static final float BLINK_ALPHA_RANGE = 0.6F;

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


	private static void drawExhaustion(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {

		Player player = getFoodBarPlayer();
		if (!isActive() || player == null || !hasServerStats) {
			return;
		}

		int xRight = graphics.guiWidth() / 2 + HOTBAR_HALF_WIDTH;
		int y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(VanillaHudElements.FOOD_BAR);
		int width = Math.round(Mth.clamp(serverExhaustion / EXHAUSTION_PER_POINT, 0.0F, 1.0F) * BAR_WIDTH);
		if (width > 0) {
			graphics.fill(xRight - width, y, xRight, y + ICON_SIZE, EXHAUSTION_COLOR);
		}
	}


	private static void drawSaturationAndPreview(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {

		Player player = getFoodBarPlayer();
		if (!isActive() || player == null) {
			return;
		}

		int xRight = graphics.guiWidth() / 2 + HOTBAR_HALF_WIDTH;
		int y = graphics.guiHeight() - HudStatusBarHeightRegistry.getHeight(VanillaHudElements.FOOD_BAR);

		float saturation = hasServerStats ? serverSaturation : (APPROXIMATE_SATURATION.get() ? player.getFoodData().getSaturationLevel() : 0.0F);
		for (int icon = 0; icon < ICONS; icon++) {
			float iconSaturation = saturation - icon * POINTS_PER_ICON;
			if (iconSaturation <= 0) {
				break;
			}
			drawSaturationOutline(graphics, xRight - icon * ICON_SPACING - ICON_SIZE, y, iconSaturation >= POINTS_PER_ICON);
		}

		drawHeldFoodPreview(graphics, player, xRight, y);
	}


	// Gold frame around a hunger icon; a half frame (right side) for a half point
	private static void drawSaturationOutline(GuiGraphicsExtractor graphics, int x, int y, boolean isFull) {

		int left = isFull ? x : x + ICON_SIZE / 2;
		int right = x + ICON_SIZE;
		int bottom = y + ICON_SIZE;

		graphics.fill(left, y, right, y + 1, SATURATION_COLOR);
		graphics.fill(left, bottom - 1, right, bottom, SATURATION_COLOR);
		graphics.fill(right - 1, y, right, bottom, SATURATION_COLOR);
		if (isFull) {
			graphics.fill(left, y, left + 1, bottom, SATURATION_COLOR);
		}
	}


	private static void drawHeldFoodPreview(GuiGraphicsExtractor graphics, Player player, int xRight, int y) {

		FoodProperties food = player.getMainHandItem().get(DataComponents.FOOD);
		if (food == null) {
			food = player.getOffhandItem().get(DataComponents.FOOD);
		}
		if (food == null || (!food.canAlwaysEat() && !player.getFoodData().needsFood())) {
			return;
		}

		int currentFood = player.getFoodData().getFoodLevel();
		int newFood = Math.min(MAX_FOOD, currentFood + food.nutrition());
		boolean isHungry = player.hasEffect(MobEffects.HUNGER);
		float alpha = BLINK_MIN_ALPHA + BLINK_ALPHA_RANGE * (0.5F + 0.5F * Mth.sin(System.currentTimeMillis() * BLINK_SPEED));
		int color = ARGB.white(alpha);

		for (int icon = currentFood / POINTS_PER_ICON; icon < ICONS; icon++) {
			int iconPoints = icon * POINTS_PER_ICON;
			if (iconPoints + 1 > newFood) {
				break;
			}

			boolean isHalf = iconPoints + 1 == newFood;
			Identifier sprite = isHungry ? (isHalf ? FOOD_HALF_HUNGER_SPRITE : FOOD_FULL_HUNGER_SPRITE) : (isHalf ? FOOD_HALF_SPRITE : FOOD_FULL_SPRITE);
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, xRight - icon * ICON_SPACING - ICON_SIZE, y, ICON_SIZE, ICON_SIZE, color);
		}
	}
}
