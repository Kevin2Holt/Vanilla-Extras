package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import com.kevin2holt.vanillaextras.toolsaver.ToolSaver;

// Saturation Beacon: vanilla disconnects a player whose beacon choice fails validation. The beacon screen lets you
// press confirm on a base too small for the effects already set (e.g. after blocks were removed),
// which kicks the player, or drops a singleplayer world back to the title screen. Ignore the
// request instead; the payment item is handed back when the screen closes.
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

	@WrapOperation(
		method = "handleSetBeaconPacket",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;disconnect(Lnet/minecraft/network/chat/Component;)V")
	)
	private void ignoreInvalidBeaconChoice(ServerGamePacketListenerImpl listener, Component reason, Operation<Void> original) {

		if (!ModFeatures.SATURATION_BEACON.isEnabled()) {
			original.call(listener, reason);
			return;
		}

		VanillaExtras.LOGGER.debug("Ignored a beacon choice the beacon's base can't support");
	}


	// Tool Saver: swapping hands moves the real items, saved or not
	@Inject(method = "handlePlayerAction", at = @At("HEAD"))
	private void showSavedItemsToSwap(ServerboundPlayerActionPacket packet, CallbackInfo ci) {

		if (packet.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND) {
			ToolSaver.setBypassed(true);
		}
	}


	@Inject(method = "handlePlayerAction", at = @At("RETURN"))
	private void hideSavedItemsAfterSwap(ServerboundPlayerActionPacket packet, CallbackInfo ci) {

		ToolSaver.setBypassed(false);
	}
}
