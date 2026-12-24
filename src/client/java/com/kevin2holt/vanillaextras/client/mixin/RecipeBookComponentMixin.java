package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookAccess;
import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookControls;
import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookPageAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookComponentMixin implements RecipeBookAccess {
	@Shadow
	@Final
	private RecipeBookPage recipeBookPage;

	@Shadow
	@Final
	private OverlayRecipeComponent overlay;


	@Shadow
	private void tryPlaceRecipe(RecipeCollection recipeCollection, RecipeDisplayId recipe, boolean useMaxItems) {
	}


	@Shadow
	protected abstract void fillGhostRecipe(GhostSlots ghostSlots, RecipeDisplay recipe, ContextMap context);


	// The server's answer when ingredients are missing
	@Inject(method = "fillGhostRecipe(Lnet/minecraft/world/item/crafting/display/RecipeDisplay;)V", at = @At("HEAD"), cancellable = true)
	private void placeAvailableIngredients(RecipeDisplay recipe, CallbackInfo callbackInfo) {

		if (RecipeBookControls.onIngredientsMissing(this, recipe)) {
			callbackInfo.cancel();
		}
	}


	@Inject(method = "fillGhostRecipe(Lnet/minecraft/world/item/crafting/display/RecipeDisplay;)V", at = @At("RETURN"))
	private void finishGhostRecipe(RecipeDisplay recipe, CallbackInfo callbackInfo) {

		RecipeBookControls.onGhostRecipeShown();
	}


	@Override
	public void vanillaExtras$turnPages(int pageCount) {

		((RecipeBookPageAccess) this.recipeBookPage).vanillaExtras$turnPages(pageCount);
	}


	@Override
	public boolean vanillaExtras$isPickerOpen() {

		return this.overlay.isVisible();
	}


	@Override
	public void vanillaExtras$placeRecipe(RecipeCollection collection, RecipeDisplayId recipe, boolean isMaxPlaced) {

		this.tryPlaceRecipe(collection, recipe, isMaxPlaced);
	}


	@Override
	public void vanillaExtras$fillGhostRecipe(GhostSlots ghostSlots, RecipeDisplay recipe) {

		this.fillGhostRecipe(ghostSlots, recipe, SlotDisplayContext.fromLevel(Minecraft.getInstance().level));
	}
}
