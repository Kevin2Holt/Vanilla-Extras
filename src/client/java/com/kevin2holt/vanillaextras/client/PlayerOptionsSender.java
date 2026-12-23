package com.kevin2holt.vanillaextras.client;

import com.kevin2holt.vanillaextras.config.FeatureConfig;
import com.kevin2holt.vanillaextras.network.PlayerOptions;
import com.kevin2holt.vanillaextras.network.PlayerOptionsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

// Sends this player's own choices to a server running the mod: once its feature list arrives
// (so it is known to have the mod), then again after any toggle or setting changes
public final class PlayerOptionsSender {

	private PlayerOptionsSender() {
	}


	public static void register() {

		ServerFeatures.addServerInfoListener(PlayerOptionsSender::sendOptions);
		FeatureConfig.addChangeListener(() -> Minecraft.getInstance().execute(PlayerOptionsSender::sendOptions));
	}



	private static void sendOptions() {

		if (Minecraft.getInstance().getConnection() == null || !ClientPlayNetworking.canSend(PlayerOptionsPayload.TYPE)) {
			return;
		}

		ClientPlayNetworking.send(new PlayerOptionsPayload(PlayerOptions.collectLocalValues()));
	}
}
