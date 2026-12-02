package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.ItemFixes;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Item model swaps for Accurate Arrow Tips and Axolotl Bucket Variants
@Mixin(ItemModelResolver.class)
public abstract class ItemModelResolverMixin {
	// The stack and owner of the current appendItemLayers call (render thread only)
	private static ItemStack currentStack = ItemStack.EMPTY;
	private static ItemOwner currentOwner;


	@Inject(method = "appendItemLayers", at = @At("HEAD"))
	private void rememberItem(ItemStackRenderState output, ItemStack item, ItemDisplayContext displayContext, Level level, ItemOwner owner, int seed, CallbackInfo callbackInfo) {

		currentStack = item;
		currentOwner = owner;
	}


	@ModifyVariable(method = "appendItemLayers", at = @At("STORE"), ordinal = 0)
	private Identifier swapItemModel(Identifier modelId) {

		if (modelId == null) {
			return null;
		}

		return ItemFixes.chooseItemModel(modelId, currentStack, currentOwner == null ? null : currentOwner.asLivingEntity());
	}
}
