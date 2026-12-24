package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.toolsaver.ToolSaver;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Tool Saver: mining speed and drops read the selected item straight from the inventory, past
// the equipment lookup that hides saved items (see LivingEntityToolSaverMixin)
@Mixin(Player.class)
public abstract class PlayerToolSaverMixin {

	@WrapOperation(
		method = {"getDestroySpeed", "hasCorrectToolForDrops"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelectedItem()Lnet/minecraft/world/item/ItemStack;")
	)
	private ItemStack hideSavedTool(Inventory inventory, Operation<ItemStack> original) {

		ItemStack stack = original.call(inventory);
		return ToolSaver.shouldHide((Player) (Object) this, stack) ? ItemStack.EMPTY : stack;
	}
}
