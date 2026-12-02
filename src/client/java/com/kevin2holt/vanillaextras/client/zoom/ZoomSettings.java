package com.kevin2holt.vanillaextras.client.zoom;

import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.config.IntSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;

public final class ZoomSettings {
	private static final String FEATURE_KEY = ModFeatures.ZOOM.configKey();

	public static final IntSetting START_MAGNIFICATION = new IntSetting(FEATURE_KEY, "startMagnification", 4, 2, 50);
	public static final BooleanSetting HIDE_HAND = new BooleanSetting(FEATURE_KEY, "hideHandWhileZoomed", true);
	public static final BooleanSetting SCALE_MOUSE = new BooleanSetting(FEATURE_KEY, "slowerMouseWhileZoomed", true);


	private ZoomSettings() {
	}
}
