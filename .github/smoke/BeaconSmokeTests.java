package com.kevin2holt.vanillaextras.smoke;

import com.kevin2holt.vanillaextras.beacon.HealingTier;
import com.kevin2holt.vanillaextras.beacon.SaturationBeacon;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

// CI-only checks, run on a dedicated server by .github/workflows/smoke.yml. Builds beacon bases
// out of real blocks and checks which healing-slot effect and icon the mod picks for each.
public class BeaconSmokeTests implements ModInitializer {
	private static final Logger LOGGER = LoggerFactory.getLogger("vanilla-extras-smoke");
	private static final BlockPos BEACON_POS = new BlockPos(0, 300, 0);
	private static final int FULL_LAYERS = 4;

	private int failureCount = 0;


	@Override
	public void onInitialize() {

		ServerLifecycleEvents.SERVER_STARTED.register(server -> loadMixinTargets());
		ServerLifecycleEvents.SERVER_STARTED.register(this::runAllTests);
	}



	// Loads classes players normally load first, so a broken mixin target fails here instead of in game
	private void loadMixinTargets() {

		String[] targetClassNames = {
			"net.minecraft.world.inventory.BeaconMenu",
			"net.minecraft.server.network.ServerGamePacketListenerImpl"
		};

		for (String targetClassName : targetClassNames) {
			try {
				Class.forName(targetClassName);
				report("loaded " + targetClassName, true, "", "");
			} catch (ClassNotFoundException | LinkageError exception) {
				report("loaded " + targetClassName, false, "class loads", exception.toString());
			}
		}
	}


