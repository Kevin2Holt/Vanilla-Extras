package com.kevin2holt.vanillaextras.client.placement;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Holding right-click with a block fills every spot the crosshair crosses, instead of waiting out
// vanilla's 4-tick repeat delay and only looking once per tick:
//
//     Each tick, the crosshair's path since the last tick is traced in small steps, and a block goes
//     on every spot along it, so even a fast sweep leaves no gaps.
//     The trace looks through blocks placed during the same hold. Otherwise every new block would
//     instantly get another one placed on it, stacking toward you.
//     Building off a just-placed block keeps the vanilla delay, unless you've moved a block's length
//     the same way since placing it (bridging or pillaring).
//
// Fast Block Breaking (off by default, own toggle key) removes the pause between breaking blocks.
public final class AccurateBlockPlacement {
	private static final float TRACE_STEP_DEG = 1;
	private static final int TRACE_STEPS_MAX = 180;
	private static final double LINE_BUILD_DISTANCE = 0.8;// blocks moved before building off a placed block at once

	// Blocks placed since right-click was pressed
	private static final Map<BlockPos, Placement> PLACED_THIS_HOLD = new HashMap<>();

	private static Aim lastAim;// null unless right-click was already held last tick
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


	// Runs at the start of each tick's key handling. useItem makes vanilla use the held item on
	// client.hitResult.
	public static void placeAlongAimPath(Minecraft client, Runnable useItem) {

		LocalPlayer player = client.player;
		if (!FeatureGate.isActive(ModFeatures.ACCURATE_BLOCK_PLACEMENT) || player == null || player.isSpectator() || player.isUsingItem()
			|| client.gui.screen() != null || !client.options.keyUse.isDown() || !isHoldingBlock(client)) {
			lastAim = null;
			return;
		}

		Aim aim = Aim.of(player);
		List<BlockHitResult> targets = lastAim == null ? List.of() : findNewTargets(player, lastAim, aim);
		lastAim = aim;

		HitResult currentHit = client.hitResult;
		if (targets.isEmpty() && currentHit instanceof BlockHitResult blockHit && isLineBuilding(player, blockHit)) {
			targets = List.of(blockHit);
		}

		for (BlockHitResult target : targets) {
			if (client.gui.screen() != null || !isHoldingBlock(client)) {
				break;
			}
			client.hitResult = target;
			useItem.run();
		}
		client.hitResult = currentHit;
	}


	// Wraps every use vanilla starts, to remember where it aimed and what it placed
	public static void trackUse(Minecraft client, Runnable useItem) {

		if (!(client.hitResult instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK || client.level == null || client.player == null) {
			lastTargetPos = null;
			lastTargetFace = null;
			useItem.run();
			return;
		}

		lastTargetPos = blockHit.getBlockPos();
		lastTargetFace = blockHit.getDirection();

		BlockPos placedPos = getPlacementPos(client.level, blockHit);
		BlockState stateBefore = client.level.getBlockState(placedPos);
		useItem.run();

		// Only blocks that really appeared count, so a failed placement can be tried again
		if (client.level != null && client.player != null && client.level.getBlockState(placedPos) != stateBefore) {
			PLACED_THIS_HOLD.put(placedPos.immutable(), new Placement(lastTargetFace, client.player.position()));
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
			lastAim = null;
			lastTargetPos = null;
			lastTargetFace = null;
			PLACED_THIS_HOLD.clear();
		}
	}


	// Every spot between the two aims that still needs a block, in the order they were crossed
	private static List<BlockHitResult> findNewTargets(LocalPlayer player, Aim from, Aim to) {

		float turnedDegrees = Math.max(Math.abs(to.yaw() - from.yaw()), Math.abs(to.pitch() - from.pitch()));
		int steps = Math.clamp((int) Math.ceil(turnedDegrees / TRACE_STEP_DEG), 1, TRACE_STEPS_MAX);

		Map<BlockPos, BlockHitResult> targetByPlacementPos = new LinkedHashMap<>();
		for (int step = 1; step <= steps; step++) {
			BlockHitResult hit = traceAim(player, from.interpolate(to, (float) step / steps));
			if (isNewTarget(player.level(), hit)) {
				targetByPlacementPos.putIfAbsent(getPlacementPos(player.level(), hit), hit);
			}
		}

		return List.copyOf(targetByPlacementPos.values());
	}


	private static BlockHitResult traceAim(LocalPlayer player, Aim aim) {

		Vec3 end = aim.eyePosition().add(Vec3.directionFromRotation(aim.pitch(), aim.yaw()).scale(player.blockInteractionRange()));
		return player.level().clip(new BeforeHoldClipContext(aim.eyePosition(), end, player));
	}


	private static boolean isNewTarget(Level level, BlockHitResult hit) {

		if (hit.getType() != HitResult.Type.BLOCK || (hit.getBlockPos().equals(lastTargetPos) && hit.getDirection() == lastTargetFace)) {
			return false;
		}

		// Sweeping across a chest or furnace shouldn't open it
		if (level.getBlockState(hit.getBlockPos()).getMenuProvider(level, hit.getBlockPos()) != null) {
			return false;
		}

		return level.getBlockState(getPlacementPos(level, hit)).canBeReplaced();
	}


	// Tall grass, snow layers, and similar are replaced in place; anything else gets a block on the clicked face
	private static BlockPos getPlacementPos(Level level, BlockHitResult hit) {

		boolean isReplaced = level.getBlockState(hit.getBlockPos()).canBeReplaced();
		return isReplaced ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
	}


	// Aiming at the far side of a just-placed block after moving along with the line being built
	private static boolean isLineBuilding(LocalPlayer player, BlockHitResult hit) {

		Placement placement = PLACED_THIS_HOLD.get(hit.getBlockPos());
		if (placement == null || hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != placement.face()) {
			return false;
		}

		Vec3 moved = player.position().subtract(placement.playerPosition());
		return moved.dot(Vec3.atLowerCornerOf(placement.face().getUnitVec3i())) >= LINE_BUILD_DISTANCE;
	}


	private static boolean isHoldingBlock(Minecraft client) {

		for (InteractionHand hand : InteractionHand.values()) {
			if (client.player.getItemInHand(hand).getItem() instanceof BlockItem) {
				return true;
			}
		}

		return false;
	}



	private record Placement(Direction face, Vec3 playerPosition) {
	}



	private record Aim(Vec3 eyePosition, float yaw, float pitch) {

		static Aim of(LocalPlayer player) {

			return new Aim(player.getEyePosition(), player.getYRot(), player.getXRot());
		}


		Aim interpolate(Aim other, float progress) {

			return new Aim(
				this.eyePosition.lerp(other.eyePosition, progress),
				Mth.lerp(progress, this.yaw, other.yaw),
				Mth.lerp(progress, this.pitch, other.pitch)
			);
		}
	}



	// Sees the world as it was when right-click was pressed, without the blocks placed since
	private static final class BeforeHoldClipContext extends ClipContext {

		private BeforeHoldClipContext(Vec3 from, Vec3 to, LocalPlayer player) {

			super(from, to, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
		}


		@Override
		public VoxelShape getBlockShape(BlockState blockState, BlockGetter level, BlockPos pos) {

			return PLACED_THIS_HOLD.containsKey(pos) ? Shapes.empty() : super.getBlockShape(blockState, level, pos);
		}
	}
}
