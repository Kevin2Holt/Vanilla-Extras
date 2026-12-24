package com.kevin2holt.vanillaextras.feature;

import java.util.List;

// The individual fixes inside Quick Fixes: small mechanics changes, each with its own toggle
public final class QuickFixes {
	private static final Feature PARENT = ModFeatures.QUICK_FIXES;

	public static final SubFeature AUTO_SPRINT = SubFeature.create(PARENT, "autoSprint", "Auto Sprint", false).anticheatRisky();
	public static final SubFeature RESPAWN_SPRINT_FIX = SubFeature.create(PARENT, "respawnSprintFix", "Keep Toggle Sprint After Respawn", true);
	public static final SubFeature KEYBOARD_LAYOUT_FIX = SubFeature.create(PARENT, "keyboardLayoutFix", "Alternate Keyboard Layouts", true);

	public static final List<SubFeature> ALL_FIXES = List.of(AUTO_SPRINT, RESPAWN_SPRINT_FIX, KEYBOARD_LAYOUT_FIX);


	private QuickFixes() {
	}
}
