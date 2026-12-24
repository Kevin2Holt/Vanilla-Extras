package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.keys.KeyboardLayout;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Alternate Keyboard Layouts: a picked key is stored so that the same key does it afterward
@Mixin(KeyBindsScreen.class)
public abstract class KeyBindsScreenMixin {

	@WrapOperation(
		method = "keyPressed",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;setKey(Lcom/mojang/blaze3d/platform/InputConstants$Key;)V")
	)
	private void storePressedKey(KeyMapping mapping, InputConstants.Key pressedKey, Operation<Void> original) {

		original.call(mapping, KeyboardLayout.getStoredKey(mapping, pressedKey));
	}
}
