package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.movement.AutoRun;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;

// Auto-Run: Auto-Jump is only borrowed during a run, so it's never saved as the player's choice
@Mixin(Options.class)
public abstract class OptionsMixin {

	@WrapMethod(method = "save")
	private void saveOwnAutoJump(Operation<Void> original) {

		AutoRun.saveWithoutBorrowedOptions((Options) (Object) this, original::call);
	}
}
