package com.kevin2holt.vanillaextras.guifixes;

import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.network.PlayerOptions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Accurate Arrow Tips, server side: other players' inventories never reach a client, so this
// tells modded clients which special arrow each nearby player's bow would fire
public final class LoadedArrowSync {
	private static final int SYNC_INTERVAL_TICKS = 5;

	private static final Map<UUID, ItemStack> LAST_SENT = new ConcurrentHashMap<>();


	private LoadedArrowSync() {
	}


	public static void register() {

		PayloadTypeRegistry.clientboundPlay().register(LoadedArrowPayload.TYPE, LoadedArrowPayload.STREAM_CODEC);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_SENT.remove(handler.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(LoadedArrowSync::syncLoadedArrows);

		EntityTrackingEvents.START_TRACKING.register((entity, viewer) -> {
			if (entity instanceof ServerPlayer player) {
				ItemStack arrow = LAST_SENT.get(player.getUUID());
				if (arrow != null && !arrow.isEmpty()) {
					sendTo(viewer, new LoadedArrowPayload(player.getId(), arrow));
				}
			}
		});
	}


	public static boolean isSpecialArrow(ItemStack stack) {

		return stack.is(Items.TIPPED_ARROW) || stack.is(Items.SPECTRAL_ARROW);
	}



	private static void syncLoadedArrows(MinecraftServer server) {

		if (server.getTickCount() % SYNC_INTERVAL_TICKS != 0 || !GuiFixes.ACCURATE_ARROW_TIPS.isEnabled()) {
			return;
		}

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ItemStack arrow = getLoadedSpecialArrow(player);
			ItemStack lastSent = LAST_SENT.getOrDefault(player.getUUID(), ItemStack.EMPTY);
			if (ItemStack.isSameItemSameComponents(arrow, lastSent)) {
				continue;
			}

			LAST_SENT.put(player.getUUID(), arrow);
			LoadedArrowPayload payload = new LoadedArrowPayload(player.getId(), arrow);
			for (ServerPlayer viewer : PlayerLookup.tracking(player)) {
				sendTo(viewer, payload);
			}
		}
	}


	private static ItemStack getLoadedSpecialArrow(ServerPlayer player) {

		ItemStack bow = player.getMainHandItem().getItem() instanceof BowItem ? player.getMainHandItem() : player.getOffhandItem();
		if (!(bow.getItem() instanceof BowItem)) {
			return ItemStack.EMPTY;
		}

		ItemStack projectile = player.getProjectile(bow);
		return isSpecialArrow(projectile) ? projectile.copyWithCount(1) : ItemStack.EMPTY;
	}


	private static void sendTo(ServerPlayer viewer, LoadedArrowPayload payload) {

		if (PlayerOptions.isSubFeatureOn(viewer, GuiFixes.ACCURATE_ARROW_TIPS) && ServerPlayNetworking.canSend(viewer, LoadedArrowPayload.TYPE)) {
			ServerPlayNetworking.send(viewer, payload);
		}
	}
}
