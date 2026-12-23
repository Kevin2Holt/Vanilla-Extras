package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.AdvancementsWindow;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Improved Advancements Screen: swaps vanilla's fixed window size for AdvancementsWindow's
@Mixin(AdvancementsScreen.class)
public abstract class AdvancementsScreenMixin extends Screen {

	protected AdvancementsScreenMixin(Component title) {

		super(title);
	}


	// "init" too: it centers the tabs before it calls repositionElements
	@Inject(method = {"init", "repositionElements"}, at = @At("HEAD"))
	private void resizeWindow(CallbackInfo callbackInfo) {

		AdvancementsWindow.update(this.width, this.height);
	}


	@ModifyConstant(method = {"repositionElements", "mouseClicked"}, constant = @Constant(intValue = AdvancementsWindow.VANILLA_WIDTH))
	private int useWindowWidth(int vanillaWidth) {

		return AdvancementsWindow.getWidth();
	}


	@ModifyConstant(method = {"repositionElements", "mouseClicked"}, constant = @Constant(intValue = AdvancementsWindow.VANILLA_HEIGHT))
	private int useWindowHeight(int vanillaHeight) {

		return AdvancementsWindow.getHeight();
	}


	// 234 x 113 = vanilla's inside area; 117 and 56 = its center
	@ModifyConstant(method = "extractInside", constant = @Constant(intValue = 234))
	private int useInsideWidth(int vanillaWidth) {

		return AdvancementsWindow.getInsideWidth();
	}


	@ModifyConstant(method = "extractInside", constant = @Constant(intValue = 113))
	private int useInsideHeight(int vanillaHeight) {

		return AdvancementsWindow.getInsideHeight();
	}


	@ModifyConstant(method = "extractInside", constant = @Constant(intValue = 117))
	private int useInsideCenterX(int vanillaCenter) {

		return AdvancementsWindow.getInsideWidth() / 2;
	}


	@ModifyConstant(method = "extractInside", constant = @Constant(intValue = 56))
	private int useInsideCenterY(int vanillaCenter) {

		return AdvancementsWindow.getInsideHeight() / 2;
	}


	@Redirect(method = "extractWindow", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
	private void drawResizableFrame(GuiGraphicsExtractor graphics, GuiPipeline pipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {

		if (AdvancementsWindow.isResized()) {
			AdvancementsWindow.drawFrame(graphics, x, y);
		} else {
			graphics.blit(pipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
		}
	}
}
