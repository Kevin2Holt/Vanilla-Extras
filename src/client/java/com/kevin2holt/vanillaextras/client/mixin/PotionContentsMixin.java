package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Regular Numbers (effects): potion and food tooltips say "Strength 2" instead of "Strength II"
@Mixin(PotionContents.class)
public abstract class PotionContentsMixin {

	@Inject(method = "getPotionDescription", at = @At("HEAD"), cancellable = true)
	private static void useRegularNumber(Holder<MobEffect> effect, int amplifier, CallbackInfoReturnable<MutableComponent> callbackInfo) {

		if (amplifier > 0 && FeatureGate.isActive(GuiFixes.NUMERIC_EFFECT_LEVELS)) {
			MutableComponent effectName = Component.translatable(effect.value().getDescriptionId());
			callbackInfo.setReturnValue(Component.translatable("potion.withAmplifier", effectName, Component.literal(String.valueOf(amplifier + 1))));
		}
	}
}