	private void runAllTests(MinecraftServer server) {

		ServerLevel level = server.overworld();
		level.getChunk(0, 0);

		// Every base, with either healing effect stored
		expectTier(level, "netherite", Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK, HealingTier.SATURATION);
		expectTier(level, "diamond", Blocks.DIAMOND_BLOCK, Blocks.DIAMOND_BLOCK, HealingTier.REGENERATION_II);
		expectTier(level, "diamond and netherite", Blocks.DIAMOND_BLOCK, Blocks.NETHERITE_BLOCK, HealingTier.REGENERATION_II);
		expectTier(level, "iron", Blocks.IRON_BLOCK, Blocks.IRON_BLOCK, HealingTier.REGENERATION);
		expectTier(level, "netherite and iron", Blocks.NETHERITE_BLOCK, Blocks.IRON_BLOCK, HealingTier.REGENERATION);

		// One corner of a netherite base swapped, then swapped back
		BlockPos cornerPos = BEACON_POS.offset(4, -4, 4);
		buildBase(level, FULL_LAYERS, Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK);
		expectEffect(level, "netherite base, Speed secondary untouched", MobEffects.SPEED, FULL_LAYERS, MobEffects.SPEED);
		level.setBlock(cornerPos, Blocks.DIAMOND_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		expectIcon(level, "one diamond block shows Regeneration II", FULL_LAYERS, HealingTier.REGENERATION_II);
		expectEffect(level, "one diamond block, Saturation stored", MobEffects.SATURATION, FULL_LAYERS, MobEffects.REGENERATION);
		level.setBlock(cornerPos, Blocks.IRON_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		expectIcon(level, "one iron block shows Regeneration", FULL_LAYERS, HealingTier.REGENERATION);
		level.setBlock(cornerPos, Blocks.NETHERITE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
		expectEffect(level, "swapped back to netherite", MobEffects.SATURATION, FULL_LAYERS, MobEffects.SATURATION);

		// Unfinished netherite bases: the icon switches, but the effect never becomes Saturation
		for (int layerCount = 1; layerCount < FULL_LAYERS; layerCount++) {
			clearBase(level);
			buildBase(level, layerCount, Blocks.NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK);
			expectIcon(level, layerCount + "-layer netherite base shows Saturation", layerCount, HealingTier.SATURATION);
			expectEffect(level, layerCount + "-layer netherite base, Saturation stored", MobEffects.SATURATION, layerCount, MobEffects.REGENERATION);
		}

		// No base at all
		clearBase(level);
		expectIcon(level, "no base shows Regeneration", 0, HealingTier.REGENERATION);

		runReselectionTests();

		LOGGER.info(this.failureCount == 0 ? "SMOKE DONE all passed" : "SMOKE DONE with " + this.failureCount + " failure(s)");
		server.halt(false);
	}



	// A beacon set to Speed + Regeneration whose base then shrank below 4 layers
	private void runReselectionTests() {

		BeaconMenu shrunkBeaconMenu = makeBeaconMenu(2, MobEffects.SPEED, MobEffects.REGENERATION);
		boolean isAccepted = shrunkBeaconMenu.updateEffects(Optional.of(MobEffects.HASTE), Optional.of(MobEffects.REGENERATION));
		report("shrunk base: new primary with stale secondary accepted", isAccepted, "true", String.valueOf(isAccepted));
		report("shrunk base: primary set to Haste", MobEffects.HASTE.equals(shrunkBeaconMenu.getPrimaryEffect()), "haste", String.valueOf(shrunkBeaconMenu.getPrimaryEffect()));
		report("shrunk base: stale secondary cleared", shrunkBeaconMenu.getSecondaryEffect() == null, "none", String.valueOf(shrunkBeaconMenu.getSecondaryEffect()));
		report("shrunk base: payment taken", !shrunkBeaconMenu.hasPayment(), "taken", "still in slot");

		BeaconMenu tooHighMenu = makeBeaconMenu(2, MobEffects.SPEED, null);
		boolean isTooHighAccepted = tooHighMenu.updateEffects(Optional.of(MobEffects.STRENGTH), Optional.empty());
		report("shrunk base: tier-3 primary still rejected", !isTooHighAccepted, "false", String.valueOf(isTooHighAccepted));

		BeaconMenu fullBeaconMenu = makeBeaconMenu(4, MobEffects.SPEED, null);
		boolean isFullAccepted = fullBeaconMenu.updateEffects(Optional.of(MobEffects.SPEED), Optional.of(MobEffects.SATURATION));
		report("full base: Saturation secondary accepted and kept", isFullAccepted && MobEffects.SATURATION.equals(fullBeaconMenu.getSecondaryEffect()), "saturation", String.valueOf(fullBeaconMenu.getSecondaryEffect()));
	}


	private static BeaconMenu makeBeaconMenu(int levels, Holder<MobEffect> primary, Holder<MobEffect> secondary) {

		SimpleContainerData beaconData = new SimpleContainerData(3);
		beaconData.set(0, levels);
		beaconData.set(1, BeaconMenu.encodeEffect(primary));
		beaconData.set(2, BeaconMenu.encodeEffect(secondary));

		BeaconMenu menu = new BeaconMenu(0, new SimpleContainer(41), beaconData, ContainerLevelAccess.NULL);
		menu.getSlot(0).set(new ItemStack(Items.DIAMOND));
		return menu;
	}


	private static void buildBase(ServerLevel level, int layerCount, Block evenLayerBlock, Block oddLayerBlock) {

		for (int layer = 1; layer <= layerCount; layer++) {
			Block layerBlock = layer % 2 == 0 ? evenLayerBlock : oddLayerBlock;
			fillLayer(level, layer, layerBlock);
		}
	}


	private static void clearBase(ServerLevel level) {

		for (int layer = 1; layer <= FULL_LAYERS; layer++) {
			fillLayer(level, layer, Blocks.AIR);
		}
	}


	private static void fillLayer(ServerLevel level, int layer, Block block) {

		for (int x = -layer; x <= layer; x++) {
			for (int z = -layer; z <= layer; z++) {
				level.setBlock(BEACON_POS.offset(x, -layer, z), block.defaultBlockState(), Block.UPDATE_ALL);
			}
		}
	}


	private void expectEffect(ServerLevel level, String caseName, Holder<MobEffect> storedSecondary, int levels, Holder<MobEffect> expectedEffect) {

		Holder<MobEffect> actualEffect = SaturationBeacon.resolveSecondaryEffect(storedSecondary, level, BEACON_POS, levels);
		report(caseName, expectedEffect.equals(actualEffect), expectedEffect.getRegisteredName(), actualEffect == null ? "none" : actualEffect.getRegisteredName());
	}


	private void expectIcon(ServerLevel level, String caseName, int levels, HealingTier expectedTier) {

		HealingTier shownTier = SaturationBeacon.findShownTier(level, BEACON_POS, levels);
		report(caseName, shownTier == expectedTier, expectedTier.name(), shownTier.name());
	}


	// Checks the icon, the live tier, and the effect for both stored choices on one full base
	private void expectTier(ServerLevel level, String baseName, Block evenLayerBlock, Block oddLayerBlock, HealingTier expectedTier) {

		buildBase(level, FULL_LAYERS, evenLayerBlock, oddLayerBlock);
		expectIcon(level, baseName + " base icon", FULL_LAYERS, expectedTier);
		HealingTier actualTier = SaturationBeacon.findHealingTier(level, BEACON_POS, FULL_LAYERS);
		report(baseName + " base tier", actualTier == expectedTier, expectedTier.name(), actualTier.name());
		expectEffect(level, baseName + " base, Regeneration stored", MobEffects.REGENERATION, FULL_LAYERS, expectedTier.effect());
		expectEffect(level, baseName + " base, Saturation stored", MobEffects.SATURATION, FULL_LAYERS, expectedTier.effect());
	}


	private void report(String caseName, boolean isPassed, String expected, String actual) {

		if (isPassed) {
			LOGGER.info("SMOKE PASS {}", caseName);
			return;
		}

		this.failureCount++;
		LOGGER.error("SMOKE FAIL {} (expected {}, got {})", caseName, expected, actual);
	}
}
