package com.kevin2holt.vanillaextras.client.mousetweaks;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

// What the container-screen features need from AbstractContainerScreen's private state;
// implemented by AbstractContainerScreenMixin
public interface ContainerScreenAccess {

	AbstractContainerMenu vanillaExtras$getMenu();


	Slot vanillaExtras$getSlotAt(double mouseX, double mouseY);


	// Sends a normal click, exactly as if the player had clicked the slot
	void vanillaExtras$clickSlot(Slot slot, int button, ContainerInput input);


	// Ends vanilla's drag-to-spread so a tweak can take over the drag
	void vanillaExtras$cancelQuickCraft();


	// Vanilla's drag-to-spread has already claimed at least one slot
	boolean vanillaExtras$isQuickCraftSpreading();
}
