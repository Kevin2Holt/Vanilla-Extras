package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.beacon.HealingTier;
import com.kevin2holt.vanillaextras.client.beacon.BeaconScreenOptions;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// The healing button reads "Regeneration II" on a diamond beacon, like vanilla's own upgrade button
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.BeaconScreen$BeaconPowerButton")
public abstract class BeaconPowerButtonMixin {

	@Inject(method = "createEffectDescription", at = @At("RETURN"))
	private void addRegenerationLevel(Holder<MobEffect> effect, CallbackInfoReturnable<MutableComponent> callbackInfo) {

		if (MobEffects.REGENERATION.equals(effect) && BeaconScreenOptions.getHealingTier() == HealingTier.REGENERATION_II) {
			callbackInfo.getReturnValue().append(" II");
		}
	}
}
