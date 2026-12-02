package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.AdvancementsWindow;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// Improved Advancements Screen: the tab's view area and scroll limits follow the resized window
@Mixin(AdvancementTab.class)
public abstract class AdvancementTabMixin {

	@ModifyConstant(method = {"tick", "extractContents", "extractTooltips", "scroll", "canScrollHorizontally"}, constant = @Constant(intValue = 234))
	private int useInsideWidth(int vanillaWidth) {

		return AdvancementsWindow.getInsideWidth();
	}


	@ModifyConstant(method = {"tick", "extractContents", "extractTooltips", "scroll", "canScrollVertically"}, constant = @Constant(intValue = 113))
	private int useInsideHeight(int vanillaHeight) {

		return AdvancementsWindow.getInsideHeight();
	}


	@ModifyConstant(method = "extractContents", constant = @Constant(intValue = 117))
	private int useInsideCenterX(int vanillaCenter) {

		return AdvancementsWindow.getInsideWidth() / 2;
	}


	@ModifyConstant(method = "extractContents", constant = @Constant(intValue = 56))
	private int useInsideCenterY(int vanillaCenter) {

		return AdvancementsWindow.getInsideHeight() / 2;
	}


	// Background tile loop bounds
	@ModifyConstant(method = "extractContents", constant = @Constant(intValue = 15))
	private int coverInsideWidth(int vanillaColumns) {

		return AdvancementsWindow.getTileColumns();
	}


	@ModifyConstant(method = "extractContents", constant = @Constant(intValue = 8))
	private int coverInsideHeight(int vanillaRows) {

		return AdvancementsWindow.getTileRows();
	}
}
