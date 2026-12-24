package com.kevin2holt.vanillaextras.beacon;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

import java.util.List;

// Builds the beacon screen's effect list (one inner list per pyramid tier, matching
// BeaconBlockEntity.BEACON_EFFECTS). Tier 4 only lists the extra secondary effects; vanilla adds
// the "primary II" upgrade on its own. The healing slot shows whatever this beacon's base gives.
public final class BeaconEffectTiers {

	private BeaconEffectTiers() {
	}


	public static List<List<Holder<MobEffect>>> buildEffectTiers(HealingTier healingTier) {

		return List.of(
			List.of(MobEffects.SPEED, MobEffects.HASTE),
			List.of(MobEffects.RESISTANCE, MobEffects.JUMP_BOOST),
			List.of(MobEffects.STRENGTH),
			List.of(healingTier.effect())
		);
	}
}
