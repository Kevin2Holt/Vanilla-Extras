package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.packets.LargePackets;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.VarInt;
import net.minecraft.network.Varint21LengthFieldPrepender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Larger Packet Limit: writes a frame over 2 MB when the other end has the mod
@Mixin(Varint21LengthFieldPrepender.class)
public abstract class Varint21LengthFieldPrependerMixin {

	@Inject(method = "encode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Lio/netty/buffer/ByteBuf;)V", at = @At("HEAD"), cancellable = true)
	private void encodeLargeFrame(ChannelHandlerContext context, ByteBuf message, ByteBuf out, CallbackInfo callbackInfo) {

		int bodyLength = message.readableBytes();
		int headerLength = VarInt.getByteSize(bodyLength);
		if (headerLength <= LargePackets.VANILLA_MAX_LENGTH_BYTES || !LargePackets.isSendingAllowed(context.channel())) {
			return;
		}

		out.ensureWritable(headerLength + bodyLength);
		VarInt.write(out, bodyLength);
		out.writeBytes(message, message.readerIndex(), bodyLength);
		callbackInfo.cancel();
	}
}
