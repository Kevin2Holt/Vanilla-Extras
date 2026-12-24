package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.shulker.QuickContainerAccessClient;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Creative handles slot clicks itself instead of going through AbstractContainerScreen's method
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {

	@ModifyVariable(method = "slotClicked", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int adjustContainerClick(int buttonNum, @Local(argsOnly = true) SlotWidget slotWidget, @Local(argsOnly = true) ContainerInput input) {

		return QuickContainerAccessClient.adjustClick((AbstractContainerScreen<?>) (Object) this, slotWidget, buttonNum, input);
	}
}
