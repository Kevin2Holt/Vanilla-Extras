package com.kevin2holt.vanillaextras.network;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.beacon.HealingTier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ByIdMap;

// Server -> modded client, sent as a beacon screen opens: what that beacon's healing
// slot gives. Only sent to clients that registered the channel.
public record BeaconOptionsPayload(HealingTier healingTier) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<BeaconOptionsPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "beacon_options"));

	public static final StreamCodec<RegistryFriendlyByteBuf, BeaconOptionsPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.idMapper(ByIdMap.continuous(HealingTier::ordinal, HealingTier.values(), ByIdMap.OutOfBoundsStrategy.ZERO), HealingTier::ordinal),
		BeaconOptionsPayload::healingTier,
		BeaconOptionsPayload::new
	);


	@Override
	public CustomPacketPayload.Type<BeaconOptionsPayload> type() {

		return TYPE;
	}
}
