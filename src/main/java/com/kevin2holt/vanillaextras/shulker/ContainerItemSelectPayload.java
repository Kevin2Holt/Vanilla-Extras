package com.kevin2holt.vanillaextras.shulker;

import com.kevin2holt.vanillaextras.VanillaExtras;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

// Modded client -> server: which stored stack is picked (by scrolling) in the shulker box or
// ender chest item in a menu slot, so the next take-out click takes that one
public record ContainerItemSelectPayload(int menuSlot, int contentIndex) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ContainerItemSelectPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "container_item_select"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ContainerItemSelectPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, ContainerItemSelectPayload::menuSlot,
		ByteBufCodecs.VAR_INT, ContainerItemSelectPayload::contentIndex,
		ContainerItemSelectPayload::new
	);


	@Override
	public CustomPacketPayload.Type<ContainerItemSelectPayload> type() {

		return TYPE;
	}
}
