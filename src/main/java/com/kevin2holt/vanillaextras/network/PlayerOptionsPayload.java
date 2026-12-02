package com.kevin2holt.vanillaextras.network;

import com.kevin2holt.vanillaextras.VanillaExtras;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

// Modded client -> server: the player's own choices for features the server carries out for
// them (their feature toggles and per-player options). Booleans travel as 0/1. Sent on join and
// whenever the player changes a setting. Vanilla clients never send it, so they get none of these.
public record PlayerOptionsPayload(Map<String, Integer> values) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<PlayerOptionsPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "player_options"));

	public static final StreamCodec<RegistryFriendlyByteBuf, PlayerOptionsPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT),
		PlayerOptionsPayload::values,
		PlayerOptionsPayload::new
	);


	@Override
	public CustomPacketPayload.Type<PlayerOptionsPayload> type() {

		return TYPE;
	}
}
