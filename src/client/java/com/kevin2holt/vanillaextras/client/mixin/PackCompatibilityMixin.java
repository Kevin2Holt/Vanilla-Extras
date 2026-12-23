package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.server.packs.repository.PackCompatibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Hide Pack Version Warnings: every pack counts as made for this version, so the red warning
// and the "are you sure" popup never show
@Mixin(PackCompatibility.class)
public abstract class PackCompatibilityMixin {

	@Inject(method = "isCompatible", at = @At("HEAD"), cancellable = true)
	private void treatAsCompatible(CallbackInfoReturnable<Boolean> callbackInfo) {

		if (FeatureGate.isActive(GuiFixes.HIDE_PACK_VERSION_WARNINGS)) {
			callbackInfo.setReturnValue(true);
		}
	}
}
