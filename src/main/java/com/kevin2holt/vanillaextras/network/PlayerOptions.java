package com.kevin2holt.vanillaextras.network;

import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.config.IntSetting;
import com.kevin2holt.vanillaextras.feature.Feature;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.feature.SubFeature;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Server-side record of each modded player's own choices (see PlayerOptionsPayload). A player
// with no record, like anyone on a vanilla client, counts as having every option off.
//
// Which settings ride along is declared once here, so the client and server agree on the keys:
// every feature toggle, plus the per-player settings registered with registerSetting.
public final class PlayerOptions {
	private static final String FEATURE_PREFIX = "feature.";
	private static final Map<UUID, Map<String, Integer>> OPTIONS_BY_PLAYER = new ConcurrentHashMap<>();
	private static final List<BooleanSetting> SYNCED_BOOLEANS = new ArrayList<>();
	private static final List<IntSetting> SYNCED_INTS = new ArrayList<>();


	private PlayerOptions() {
	}


	public static void register() {

		PayloadTypeRegistry.serverboundPlay().register(PlayerOptionsPayload.TYPE, PlayerOptionsPayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(PlayerOptionsPayload.TYPE, (payload, context) -> {
			OPTIONS_BY_PLAYER.put(context.player().getUUID(), Map.copyOf(payload.values()));
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			OPTIONS_BY_PLAYER.remove(handler.player.getUUID());
		});
	}


	public static void registerSetting(BooleanSetting setting) {

		SYNCED_BOOLEANS.add(setting);
	}


	public static void registerSetting(IntSetting setting) {

		SYNCED_INTS.add(setting);
	}


	// The local values to send, read from this game's own config (client side)
	public static Map<String, Integer> collectLocalValues() {

		Map<String, Integer> values = new HashMap<>();

		for (Feature feature : ModFeatures.ALL_FEATURES) {
			values.put(FEATURE_PREFIX + feature.configKey(), feature.isEnabled() ? 1 : 0);
		}
		for (SubFeature subFeature : ModFeatures.getAllSubFeatures()) {
			values.put(getKey(subFeature.toggle()), subFeature.toggle().get() ? 1 : 0);
		}
		for (BooleanSetting setting : SYNCED_BOOLEANS) {
			values.put(getKey(setting), setting.get() ? 1 : 0);
		}
		for (IntSetting setting : SYNCED_INTS) {
			values.put(getKey(setting), setting.get());
		}

		return values;
	}


	public static boolean hasOptions(ServerPlayer player) {

		return OPTIONS_BY_PLAYER.containsKey(player.getUUID());
	}


	// The player turned this feature on in their own client
	public static boolean isFeatureOn(ServerPlayer player, Feature feature) {

		return getValue(player, FEATURE_PREFIX + feature.configKey(), 0) != 0;
	}


	public static boolean isSubFeatureOn(ServerPlayer player, SubFeature subFeature) {

		return isFeatureOn(player, subFeature.parent()) && getBoolean(player, subFeature.toggle());
	}


	public static boolean getBoolean(ServerPlayer player, BooleanSetting setting) {

		return getValue(player, getKey(setting), 0) != 0;
	}


	// Clamped to the setting's range, since the value came from the client
	public static int getInt(ServerPlayer player, IntSetting setting) {

		int value = getValue(player, getKey(setting), setting.defaultValue());
		return Math.clamp(value, setting.minValue(), setting.maxValue());
	}



	private static int getValue(ServerPlayer player, String key, int fallback) {

		Map<String, Integer> options = OPTIONS_BY_PLAYER.get(player.getUUID());
		if (options == null) {
			return fallback;
		}

		return options.getOrDefault(key, fallback);
	}


	private static String getKey(BooleanSetting setting) {

		return setting.featureKey() + "." + setting.settingKey();
	}


	private static String getKey(IntSetting setting) {

		return setting.featureKey() + "." + setting.settingKey();
	}
}
