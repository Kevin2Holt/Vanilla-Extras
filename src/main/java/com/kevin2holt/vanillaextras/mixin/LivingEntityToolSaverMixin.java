package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.toolsaver.ToolSaver;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Tool Saver: a saved item reads as an empty slot, and nothing may overwrite it while it does
@Mixin(LivingEntity.class)
public abstract class LivingEntityToolSaverMixin {

	@Inject(method = "getItemBySlot", at = @At("RETURN"), cancellable = true)
	private void hideSavedItem(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> cir) {

		if ((Object) this instanceof Player player && ToolSaver.shouldHide(player, cir.getReturnValue())) {
			cir.setReturnValue(ItemStack.EMPTY);
		}
	}


	// Code that read the slot as empty may try to put something there (equipping armor over it,
	// an allay handing over its item). Keep the saved item and put the new one in the inventory.
	@Inject(method = "setItemSlot", at = @At("HEAD"), cancellable = true)
	private void keepSavedItem(EquipmentSlot slot, ItemStack newStack, CallbackInfo ci) {

		if (!((Object) this instanceof Player player)) {
			return;
		}

		ItemStack realStack = ToolSaver.getRealItem(player, slot);
		if (realStack == newStack || !ToolSaver.shouldHide(player, realStack)) {
			return;
		}

		ci.cancel();
		if (!newStack.isEmpty() && !player.level().isClientSide()) {
			player.getInventory().placeItemBackInInventory(newStack, Prediction.SERVER_ONLY);
		}
	}
}
