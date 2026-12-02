package com.kevin2holt.vanillaextras.client.guifixes;

import com.google.common.collect.Ordering;
import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.Collection;

// Effect Timers: the time left under each effect icon in the top-right corner ("1:30", "12m",
// "1h", or "**" for infinite). Positions follow vanilla's icon layout.
public final class EffectTimers {
	private static final int ICON_BOX_SIZE = 24;
	private static final int ICON_STEP = 25;
	private static final int HARMFUL_ROW_OFFSET = 26;
	private static final int DEMO_OFFSET = 15;
	private static final int FIRST_ROW_Y = 1;
	private static final int TEXT_Y_IN_BOX = 15;
	private static final int TEXT_COLOR = 0xFFFFFFFF;

	private static final int TICKS_PER_SECOND = 20;
	private static final int SECONDS_PER_MINUTE = 60;
	private static final int SECONDS_PER_HOUR = 3600;
	private static final int MINUTES_SHOWN_WITH_SECONDS = 10;


	private EffectTimers() {
	}


	public static void register() {

		HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, original -> (graphics, deltaTracker) -> {
			original.extractRenderState(graphics, deltaTracker);
			if (FeatureGate.isActive(GuiFixes.EFFECT_TIMERS)) {
				drawTimers(graphics);
			}
		});
	}


	public static String formatDuration(MobEffectInstance instance) {

		if (instance.isInfiniteDuration()) {
			return "**";
		}

		int totalSeconds = instance.getDuration() / TICKS_PER_SECOND;
		if (totalSeconds >= SECONDS_PER_HOUR) {
			return (totalSeconds / SECONDS_PER_HOUR) + "h";
		}

		int minutes = totalSeconds / SECONDS_PER_MINUTE;
		if (minutes >= MINUTES_SHOWN_WITH_SECONDS) {
			return minutes + "m";
		}

		return String.format("%d:%02d", minutes, totalSeconds % SECONDS_PER_MINUTE);
	}



	private static void drawTimers(GuiGraphicsExtractor graphics) {

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}

		Collection<MobEffectInstance> activeEffects = minecraft.player.getActiveEffects();
		if (activeEffects.isEmpty() || (minecraft.gui.screen() != null && minecraft.gui.screen().showsActiveEffects())) {
			return;
		}

		int beneficialCount = 0;
		int harmfulCount = 0;

		for (MobEffectInstance instance : Ordering.natural().reverse().sortedCopy(activeEffects)) {
			if (!instance.showIcon()) {
				continue;
			}

			int x = graphics.guiWidth();
			int y = FIRST_ROW_Y + (minecraft.isDemo() ? DEMO_OFFSET : 0);
			if (instance.getEffect().value().isBeneficial()) {
				beneficialCount++;
				x -= ICON_STEP * beneficialCount;
			} else {
				harmfulCount++;
				x -= ICON_STEP * harmfulCount;
				y += HARMFUL_ROW_OFFSET;
			}

			String text = formatDuration(instance);
			graphics.text(minecraft.font, text, x + (ICON_BOX_SIZE - minecraft.font.width(text)) / 2, y + TEXT_Y_IN_BOX, TEXT_COLOR, true);
		}
	}
}
