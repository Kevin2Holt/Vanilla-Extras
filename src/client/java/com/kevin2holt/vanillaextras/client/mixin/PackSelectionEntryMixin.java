package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.ServerPackControl;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Server Pack Control: the pack menu lets you turn server packs off
@Mixin(PackSelectionModel.EntryBase.class)
public abstract class PackSelectionEntryMixin {

	@Inject(method = "isRequired", at = @At("HEAD"), cancellable = true)
	private void letServerPacksBeTurnedOff(CallbackInfoReturnable<Boolean> callbackInfo) {

		if (ServerPackControl.isActive() && ((PackSelectionModel.Entry) this).getPackSource() == PackSource.SERVER) {
			callbackInfo.setReturnValue(false);
		}
	}
}
