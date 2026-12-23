package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.IntSupplier;

// Loading screen fixes:
//
//     No Transitions		= no fade in or out (and no wait before fading out)
//     Dark Loading Screen	= dark gray background instead of red
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	private static final int DARK_BACKGROUND_COLOR = 0xFF16181C;
	private static final float INSTANT_FADE_MS = 1.0F;


	// 1000 ms = vanilla's fade-out time
	@ModifyConstant(method = "extractRenderState", constant = @Constant(floatValue = 1000.0F))
	private float skipFadeOut(float fadeOutMs) {

		return FeatureGate.isActive(GuiFixes.NO_TRANSITIONS) ? INSTANT_FADE_MS : fadeOutMs;
	}


	// 500 ms = vanilla's fade-in time
	@ModifyConstant(method = "extractRenderState", constant = @Constant(floatValue = 500.0F))
	private float skipFadeIn(float fadeInMs) {

		return FeatureGate.isActive(GuiFixes.NO_TRANSITIONS) ? INSTANT_FADE_MS : fadeInMs;
	}


	// 1000 ms = how long vanilla waits after fading in before it may fade out
	@ModifyConstant(method = "isReadyToFadeOut", constant = @Constant(longValue = 1000L))
	private long skipFadeOutWait(long waitMs) {

		return FeatureGate.isActive(GuiFixes.NO_TRANSITIONS) ? 0L : waitMs;
	}


	@Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
	private int useDarkBackground(IntSupplier brandBackground) {

		return FeatureGate.isActive(GuiFixes.DARK_LOADING_SCREEN) ? DARK_BACKGROUND_COLOR : brandBackground.getAsInt();
	}
}
