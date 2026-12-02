package com.kevin2holt.vanillaextras.config;

// Settings that apply to the whole mod rather than one feature, under "settings" -> "global"
public final class GlobalSettings {
	private static final String GLOBAL_KEY = "global";

	// While on, every feature marked anticheat-risky is forced off on this client; the saved
	// toggles are left alone, so turning Safe-Mode off restores them
	public static final BooleanSetting ANTICHEAT_SAFE_MODE = new BooleanSetting(GLOBAL_KEY, "anticheatSafeMode", false);


	private GlobalSettings() {
	}
}
