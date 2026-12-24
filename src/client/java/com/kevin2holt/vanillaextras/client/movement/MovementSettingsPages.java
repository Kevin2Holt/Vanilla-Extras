package com.kevin2holt.vanillaextras.client.movement;

import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.feature.QuickFixes;
import net.minecraft.network.chat.Component;

// Settings pages for Move in Menus, Auto-Run, and Quick Fixes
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

		SettingsMenu.registerPage(ModFeatures.AUTO_RUN, page -> {
			page.addToggle(AutoRun.AUTO_JUMP, Component.literal("Auto-jump while running"),
				Component.literal("Turns vanilla's Auto-Jump on when Auto-Run starts, and back off when it stops. If Auto-Jump was already on, it stays on."));
		});

		SettingsMenu.registerPage(ModFeatures.QUICK_FIXES, page -> {
			page.addHeader(Component.literal("Sprint Fix"));
			page.addSubFeatureToggle(QuickFixes.AUTO_SPRINT,
				Component.literal("Always sprints when you move forward, with no key to press. Vanilla's sprint toggle needs a key press to start and resets when you restart the game. This stays on until you turn it off here."));
			page.addSubFeatureToggle(QuickFixes.RESPAWN_SPRINT_FIX,
				Component.literal("With vanilla's Toggle Sprint on, sprinting stays toggled on after you respawn."));
			page.addHeader(Component.literal("Keyboard"));
			page.addSubFeatureToggle(QuickFixes.KEYBOARD_LAYOUT_FIX,
				Component.literal("On layouts other than QWERTY, default keys follow the letter or symbol your layout gives them, not the QWERTY position. Forward, left, back, and right stay where WASD is on QWERTY."));
		});
	}
}
