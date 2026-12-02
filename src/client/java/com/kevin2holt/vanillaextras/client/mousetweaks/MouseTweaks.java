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
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

// Faster item handling in container screens. Every move is made of normal slot clicks, so a
// server sees nothing a fast player couldn't do by hand.
//
//     Right-drag with a stack	= drops one item into each slot the cursor enters; leaving and
//     							  re-entering a slot adds one more
//     Left-drag with a stack		= picks up matching items from the slots dragged over (vanilla's
//     							  spread-over-empty-slots drag still works if it starts on empty slots)
//     Shift + left-drag			= shift-clicks every slot dragged over
//     Mouse wheel				= moves one item at a time between the two halves of the screen
//     							  (container and inventory, or hotbar and inventory)
public final class MouseTweaks {
	private static final int LEFT_CLICK = 0;// the button number a slot click sends
	private static final int RIGHT_CLICK = 1;
	private static final int HOTBAR_SIZE = 9;
	private static final int MAIN_INVENTORY_END = 36;// exclusive

	private static DragMode dragMode = DragMode.NONE;
	private static Slot lastDragSlot;
	private static boolean hasCollected;// a left-drag picked something up, so vanilla must not drop the stack on release


	private enum DragMode {
		NONE,
		RIGHT_PLACE,
		LEFT_COLLECT,
		SHIFT_MOVE
	}


	private MouseTweaks() {
	}


	// Each handler returns true when it took the event, so vanilla's handling is skipped
	public static boolean onMouseClicked(AbstractContainerScreen<?> screen, double mouseX, double mouseY, int mouseButton, boolean isShiftDown) {

		dragMode = DragMode.NONE;
		lastDragSlot = null;
		hasCollected = false;
		if (!isAvailable(screen)) {
			return false;
		}

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		Slot slot = access.vanillaExtras$getSlotAt(mouseX, mouseY);
		ItemStack carried = access.vanillaExtras$getMenu().getCarried();

		if (mouseButton == InputConstants.MOUSE_BUTTON_RIGHT && !carried.isEmpty() && slot != null && MouseTweaksSettings.RIGHT_DRAG.get()) {
			if (!canPlaceOne(access.vanillaExtras$getMenu(), slot, carried)) {
				return false;
			}
			access.vanillaExtras$clickSlot(slot, RIGHT_CLICK, ContainerInput.PICKUP);
			dragMode = DragMode.RIGHT_PLACE;
			lastDragSlot = slot;
			return true;
		}

		// Vanilla handles the first shift-click; the drag continues it over other slots
		if (mouseButton == InputConstants.MOUSE_BUTTON_LEFT && isShiftDown && carried.isEmpty() && MouseTweaksSettings.SHIFT_DRAG.get()) {
			dragMode = DragMode.SHIFT_MOVE;
			lastDragSlot = slot;
		} else if (mouseButton == InputConstants.MOUSE_BUTTON_LEFT && !carried.isEmpty() && MouseTweaksSettings.LEFT_DRAG.get()) {
			dragMode = DragMode.LEFT_COLLECT;
			lastDragSlot = slot;
		}

		return false;
	}


	public static boolean onMouseDragged(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {

		if (dragMode == DragMode.NONE || !isAvailable(screen)) {
			return false;
		}

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		AbstractContainerMenu menu = access.vanillaExtras$getMenu();
		Slot slot = access.vanillaExtras$getSlotAt(mouseX, mouseY);

		if (slot == lastDragSlot) {
			return dragMode == DragMode.RIGHT_PLACE;
		}
		lastDragSlot = slot;
		if (slot == null) {
			return dragMode == DragMode.RIGHT_PLACE;
		}

		switch (dragMode) {
			case RIGHT_PLACE -> {
				ItemStack carried = menu.getCarried();
				if (!carried.isEmpty() && canPlaceOne(menu, slot, carried)) {
					access.vanillaExtras$clickSlot(slot, RIGHT_CLICK, ContainerInput.PICKUP);
				}
				return true;
			}
			case SHIFT_MOVE -> {
				if (slot.hasItem() && slot.mayPickup(Minecraft.getInstance().player) && menu.getCarried().isEmpty()) {
					access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.QUICK_MOVE);
				}
				return true;
			}
			case LEFT_COLLECT -> {
				return collectInto(access, menu, slot);
			}
			case NONE -> {
				return false;
			}
		}

		return false;
	}


