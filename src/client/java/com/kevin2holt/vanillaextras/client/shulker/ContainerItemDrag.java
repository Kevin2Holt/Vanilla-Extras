package com.kevin2holt.vanillaextras.client.shulker;

import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScreenAccess;
import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerSlots;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

// Right-dragging with a shulker box, ender chest, or bundle on the cursor. The slot the drag
// starts on sets its direction: from an item, every stack dragged over goes into the container;
// from an empty slot, each empty slot dragged over gets one stack out of it. Runs before Mouse
// Tweaks, whose right-drag would drop the container itself.
public final class ContainerItemDrag {
	private static final int RIGHT_CLICK = 1;// the button number a slot click sends

	private static DragMode dragMode = DragMode.NONE;
	private static Slot lastDragSlot;


	private enum DragMode {
		NONE,
		PUT_IN,
		TAKE_OUT
	}


	private ContainerItemDrag() {
	}


	// Each handler returns true when it took the event, so nothing else handles it
	public static boolean onMouseClicked(AbstractContainerScreen<?> screen, double mouseX, double mouseY, int mouseButton) {

		dragMode = DragMode.NONE;
		lastDragSlot = null;

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		Slot slot = access.vanillaExtras$getSlotAt(mouseX, mouseY);
		boolean isContainerHeld = QuickContainerAccessClient.isClickable(access.vanillaExtras$getMenu().getCarried());
		if (mouseButton != InputConstants.MOUSE_BUTTON_RIGHT || !isContainerHeld || !ContainerSlots.isRealSlot(screen, slot)) {
			return false;
		}

		dragMode = slot.hasItem() ? DragMode.PUT_IN : DragMode.TAKE_OUT;
		dragOver(screen, slot);
		return true;
	}


	public static boolean onMouseDragged(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {

		if (dragMode == DragMode.NONE) {
			return false;
		}

		dragOver(screen, ((ContainerScreenAccess) screen).vanillaExtras$getSlotAt(mouseX, mouseY));
		return true;
	}


	public static boolean onMouseReleased() {

		boolean wasDragging = dragMode != DragMode.NONE;
		dragMode = DragMode.NONE;
		lastDragSlot = null;

		return wasDragging;
	}



	// Acts once on each slot the cursor enters, skipping slots that don't fit the direction
	private static void dragOver(AbstractContainerScreen<?> screen, Slot slot) {

		if (slot == lastDragSlot) {
			return;
		}
		lastDragSlot = slot;

		boolean isPuttingIn = dragMode == DragMode.PUT_IN;
		if (ContainerSlots.isRealSlot(screen, slot) && slot.hasItem() == isPuttingIn) {
			((ContainerScreenAccess) screen).vanillaExtras$clickSlot(slot, RIGHT_CLICK, ContainerInput.PICKUP);
		}
	}
}
