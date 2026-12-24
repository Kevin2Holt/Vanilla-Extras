package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.movement.MoveInMenus;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class ScreenMixin {

	// Allow Menus in Portals: vanilla closes any screen that isn't allowed in a portal
	@Inject(method = "isAllowedInPortal", at = @At("HEAD"), cancellable = true)
	private void allowInPortal(CallbackInfoReturnable<Boolean> callbackInfo) {

		if (FeatureGate.isActive(ModFeatures.ALLOW_MENUS_IN_PORTALS)) {
			callbackInfo.setReturnValue(true);
		}
	}


	// Move in Menus: no dark tint while walking, so the world stays visible
	@WrapOperation(
		method = "extractTransparentBackground",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fillGradient(IIIIII)V")
	)
	private void fadeMenuTint(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int topColor, int bottomColor, Operation<Void> original) {

		float opacity = MoveInMenus.getTintOpacity((Screen) (Object) this);
		if (opacity > 0) {
			original.call(graphics, left, top, right, bottom, ARGB.multiplyAlpha(topColor, opacity), ARGB.multiplyAlpha(bottomColor, opacity));
		}
	}
}
