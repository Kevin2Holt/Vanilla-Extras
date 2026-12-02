package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.guifixes.LoadedArrowPayload;
import com.kevin2holt.vanillaextras.guifixes.LoadedArrowSync;
import com.mojang.serialization.MapCodec;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// GUI Fixes, Items group:
//
//     Accurate Arrow Tips		= a bow (while drawn) or loaded crossbow with a tipped or spectral
//     							  arrow uses this mod's item model, whose arrowhead layer is tinted
//     							  by the "loaded_arrow" tint source below
//     Axolotl Bucket Variants	= the bucket uses a per-color (and baby) model of this mod's
//     Map Slot Previews		= filled maps draw their picture in place of the map icon
//
// The model swaps happen in ItemModelResolverMixin; the map in GuiGraphicsExtractorMixin.
public final class ItemFixes {
	private static final Identifier LOADED_ARROW_TINT = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "loaded_arrow");
	private static final Identifier BOW_SPECIAL_ARROW_MODEL = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "bow_special_arrow");
	private static final Identifier CROSSBOW_SPECIAL_ARROW_MODEL = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "crossbow_special_arrow");
	private static final String AXOLOTL_BUCKET_MODEL_PREFIX = "axolotl_bucket/";
	private static final String BABY_SUFFIX = "_baby";
	private static final String AGE_TAG = "Age";

	private static final int SPECTRAL_TIP_COLOR = 0xFFF2CF3A;
	private static final int PLAIN_TIP_COLOR = 0xFFFFFFFF;
	private static final int MAP_SIZE = 128;
	private static final float SLOT_SIZE = 16.0F;

	private static final Int2ObjectMap<ItemStack> OTHER_PLAYERS_ARROWS = new Int2ObjectOpenHashMap<>();
	private static final Map<MapId, MapRenderState> MAP_STATES = new ConcurrentHashMap<>();


	private ItemFixes() {
	}


	public static void register() {

		ItemTintSources.ID_MAPPER.put(LOADED_ARROW_TINT, LoadedArrowTint.MAP_CODEC);

		ClientPlayNetworking.registerGlobalReceiver(LoadedArrowPayload.TYPE, (payload, context) -> {
			if (payload.arrow().isEmpty()) {
				OTHER_PLAYERS_ARROWS.remove(payload.playerEntityId());
			} else {
				OTHER_PLAYERS_ARROWS.put(payload.playerEntityId(), payload.arrow());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			OTHER_PLAYERS_ARROWS.clear();
			MAP_STATES.clear();
		});
	}


	// The model to use in place of the item's own, or the same id to keep it
	public static Identifier chooseItemModel(Identifier modelId, ItemStack stack, @Nullable LivingEntity owner) {

		if (stack.is(Items.AXOLOTL_BUCKET) && FeatureGate.isActive(GuiFixes.AXOLOTL_BUCKET_VARIANTS)) {
			Axolotl.Variant variant = stack.get(DataComponents.AXOLOTL_VARIANT);
			if (variant != null) {
				String path = AXOLOTL_BUCKET_MODEL_PREFIX + variant.getSerializedName() + (isBabyInBucket(stack) ? BABY_SUFFIX : "");
				return Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, path);
			}
		}

		if (FeatureGate.isActive(GuiFixes.ACCURATE_ARROW_TIPS)) {
			if (stack.is(Items.BOW) && LoadedArrowSync.isSpecialArrow(getBowArrow(stack, owner))) {
				return BOW_SPECIAL_ARROW_MODEL;
			}
			if (stack.is(Items.CROSSBOW) && LoadedArrowSync.isSpecialArrow(getCrossbowArrow(stack))) {
				return CROSSBOW_SPECIAL_ARROW_MODEL;
			}
		}

		return modelId;
	}


	// Returns true when it drew the map's picture in place of the item
	public static boolean drawMapPreview(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {

		if (!stack.is(Items.FILLED_MAP) || !FeatureGate.isActive(GuiFixes.MAP_SLOT_PREVIEWS)) {
			return false;
		}

		Minecraft minecraft = Minecraft.getInstance();
		MapId mapId = stack.get(DataComponents.MAP_ID);
		ClientLevel level = minecraft.level;
		if (mapId == null || level == null) {
			return false;
		}

		MapItemSavedData mapData = level.getMapData(mapId);
		if (mapData == null) {
			return false;
		}

		MapRenderState mapState = MAP_STATES.computeIfAbsent(mapId, id -> new MapRenderState());
		minecraft.getMapRenderer().extractRenderState(mapId, mapData, mapState);

		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(SLOT_SIZE / MAP_SIZE, SLOT_SIZE / MAP_SIZE);
		graphics.map(mapState);
		graphics.pose().popMatrix();
		return true;
	}



	private static boolean isBabyInBucket(ItemStack bucket) {

		CustomData entityData = bucket.get(DataComponents.BUCKET_ENTITY_DATA);
		return entityData != null && entityData.copyTag().getIntOr(AGE_TAG, 0) < 0;
	}


	private static ItemStack getBowArrow(ItemStack bow, @Nullable LivingEntity owner) {

		if (!(owner instanceof Player player) || !(bow.getItem() instanceof BowItem)) {
			return ItemStack.EMPTY;
		}

		if (player == Minecraft.getInstance().player) {
			return player.getProjectile(bow);
		}

		return OTHER_PLAYERS_ARROWS.getOrDefault(player.getId(), ItemStack.EMPTY);
	}


	private static ItemStack getCrossbowArrow(ItemStack crossbow) {

		ChargedProjectiles projectiles = crossbow.get(DataComponents.CHARGED_PROJECTILES);
		if (projectiles == null || projectiles.isEmpty()) {
			return ItemStack.EMPTY;
		}

		return projectiles.itemCopies().findFirst().orElse(ItemStack.EMPTY);
	}


	private static int getTipColor(ItemStack arrow) {

		if (arrow.is(Items.SPECTRAL_ARROW)) {
			return SPECTRAL_TIP_COLOR;
		}

		PotionContents contents = arrow.get(DataComponents.POTION_CONTENTS);
		return contents != null ? ARGB.opaque(contents.getColorOr(PLAIN_TIP_COLOR)) : PLAIN_TIP_COLOR;
	}



	// Tints the arrowhead layer with the loaded arrow's color
	public record LoadedArrowTint() implements ItemTintSource {
		public static final MapCodec<LoadedArrowTint> MAP_CODEC = MapCodec.unit(new LoadedArrowTint());


		@Override
		public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {

			ItemStack arrow = stack.is(Items.CROSSBOW) ? getCrossbowArrow(stack) : getBowArrow(stack, owner);
			return getTipColor(arrow);
		}


		@Override
		public MapCodec<LoadedArrowTint> type() {

			return MAP_CODEC;
		}
	}
}
