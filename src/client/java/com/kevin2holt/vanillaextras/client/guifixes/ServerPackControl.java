package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// Server Pack Control: a server's resource packs can be moved in the pack menu, and turned off.
// Turned-off server packs stay off until you leave the server. Packs are tracked by the id the
// server gave them, since the game renames them on every reload.
public final class ServerPackControl {
	private static final Set<String> DISABLED_PACK_KEYS = ConcurrentHashMap.newKeySet();


	private ServerPackControl() {
	}


	public static void register() {

		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> DISABLED_PACK_KEYS.clear());
	}


	public static boolean isActive() {

		return FeatureGate.isActive(GuiFixes.SERVER_PACK_CONTROL);
	}


	public static boolean isServerPack(Pack pack) {

		return pack.getPackSource() == PackSource.SERVER;
	}


	// Called when the pack menu changes the selection
	public static void rememberSelection(Collection<Pack> selected, Collection<Pack> unselected) {

		for (Pack pack : unselected) {
			if (isServerPack(pack)) {
				DISABLED_PACK_KEYS.add(getPackKey(pack));
			}
		}
		for (Pack pack : selected) {
			if (isServerPack(pack)) {
				DISABLED_PACK_KEYS.remove(getPackKey(pack));
			}
		}
	}


	public static boolean isTurnedOff(Pack pack) {

		return isActive() && isServerPack(pack) && DISABLED_PACK_KEYS.contains(getPackKey(pack));
	}



	// "server/0000000A/<server's id>" -> "<server's id>"
	private static String getPackKey(Pack pack) {

		String id = pack.getId();
		return id.substring(id.lastIndexOf('/') + 1);
	}
}