	public static boolean onMouseReleased(AbstractContainerScreen<?> screen) {

		DragMode endedMode = dragMode;
		boolean hadCollected = hasCollected;
		dragMode = DragMode.NONE;
		lastDragSlot = null;
		hasCollected = false;

		// The press (or the drag) was ours, so vanilla must not act on the release either
		boolean isTweakDrag = endedMode == DragMode.RIGHT_PLACE || (endedMode == DragMode.LEFT_COLLECT && hadCollected);
		return isTweakDrag && isAvailable(screen);
	}


	// scrollY > 0 is the wheel turned away from the player
	public static boolean onMouseScrolled(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY) {

		if (scrollY == 0 || !isAvailable(screen) || !MouseTweaksSettings.WHEEL_SCROLL.get()) {
			return false;
		}

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		AbstractContainerMenu menu = access.vanillaExtras$getMenu();
		Slot hoveredSlot = access.vanillaExtras$getSlotAt(mouseX, mouseY);

		if (hoveredSlot == null || !hoveredSlot.hasItem() || !menu.getCarried().isEmpty() || hoveredSlot instanceof ResultSlot) {
			return false;
		}
		// Bundles use the wheel to pick which item comes out
		if (hoveredSlot.getItem().has(DataComponents.BUNDLE_CONTENTS)) {
			return false;
		}

		boolean isPushing = scrollY < 0;
		if (MouseTweaksSettings.INVERT_SCROLL.get()) {
			isPushing = !isPushing;
		}

		if (isPushing) {
			pushOneItem(access, menu, hoveredSlot);
		} else {
			pullOneItem(access, menu, hoveredSlot);
		}

		return true;
	}



	private static boolean isAvailable(AbstractContainerScreen<?> screen) {

		// The creative screen's item tabs aren't real slots, so clicks there would misfire
		return FeatureGate.isActive(ModFeatures.MOUSE_TWEAKS) && !(screen instanceof CreativeModeInventoryScreen);
	}


