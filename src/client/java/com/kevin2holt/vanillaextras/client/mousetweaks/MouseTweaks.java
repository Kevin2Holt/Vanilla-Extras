package com.kevin2holt.vanillaextras.client.mousetweaks;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

// Faster item handling in container screens. Every move is made of normal slot clicks, so a
// server sees nothing a fast player couldn't do by hand.
//
//     Left-drag with a stack		= vanilla's own spread, which already tops up matching stacks
//     Right-drag with a stack		= drops one item into each slot the cursor enters; leaving and
//     								  re-entering a slot adds one more
//     Shift + left-drag			= shift-clicks every slot dragged over, whatever the cursor holds
//     Shift + right-drag			= gathers matching items onto the cursor, up to a full stack
//     Shift + double-click			= with a stack on the cursor, moves every item like the clicked
//     								  one to the other inventory (vanilla covers an empty cursor)
//     Mouse wheel					= moves one item at a time: up into the open container, down into
//     								  your inventory (or up out of the hotbar, and down into it)
//
// Creative's item grid keeps vanilla clicks; everything else works on your own slots there.
public final class MouseTweaks {
	private static final int LEFT_CLICK = 0;// the button number a slot click sends
	private static final int RIGHT_CLICK = 1;

	private static DragMode dragMode = DragMode.NONE;
	private static Slot lastDragSlot;
	private static boolean isPressTaken;// the press was ours, so vanilla must not act on the release

	// The last stack shift-clicked with something on the cursor, and where it was
	private static Slot lastShiftClickSlot;
	private static ItemStack lastShiftClickStack = ItemStack.EMPTY;


	private enum DragMode {
		NONE,
		RIGHT_PLACE,
		SHIFT_MOVE,
		SHIFT_GATHER
	}


	private MouseTweaks() {
	}


	// Each handler returns true when it took the event, so vanilla's handling is skipped
	public static boolean onMouseClicked(AbstractContainerScreen<?> screen, double mouseX, double mouseY, int mouseButton, boolean isShiftDown, boolean isDoubleClick) {

		dragMode = DragMode.NONE;
		lastDragSlot = null;
		isPressTaken = false;

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		Slot slot = access.vanillaExtras$getSlotAt(mouseX, mouseY);
		if (!isAvailable() || !ContainerSlots.isRealSlot(screen, slot)) {
			return false;
		}

		boolean isHoldingItems = !access.vanillaExtras$getMenu().getCarried().isEmpty();
		if (mouseButton == InputConstants.MOUSE_BUTTON_LEFT && isShiftDown && MouseTweaksSettings.SHIFT_DRAG.get()) {
			dragMode = DragMode.SHIFT_MOVE;
			// Vanilla handles the first shift-click itself when the cursor is empty
			isPressTaken = isHoldingItems;
			if (isHoldingItems && isDoubleClick && slot == lastShiftClickSlot && !lastShiftClickStack.isEmpty()) {
				moveAllMatching(screen, slot, lastShiftClickStack);
			}
		} else if (mouseButton == InputConstants.MOUSE_BUTTON_RIGHT && isHoldingItems && isShiftDown && MouseTweaksSettings.SHIFT_GATHER.get()) {
			dragMode = DragMode.SHIFT_GATHER;
			isPressTaken = true;
		} else if (mouseButton == InputConstants.MOUSE_BUTTON_RIGHT && isHoldingItems && MouseTweaksSettings.RIGHT_DRAG.get()
			&& canPlaceOne(slot, access.vanillaExtras$getMenu().getCarried())) {
			dragMode = DragMode.RIGHT_PLACE;
			isPressTaken = true;
		}

		if (!isPressTaken) {
			lastDragSlot = slot;
			return false;
		}
		dragOver(screen, slot);
		return true;
	}


