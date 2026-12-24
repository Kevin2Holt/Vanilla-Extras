package com.kevin2holt.vanillaextras.client.mousetweaks;

import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.config.IntSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;

// The player's Mouse Tweaks options (client-only)
public final class MouseTweaksSettings {
	private static final String FEATURE_KEY = ModFeatures.MOUSE_TWEAKS.configKey();

	// Search order values
	public static final int ORDER_FIRST_TO_LAST = 0;
	public static final int ORDER_LAST_TO_FIRST = 1;

	public static final BooleanSetting RIGHT_DRAG = new BooleanSetting(FEATURE_KEY, "rightDrag", true);
	public static final BooleanSetting SHIFT_DRAG = new BooleanSetting(FEATURE_KEY, "shiftDrag", true);
	public static final BooleanSetting SHIFT_GATHER = new BooleanSetting(FEATURE_KEY, "shiftGather", true);
	public static final BooleanSetting WHEEL_SCROLL = new BooleanSetting(FEATURE_KEY, "wheelScroll", true);
	public static final BooleanSetting INVERT_SCROLL = new BooleanSetting(FEATURE_KEY, "invertScroll", false);
	public static final BooleanSetting RECIPE_BOOK = new BooleanSetting(FEATURE_KEY, "recipeBook", true);
	public static final IntSetting SEARCH_ORDER = new IntSetting(FEATURE_KEY, "searchOrder", ORDER_FIRST_TO_LAST, ORDER_FIRST_TO_LAST, ORDER_LAST_TO_FIRST);


	private MouseTweaksSettings() {
	}
}
