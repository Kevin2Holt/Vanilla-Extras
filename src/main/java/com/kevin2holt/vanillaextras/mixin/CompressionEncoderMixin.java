package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.packets.LargePackets;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.CompressionEncoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// Larger Packet Limit: let a packet over 8 MB through when the other end has the mod
@Mixin(CompressionEncoder.class)
public abstract class CompressionEncoderMixin {

	@ModifyConstant(method = "encode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Lio/netty/buffer/ByteBuf;)V", constant = @Constant(intValue = 8388608))
	private int raiseUncompressedLimit(int vanillaLimit, ChannelHandlerContext context, ByteBuf uncompressed, ByteBuf out) {

		return LargePackets.isSendingAllowed(context.channel()) ? Integer.MAX_VALUE : vanillaLimit;
	}
}
