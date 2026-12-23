package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.zoom.Zoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Zoom: narrows the world FOV (the hand keeps its own FOV)
@Mixin(Camera.class)
public abstract class CameraMixin {

	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void applyZoom(float partialTicks, CallbackInfoReturnable<Float> callbackInfo) {

		callbackInfo.setReturnValue(Zoom.applyToFov(callbackInfo.getReturnValueF(), partialTicks));
	}
}
