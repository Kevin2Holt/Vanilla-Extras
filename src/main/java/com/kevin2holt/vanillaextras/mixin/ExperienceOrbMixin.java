package com.kevin2holt.vanillaextras.mixin;

import com.kevin2holt.vanillaextras.toolsaver.ToolSaver;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Tool Saver: Mending still repairs saved items, which is how they leave the saved state
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

	@Inject(method = "repairPlayerItems", at = @At("HEAD"))
	private void showSavedItemsToMending(ServerPlayer player, int amount, CallbackInfoReturnable<Integer> cir) {

		ToolSaver.setBypassed(true);
	}


	@Inject(method = "repairPlayerItems", at = @At("RETURN"))
	private void hideSavedItemsAgain(ServerPlayer player, int amount, CallbackInfoReturnable<Integer> cir) {

		ToolSaver.setBypassed(false);
	}
}
