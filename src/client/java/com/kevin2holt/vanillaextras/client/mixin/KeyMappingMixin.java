package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.keys.KeyboardLayout;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Alternate Keyboard Layouts: everything that compares a binding with a real key, or shows it,
// goes by the key's place on this layout. The stored value, and what's saved, stay as they are.
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

	@WrapOperation(
		method = {
			"matches(Lnet/minecraft/client/input/KeyEvent;)Z",
			"matches(Lcom/mojang/blaze3d/platform/InputConstants$Key;)Z",
			"same",
			"getTranslatedKeyMessage",
			"setAll",
			"resetMapping"
		},
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/KeyMapping;key:Lcom/mojang/blaze3d/platform/InputConstants$Key;", opcode = Opcodes.GETFIELD)
	)
	private static InputConstants.Key usePhysicalKey(KeyMapping mapping, Operation<InputConstants.Key> original) {

		return KeyboardLayout.getPhysicalKey(mapping, original.call(mapping));
	}
}
