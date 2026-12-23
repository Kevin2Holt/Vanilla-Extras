package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.movement.MovementInput;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Move in Menus, Auto-Run, and Auto Sprint adjust the keyboard input after vanilla reads it
@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {

	@Inject(method = "tick", at = @At("RETURN"))
	private void adjustMovement(CallbackInfo callbackInfo) {

		Input adjusted = MovementInput.adjust(this.keyPresses);
		if (adjusted != null) {
			this.keyPresses = adjusted;
			this.moveVector = MovementInput.getMoveVector(adjusted);
		}
	}
}
