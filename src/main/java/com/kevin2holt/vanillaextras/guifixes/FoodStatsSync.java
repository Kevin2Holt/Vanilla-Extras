package com.kevin2holt.vanillaextras.guifixes;

import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.mixin.FoodDataAccessor;
import com.kevin2holt.vanillaextras.network.PlayerOptions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Food Stats Preview, server side: sends each opted-in player their saturation and exhaustion
// whenever either changes enough to show
public final class FoodStatsSync {
	private static final float MIN_CHANGE = 0.01F;

	private static final Map<UUID, FoodStatsPayload> LAST_SENT = new ConcurrentHashMap<>();


	private FoodStatsSync() {
	}


	public static void register() {

		PayloadTypeRegistry.clientboundPlay().register(FoodStatsPayload.TYPE, FoodStatsPayload.STREAM_CODEC);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_SENT.remove(handler.player.getUUID()));
		ServerTickEvents.END_SERVER_TICK.register(FoodStatsSync::syncFoodStats);
	}



	private static void syncFoodStats(MinecraftServer server) {

		if (!GuiFixes.FOOD_STATS_PREVIEW.isEnabled()) {
			return;
		}

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!PlayerOptions.isSubFeatureOn(player, GuiFixes.FOOD_STATS_PREVIEW) || !ServerPlayNetworking.canSend(player, FoodStatsPayload.TYPE)) {
				continue;
			}

			FoodData foodData = player.getFoodData();
			FoodStatsPayload current = new FoodStatsPayload(foodData.getSaturationLevel(), ((FoodDataAccessor) foodData).vanillaExtras$getExhaustionLevel());
			FoodStatsPayload lastSent = LAST_SENT.get(player.getUUID());
			if (lastSent != null && Math.abs(lastSent.saturation() - current.saturation()) < MIN_CHANGE
				&& Math.abs(lastSent.exhaustion() - current.exhaustion()) < MIN_CHANGE) {
				continue;
			}

			LAST_SENT.put(player.getUUID(), current);
			ServerPlayNetworking.send(player, current);
		}
	}
}
