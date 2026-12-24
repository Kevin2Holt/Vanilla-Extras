package com.kevin2holt.vanillaextras.client.mousetweaks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

import java.util.ArrayList;
import java.util.List;

// Crafts from a recipe-book click: one onto the cursor, or a whole stack into the inventory.
//
// Only the server knows the real result, so each round asks it to fill the grid, waits for the
// result to show up, then clicks the result once per craft. The clicks are sent together, without
// waiting for each answer, so crafting a stack takes as long as crafting one.
final class RecipeCraftingJob {
	private static final int LEFT_CLICK = 0;// the button number a slot click sends
	private static final int OUTSIDE_SLOT = AbstractContainerMenu.SLOT_CLICKED_OUTSIDE;
	private static final int ANSWER_TIMEOUT_TICKS = 60;// longer than any playable ping
	private static final int UNKNOWN_COUNT = -1;

	private final AbstractContainerScreen<?> screen;
	private final ContainerScreenAccess access;
	private final AbstractCraftingMenu menu;
	private final RecipeBookAccess recipeBook;
	private final RecipeCollection collection;
	private final RecipeDisplayId recipe;
	private final boolean isWholeStack;

	private Phase phase = Phase.PLACING;
	private int remainingCrafts = UNKNOWN_COUNT;// worked out once the result is known
	private int expectedCarriedCount;
	private Slot lastFilledSlot;
	private int waitedTicks;


	private enum Phase {
		PLACING,// waiting for the server to fill the grid
		COLLECTING,// waiting for the crafted stack to show up on the cursor
		SETTLING,// waiting for the server's word on what's left before the next round
		DONE
	}


	private RecipeCraftingJob(AbstractContainerScreen<?> screen, AbstractCraftingMenu menu, RecipeBookAccess recipeBook, RecipeCollection collection, RecipeDisplayId recipe, boolean isWholeStack) {

		this.screen = screen;
		this.access = (ContainerScreenAccess) screen;
		this.menu = menu;
		this.recipeBook = recipeBook;
		this.collection = collection;
		this.recipe = recipe;
		this.isWholeStack = isWholeStack;
	}


	// Null when the cursor's items leave no way to craft
	static RecipeCraftingJob start(AbstractContainerScreen<?> screen, AbstractCraftingMenu menu, RecipeBookAccess recipeBook, RecipeCollection collection, RecipeDisplayId recipe, boolean isWholeStack) {

		RecipeCraftingJob job = new RecipeCraftingJob(screen, menu, recipeBook, collection, recipe, isWholeStack);
		if (isWholeStack) {
			// The stack is built up on the cursor, so anything already there goes away first
			job.storeCarried();
			if (!menu.getCarried().isEmpty()) {
				return null;
			}
		}

		job.requestIngredients();
		return job;
	}


	// Returns false once there's nothing left to do
	boolean tick() {

		if (Minecraft.getInstance().gui.screen() != this.screen || this.waitedTicks++ > ANSWER_TIMEOUT_TICKS) {
			return false;
		}

		switch (this.phase) {
			case PLACING -> {
				if (this.isGridReady()) {
					this.craft();
				}
			}
			case COLLECTING -> {
				if (this.menu.getCarried().getCount() == this.expectedCarriedCount) {
					this.finishRound();
				}
			}
			case SETTLING -> {
				if (this.lastFilledSlot.hasItem()) {
					this.requestIngredients();
				}
			}
			case DONE -> {
			}
		}

		return this.phase != Phase.DONE;
	}


	// Ran out partway: keep what was crafted
	void onIngredientsMissing() {

		this.finish();
	}



	private void requestIngredients() {

		RecipeBookControls.emptyGrid(this.access, this.menu);
		// Clears the last round's result, so the wait below can't mistake it for this round's
		this.menu.getResultSlot().set(ItemStack.EMPTY);
		this.recipeBook.vanillaExtras$placeRecipe(this.collection, this.recipe, this.isWholeStack);
		this.enter(Phase.PLACING);
	}


	private boolean isGridReady() {

		return this.menu.getResultSlot().hasItem() && this.countPlacedSets() > 0;
	}


	// How many times the grid can craft: its smallest stack
	private int countPlacedSets() {

		return this.menu.getInputGridSlots().stream().filter(Slot::hasItem).mapToInt(slot -> slot.getItem().getCount()).min().orElse(0);
	}


