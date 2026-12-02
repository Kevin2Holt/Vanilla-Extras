package com.kevin2holt.vanillaextras.client.placement;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

// Holding right-click with a block places it the moment the crosshair reaches a new spot,
// instead of waiting out vanilla's 4-tick repeat delay, so sweeping along a floor or wall
// doesn't skip blocks. Aiming at a block placed during the same hold keeps the vanilla delay;
// otherwise every new block would instantly get another placed on it, stacking toward you.
//
// Fast Block Breaking (off by default, own toggle key) removes the pause between breaking blocks.
public final class AccurateBlockPlacement {
	private static final Set<BlockPos> PLACED_THIS_HOLD = new HashSet<>();

	private static BlockPos lastTargetPos;
	private static Direction lastTargetFace;


	private AccurateBlockPlacement() {
	}


	public static void register() {

		ClientTickEvents.END_CLIENT_TICK.register(AccurateBlockPlacement::onClientTick);

		SettingsMenu.registerPage(ModFeatures.ACCURATE_BLOCK_PLACEMENT, page -> {
			page.addSubFeatureToggle(ModFeatures.FAST_BLOCK_BREAKING,
				Component.literal("Removes the short pause between breaking one block and starting the next. The \"Toggle Fast Block Breaking\" key (unbound by default) flips this. Some servers' anticheat flags it."));
		});
	}


	// True when the repeat delay should be skipped this tick
	public static boolean shouldSkipUseDelay(Minecraft client) {

		if (!FeatureGate.isActive(ModFeatures.ACCURATE_BLOCK_PLACEMENT) || client.player == null || !client.options.keyUse.isDown()) {
			return false;
		}

		HitResult hitResult = client.hitResult;
		if (!(hitResult instanceof BlockHitResult blockHit) || hitResult.getType() != HitResult.Type.BLOCK || !isHoldingBlock(client)) {
			return false;
		}

		if (PLACED_THIS_HOLD.contains(blockHit.getBlockPos())) {
			return false;
		}

		return !Objects.equals(blockHit.getBlockPos(), lastTargetPos) || blockHit.getDirection() != lastTargetFace;
	}


	// Called as vanilla starts a use, to remember where it aimed
	public static void onUseStarted(Minecraft client) {

		if (client.hitResult instanceof BlockHitResult blockHit && client.hitResult.getType() == HitResult.Type.BLOCK) {
			lastTargetPos = blockHit.getBlockPos();
			lastTargetFace = blockHit.getDirection();
			if (isHoldingBlock(client)) {
				PLACED_THIS_HOLD.add(blockHit.getBlockPos().relative(blockHit.getDirection()));
			}
		} else {
			lastTargetPos = null;
			lastTargetFace = null;
		}
	}


	public static boolean isFastBreakingActive() {

		return FeatureGate.isActive(ModFeatures.FAST_BLOCK_BREAKING);
	}



	private static void onClientTick(Minecraft client) {

		while (ModKeys.TOGGLE_FAST_BREAKING.consumeClick()) {
			boolean isOn = !ModFeatures.FAST_BLOCK_BREAKING.toggle().get();
			ModFeatures.FAST_BLOCK_BREAKING.toggle().set(isOn);
			if (client.player != null) {
				client.player.sendOverlayMessage(Component.literal("Fast Block Breaking: " + (isOn ? "ON" : "OFF")));
			}
		}

		if (!client.options.keyUse.isDown()) {
			lastTargetPos = null;
			lastTargetFace = null;
			PLACED_THIS_HOLD.clear();
		}
	}


	private static boolean isHoldingBlock(Minecraft client) {

		for (InteractionHand hand : InteractionHand.values()) {
			if (client.player.getItemInHand(hand).getItem() instanceof BlockItem) {
				return true;
			}
		}

		return false;
	}
}
