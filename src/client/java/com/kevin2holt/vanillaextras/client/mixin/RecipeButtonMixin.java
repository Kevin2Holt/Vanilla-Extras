package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookControls;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Mouse Tweaks: the recipe book's extra clicks. A right-click on a recipe with variants stays
// vanilla's, which opens the variant picker.
@Mixin(RecipeButton.class)
public abstract class RecipeButtonMixin {

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void handleRecipeClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> callbackInfo) {

		RecipeButton button = (RecipeButton) (Object) this;
		if (!button.isActive() || !button.isMouseOver(event.x(), event.y()) || (event.isRightMouse() && !button.isOnlyOption())) {
			return;
		}

		if (RecipeBookControls.onRecipeClicked(button.getCollection(), button.getCurrentRecipe(), event)) {
			button.playDownSound(Minecraft.getInstance().getSoundManager());
			callbackInfo.setReturnValue(true);
		}
	}
}
