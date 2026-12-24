package com.kevin2holt.vanillaextras.client.mixin;

import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// One recipe in the recipe book's variant picker
@Mixin(targets = "net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent$OverlayRecipeButton")
public interface OverlayRecipeButtonAccessor {

	@Accessor("recipe")
	RecipeDisplayId vanillaExtras$getRecipe();
}
