package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookPageAccess;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(RecipeBookPage.class)
public abstract class RecipeBookPageMixin implements RecipeBookPageAccess {
	@Shadow
	private int totalPages;

	@Shadow
	private int currentPage;


	@Shadow
	protected abstract void updateButtonsForPage();


	@Override
	public void vanillaExtras$turnPages(int pageCount) {

		int newPage = Math.clamp(this.currentPage + pageCount, 0, Math.max(0, this.totalPages - 1));
		if (newPage != this.currentPage) {
			this.currentPage = newPage;
			this.updateButtonsForPage();
		}
	}
}
