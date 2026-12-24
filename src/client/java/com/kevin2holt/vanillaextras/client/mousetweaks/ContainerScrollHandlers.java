package com.kevin2holt.vanillaextras.client.mousetweaks;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Decides who gets a mouse-wheel turn over a container screen. Quick Container Access goes first
// (its scrolling wins over Mouse Tweaks), then Mouse Tweaks. Bundles keep
// vanilla's own scroll-to-select, since Mouse Tweaks leaves them alone.
public final class ContainerScrollHandlers {

	public interface ScrollHandler {

		// Returns true when it used the scroll
		boolean onScroll(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY);
	}


	private static final List<ScrollHandler> PRIORITY_HANDLERS = new CopyOnWriteArrayList<>();


	private ContainerScrollHandlers() {
	}


	// Handlers added here run before Mouse Tweaks, in the order added
	public static void addPriorityHandler(ScrollHandler handler) {

		PRIORITY_HANDLERS.add(handler);
	}


	public static boolean handleScroll(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY) {

		if (RecipeBookControls.onScroll(screen, mouseX, mouseY, scrollY)) {
			return true;
		}
		for (ScrollHandler handler : PRIORITY_HANDLERS) {
			if (handler.onScroll(screen, mouseX, mouseY, scrollY)) {
				return true;
			}
		}

		return MouseTweaks.onMouseScrolled(screen, mouseX, mouseY, scrollY);
	}
}
