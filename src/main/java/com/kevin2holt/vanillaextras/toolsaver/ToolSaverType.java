package com.kevin2holt.vanillaextras.toolsaver;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

import java.util.function.Predicate;

// What kind of damageable item a stack is. Checked in order, so ELYTRA wins over CHESTPLATE.
public enum ToolSaverType {
	PICKAXE("pickaxe", "Pickaxes", stack -> stack.is(ItemTags.PICKAXES)),
	AXE("axe", "Axes", stack -> stack.is(ItemTags.AXES)),
	SHOVEL("shovel", "Shovels", stack -> stack.is(ItemTags.SHOVELS)),
	HOE("hoe", "Hoes", stack -> stack.is(ItemTags.HOES)),
	SWORD("sword", "Swords", stack -> stack.is(ItemTags.SWORDS)),
	SPEAR("spear", "Spears", stack -> stack.is(ItemTags.SPEARS)),
	MACE("mace", "Maces", stack -> stack.is(Items.MACE)),
	TRIDENT("trident", "Tridents", stack -> stack.is(Items.TRIDENT)),
	BOW("bow", "Bows", stack -> stack.is(Items.BOW)),
	CROSSBOW("crossbow", "Crossbows", stack -> stack.is(Items.CROSSBOW)),
	SHEARS("shears", "Shears", stack -> stack.is(Items.SHEARS)),
	FISHING_ROD("fishingRod", "Fishing Rods and Sticks", stack -> stack.is(Items.FISHING_ROD) || stack.is(Items.CARROT_ON_A_STICK) || stack.is(Items.WARPED_FUNGUS_ON_A_STICK)),
	FLINT_AND_STEEL("flintAndSteel", "Flint and Steel", stack -> stack.is(Items.FLINT_AND_STEEL)),
	SHIELD("shield", "Shields", stack -> stack.is(Items.SHIELD)),
	BRUSH("brush", "Brushes", stack -> stack.is(Items.BRUSH)),
	ELYTRA("elytra", "Elytra", stack -> stack.is(Items.ELYTRA)),
	HELMET("helmet", "Helmets", stack -> isWornIn(stack, EquipmentSlot.HEAD)),
	CHESTPLATE("chestplate", "Chestplates", stack -> isWornIn(stack, EquipmentSlot.CHEST)),
	LEGGINGS("leggings", "Leggings", stack -> isWornIn(stack, EquipmentSlot.LEGS)),
	BOOTS("boots", "Boots", stack -> isWornIn(stack, EquipmentSlot.FEET)),
	OTHER("other", "Everything else", stack -> true);

	public final String key;
	public final String displayName;
	private final Predicate<ItemStack> matcher;


	ToolSaverType(String key, String displayName, Predicate<ItemStack> matcher) {

		this.key = key;
		this.displayName = displayName;
		this.matcher = matcher;
	}


	public static ToolSaverType of(ItemStack stack) {

		for (ToolSaverType type : values()) {
			if (type.matcher.test(stack)) {
				return type;
			}
		}

		return OTHER;
	}


	private static boolean isWornIn(ItemStack stack, EquipmentSlot slot) {

		Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
		return equippable != null && equippable.slot() == slot;
	}
}
