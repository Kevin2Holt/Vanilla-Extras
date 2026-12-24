package com.kevin2holt.vanillaextras.client.mixin;

import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

// The HUD drawing pieces GUI Fixes reuses
@Mixin(Hud.class)
public interface HudAccessor {

	@Invoker("getPlayerVehicleWithHealth")
	LivingEntity vanillaExtras$getPlayerVehicleWithHealth();


	@Invoker("getVehicleMaxHearts")
	int vanillaExtras$getVehicleMaxHearts(LivingEntity vehicle);


	@Accessor("displayHealth")
	int vanillaExtras$getDisplayHealth();
}
