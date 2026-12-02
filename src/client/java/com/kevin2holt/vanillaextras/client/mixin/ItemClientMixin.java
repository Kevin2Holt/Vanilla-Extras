package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.shulker.QuickShulkerAccessClient;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

// Quick Shulker Access: the contents grid in shulker box / ender chest tooltips, and the fill bar
@Mixin(Item.class)
public abstract class ItemClientMixin {

	@Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true)
	private void showContainerPreview(ItemStack stack, CallbackInfoReturnable<Optional<TooltipComponent>> callbackInfo) {

		Optional<TooltipComponent> preview = QuickShulkerAccessClient.getTooltipImage(stack);
		if (preview.isPresent()) {
			callbackInfo.setReturnValue(preview);
		}
	}


	@Inject(method = "isBarVisible", at = @At("HEAD"), cancellable = true)
	private void showFillBar(ItemStack stack, CallbackInfoReturnable<Boolean> callbackInfo) {

		if (QuickShulkerAccessClient.getFillBarWidth(stack) >= 0) {
			callbackInfo.setReturnValue(true);
		}
	}


	@Inject(method = "getBarWidth", at = @At("HEAD"), cancellable = true)
	private void setFillBarWidth(ItemStack stack, CallbackInfoReturnable<Integer> callbackInfo) {

		int width = QuickShulkerAccessClient.getFillBarWidth(stack);
		if (width >= 0) {
			callbackInfo.setReturnValue(width);
		}
	}


	@Inject(method = "getBarColor", at = @At("HEAD"), cancellable = true)
	private void setFillBarColor(ItemStack stack, CallbackInfoReturnable<Integer> callbackInfo) {

		if (QuickShulkerAccessClient.getFillBarWidth(stack) >= 0) {
			callbackInfo.setReturnValue(QuickShulkerAccessClient.getFillBarColor(stack));
		}
	}
}
