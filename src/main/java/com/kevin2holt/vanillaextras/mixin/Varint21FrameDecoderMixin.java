package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.packets.LargePackets;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.CorruptedFrameException;
import net.minecraft.network.BandwidthDebugMonitor;
import net.minecraft.network.VarInt;
import net.minecraft.network.Varint21FrameDecoder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// Larger Packet Limit: reads frame lengths up to 5 bytes instead of 3
@Mixin(Varint21FrameDecoder.class)
public abstract class Varint21FrameDecoderMixin {
	private static final int INCOMPLETE = -1;

	@Shadow
	@Final
	private BandwidthDebugMonitor monitor;


	@Inject(method = "decode", at = @At("HEAD"), cancellable = true)
	private void decodeLargeFrame(ChannelHandlerContext context, ByteBuf in, List<Object> out, CallbackInfo callbackInfo) {

		if (!LargePackets.isReceivingAllowed()) {
			return;
		}
		callbackInfo.cancel();

		in.markReaderIndex();
		int length = readLength(in);
		if (length == INCOMPLETE || in.readableBytes() < length) {
			in.resetReaderIndex();
			return;
		}
		if (length == 0) {
			throw new CorruptedFrameException("Frame length cannot be zero");
		}

		if (this.monitor != null) {
			this.monitor.onReceive(length + VarInt.getByteSize(length));
		}
		out.add(in.readBytes(length));
	}


	// The frame length, or INCOMPLETE when its bytes haven't all arrived yet
	private static int readLength(ByteBuf in) {

		int value = 0;
		for (int byteIndex = 0; byteIndex < LargePackets.LARGE_MAX_LENGTH_BYTES; byteIndex++) {
			if (!in.isReadable()) {
				return INCOMPLETE;
			}

			byte nextByte = in.readByte();
			value |= (nextByte & 0x7F) << (byteIndex * 7);
			if (!VarInt.hasContinuationBit(nextByte)) {
				if (value < 0) {
					throw new CorruptedFrameException("Negative frame length");
				}
				return value;
			}
		}

		throw new CorruptedFrameException("length wider than 32-bit");
	}
}
