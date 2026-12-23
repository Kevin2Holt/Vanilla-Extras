package com.kevin2holt.vanillaextras.client;

import com.kevin2holt.vanillaextras.config.GlobalSettings;
import com.kevin2holt.vanillaextras.feature.Feature;
import com.kevin2holt.vanillaextras.feature.SubFeature;
import net.minecraft.client.Minecraft;

// Decides whether a feature (or one part of one) actually runs on this client right now. On
// top of the user's own toggles it applies:
//
//     Server-presence gating	= parts that need the server turn off while connected to a server
//     							  without Vanilla Extras, and back on when joining one that has it
//     Anticheat Safe-Mode		= anticheat-risky parts turn off while Safe-Mode is on
//
// Neither one touches the saved toggles, so everything returns as it was once the reason goes away.
public final class FeatureGate {

	// Why something isn't running, for the settings screens
	public enum State {
		ACTIVE,
		TURNED_OFF,
		NO_SERVER_MOD,
		OFF_ON_SERVER,
		SAFE_MODE
	}


	private FeatureGate() {
	}


	public static boolean isActive(Feature feature) {

		return getState(feature) == State.ACTIVE;
	}


	public static boolean isActive(SubFeature subFeature) {

		return getState(subFeature) == State.ACTIVE;
	}


	public static State getState(Feature feature) {

		if (!feature.isEnabled()) {
			return State.TURNED_OFF;
		}

		return getBlockingState(feature, feature.isServerRequired(), feature.isAnticheatRisky());
	}


	public static State getState(SubFeature subFeature) {

		State parentState = getState(subFeature.parent());
		if (parentState != State.ACTIVE) {
			return parentState;
		}
		if (!subFeature.toggle().get()) {
			return State.TURNED_OFF;
		}

		return getBlockingState(subFeature.parent(), subFeature.isServerRequired(), subFeature.isAnticheatRisky());
	}


	// Whether the client is connected to a world whose server runs the mod (always true in
	// singleplayer once the join finishes)
	public static boolean isServerModPresent() {

		return ServerFeatures.isServerModPresent();
	}


	public static boolean isSafeModeOn() {

		return GlobalSettings.ANTICHEAT_SAFE_MODE.get();
	}



	private static State getBlockingState(Feature owner, boolean isServerRequired, boolean isAnticheatRisky) {

		if (isAnticheatRisky && isSafeModeOn()) {
			return State.SAFE_MODE;
		}

		// Not in a world: nothing to gate against, so report the feature as ready
		if (isServerRequired && Minecraft.getInstance().getConnection() != null) {
			if (!ServerFeatures.isServerModPresent()) {
				return State.NO_SERVER_MOD;
			}
			if (owner.isSyncedToClient() && !ServerFeatures.isEnabledOnServer(owner)) {
				return State.OFF_ON_SERVER;
			}
		}

		return State.ACTIVE;
	}
}
