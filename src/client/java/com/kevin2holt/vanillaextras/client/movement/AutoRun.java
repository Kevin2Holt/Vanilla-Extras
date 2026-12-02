package com.kevin2holt.vanillaextras.client.movement;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Input;

// The Auto-Run key toggles walking without holding a key. Whatever direction keys are held
// when it starts become the direction (forward if none). Pressing forward or back stops it.
// Sprinting still works as usual.
public final class AutoRun {
	private static boolean isRunning;
	private static boolean runForward;
	private static boolean runBackward;
	private static boolean runLeft;
	private static boolean runRight;
	private static boolean wasForwardOrBackDown;


	private AutoRun() {
	}


	public static void onClientTick(Minecraft client) {

		if (!FeatureGate.isActive(ModFeatures.AUTO_RUN) || client.player == null) {
			isRunning = false;
			while (ModKeys.AUTO_RUN.consumeClick()) {
				// Drain presses so they don't fire later
			}
			return;
		}

		while (ModKeys.AUTO_RUN.consumeClick()) {
			if (isRunning) {
				isRunning = false;
			} else {
				startRunning(client);
			}
		}
	}


	// Adds the auto-run direction to this tick's input
	public static Input apply(Input input) {

		boolean isForwardOrBackDown = input.forward() || input.backward();
		boolean isFreshPress = isForwardOrBackDown && !wasForwardOrBackDown;
		wasForwardOrBackDown = isForwardOrBackDown;

		if (!isRunning) {
			return input;
		}
		if (isFreshPress) {
			isRunning = false;
			return input;
		}

		return new Input(
			input.forward() || runForward,
			input.backward() || runBackward,
			input.left() || runLeft,
			input.right() || runRight,
			input.jump(),
			input.shift(),
			input.sprint()
		);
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
	}
}
