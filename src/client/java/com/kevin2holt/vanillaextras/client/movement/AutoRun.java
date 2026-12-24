package com.kevin2holt.vanillaextras.client.movement;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Input;

// The Auto-Run key toggles walking without holding a key. Whatever direction keys are held
// when it starts become the direction (forward if none). Pressing forward or back stops it.
//
// It never sprints on its own. With vanilla's Sprint set to Toggle, that toggle decides. With it
// set to Hold, the sprint key works as a toggle until the run stops; the setting itself is never
// touched. Auto-Jump can come on with the run, and that temporary value is never saved.
public final class AutoRun {
	public static final BooleanSetting AUTO_JUMP = new BooleanSetting(ModFeatures.AUTO_RUN.configKey(), "autoJump", true);

	private static boolean isRunning;
	private static boolean runForward;
	private static boolean runBackward;
	private static boolean runLeft;
	private static boolean runRight;
	private static boolean wasForwardOrBackDown;

	private static boolean isSprintToggledOn;
	private static boolean isAutoJumpBorrowed;// on only because of this run


	private AutoRun() {
	}


	public static void onClientTick(Minecraft client) {

		boolean isAvailable = FeatureGate.isActive(ModFeatures.AUTO_RUN) && client.player != null;
		if (!isAvailable && isRunning) {
			stopRunning(client);
		}

		// Read even when unavailable, so presses don't fire later
		while (ModKeys.AUTO_RUN.consumeClick()) {
			if (isRunning) {
				stopRunning(client);
			} else if (isAvailable) {
				startRunning(client);
			}
		}

		// Turned off by hand mid-run: from here on it's the player's own choice
		if (isAutoJumpBorrowed && !client.options.autoJump().get()) {
			isAutoJumpBorrowed = false;
		}
	}


	// Runs `saveOptions` with the player's own Auto-Jump choice in place, so quitting or crashing
	// mid-run can't leave the borrowed one in options.txt
	public static void saveWithoutBorrowedOptions(Options options, Runnable saveOptions) {

		if (!isAutoJumpBorrowed) {
			saveOptions.run();
			return;
		}

		boolean isStillOn = options.autoJump().get();
		options.autoJump().set(false);
		try {
			saveOptions.run();
		} finally {
			options.autoJump().set(isStillOn);
		}
	}


	// Adds the auto-run direction to this tick's input
	public static Input apply(Input input) {

		Options options = Minecraft.getInstance().options;
		boolean isForwardOrBackDown = input.forward() || input.backward();
		boolean isFreshPress = isForwardOrBackDown && !wasForwardOrBackDown;
		if (isRunning && (hasBeenPressed(options.keyUp) | hasBeenPressed(options.keyDown))) {
			isFreshPress = true;// a tap too quick to be seen as held
		}
		wasForwardOrBackDown = isForwardOrBackDown;

		if (!isRunning) {
			return input;
		}
		if (isFreshPress) {
			stopRunning(Minecraft.getInstance());
			return input;
		}

		return new Input(
			input.forward() || runForward,
			input.backward() || runBackward,
			input.left() || runLeft,
			input.right() || runRight,
			input.jump(),
			input.shift(),
			isSprinting(input)
		);
	}



	// The sprint key as a toggle, for players whose Sprint is set to Hold
	private static boolean isSprinting(Input input) {

		Minecraft client = Minecraft.getInstance();
		if (client.options.toggleSprint().get()) {
			return input.sprint();
		}

		// Counts presses instead of looking at the key, which would miss a quick tap
		while (client.options.keySprint.consumeClick()) {
			isSprintToggledOn = !isSprintToggledOn;
			if (!isSprintToggledOn) {
				// Vanilla would keep a started sprint going until the player stops moving
				client.player.setSprinting(false);
			}
		}

		return isSprintToggledOn;
	}


	// Whether the key was pressed since the last check, even if it's already up again
	private static boolean hasBeenPressed(KeyMapping keyMapping) {

		boolean isPressed = false;
		while (keyMapping.consumeClick()) {
			isPressed = true;
		}

		return isPressed;
	}


	private static void startRunning(Minecraft client) {

		boolean forward = client.options.keyUp.isDown();
		boolean backward = client.options.keyDown.isDown();
		runLeft = client.options.keyLeft.isDown();
		runRight = client.options.keyRight.isDown();

		boolean isAnyHeld = forward || backward || runLeft || runRight;
		runForward = forward || !isAnyHeld;
		runBackward = backward;

		// A held forward/back key counts as already pressed, so letting go and pressing it stops the run
		wasForwardOrBackDown = forward || backward;
		isRunning = true;

		// Same for a held sprint key
		isSprintToggledOn = client.options.keySprint.isDown();

		// Drop presses from before the run
		hasBeenPressed(client.options.keyUp);
		hasBeenPressed(client.options.keyDown);
		hasBeenPressed(client.options.keySprint);

		if (AUTO_JUMP.get() && !client.options.autoJump().get()) {
			client.options.autoJump().set(true);
			isAutoJumpBorrowed = true;
		}
		showState(client);
	}


	private static void stopRunning(Minecraft client) {

		isRunning = false;
		if (isAutoJumpBorrowed) {
			isAutoJumpBorrowed = false;
			client.options.autoJump().set(false);
		}
		showState(client);
	}


	private static void showState(Minecraft client) {

		if (client.player != null) {
			client.player.sendOverlayMessage(Component.literal("Auto-Run: " + (isRunning ? "ON" : "OFF")));
		}
	}
}
