package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookControls;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Mouse Tweaks: once the ingredients you have are placed, only the missing ones show as ghosts
@Mixin(GhostSlots.class)
public abstract class GhostSlotsMixin {

	@Inject(method = "setSlot", at = @At("HEAD"), cancellable = true)
	private void skipFilledSlot(Slot slot, ContextMap context, SlotDisplay contents, boolean isResult, CallbackInfo callbackInfo) {

		if (RecipeBookControls.isPlacedIngredient(slot)) {
			callbackInfo.cancel();
		}
	}
}
