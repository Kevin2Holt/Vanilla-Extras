package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.packets.LargePackets;
import net.minecraft.network.CompressionDecoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// Larger Packet Limit: accept packets over 8 MB once decompressed
@Mixin(CompressionDecoder.class)
public abstract class CompressionDecoderMixin {

	@ModifyConstant(method = "decode", constant = @Constant(intValue = 8388608))
	private int raiseUncompressedLimit(int vanillaLimit) {

		return LargePackets.isReceivingAllowed() ? Integer.MAX_VALUE : vanillaLimit;
	}
}
