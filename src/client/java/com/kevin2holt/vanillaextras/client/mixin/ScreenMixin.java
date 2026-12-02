package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.movement.MoveInMenus;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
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


	// Move in Menus: drop the dark tint so the world stays visible while walking
	@Inject(method = "extractTransparentBackground", at = @At("HEAD"), cancellable = true)
	private void hideMenuTint(CallbackInfo callbackInfo) {

		if (MoveInMenus.shouldHideBackground((Screen) (Object) this)) {
			callbackInfo.cancel();
		}
	}
}
