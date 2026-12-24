package com.kevin2holt.vanillaextras.client.mousetweaks;

// Implemented by RecipeBookPageMixin
public interface RecipeBookPageAccess {

	// Positive turns forward, negative back; stops at the first and last pages
	void vanillaExtras$turnPages(int pageCount);
}
