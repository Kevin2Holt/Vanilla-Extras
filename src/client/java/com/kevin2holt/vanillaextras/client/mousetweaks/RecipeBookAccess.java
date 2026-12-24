package com.kevin2holt.vanillaextras.client.mousetweaks;

import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

// What the recipe book controls need from RecipeBookComponent; implemented by RecipeBookComponentMixin
public interface RecipeBookAccess {

	void vanillaExtras$turnPages(int pageCount);


	boolean vanillaExtras$isPickerOpen();


	// Asks the server to fill the crafting grid, exactly like vanilla's own recipe click
	void vanillaExtras$placeRecipe(RecipeCollection collection, RecipeDisplayId recipe, boolean isMaxPlaced);


	void vanillaExtras$fillGhostRecipe(GhostSlots ghostSlots, RecipeDisplay recipe);
}
