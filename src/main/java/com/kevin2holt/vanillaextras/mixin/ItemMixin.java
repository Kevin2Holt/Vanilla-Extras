package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.shulker.QuickContainerAccess;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Quick Container Access: bundle-style clicks on shulker boxes and ender chest items
@Mixin(Item.class)
public abstract class ItemMixin {

	@Inject(method = "overrideStackedOnOther", at = @At("HEAD"), cancellable = true)
	private void clickSlotWithContainer(ItemStack self, Slot slot, ClickAction action, Player player, CallbackInfoReturnable<Boolean> callbackInfo) {

		if (QuickContainerAccess.onClickSlotWithContainer(self, slot, action, player)) {
			callbackInfo.setReturnValue(true);
		}
	}


	@Inject(method = "overrideOtherStackedOnMe", at = @At("HEAD"), cancellable = true)
	private void clickContainerInSlot(ItemStack self, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess carriedItem, CallbackInfoReturnable<Boolean> callbackInfo) {

		if (QuickContainerAccess.onClickContainerInSlot(self, other, slot, action, player, carriedItem)) {
			callbackInfo.setReturnValue(true);
		}
	}
}
