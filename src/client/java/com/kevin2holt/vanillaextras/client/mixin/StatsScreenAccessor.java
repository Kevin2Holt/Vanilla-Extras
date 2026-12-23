package com.kevin2holt.vanillaextras.client.mixin;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.stats.StatsCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StatsScreen.class)
public interface StatsScreenAccessor {

	@Accessor("lastScreen")
	Screen vanillaExtras$getLastScreen();


	@Accessor("stats")
	StatsCounter vanillaExtras$getStats();
}
