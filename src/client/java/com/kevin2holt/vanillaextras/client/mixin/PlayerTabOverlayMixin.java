package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.PlayerPingDisplay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Player Ping Display: ping in milliseconds in the tab list instead of signal bars
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

	// 13 = the room vanilla leaves for the ping icon in each slot
	@ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = 13))
	private int widenPingColumn(int pingColumnWidth) {

		return pingColumnWidth + PlayerPingDisplay.getExtraColumnWidth();
	}


	@Inject(method = "extractPingIcon", at = @At("HEAD"), cancellable = true)
	private void drawPingText(GuiGraphicsExtractor graphics, int slotWidth, int xo, int yo, PlayerInfo info, CallbackInfo callbackInfo) {

		if (PlayerPingDisplay.drawPing(graphics, slotWidth, xo, yo, info)) {
			callbackInfo.cancel();
		}
	}
}