	public static boolean onMouseDragged(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {

		if (dragMode == DragMode.NONE || !isAvailable()) {
			return false;
		}

		dragOver(screen, ((ContainerScreenAccess) screen).vanillaExtras$getSlotAt(mouseX, mouseY));
		return true;
	}


	public static boolean onMouseReleased() {

		boolean wasPressTaken = isPressTaken;
		dragMode = DragMode.NONE;
		lastDragSlot = null;
		isPressTaken = false;

		return wasPressTaken;
	}


	// scrollY > 0 is the wheel turned away from the player
	public static boolean onMouseScrolled(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY) {

		if (scrollY == 0 || !isAvailable() || !MouseTweaksSettings.WHEEL_SCROLL.get()) {
			return false;
		}
		// The other Creative tabs scroll their item list
		if (screen instanceof CreativeModeInventoryScreen creativeScreen && !creativeScreen.isInventoryOpen()) {
			return false;
		}

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		Slot slot = access.vanillaExtras$getSlotAt(mouseX, mouseY);
		if (!ContainerSlots.isRealSlot(screen, slot) || !slot.hasItem() || slot instanceof ResultSlot || !access.vanillaExtras$getMenu().getCarried().isEmpty()) {
			return false;
		}
		// Bundles use the wheel to pick which item comes out
		if (slot.getItem().has(DataComponents.BUNDLE_CONTENTS)) {
			return false;
		}

		boolean isMovingUp = scrollY > 0 != MouseTweaksSettings.INVERT_SCROLL.get();
		boolean isSourceHovered = isLowerHalf(screen, slot) == isMovingUp;
		List<Slot> otherHalf = getOtherHalf(screen, slot);
		if (isSourceHovered) {
			moveOneItem(access, slot, findSlotForOne(otherHalf, slot.getItem()));
		} else {
			boolean hasRoom = slot.getItem().getCount() < slot.getMaxStackSize(slot.getItem());
			Slot target = hasRoom ? slot : findSlotForOne(getOwnHalf(screen, slot), slot.getItem());
			moveOneItem(access, findSource(otherHalf, slot.getItem()), target);
		}

		return true;
	}



	private static boolean isAvailable() {

		return FeatureGate.isActive(ModFeatures.MOUSE_TWEAKS);
	}


	// Acts once on each slot the cursor enters
	private static void dragOver(AbstractContainerScreen<?> screen, Slot slot) {

		if (slot == lastDragSlot) {
			return;
		}
		lastDragSlot = slot;
		if (!ContainerSlots.isRealSlot(screen, slot)) {
			return;
		}

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		ItemStack carried = access.vanillaExtras$getMenu().getCarried();
		switch (dragMode) {
			case RIGHT_PLACE -> {
				if (!carried.isEmpty() && canPlaceOne(slot, carried)) {
					access.vanillaExtras$clickSlot(slot, RIGHT_CLICK, ContainerInput.PICKUP);
				}
			}
			case SHIFT_MOVE -> {
				if (canTake(slot)) {
					lastShiftClickSlot = slot;
					lastShiftClickStack = slot.getItem().copy();
					access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.QUICK_MOVE);
				}
			}
			case SHIFT_GATHER -> gatherFrom(access, slot);
			case NONE -> {
			}
		}
	}


	private static boolean canTake(Slot slot) {

		return slot.hasItem() && slot.mayPickup(Minecraft.getInstance().player);
	}


	private static boolean canPlaceOne(Slot slot, ItemStack carried) {

		if (!slot.mayPlace(carried) || slot instanceof ResultSlot) {
			return false;
		}

		return !slot.hasItem() || (ContainerSlots.isSameItem(slot, carried) && slot.getItem().getCount() < slot.getMaxStackSize(slot.getItem()));
	}


