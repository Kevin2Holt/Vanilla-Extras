package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.zoom.Zoom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Zoom: the wheel changes magnification while zoomed, and mouse turning slows to match
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private double accumulatedDX;

	@Shadow
	private double accumulatedDY;


	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void scrollZoom(long handle, double xOffset, double yOffset, CallbackInfo callbackInfo) {

		if (this.minecraft.gui.screen() == null && this.minecraft.player != null && Zoom.onScroll(yOffset)) {
			callbackInfo.cancel();
		}
	}


	@Inject(method = "turnPlayer", at = @At("HEAD"))
	private void slowTurningWhileZoomed(double mouseA, CallbackInfo callbackInfo) {

		double scale = Zoom.getMouseScale();
		this.accumulatedDX *= scale;
		this.accumulatedDY *= scale;
	}
}
