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
			page.addToggle(MouseTweaksSettings.SHIFT_DRAG, Component.literal("Shift + left-drag moves"),
				Component.literal("Hold Shift and left-click, then drag: every slot you pass over is shift-clicked, even with items on the cursor. Shift + double-click moves every item of that kind to the open container (or back)."));
			page.addToggle(MouseTweaksSettings.SHIFT_GATHER, Component.literal("Shift + right-drag gathers"),
				Component.literal("Hold Shift and right-click with a stack, then drag over matching items to pick them up, until the stack is full."));
			page.addToggle(MouseTweaksSettings.WHEEL_SCROLL, Component.literal("Scroll moves items"),
				Component.literal("Scroll over an item to move it one at a time. Up moves it into the open container, down into your inventory. With no container open, up moves it out of the hotbar and down into it."));
			page.addToggle(MouseTweaksSettings.INVERT_SCROLL, Component.literal("Invert scroll direction"),
				Component.literal("Swaps what scrolling up and down do."));
			page.addToggle(MouseTweaksSettings.RECIPE_BOOK, Component.literal("Recipe book controls"),
				Component.literal("Scroll to turn pages. Left-click places ingredients for one, and what you have even if some are missing. Shift + left-click places as many as fit. Right-click crafts one onto the cursor. Shift + right-click crafts a whole stack into your inventory."));
			page.addChoice(MouseTweaksSettings.SEARCH_ORDER, Component.literal("Scroll fills"),
				List.of(Component.literal("First slot first"), Component.literal("Last slot first")),
				Component.literal("Which end of the other side scrolled items go to (or come from) first."));
		});
	}
}
