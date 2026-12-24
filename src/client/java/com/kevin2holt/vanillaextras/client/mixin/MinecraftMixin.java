package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.placement.AccurateBlockPlacement;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Accurate Block Placement: fill every spot the crosshair crossed since the last tick
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

	@Shadow
	private void startUseItem() {
	}


	@Inject(method = "handleKeybinds", at = @At("HEAD"))
	private void placeAlongAimPath(CallbackInfo callbackInfo) {

		AccurateBlockPlacement.placeAlongAimPath((Minecraft) (Object) this, this::startUseItem);
	}


	@WrapMethod(method = "startUseItem")
	private void trackUseTarget(Operation<Void> original) {

		AccurateBlockPlacement.trackUse((Minecraft) (Object) this, original::call);
	}
}
