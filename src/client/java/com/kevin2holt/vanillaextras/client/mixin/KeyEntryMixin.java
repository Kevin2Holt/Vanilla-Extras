package com.kevin2holt.vanillaextras.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// Alternate Keyboard Layouts: vanilla never warns about two defaults on one key, since it knows its
// own are fine. A layout can put two different defaults on one key (its E on forward's key, say).
@Mixin(targets = "net.minecraft.client.gui.screens.options.controls.KeyBindsList$KeyEntry")
public abstract class KeyEntryMixin {
	private static final int OTHER_KEY_CHECK = 1;// the first isDefault call is for the reset button

	@Shadow
	@Final
	private KeyMapping key;


	@WrapOperation(
		method = "refreshEntry",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDefault()Z", ordinal = OTHER_KEY_CHECK)
	)
	private boolean warnAboutLayoutConflict(KeyMapping otherKey, Operation<Boolean> original) {

		return original.call(otherKey) && (!this.key.isDefault() || otherKey.getDefaultKey().equals(this.key.getDefaultKey()));
	}
}