	private void craft() {

		ItemStack result = this.menu.getResultSlot().getItem().copy();
		if (!this.isWholeStack) {
			this.craftOntoCursor(result);
		} else if (result.isStackable()) {
			this.craftStack(result);
		} else {
			this.craftSingles();
		}
	}


	private void craftOntoCursor(ItemStack result) {

		ItemStack carried = this.menu.getCarried();
		boolean hasRoom = carried.isEmpty()
			|| (ItemStack.isSameItemSameComponents(carried, result) && carried.getCount() + result.getCount() <= carried.getMaxStackSize());
		if (hasRoom) {
			this.clickResult();
		}
		this.finish();
	}


	private void craftStack(ItemStack result) {

		if (this.remainingCrafts == UNKNOWN_COUNT) {
			this.remainingCrafts = Math.max(1, result.getMaxStackSize() / result.getCount());
		}

		int crafts = Math.min(this.remainingCrafts, this.countPlacedSets());
		this.expectedCarriedCount = this.menu.getCarried().getCount() + crafts * result.getCount();
		this.remainingCrafts -= crafts;
		for (int i = 0; i < crafts; i++) {
			this.clickResult();
		}
		this.enter(Phase.COLLECTING);
	}


	private void finishRound() {

		if (this.remainingCrafts > 0) {
			this.requestIngredients();
		} else {
			this.finish();
		}
	}


	// Items that don't stack: one per empty slot, saving room for the ingredients left over
	private void craftSingles() {

		List<Slot> emptySlots = new ArrayList<>(this.menu.slots.stream().filter(slot -> ContainerSlots.isStorageSlot(slot) && !slot.hasItem()).toList());
		int placedSets = this.countPlacedSets();
		int crafts = placedSets;
		while (crafts > 0 && crafts + this.countSlotsForLeftovers(crafts) > emptySlots.size()) {
			crafts--;
		}

		if (crafts == 0) {
			// No room at all: craft one and throw it, unless an earlier round already filled the slots
			if (this.remainingCrafts == UNKNOWN_COUNT) {
				this.clickResult();
				this.throwCarried();
			}
			this.finish();
			return;
		}

		for (int i = 0; i < crafts; i++) {
			this.clickResult();
			this.access.vanillaExtras$clickSlot(emptySlots.get(i), LEFT_CLICK, ContainerInput.PICKUP);
		}
		this.remainingCrafts = 0;
		this.lastFilledSlot = emptySlots.get(crafts - 1);
		if (crafts == placedSets) {
			this.enter(Phase.SETTLING);
		} else {
			this.finish();
		}
	}


	// A generous count: leftovers in the grid go back into at most this many empty slots
	private int countSlotsForLeftovers(int crafts) {

		return (int) this.menu.getInputGridSlots().stream().filter(slot -> slot.getItem().getCount() > crafts).count();
	}


	private void clickResult() {

		this.access.vanillaExtras$clickSlot(this.menu.getResultSlot(), LEFT_CLICK, ContainerInput.PICKUP);
	}


	// Leftover ingredients go back first, since they came from the inventory and have a place there
	private void finish() {

		RecipeBookControls.emptyGrid(this.access, this.menu);
		if (this.isWholeStack) {
			this.storeCarried();
			this.throwCarried();
		}
		this.enter(Phase.DONE);
	}


	// Tops up matching stacks, then uses an empty slot
	private void storeCarried() {

		for (boolean isEmptyWanted : new boolean[] {false, true}) {
			for (Slot slot : this.menu.slots) {
				ItemStack carried = this.menu.getCarried();
				if (carried.isEmpty()) {
					return;
				}

				boolean hasRoom = slot.hasItem()
					? !isEmptyWanted && ContainerSlots.isSameItem(slot, carried) && slot.getItem().getCount() < slot.getMaxStackSize(carried)
					: isEmptyWanted;
				if (ContainerSlots.isStorageSlot(slot) && hasRoom) {
					this.access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.PICKUP);
				}
			}
		}
	}


	private void throwCarried() {

		if (!this.menu.getCarried().isEmpty()) {
			Minecraft minecraft = Minecraft.getInstance();
			minecraft.gameMode.handleContainerInput(this.menu.containerId, OUTSIDE_SLOT, LEFT_CLICK, ContainerInput.PICKUP, minecraft.player);
		}
	}


	private void enter(Phase newPhase) {

		this.phase = newPhase;
		this.waitedTicks = 0;
	}
}
