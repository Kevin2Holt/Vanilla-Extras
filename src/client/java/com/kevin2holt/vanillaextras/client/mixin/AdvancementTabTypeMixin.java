package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.AdvancementsWindow;
import net.minecraft.client.gui.screens.advancements.AdvancementTabType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

// Improved Advancements Screen: right-side and bottom tabs sit on the resized window's edges
@Mixin(AdvancementTabType.class)
public abstract class AdvancementTabTypeMixin {

	// 248 = vanilla window width - 4
	@ModifyConstant(method = "getX", constant = @Constant(intValue = 248))
	private int useRightEdge(int vanillaX) {

		return AdvancementsWindow.getWidth() - (AdvancementsWindow.VANILLA_WIDTH - vanillaX);
	}


	// 136 = vanilla window height - 4
	@ModifyConstant(method = "getY", constant = @Constant(intValue = 136))
	private int useBottomEdge(int vanillaY) {

		return AdvancementsWindow.getHeight() - (AdvancementsWindow.VANILLA_HEIGHT - vanillaY);
	}
}
