package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.zoom.Zoom;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Zoom: Hide Hand While Zoomed
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

	@Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
	private void hideHandWhileZoomed(CallbackInfo callbackInfo) {

		if (Zoom.shouldHideHand()) {
			callbackInfo.cancel();
		}
	}
}
