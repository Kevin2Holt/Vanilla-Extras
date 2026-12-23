package com.kevin2holt.vanillaextras.guifixes;

import com.kevin2holt.vanillaextras.VanillaExtras;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

// Server -> modded client: the special arrow (tipped or spectral) another player's bow would
// fire, or empty for a plain arrow or no bow (Accurate Arrow Tips)
public record LoadedArrowPayload(int playerEntityId, ItemStack arrow) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<LoadedArrowPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "loaded_arrow"));

	public static final StreamCodec<RegistryFriendlyByteBuf, LoadedArrowPayload> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, LoadedArrowPayload::playerEntityId,
		ItemStack.OPTIONAL_STREAM_CODEC, LoadedArrowPayload::arrow,
		LoadedArrowPayload::new
	);


	@Override
	public CustomPacketPayload.Type<LoadedArrowPayload> type() {

		return TYPE;
	}
}
