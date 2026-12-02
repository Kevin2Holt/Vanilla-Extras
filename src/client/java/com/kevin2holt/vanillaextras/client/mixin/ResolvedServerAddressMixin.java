package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Faster Server Pinging: for a server added by IP address, vanilla's host name lookup does a
// slow reverse DNS query. The host string is the same answer without the lookup.
@Mixin(targets = "net.minecraft.client.multiplayer.resolver.ResolvedServerAddress$1")
public abstract class ResolvedServerAddressMixin {

	@Inject(method = "getHostName", at = @At("HEAD"), cancellable = true)
	private void skipReverseLookup(CallbackInfoReturnable<String> callbackInfo) {

		if (FeatureGate.isActive(GuiFixes.FASTER_SERVER_PINGING)) {
			callbackInfo.setReturnValue(((ResolvedServerAddress) (Object) this).asInetSocketAddress().getHostString());
		}
	}
}
