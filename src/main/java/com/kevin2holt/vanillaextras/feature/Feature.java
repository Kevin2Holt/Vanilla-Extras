package com.kevin2holt.vanillaextras.feature;

import com.kevin2holt.vanillaextras.config.FeatureConfig;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

// One toggleable feature, stored under "features" in config/vanilla-extras.json.
//
//     isSyncedToClient	= a modded client must know the server has it enabled (sent on join)
//     isRestartRequired	= wired up once at startup; a changed toggle is saved but only applies after a restart
//     isServerRequired	= only works when the connected server also runs the mod; a modded client
//     					  turns it off automatically on other servers (server-presence gating)
//     isAnticheatRisky	= could trip a server's anticheat; Anticheat Safe-Mode forces it off
public record Feature(String configKey, String displayName, boolean isEnabledByDefault, boolean isSyncedToClient, boolean isRestartRequired, boolean isServerRequired, boolean isAnticheatRisky) {
	private static final Map<String, Boolean> STARTUP_VALUES = new ConcurrentHashMap<>();
	private static final List<Consumer<Feature>> TOGGLE_LISTENERS = new CopyOnWriteArrayList<>();


	public static Builder builder(String configKey, String displayName) {

		return new Builder(configKey, displayName);
	}


	// Whether the feature is turned on in the config right now. Restart-required features keep the
	// value they had on first read, so the game never runs half-switched. Client-side gating and
	// Anticheat Safe-Mode are applied on top of this by the client (see FeatureGate).
	public boolean isEnabled() {

		if (this.isRestartRequired) {
			return STARTUP_VALUES.computeIfAbsent(this.configKey, key -> this.isEnabledInConfig());
		}

		return this.isEnabledInConfig();
	}


	// The saved toggle, which can differ from isEnabled() until a restart
	public boolean isEnabledInConfig() {

		return FeatureConfig.isFeatureEnabled(this.configKey, this.isEnabledByDefault);
	}


	public boolean isPendingRestart() {

		return this.isRestartRequired && this.isEnabled() != this.isEnabledInConfig();
	}


	public void setEnabled(boolean isEnabled) {

		FeatureConfig.setFeatureEnabled(this.configKey, isEnabled);

		for (Consumer<Feature> listener : TOGGLE_LISTENERS) {
			listener.accept(this);
		}
	}


	// Called after any feature's toggle is changed through setEnabled
	public static void addToggleListener(Consumer<Feature> listener) {

		TOGGLE_LISTENERS.add(listener);
	}



	public static final class Builder {
		private final String configKey;
		private final String displayName;
		private boolean isEnabledByDefault = true;
		private boolean isSyncedToClient;
		private boolean isRestartRequired;
		private boolean isServerRequired;
		private boolean isAnticheatRisky;


		private Builder(String configKey, String displayName) {

			this.configKey = configKey;
			this.displayName = displayName;
		}


		public Builder offByDefault() {

			this.isEnabledByDefault = false;
			return this;
		}


		public Builder syncedToClient() {

			this.isSyncedToClient = true;
			return this;
		}


		public Builder restartRequired() {

			this.isRestartRequired = true;
			return this;
		}


		// Needing the server implies the client must know whether the server has it on
		public Builder serverRequired() {

			this.isServerRequired = true;
			this.isSyncedToClient = true;
			return this;
		}


		public Builder anticheatRisky() {

			this.isAnticheatRisky = true;
			return this;
		}


		public Feature build() {

			return new Feature(this.configKey, this.displayName, this.isEnabledByDefault, this.isSyncedToClient, this.isRestartRequired, this.isServerRequired, this.isAnticheatRisky);
		}
	}
}
