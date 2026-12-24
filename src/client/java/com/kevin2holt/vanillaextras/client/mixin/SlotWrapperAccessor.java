package com.kevin2holt.vanillaextras.client.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// The real inventory slot behind each slot in Creative's Survival Inventory tab
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen$SlotWrapper")
public interface SlotWrapperAccessor {

	@Accessor("target")
	Slot vanillaExtras$getTarget();
}