	// Left-drag with a stack: picks up matching items, unless vanilla's spreading drag already began
	private static boolean collectInto(ContainerScreenAccess access, AbstractContainerMenu menu, Slot slot) {

		ItemStack carried = menu.getCarried();
		if (carried.isEmpty() || !slot.hasItem() || !ItemStack.isSameItemSameComponents(carried, slot.getItem())) {
			return false;
		}
		if (access.vanillaExtras$isQuickCraftSpreading()) {
			return false;
		}
		if (carried.getCount() >= carried.getMaxStackSize() || !slot.mayPickup(Minecraft.getInstance().player) || slot instanceof ResultSlot) {
			return true;
		}

		access.vanillaExtras$cancelQuickCraft();
		hasCollected = true;

		// Dropping the carried stack onto the slot merges them; picking the slot back up takes it all
		access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.PICKUP);
		access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.PICKUP);
		return true;
	}


	private static boolean canPlaceOne(AbstractContainerMenu menu, Slot slot, ItemStack carried) {

		if (!slot.mayPlace(carried) || slot instanceof ResultSlot) {
			return false;
		}

		ItemStack slotStack = slot.getItem();
		if (slotStack.isEmpty()) {
			return true;
		}

		return ItemStack.isSameItemSameComponents(slotStack, carried) && slotStack.getCount() < slot.getMaxStackSize(slotStack);
	}


	// Moves one item from the hovered slot to the other half of the screen
	private static void pushOneItem(ContainerScreenAccess access, AbstractContainerMenu menu, Slot sourceSlot) {

		ItemStack movingStack = sourceSlot.getItem();
		if (!sourceSlot.mayPickup(Minecraft.getInstance().player)) {
			return;
		}

		Slot targetSlot = findSlotForOne(menu, getOtherHalf(menu, sourceSlot), movingStack);
		if (targetSlot == null) {
			return;
		}

		access.vanillaExtras$clickSlot(sourceSlot, LEFT_CLICK, ContainerInput.PICKUP);
		access.vanillaExtras$clickSlot(targetSlot, RIGHT_CLICK, ContainerInput.PICKUP);
		access.vanillaExtras$clickSlot(sourceSlot, LEFT_CLICK, ContainerInput.PICKUP);
	}


	// Moves one matching item from the other half of the screen into the hovered slot
	private static void pullOneItem(ContainerScreenAccess access, AbstractContainerMenu menu, Slot targetSlot) {

		ItemStack targetStack = targetSlot.getItem();
		if (targetStack.getCount() >= targetSlot.getMaxStackSize(targetStack)) {
			return;
		}

		Slot sourceSlot = null;
		for (Slot candidate : getOtherHalf(menu, targetSlot)) {
			if (candidate.hasItem() && ItemStack.isSameItemSameComponents(candidate.getItem(), targetStack)
				&& candidate.mayPickup(Minecraft.getInstance().player) && !(candidate instanceof ResultSlot)) {
				sourceSlot = candidate;
				break;
			}
		}
		if (sourceSlot == null) {
			return;
		}

		access.vanillaExtras$clickSlot(sourceSlot, LEFT_CLICK, ContainerInput.PICKUP);
		access.vanillaExtras$clickSlot(targetSlot, RIGHT_CLICK, ContainerInput.PICKUP);
		access.vanillaExtras$clickSlot(sourceSlot, LEFT_CLICK, ContainerInput.PICKUP);
	}


	// A slot that already holds the same item and has room, else an empty slot that accepts it
	private static Slot findSlotForOne(AbstractContainerMenu menu, List<Slot> candidates, ItemStack stack) {

		Predicate<Slot> isStackable = slot -> slot.hasItem() && ItemStack.isSameItemSameComponents(slot.getItem(), stack)
			&& slot.getItem().getCount() < slot.getMaxStackSize(slot.getItem());
		Predicate<Slot> isOpenEmpty = slot -> !slot.hasItem() && slot.mayPlace(stack);

		for (Slot slot : candidates) {
			if (isStackable.test(slot)) {
				return slot;
			}
		}
		for (Slot slot : candidates) {
			if (isOpenEmpty.test(slot)) {
				return slot;
			}
		}

		return null;
	}


	// The slots on the other side of the screen from slot, in the player's chosen search order.
	// In the player's own inventory screen the halves are the hotbar and the main inventory;
	// elsewhere they are the player's inventory and the open container.
	private static List<Slot> getOtherHalf(AbstractContainerMenu menu, Slot slot) {

		List<Slot> otherHalf = new ArrayList<>();
		boolean isPlayerScreen = menu instanceof InventoryMenu;

		for (Slot candidate : menu.slots) {
			if (candidate == slot || candidate instanceof ResultSlot || !candidate.isActive()) {
				continue;
			}

			if (isPlayerScreen) {
				if (!isStorageSlot(candidate) || !isStorageSlot(slot)) {
					continue;
				}
				if (isHotbarSlot(candidate) != isHotbarSlot(slot)) {
					otherHalf.add(candidate);
				}
			} else if (isPlayerInventorySlot(candidate) != isPlayerInventorySlot(slot)) {
				otherHalf.add(candidate);
			}
		}

		if (MouseTweaksSettings.SEARCH_ORDER.get() == MouseTweaksSettings.ORDER_LAST_TO_FIRST) {
			return otherHalf.reversed();
		}

		return otherHalf;
	}


	private static boolean isPlayerInventorySlot(Slot slot) {

		return slot.container instanceof Inventory;
	}


	// Hotbar or main inventory (not armor, off hand, or crafting)
	private static boolean isStorageSlot(Slot slot) {

		return isPlayerInventorySlot(slot) && slot.getContainerSlot() < MAIN_INVENTORY_END;
	}


	private static boolean isHotbarSlot(Slot slot) {

		return slot.getContainerSlot() < HOTBAR_SIZE;
	}
}
