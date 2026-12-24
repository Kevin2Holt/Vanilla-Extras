package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.keys.KeyboardLayout;
import com.kevin2holt.vanillaextras.client.movement.MoveInMenus;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Move in Menus: jumping with Space must not also pick up the item in the selected slot
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;


	@Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
	private void keepMovementKeysFromMenu(long handle, int action, KeyEvent event, CallbackInfo callbackInfo) {

		if (handle == this.minecraft.getWindow().handle() && MoveInMenus.shouldHideKeyFromMenu(this.minecraft, event)) {
			callbackInfo.cancel();
		}
	}


	// Alternate Keyboard Layouts: the debug keys are looked up here without going through KeyMapping
	@WrapOperation(
		method = "keyPress",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/KeyMapping;key:Lcom/mojang/blaze3d/platform/InputConstants$Key;", opcode = Opcodes.GETFIELD)
	)
	private InputConstants.Key usePhysicalKey(KeyMapping mapping, Operation<InputConstants.Key> original) {

		return KeyboardLayout.getPhysicalKey(mapping, original.call(mapping));
	}
}
