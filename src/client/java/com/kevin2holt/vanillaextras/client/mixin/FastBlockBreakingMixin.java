package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.placement.AccurateBlockPlacement;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Fast Block Breaking: no pause between finishing one block and starting the next
@Mixin(MultiPlayerGameMode.class)
public abstract class FastBlockBreakingMixin {
	@Shadow
	private int destroyDelay;


	@Inject(method = "continueDestroyBlock", at = @At("HEAD"))
	private void clearDestroyDelay(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> callbackInfo) {

		if (AccurateBlockPlacement.isFastBreakingActive()) {
			this.destroyDelay = 0;
		}
	}
}
