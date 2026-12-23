package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Title screen fixes:
//
//     No Transitions				= the buttons and logo appear at once instead of fading in
//     Hide Realms Notifications	= no Realms notification icons (the Realms button stays)
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
	@Shadow
	private boolean fading;


	@Inject(method = "init", at = @At("HEAD"))
	private void skipFadeIn(CallbackInfo callbackInfo) {

		if (FeatureGate.isActive(GuiFixes.NO_TRANSITIONS)) {
			this.fading = false;
		}
	}


	@Inject(method = "realmsNotificationsEnabled", at = @At("HEAD"), cancellable = true)
	private void hideRealmsNotifications(CallbackInfoReturnable<Boolean> callbackInfo) {

		if (FeatureGate.isActive(GuiFixes.HIDE_REALMS_NOTIFICATIONS)) {
			callbackInfo.setReturnValue(false);
		}
	}
}
