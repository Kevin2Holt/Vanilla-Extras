package com.kevin2holt.vanillaextras.beacon;

import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.network.BeaconOptionsPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

// Saturation and Regeneration share the beacon's tier-4 "healing" secondary slot. Which one a
// beacon gives is decided live from its base each time effects apply: a full 4-layer base of only
// netherite blocks gives Saturation, one of diamond blocks (or diamond and netherite mixed) gives
// Regeneration II, and anything else gives vanilla's Regeneration.
// Either effect can be stored as the choice (vanilla clients only ever send Regeneration).
public final class SaturationBeacon {
	private static final int SECONDARY_LAYERS_REQUIRED = 4;// vanilla only gives a secondary effect at 4 layers


	private SaturationBeacon() {
	}


	public static void register() {

		PayloadTypeRegistry.clientboundPlay().register(BeaconOptionsPayload.TYPE, BeaconOptionsPayload.STREAM_CODEC);
	}


	public static boolean isSaturation(Holder<MobEffect> effect) {

		return MobEffects.SATURATION.equals(effect);
	}


	public static boolean isHealingSlotEffect(Holder<MobEffect> effect) {

		return MobEffects.REGENERATION.equals(effect) || MobEffects.SATURATION.equals(effect);
	}


	// What the healing slot gives right now
	public static HealingTier findHealingTier(Level level, BlockPos beaconPos, int levels) {

		return levels >= SECONDARY_LAYERS_REQUIRED ? findBaseTier(level, beaconPos, SECONDARY_LAYERS_REQUIRED) : HealingTier.REGENERATION;
	}


	// The effect to apply for a stored secondary choice; choices other than healing stay as they are
	public static Holder<MobEffect> resolveSecondaryEffect(Holder<MobEffect> storedSecondary, Level level, BlockPos beaconPos, int levels) {

		boolean isHealing = storedSecondary != null && isHealingSlotEffect(storedSecondary);
		return isHealing ? findHealingTier(level, beaconPos, levels).effect() : storedSecondary;
	}


	// What the beacon screen shows in the healing slot: what the finished layers would give once
	// all four are done
	public static HealingTier findShownTier(Level level, BlockPos beaconPos, int levels) {

		return levels >= 1 ? findBaseTier(level, beaconPos, levels) : HealingTier.REGENERATION;
	}


	// Checks every block of the given number of layers (3x3, 5x5, 7x7, 9x9 going down)
	private static HealingTier findBaseTier(Level level, BlockPos beaconPos, int layerCount) {

		if (!ModFeatures.SATURATION_BEACON.isEnabled()) {
			return HealingTier.REGENERATION;
		}

		boolean isAllNetherite = true;
		for (int layer = 1; layer <= layerCount; layer++) {
			int layerY = beaconPos.getY() - layer;
			if (layerY < level.getMinY()) {
				return HealingTier.REGENERATION;
			}

			for (int x = beaconPos.getX() - layer; x <= beaconPos.getX() + layer; x++) {
				for (int z = beaconPos.getZ() - layer; z <= beaconPos.getZ() + layer; z++) {
					BlockState state = level.getBlockState(new BlockPos(x, layerY, z));
					if (!state.is(Blocks.NETHERITE_BLOCK)) {
						isAllNetherite = false;
						if (!state.is(Blocks.DIAMOND_BLOCK)) {
							return HealingTier.REGENERATION;
						}
					}
				}
			}
		}

		return isAllNetherite ? HealingTier.SATURATION : HealingTier.REGENERATION_II;
	}


	// Tells a modded client which healing-slot icon to show; sent just before the beacon screen opens
	public static void sendBeaconOptions(ServerPlayer player, Level level, BlockPos beaconPos, int levels) {

		// Vanilla clients have not registered the channel, so they are skipped here
		if (!ServerPlayNetworking.canSend(player, BeaconOptionsPayload.TYPE)) {
			return;
		}

		ServerPlayNetworking.send(player, new BeaconOptionsPayload(findShownTier(level, beaconPos, levels)));
	}
}
