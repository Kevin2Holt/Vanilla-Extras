package com.kevin2holt.vanillaextras.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

// The HUD drawing pieces GUI Fixes reuses
@Mixin(Hud.class)
public interface HudAccessor {

	@Invoker("getPlayerVehicleWithHealth")
	LivingEntity vanillaExtras$getPlayerVehicleWithHealth();


	@Invoker("getVehicleMaxHearts")
	int vanillaExtras$getVehicleMaxHearts(LivingEntity vehicle);


	@Invoker("extractFood")
	void vanillaExtras$extractFood(GuiGraphicsExtractor graphics, Player player, int yLineBase, int xRight);
}
