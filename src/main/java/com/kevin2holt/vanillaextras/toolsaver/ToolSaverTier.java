package com.kevin2holt.vanillaextras.toolsaver;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

// The material an item is made of, read from its id ("diamond_pickaxe" is DIAMOND). Items with no
// material in their name, like bows and shears, are OTHER.
public enum ToolSaverTier {
	WOOD("wood", "Wood", "wooden_"),
	STONE("stone", "Stone", "stone_"),
	COPPER("copper", "Copper", "copper_"),
	IRON("iron", "Iron", "iron_"),
	GOLD("gold", "Gold", "golden_"),
	DIAMOND("diamond", "Diamond", "diamond_"),
	NETHERITE("netherite", "Netherite", "netherite_"),
	LEATHER("leather", "Leather", "leather_"),
	CHAINMAIL("chainmail", "Chainmail", "chainmail_"),
	TURTLE("turtle", "Turtle Shell", "turtle_"),
	OTHER("other", "Other (no material)", "");

	public final String key;
	public final String displayName;
	private final String idPrefix;


	ToolSaverTier(String key, String displayName, String idPrefix) {

		this.key = key;
		this.displayName = displayName;
		this.idPrefix = idPrefix;
	}


	public static ToolSaverTier of(ItemStack stack) {

		String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		for (ToolSaverTier tier : values()) {
			if (tier != OTHER && path.startsWith(tier.idPrefix)) {
				return tier;
			}
		}

		return OTHER;
	}
}
