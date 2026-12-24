package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.beacon.BeaconEffectTiers;
import com.kevin2holt.vanillaextras.beacon.SaturationBeacon;
import com.kevin2holt.vanillaextras.client.beacon.BeaconScreenOptions;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// Builds the beacon buttons from what the server said about this beacon: its healing slot shows
// Regeneration, Regeneration II, or Saturation, whichever the base gives. They share one slot on
// the server, so any of them is always accepted.
@Mixin(BeaconScreen.class)
public abstract class BeaconScreenMixin {
	@Shadow
	private Holder<MobEffect> secondary;


	@ModifyExpressionValue(
		method = "init",
		at = @At(value = "FIELD", target = "Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;BEACON_EFFECTS:Ljava/util/List;")
	)
	private List<List<Holder<MobEffect>>> useServerBeaconEffects(List<List<Holder<MobEffect>>> localBeaconEffects) {

		return BeaconEffectTiers.buildEffectTiers(BeaconScreenOptions.getHealingTier());
	}


	// The beacon may have been set when its base gave the other healing effect; keep the slot selected
	@Inject(method = "updateButtons", at = @At("HEAD"))
	private void matchHealingChoice(CallbackInfo callbackInfo) {

		if (this.secondary != null && SaturationBeacon.isHealingSlotEffect(this.secondary)) {
			this.secondary = BeaconScreenOptions.getHealingTier().effect();
		}
	}
}
