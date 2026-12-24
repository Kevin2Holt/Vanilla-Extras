package com.kevin2holt.vanillaextras.beacon;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

// What a beacon's healing slot gives, from its base's blocks
public enum HealingTier {
	REGENERATION(MobEffects.REGENERATION, 0),// any other base
	REGENERATION_II(MobEffects.REGENERATION, 1),// all diamond, or diamond and netherite mixed
	SATURATION(MobEffects.SATURATION, 0);// all netherite

	private final Holder<MobEffect> effect;
	private final int amplifier;// 0 = level I


	HealingTier(Holder<MobEffect> effect, int amplifier) {

		this.effect = effect;
		this.amplifier = amplifier;
	}


	public Holder<MobEffect> effect() {

		return this.effect;
	}


	public int amplifier() {

		return this.amplifier;
	}
}
