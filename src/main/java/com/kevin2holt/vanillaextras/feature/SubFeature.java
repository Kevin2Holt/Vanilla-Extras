package com.kevin2holt.vanillaextras.feature;

import com.kevin2holt.vanillaextras.config.BooleanSetting;

// One part of a bigger feature with its own toggle, like a single GUI fix inside GUI Fixes or
// Fast Block Breaking inside Accurate Block Placement. Stored under
// "settings" -> parent key -> key in config/vanilla-extras.json.
//
// A sub-feature only runs while its parent feature is on too. isServerRequired and
// isAnticheatRisky work like Feature's, but for this part alone, so the rest of the parent
// keeps working when only this part is gated off.
public record SubFeature(Feature parent, String key, String displayName, BooleanSetting toggle, boolean isServerRequired, boolean isAnticheatRisky) {

	public static SubFeature create(Feature parent, String key, String displayName, boolean isEnabledByDefault) {

		return new SubFeature(parent, key, displayName, new BooleanSetting(parent.configKey(), key, isEnabledByDefault), false, false);
	}


	public SubFeature serverRequired() {

		return new SubFeature(this.parent, this.key, this.displayName, this.toggle, true, this.isAnticheatRisky);
	}


	public SubFeature anticheatRisky() {

		return new SubFeature(this.parent, this.key, this.displayName, this.toggle, this.isServerRequired, true);
	}


	// Parent on and this part's own toggle on; gating and Safe-Mode are the client's job (FeatureGate)
	public boolean isEnabled() {

		return this.parent.isEnabled() && this.toggle.get();
	}
}
