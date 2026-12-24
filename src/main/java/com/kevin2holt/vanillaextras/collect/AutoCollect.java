package com.kevin2holt.vanillaextras.collect;

import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.inventory.CarriedItemSearch;
import com.kevin2holt.vanillaextras.network.PlayerOptions;
import com.kevin2holt.vanillaextras.shulker.QuickContainerAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

// Auto-Collect: picked-up items go straight into a matching shulker box in the player's
// inventory, before vanilla puts the rest in loose slots. Boxes are tried in this order:
//
//     1. Boxes named "Collect" or "Auto-Collect" (any name starting that way)
//     2. Boxes named like auto-refill boxes ("Refill", "Auto-Refill")
//     3. Unnamed boxes holding exactly one item type
//
// A named box (1 or 2) takes any item type it already holds; an empty named box takes nothing.
// Only boxes in the player's own inventory count: never bundles or the ender chest.
// Server side only, and only for players whose modded client turned it on.
public final class AutoCollect {
	private static final int MAIN_INVENTORY_END_SLOT = 36;// exclusive

	private static final List<String> COLLECT_NAME_PREFIXES = List.of("collect", "autocollect");
	private static final Pattern NAME_SEPARATORS = Pattern.compile("[\\s_\\-]+");

	// Box priority ranks, lowest first
	private static final int RANK_COLLECT_NAME = 0;
	private static final int RANK_REFILL_NAME = 1;
	private static final int RANK_SINGLE_TYPE = 2;
	private static final int RANK_NONE = -1;


	private AutoCollect() {
	}


	public static boolean isActiveFor(ServerPlayer player) {

		return ModFeatures.AUTO_COLLECT.isEnabled() && PlayerOptions.isFeatureOn(player, ModFeatures.AUTO_COLLECT);
	}


	// Moves as much of `stack` into the player's collect boxes as fits (shrinking it); returns how many moved
	public static int collect(ServerPlayer player, ItemStack stack) {

		if (stack.isEmpty() || !stack.getItem().canFitInsideContainerItems()) {
			return 0;
		}

		int startCount = stack.getCount();
		for (ItemStack box : getMatchingBoxes(player.getInventory(), stack.getItem())) {
			QuickContainerAccess.insertIntoShulker(box, stack);
			if (stack.isEmpty()) {
				break;
			}
		}

		int moved = startCount - stack.getCount();
		if (moved > 0 && player.containerMenu != null) {
			player.containerMenu.slotsChanged(player.getInventory());
		}

		return moved;
	}


	// True for names starting with "Collect" or "Auto-Collect", matched like auto-refill names
	public static boolean isCollectName(Component customName) {

		if (customName == null) {
			return false;
		}

		String normalizedName = NAME_SEPARATORS.matcher(customName.getString().toLowerCase(Locale.ROOT)).replaceAll("");
		return COLLECT_NAME_PREFIXES.stream().anyMatch(normalizedName::startsWith);
	}



	// Boxes that accept this item, best first; inventory order breaks ties
	private static List<ItemStack> getMatchingBoxes(Inventory inventory, Item item) {

		List<List<ItemStack>> boxesByRank = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());

		List<ItemStack> carried = new ArrayList<>();
		for (int slot = 0; slot < MAIN_INVENTORY_END_SLOT; slot++) {
			carried.add(inventory.getItem(slot));
		}
		carried.add(inventory.getItem(Inventory.SLOT_OFFHAND));

		for (ItemStack box : carried) {
			if (box.getCount() != 1 || !CarriedItemSearch.isShulkerBox(box)) {
				continue;
			}

			int rank = getRank(box, item);
			if (rank != RANK_NONE) {
				boxesByRank.get(rank).add(box);
			}
		}

		List<ItemStack> boxes = new ArrayList<>();
		boxesByRank.forEach(boxes::addAll);
		return boxes;
	}


	private static int getRank(ItemStack box, Item item) {

		List<Item> storedTypes = box.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
			.nonEmptyItemCopyStream()
			.map(ItemStack::getItem)
			.distinct()
			.toList();
		if (!storedTypes.contains(item)) {
			return RANK_NONE;
		}

		Component customName = box.get(DataComponents.CUSTOM_NAME);
		if (isCollectName(customName)) {
			return RANK_COLLECT_NAME;
		}
		if (CarriedItemSearch.isRefillName(customName)) {
			return RANK_REFILL_NAME;
		}
		if (customName == null && storedTypes.size() == 1) {
			return RANK_SINGLE_TYPE;
		}

		return RANK_NONE;
	}
}
