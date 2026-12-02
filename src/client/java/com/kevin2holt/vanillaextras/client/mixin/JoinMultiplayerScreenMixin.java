package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Keep Server List Scroll: Refresh rebuilds the whole screen, so carry the scroll position
// from the old screen to the new one
@Mixin(JoinMultiplayerScreen.class)
public abstract class JoinMultiplayerScreenMixin {
	private static final double NO_SAVED_SCROLL = -1.0;
	private static double savedScrollAmount = NO_SAVED_SCROLL;

	@Shadow
	protected ServerSelectionList serverSelectionList;


	@Inject(method = "refreshServerList", at = @At("HEAD"))
	private void saveScroll(CallbackInfo callbackInfo) {

		if (FeatureGate.isActive(GuiFixes.KEEP_SERVER_LIST_SCROLL) && this.serverSelectionList != null) {
			savedScrollAmount = this.serverSelectionList.scrollAmount();
		}
	}


	@Inject(method = "init", at = @At("TAIL"))
	private void restoreScroll(CallbackInfo callbackInfo) {

		if (savedScrollAmount != NO_SAVED_SCROLL && this.serverSelectionList != null) {
			this.serverSelectionList.setScrollAmount(savedScrollAmount);
		}
		savedScrollAmount = NO_SAVED_SCROLL;
	}
}
