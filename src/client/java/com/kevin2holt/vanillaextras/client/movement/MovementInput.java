package com.kevin2holt.vanillaextras.client.movement;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

// Runs every movement tweak over the keyboard input each tick, in a fixed order:
// Move in Menus (keys held in a menu), then Auto-Run, then Auto Sprint
public final class MovementInput {

	private MovementInput() {
	}


	public static void register() {

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			AutoRun.onClientTick(client);
			SprintFix.onClientTick(client);
		});
	}


	// Returns the input to use, or null to keep vanilla's unchanged
	public static Input adjust(Input vanillaInput) {

		Input input = vanillaInput;
		Input menuInput = MoveInMenus.readHeldKeys(Minecraft.getInstance());
		if (menuInput != null) {
			input = menuInput;
		}

		input = AutoRun.apply(input);
		input = SprintFix.apply(input);

		return input.equals(vanillaInput) ? null : input;
	}


	// Same as vanilla's: opposite keys cancel, diagonals are normalized
	public static Vec2 getMoveVector(Input input) {

		float leftImpulse = getImpulse(input.left(), input.right());
		float forwardImpulse = getImpulse(input.forward(), input.backward());
		return new Vec2(leftImpulse, forwardImpulse).normalized();
	}



	private static float getImpulse(boolean positive, boolean negative) {

		if (positive == negative) {
			return 0;
		}

		return positive ? 1 : -1;
	}
}
