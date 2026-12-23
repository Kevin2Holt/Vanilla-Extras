package com.kevin2holt.vanillaextras.guifixes;

import com.kevin2holt.vanillaextras.VanillaExtras;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

// Server -> modded client: the player's exact saturation and exhaustion, which vanilla doesn't
// keep the client up to date on (Food Stats Preview)
public record FoodStatsPayload(float saturation, float exhaustion) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<FoodStatsPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "food_stats"));

	public static final StreamCodec<RegistryFriendlyByteBuf, FoodStatsPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.FLOAT, FoodStatsPayload::saturation,
		ByteBufCodecs.FLOAT, FoodStatsPayload::exhaustion,
		FoodStatsPayload::new
	);


	@Override
	public CustomPacketPayload.Type<FoodStatsPayload> type() {

		return TYPE;
	}
}
