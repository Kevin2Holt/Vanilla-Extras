package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Regular Numbers (effects): the inventory's effect list says "Speed 2" instead of "Speed II",
// including levels past 10, which vanilla leaves off
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {

	@Inject(method = "getEffectName", at = @At("HEAD"), cancellable = true)
	private void useRegularNumber(MobEffectInstance effect, CallbackInfoReturnable<Component> callbackInfo) {

		if (!FeatureGate.isActive(GuiFixes.NUMERIC_EFFECT_LEVELS)) {
			return;
		}

		MutableComponent name = effect.getEffect().value().getDisplayName().copy();
		if (effect.getAmplifier() >= 1) {
			name.append(CommonComponents.SPACE).append(String.valueOf(effect.getAmplifier() + 1));
		}
		callbackInfo.setReturnValue(name);
	}
}
