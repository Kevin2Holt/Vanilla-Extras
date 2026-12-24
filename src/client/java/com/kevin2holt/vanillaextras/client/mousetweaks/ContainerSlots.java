package com.kevin2holt.vanillaextras.client.mousetweaks;

import com.kevin2holt.vanillaextras.client.mixin.SlotWrapperAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

// Which part of a container screen a slot belongs to
public final class ContainerSlots {
	private static final int HOTBAR_SIZE = 9;
	private static final int MAIN_INVENTORY_END = 36;// exclusive


	private ContainerSlots() {
	}


	// Creative's item grid isn't made of real slots, so clicks there would misfire
	public static boolean isRealSlot(AbstractContainerScreen<?> screen, Slot slot) {

		return slot != null && (!(screen instanceof CreativeModeInventoryScreen) || isPlayerSlot(slot));
	}


	// Screens with nothing but the player's own inventory: moves go between the hotbar and the rest
	public static boolean isPlayerScreen(AbstractContainerScreen<?> screen) {

		return screen.getMenu() instanceof InventoryMenu || screen instanceof CreativeModeInventoryScreen;
	}


	public static boolean isPlayerSlot(Slot slot) {

		return slot.container instanceof Inventory;
	}


	// Hotbar or main inventory (not armor, off hand, or crafting)
	public static boolean isStorageSlot(Slot slot) {

		return isPlayerSlot(slot) && getInventoryIndex(slot) < MAIN_INVENTORY_END;
	}


	public static boolean isHotbarSlot(Slot slot) {

		return isPlayerSlot(slot) && getInventoryIndex(slot) < HOTBAR_SIZE;
	}


	public static int getInventoryIndex(Slot slot) {

		return slot instanceof SlotWrapperAccessor wrapper ? wrapper.vanillaExtras$getTarget().getContainerSlot() : slot.getContainerSlot();
	}


	// The slot's number in the menu the server knows. Creative's wrapped slots don't carry it.
	public static int getMenuIndex(Slot slot) {

		return slot instanceof SlotWrapperAccessor wrapper ? wrapper.vanillaExtras$getTarget().index : slot.index;
	}


	public static boolean isSameItem(Slot slot, ItemStack stack) {

		return slot.hasItem() && ItemStack.isSameItemSameComponents(slot.getItem(), stack);
	}
}
