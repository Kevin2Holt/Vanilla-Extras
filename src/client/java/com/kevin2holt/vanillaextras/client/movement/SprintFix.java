package com.kevin2holt.vanillaextras.client.movement;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.feature.QuickFixes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Input;

// Quick Fixes: Sprint Fix.
//     Auto Sprint						= sprint whenever moving forward (its key flips the toggle)
//     Keep Toggle Sprint After Respawn	= with Toggle Sprint on, sprint stays toggled on after dying
public final class SprintFix {
	private static boolean wasToggleSprintOn;
	private static LocalPlayer lastPlayer;


	private SprintFix() {
	}


	public static void onClientTick(Minecraft client) {

		while (ModKeys.TOGGLE_AUTO_SPRINT.consumeClick()) {
			boolean isOn = !QuickFixes.AUTO_SPRINT.toggle().get();
			QuickFixes.AUTO_SPRINT.toggle().set(isOn);
			if (client.player != null) {
				client.player.sendOverlayMessage(Component.literal("Auto Sprint: " + (isOn ? "ON" : "OFF")));
			}
		}

		LocalPlayer player = client.player;
		if (player == null) {
			lastPlayer = null;
			return;
		}

		// Respawning creates a new player; put toggle sprint back the way it was
		if (player != lastPlayer && lastPlayer != null && wasToggleSprintOn && FeatureGate.isActive(QuickFixes.RESPAWN_SPRINT_FIX)
			&& client.options.toggleSprint().get() && !client.options.keySprint.isDown()) {
			client.options.keySprint.setDown(true);
		}
		lastPlayer = player;

		// Only remember the state while alive and in the world, since death and menus release keys
		if (client.gui.screen() == null && player.isAlive()) {
			wasToggleSprintOn = client.options.toggleSprint().get() && client.options.keySprint.isDown();
		}
	}


	public static Input apply(Input input) {

		if (!input.forward() || input.sprint() || !FeatureGate.isActive(QuickFixes.AUTO_SPRINT)) {
			return input;
		}

		return new Input(input.forward(), input.backward(), input.left(), input.right(), input.jump(), input.shift(), true);
	}
}
