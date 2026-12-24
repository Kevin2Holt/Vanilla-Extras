package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.mousetweaks.RecipeBookControls;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Mouse Tweaks: recipes in the variant picker take the same clicks as the recipe book's own
@Mixin(OverlayRecipeComponent.class)
public abstract class OverlayRecipeComponentMixin {
	@Shadow
	private RecipeCollection collection;


	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void handleVariantClick(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> callbackInfo) {

		for (GuiEventListener child : ((OverlayRecipeComponent) (Object) this).children()) {
			if (!(child instanceof OverlayRecipeButtonAccessor variant) || !child.isMouseOver(event.x(), event.y())) {
				continue;
			}
			if (RecipeBookControls.onRecipeClicked(this.collection, variant.vanillaExtras$getRecipe(), event)) {
				((AbstractButton) child).playDownSound(Minecraft.getInstance().getSoundManager());
				callbackInfo.setReturnValue(true);
			}
			return;
		}
	}
}
