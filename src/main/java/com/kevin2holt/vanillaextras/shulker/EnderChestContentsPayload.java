package com.kevin2holt.vanillaextras.shulker;

import com.kevin2holt.vanillaextras.VanillaExtras;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

// Server -> modded client: the player's ender chest contents, so Quick Container Access can show
// and pick from them, and Auto-Refill can count them, while the chest isn't open (vanilla only
// sends them while it is)
public record EnderChestContentsPayload(List<ItemStack> contents) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<EnderChestContentsPayload> TYPE =
		new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "ender_chest_contents"));

	public static final StreamCodec<RegistryFriendlyByteBuf, EnderChestContentsPayload> STREAM_CODEC = StreamCodec.composite(
		ItemStack.OPTIONAL_LIST_STREAM_CODEC, EnderChestContentsPayload::contents,
		EnderChestContentsPayload::new
	);


	@Override
	public CustomPacketPayload.Type<EnderChestContentsPayload> type() {

		return TYPE;
	}
}
