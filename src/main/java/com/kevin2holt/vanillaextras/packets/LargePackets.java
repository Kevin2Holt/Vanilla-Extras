package com.kevin2holt.vanillaextras.packets;

import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.mixin.ConnectionAccessor;
import com.kevin2holt.vanillaextras.mixin.ServerCommonPacketListenerImplAccessor;
import com.kevin2holt.vanillaextras.network.EnabledFeaturesPayload;
import io.netty.channel.Channel;
import io.netty.util.AttributeKey;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.Connection;

// Larger Packet Limit. Vanilla caps a network frame at about 2 MB (a 3-byte length prefix) and
// an uncompressed packet at 8 MB; going over kicks the player (MC-185901). With this on:
//
//     Receiving	= any connection accepts frames and packets up to Java's limit (2 GB). Vanilla peers
//     			  never send them, so accepting is always safe.
//     Sending		= a bigger packet only goes out on a connection whose other end runs the mod too,
//     			  since a vanilla game can't read one. Elsewhere vanilla's limit (and kick) still applies.
public final class LargePackets {
	public static final int VANILLA_MAX_LENGTH_BYTES = 3;
	public static final int LARGE_MAX_LENGTH_BYTES = 5;// a full 32-bit VarInt

	private static final AttributeKey<Boolean> PEER_HAS_MOD = AttributeKey.valueOf("vanilla_extras_large_packets");


	private LargePackets() {
	}


	public static void register() {

		// The enabled-features payload is only registered by modded clients, so being able to send it means the mod is there
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (ServerPlayNetworking.canSend(handler.player, EnabledFeaturesPayload.TYPE)) {
				markPeerHasMod(((ServerCommonPacketListenerImplAccessor) handler).vanillaExtras$getConnection());
			}
		});
	}


	public static void markPeerHasMod(Connection connection) {

		Channel channel = ((ConnectionAccessor) connection).vanillaExtras$getChannel();
		if (channel != null) {
			channel.attr(PEER_HAS_MOD).set(true);
		}
	}


	public static boolean isReceivingAllowed() {

		return ModFeatures.LARGER_PACKET_LIMIT.isEnabled();
	}


	public static boolean isSendingAllowed(Channel channel) {

		return isReceivingAllowed() && channel != null && Boolean.TRUE.equals(channel.attr(PEER_HAS_MOD).get());
	}
}
