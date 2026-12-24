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
	private static boolean isRestorePending;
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

		// Respawning creates a new player
		if (player != lastPlayer) {
			isRestorePending = lastPlayer != null && wasToggleSprintOn;
			lastPlayer = player;
		}

		// Death, the death screen, and the loading screen each release or flip toggled keys, so wait
		// until all of them are over before restoring or remembering anything
		if (client.gui.screen() != null || !player.isAlive()) {
			return;
		}
		if (isRestorePending) {
			isRestorePending = false;
			restoreToggleSprint(client);
		}
		wasToggleSprintOn = client.options.toggleSprint().get() && client.options.keySprint.isDown();
	}


	public static Input apply(Input input) {

		if (!input.forward() || input.sprint() || !FeatureGate.isActive(QuickFixes.AUTO_SPRINT)) {
			return input;
		}

		return new Input(input.forward(), input.backward(), input.left(), input.right(), input.jump(), input.shift(), true);
	}



	private static void restoreToggleSprint(Minecraft client) {

		boolean isToggleMode = client.options.toggleSprint().get();
		if (isToggleMode && !client.options.keySprint.isDown() && FeatureGate.isActive(QuickFixes.RESPAWN_SPRINT_FIX)) {
			client.options.keySprint.setDown(true);// in toggle mode this flips it, so only while it's off
		}
	}
}
