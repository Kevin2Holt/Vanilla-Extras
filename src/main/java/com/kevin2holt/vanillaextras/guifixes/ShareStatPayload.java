package com.kevin2holt.vanillaextras.guifixes;

import com.kevin2holt.vanillaextras.VanillaExtras;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stat;

// Modded client -> server: share one of my statistics in chat (Improved Statistics Screen).
// Only the stat is sent; the server reads the value itself, so it can't be faked.
public record ShareStatPayload(Stat<?> stat) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ShareStatPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "share_stat"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ShareStatPayload> STREAM_CODEC = Stat.STREAM_CODEC.map(ShareStatPayload::new, ShareStatPayload::stat);


	@Override
	public CustomPacketPayload.Type<ShareStatPayload> type() {

		return TYPE;
	}
}
