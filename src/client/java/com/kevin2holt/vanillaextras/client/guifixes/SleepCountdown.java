package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.clock.ClockInstance;
import net.minecraft.world.clock.WorldClock;

import java.util.Optional;

// Sleep Countdown: when vanilla says "You can sleep only at night", adds how long until you can
// (in real time), worked out from the world clock the client already has
public final class SleepCountdown {
	private static final String NO_SLEEP_KEY = "block.minecraft.bed.no_sleep";

	// Time of day (ticks) when beds start working: clear weather, and rain (darker sooner)
	private static final long CLEAR_SLEEP_START_TICKS = 12542;
	private static final long RAIN_SLEEP_START_TICKS = 12010;
	private static final long TICKS_PER_DAY = 24000;
	private static final float TICKS_PER_SECOND = 20.0F;
	private static final int SECONDS_PER_MINUTE = 60;


	private SleepCountdown() {
	}


	public static void register() {

		ClientReceiveMessageEvents.MODIFY_GAME.register((message, isOverlay) -> addCountdown(message));
	}



	private static Component addCountdown(Component message) {

		if (!FeatureGate.isActive(GuiFixes.SLEEP_COUNTDOWN) || !(message.getContents() instanceof TranslatableContents contents) || !contents.getKey().equals(NO_SLEEP_KEY)) {
			return message;
		}

		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) {
			return message;
		}

		Optional<Holder<WorldClock>> clock = level.dimensionType().defaultClock();
		if (clock.isEmpty()) {
			return message;
		}

		ClockInstance clockInstance = level.clockManager().getInstance(clock.get());
		if (clockInstance.isPaused() || clockInstance.rate() <= 0) {
			return message.copy().append(Component.literal(" (time is stopped)").withStyle(ChatFormatting.GRAY));
		}

		long timeOfDay = clockInstance.totalTicks() % TICKS_PER_DAY;
		long sleepStart = level.isRaining() ? RAIN_SLEEP_START_TICKS : CLEAR_SLEEP_START_TICKS;
		long ticksLeft = Math.floorMod(sleepStart - timeOfDay, TICKS_PER_DAY);
		int secondsLeft = (int) Math.ceil(ticksLeft / TICKS_PER_SECOND / clockInstance.rate());

		String countdown = String.format(" (in %d:%02d)", secondsLeft / SECONDS_PER_MINUTE, secondsLeft % SECONDS_PER_MINUTE);
		return message.copy().append(Component.literal(countdown).withStyle(ChatFormatting.GRAY));
	}
}
