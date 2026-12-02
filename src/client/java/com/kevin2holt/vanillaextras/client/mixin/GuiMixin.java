package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.guifixes.ImprovedStatsScreen;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Improved Statistics Screen: opens in place of vanilla's statistics screen
@Mixin(Gui.class)
public abstract class GuiMixin {

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen useImprovedStatsScreen(Screen screen) {

		if (screen != null && screen.getClass() == StatsScreen.class && FeatureGate.isActive(GuiFixes.IMPROVED_STATISTICS)) {
			StatsScreenAccessor vanillaScreen = (StatsScreenAccessor) screen;
			return new ImprovedStatsScreen(vanillaScreen.vanillaExtras$getLastScreen(), vanillaScreen.vanillaExtras$getStats());
		}

		return screen;
	}
}