	// Shift-clicks every stack like `stack` in the same inventory as `clickedSlot`. The hotbar
	// counts as part of the player's inventory, so with no container open there's nowhere to go.
	private static void moveAllMatching(AbstractContainerScreen<?> screen, Slot clickedSlot, ItemStack stack) {

		if (ContainerSlots.isPlayerScreen(screen)) {
			return;
		}

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		for (Slot slot : List.copyOf(access.vanillaExtras$getMenu().slots)) {
			boolean isSameSide = ContainerSlots.isPlayerSlot(slot) == ContainerSlots.isPlayerSlot(clickedSlot);
			if (isSameSide && ContainerSlots.isSameItem(slot, stack) && canTake(slot) && !(slot instanceof ResultSlot)) {
				access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.QUICK_MOVE);
			}
		}
	}


	// Pulls a matching stack onto the cursor, leaving behind whatever doesn't fit
	private static void gatherFrom(ContainerScreenAccess access, Slot slot) {

		AbstractContainerMenu menu = access.vanillaExtras$getMenu();
		ItemStack carried = menu.getCarried();
		boolean isMatch = !carried.isEmpty() && ContainerSlots.isSameItem(slot, carried) && canTake(slot) && slot.mayPlace(carried);
		if (!isMatch || slot instanceof ResultSlot || carried.getCount() >= carried.getMaxStackSize()) {
			return;
		}

		boolean isOverflowing = carried.getCount() + slot.getItem().getCount() > carried.getMaxStackSize();
		Slot spareSlot = isOverflowing ? findSpareHotbarSlot(menu, carried) : null;
		if (isOverflowing && spareSlot == null) {
			return;
		}

		// Dropping the cursor's stack onto the slot merges them; picking it back up takes it all
		access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.PICKUP);
		if (isOverflowing) {
			// The slot is now full and the rest is on the cursor: park it, take the full stack, and
			// swap the parked rest back into the slot
			access.vanillaExtras$clickSlot(spareSlot, LEFT_CLICK, ContainerInput.PICKUP);
			access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.PICKUP);
			access.vanillaExtras$clickSlot(slot, ContainerSlots.getInventoryIndex(spareSlot), ContainerInput.SWAP);
		} else {
			access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.PICKUP);
		}
	}


	// An empty hotbar or off-hand slot, the only ones a swap key press can reach
	private static Slot findSpareHotbarSlot(AbstractContainerMenu menu, ItemStack stack) {

		for (Slot slot : menu.slots) {
			boolean isSwappable = ContainerSlots.isHotbarSlot(slot)
				|| (ContainerSlots.isPlayerSlot(slot) && ContainerSlots.getInventoryIndex(slot) == Inventory.SLOT_OFFHAND);
			if (isSwappable && !slot.hasItem() && slot.mayPlace(stack)) {
				return slot;
			}
		}

		return null;
	}


	private static void moveOneItem(ContainerScreenAccess access, Slot source, Slot target) {

		if (source == null || target == null || !canTake(source)) {
			return;
		}

		access.vanillaExtras$clickSlot(source, LEFT_CLICK, ContainerInput.PICKUP);
		access.vanillaExtras$clickSlot(target, RIGHT_CLICK, ContainerInput.PICKUP);
		access.vanillaExtras$clickSlot(source, LEFT_CLICK, ContainerInput.PICKUP);
	}


	private static Slot findSource(List<Slot> candidates, ItemStack stack) {

		return findFirst(candidates, slot -> ContainerSlots.isSameItem(slot, stack) && canTake(slot));
	}


	// A slot that already holds the same item and has room, else an empty slot that accepts it
	private static Slot findSlotForOne(List<Slot> candidates, ItemStack stack) {

		Slot partialSlot = findFirst(candidates, slot -> slot.hasItem() && canPlaceOne(slot, stack));
		return partialSlot != null ? partialSlot : findFirst(candidates, slot -> !slot.hasItem() && canPlaceOne(slot, stack));
	}


	private static Slot findFirst(List<Slot> candidates, Predicate<Slot> condition) {

		return candidates.stream().filter(condition).findFirst().orElse(null);
	}


	// The half that scrolling down fills: the hotbar in the player's own screen, or the whole
	// player inventory when a container is open
	private static boolean isLowerHalf(AbstractContainerScreen<?> screen, Slot slot) {

		return ContainerSlots.isPlayerScreen(screen) ? ContainerSlots.isHotbarSlot(slot) : ContainerSlots.isPlayerSlot(slot);
	}


	private static List<Slot> getOtherHalf(AbstractContainerScreen<?> screen, Slot slot) {

		return getHalf(screen, slot, !isLowerHalf(screen, slot));
	}


	private static List<Slot> getOwnHalf(AbstractContainerScreen<?> screen, Slot slot) {

		return getHalf(screen, slot, isLowerHalf(screen, slot));
	}


	// One half of the screen without `hoveredSlot`, in the player's chosen search order. In the
	// player's own screen, armor, off-hand, and crafting slots belong to neither half.
	private static List<Slot> getHalf(AbstractContainerScreen<?> screen, Slot hoveredSlot, boolean isLower) {

		boolean isPlayerScreen = ContainerSlots.isPlayerScreen(screen);
		List<Slot> half = new ArrayList<>();
		if (isPlayerScreen && !ContainerSlots.isStorageSlot(hoveredSlot)) {
			return half;
		}

		for (Slot candidate : screen.getMenu().slots) {
			boolean isUsable = candidate != hoveredSlot && !(candidate instanceof ResultSlot) && candidate.isActive();
			if (isUsable && (!isPlayerScreen || ContainerSlots.isStorageSlot(candidate)) && isLowerHalf(screen, candidate) == isLower) {
				half.add(candidate);
			}
		}

		return MouseTweaksSettings.SEARCH_ORDER.get() == MouseTweaksSettings.ORDER_LAST_TO_FIRST ? half.reversed() : half;
	}
}
