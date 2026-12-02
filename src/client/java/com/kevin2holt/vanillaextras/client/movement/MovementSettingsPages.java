package com.kevin2holt.vanillaextras.client.movement;

import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.feature.QuickFixes;
import net.minecraft.network.chat.Component;

// Settings pages for Move in Menus and Quick Fixes
public final class MovementSettingsPages {

	private MovementSettingsPages() {
	}


	public static void register() {

		SettingsMenu.registerPage(ModFeatures.MOVE_IN_MENUS, page -> {
			page.addToggle(MoveInMenus.ALLOW_JUMP, Component.literal("Jump in menus"));
			page.addToggle(MoveInMenus.ALLOW_SNEAK, Component.literal("Sneak in menus"),
				Component.literal("Off by default, since Shift is also used for shift-clicking items."));
			page.addToggle(MoveInMenus.HIDE_BACKGROUND, Component.literal("Hide menu background"),
				Component.literal("Removes the dark tint behind menus you can walk in, so you can see where you're going."));
		});

		SettingsMenu.registerPage(ModFeatures.QUICK_FIXES, page -> {
			page.addHeader(Component.literal("Sprint Fix"));
			page.addSubFeatureToggle(QuickFixes.AUTO_SPRINT,
				Component.literal("Sprint automatically whenever you move forward. The \"Toggle Auto Sprint\" key (unbound by default) flips this."));
			page.addSubFeatureToggle(QuickFixes.RESPAWN_SPRINT_FIX,
				Component.literal("With vanilla's Toggle Sprint on, sprinting stays toggled on after you respawn."));
		});
	}
}
