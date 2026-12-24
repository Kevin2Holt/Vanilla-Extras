package com.kevin2holt.vanillaextras.client.beacon;

import com.kevin2holt.vanillaextras.beacon.HealingTier;
import com.kevin2holt.vanillaextras.network.BeaconOptionsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

// What the server said about the beacon being opened. The server sends it right before the
// beacon screen opens; on servers without the mod it stays Regeneration and the screen stays vanilla.
public final class BeaconScreenOptions {
	private static volatile HealingTier healingTier = HealingTier.REGENERATION;


	private BeaconScreenOptions() {
	}


	public static void register() {

		ClientPlayNetworking.registerGlobalReceiver(BeaconOptionsPayload.TYPE, (payload, context) -> {
			healingTier = payload.healingTier();
		});

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			healingTier = HealingTier.REGENERATION;
		});
	}


	public static HealingTier getHealingTier() {

		return healingTier;
	}
}
