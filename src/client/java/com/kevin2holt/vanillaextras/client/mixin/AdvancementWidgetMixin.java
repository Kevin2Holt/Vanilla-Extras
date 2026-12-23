package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.AdvancementsWindow;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// Improved Advancements Screen: tooltips flip above the advancement based on the resized window
@Mixin(AdvancementWidget.class)
public abstract class AdvancementWidgetMixin {

	@ModifyConstant(method = "extractHover", constant = @Constant(intValue = 113))
	private int useInsideHeight(int vanillaHeight) {

		return AdvancementsWindow.getInsideHeight();
	}
}
