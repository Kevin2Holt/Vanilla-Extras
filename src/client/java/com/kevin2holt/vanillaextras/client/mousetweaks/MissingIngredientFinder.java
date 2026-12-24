package com.kevin2holt.vanillaextras.client.mousetweaks;

import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplay;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Stands in for the recipe book's ghost slots to learn which item each grid slot wants
final class MissingIngredientFinder extends GhostSlots {
	private final Map<Slot, List<ItemStack>> choices = new LinkedHashMap<>();


	MissingIngredientFinder() {

		super(() -> 0);
	}


	Map<Slot, List<ItemStack>> getChoices() {

		return this.choices;
	}


	@Override
	protected void setInput(Slot slot, ContextMap context, SlotDisplay contents) {

		List<ItemStack> stacks = contents.resolveForStacks(context);
		if (!stacks.isEmpty()) {
			this.choices.put(slot, stacks);
		}
	}


	@Override
	protected void setResult(Slot slot, ContextMap context, SlotDisplay contents) {
	}
}
