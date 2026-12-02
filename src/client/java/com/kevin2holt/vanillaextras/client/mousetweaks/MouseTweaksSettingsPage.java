package com.kevin2holt.vanillaextras.client.mousetweaks;

import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.minecraft.network.chat.Component;

import java.util.List;

// The Mouse Tweaks page of the settings menu
public final class MouseTweaksSettingsPage {

	private MouseTweaksSettingsPage() {
	}


	public static void register() {

		SettingsMenu.registerPage(ModFeatures.MOUSE_TWEAKS, page -> {
			page.addToggle(MouseTweaksSettings.RIGHT_DRAG, Component.literal("Right-drag places one each"),
				Component.literal("Hold right-click with a stack and drag: one item goes into each slot you pass over. Pass over a slot again to add another."));
			page.addToggle(MouseTweaksSettings.LEFT_DRAG, Component.literal("Left-drag gathers items"),
				Component.literal("Hold left-click with a stack and drag over matching items to pick them up. Starting on empty slots still spreads the stack like vanilla."));
			page.addToggle(MouseTweaksSettings.SHIFT_DRAG, Component.literal("Shift + left-drag moves"),
				Component.literal("Hold Shift and left-click, then drag: every slot you pass over is shift-clicked."));
			page.addToggle(MouseTweaksSettings.WHEEL_SCROLL, Component.literal("Scroll moves items"),
				Component.literal("Scroll over an item to move it one at a time between the container and your inventory (or hotbar and inventory)."));
			page.addToggle(MouseTweaksSettings.INVERT_SCROLL, Component.literal("Invert scroll direction"),
				Component.literal("Off: scrolling down sends the item away and up pulls more in. On: the reverse."));
			page.addChoice(MouseTweaksSettings.SEARCH_ORDER, Component.literal("Scroll fills"),
				List.of(Component.literal("First slot first"), Component.literal("Last slot first")),
				Component.literal("Which end of the other side scrolled items go to (or come from) first."));
		});
	}
}
