package com.kevin2holt.vanillaextras.client;

import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.Feature;
import com.kevin2holt.vanillaextras.network.EnabledFeaturesPayload;
import com.kevin2holt.vanillaextras.network.FeatureSync;
import com.kevin2holt.vanillaextras.packets.LargePackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

// What the connected server has: whether it runs Vanilla Extras at all, and which client-synced
// features it has enabled. Reset at the start of every connection and filled in when the
// server's feature list arrives, so it is re-evaluated on every join (singleplayer included,
// since the integrated server runs the mod too). Servers without the mod never send the list.
public final class ServerFeatures {
	private static final List<Runnable> SERVER_INFO_LISTENERS = new CopyOnWriteArrayList<>();

	private static volatile Set<String> enabledFeatureKeys = Set.of();
	private static volatile boolean isServerModPresent;


	private ServerFeatures() {
	}


	public static void register() {

		ClientPlayNetworking.registerGlobalReceiver(EnabledFeaturesPayload.TYPE, (payload, context) -> {
			enabledFeatureKeys = Set.copyOf(payload.enabledFeatureKeys());
			isServerModPresent = true;
			LargePackets.markPeerHasMod(context.client().getConnection().getConnection());
			notifyListeners();
		});

		ClientPlayConnectionEvents.INIT.register((handler, client) -> clearServerInfo());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clearServerInfo());
	}


	// Runs on the client thread each time the server's feature list arrives
	public static void addServerInfoListener(Runnable listener) {

		SERVER_INFO_LISTENERS.add(listener);
	}


	public static boolean isServerModPresent() {

		return isServerModPresent;
	}


	public static boolean isEnabledOnServer(BooleanSetting setting) {

		return enabledFeatureKeys.contains(FeatureSync.getSyncKey(setting));
	}


	public static boolean isEnabledOnServer(Feature feature) {

		return enabledFeatureKeys.contains(feature.configKey());
	}



	private static void clearServerInfo() {

		enabledFeatureKeys = Set.of();
		isServerModPresent = false;
	}


	private static void notifyListeners() {

		for (Runnable listener : SERVER_INFO_LISTENERS) {
			listener.run();
		}
	}
}
