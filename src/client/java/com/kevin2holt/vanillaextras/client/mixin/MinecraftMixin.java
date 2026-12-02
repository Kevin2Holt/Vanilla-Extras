package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.placement.AccurateBlockPlacement;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Accurate Block Placement: skip the use-repeat delay when aiming at a new spot
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Shadow
	private int rightClickDelay;


	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void skipDelayOnNewTarget(CallbackInfo callbackInfo) {

		if (this.rightClickDelay > 0 && AccurateBlockPlacement.shouldSkipUseDelay((Minecraft) (Object) this)) {
			this.rightClickDelay = 0;
		}
	}


	@Inject(method = "startUseItem", at = @At("HEAD"))
	private void rememberUseTarget(CallbackInfo callbackInfo) {

		AccurateBlockPlacement.onUseStarted((Minecraft) (Object) this);
	}
}
