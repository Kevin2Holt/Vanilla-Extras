package com.kevin2holt.vanillaextras.client.mousetweaks;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.mixin.AbstractRecipeBookScreenAccessor;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;

import java.util.List;
import java.util.Map;

// Mouse Tweaks: the recipe book.
//
//     Wheel				= turns pages
//     Left-click			= places ingredients for one; missing ones stay ghosts
//     Shift + left-click	= places as many as fit
//     Right-click			= crafts one onto the cursor (RecipeCraftingJob)
//     Shift + right-click	= crafts one stack into the inventory (RecipeCraftingJob)
//
// Furnaces keep vanilla's clicks, since nothing there is crafted on the spot.
public final class RecipeBookControls {
	private static final int LEFT_CLICK = 0;// the button numbers a slot click sends
	private static final int RIGHT_CLICK = 1;

	private static RecipeCraftingJob job;
	private static boolean isPlacingAvailable;// waiting to hear whether ingredients are missing
	private static boolean isHidingPlacedGhosts;
	private static boolean isPressTaken;


	private RecipeBookControls() {
	}


	public static void register() {

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (job != null && !job.tick()) {
				job = null;
			}
		});
	}


	public static boolean onScroll(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY) {

		if (scrollY == 0 || !isActive() || !(screen instanceof AbstractRecipeBookScreen<?>)) {
			return false;
		}

		RecipeBookComponent<?> recipeBook = ((AbstractRecipeBookScreenAccessor) screen).vanillaExtras$getRecipeBook();
		if (!recipeBook.isVisible() || !recipeBook.isMouseOver(mouseX, mouseY)) {
			return false;
		}

		RecipeBookAccess access = (RecipeBookAccess) recipeBook;
		if (!access.vanillaExtras$isPickerOpen()) {
			access.vanillaExtras$turnPages(scrollY > 0 ? -1 : 1);
		}
		return true;
	}


	// Returns true when it took the click, so vanilla's handling is skipped
	public static boolean onRecipeClicked(RecipeCollection collection, RecipeDisplayId recipe, MouseButtonEvent event) {

		Minecraft minecraft = Minecraft.getInstance();
		if (!isActive() || !(minecraft.gui.screen() instanceof AbstractRecipeBookScreen<?> screen) || !(screen.getMenu() instanceof AbstractCraftingMenu menu)) {
			return false;
		}
		if (!event.isLeftMouse() && !event.isRightMouse()) {
			return false;
		}

		isPressTaken = true;
		if (job != null) {
			return true;
		}

		RecipeBookAccess recipeBook = (RecipeBookAccess) ((AbstractRecipeBookScreenAccessor) screen).vanillaExtras$getRecipeBook();
		if (event.isRightMouse() && collection.isCraftable(recipe)) {
			job = RecipeCraftingJob.start(screen, menu, recipeBook, collection, recipe, event.hasShiftDown());
			return true;
		}

		// Clicking the same recipe again would add one more, so empty the grid first
		boolean isMaxPlaced = event.isLeftMouse() && event.hasShiftDown();
		if (!isMaxPlaced) {
			emptyGrid((ContainerScreenAccess) screen, menu);
		}
		isPlacingAvailable = !collection.isCraftable(recipe);
		recipeBook.vanillaExtras$placeRecipe(collection, recipe, isMaxPlaced);
		return true;
	}


	// The mouse is over the recipe book, not a slot, so vanilla has nothing to do on the release
	public static boolean onMouseReleased() {

		boolean wasPressTaken = isPressTaken;
		isPressTaken = false;

		return wasPressTaken;
	}


	// The server says something is missing: put in what the player does have. Returns true when no
	// ghosts should show, because a crafting job just used up the last ingredients.
	public static boolean onIngredientsMissing(RecipeBookAccess recipeBook, RecipeDisplay recipe) {

		if (job != null) {
			job.onIngredientsMissing();
			return true;
		}
		if (!isPlacingAvailable) {
			return false;
		}
		isPlacingAvailable = false;

		if (Minecraft.getInstance().gui.screen() instanceof AbstractRecipeBookScreen<?> screen && screen.getMenu().getCarried().isEmpty()) {
			MissingIngredientFinder finder = new MissingIngredientFinder();
			recipeBook.vanillaExtras$fillGhostRecipe(finder, recipe);
			placeAvailable(screen, finder.getChoices());
			isHidingPlacedGhosts = true;
		}
		return false;
	}


	public static void onGhostRecipeShown() {

		isHidingPlacedGhosts = false;
	}


	public static boolean isPlacedIngredient(Slot slot) {

		return isHidingPlacedGhosts && slot.hasItem();
	}


	// Sends everything in the crafting grid back to the inventory
	static void emptyGrid(ContainerScreenAccess access, AbstractCraftingMenu menu) {

		for (Slot slot : menu.getInputGridSlots()) {
			if (slot.hasItem()) {
				access.vanillaExtras$clickSlot(slot, LEFT_CLICK, ContainerInput.QUICK_MOVE);
			}
		}
	}



	private static boolean isActive() {

		return FeatureGate.isActive(ModFeatures.MOUSE_TWEAKS) && MouseTweaksSettings.RECIPE_BOOK.get();
	}


	private static void placeAvailable(AbstractContainerScreen<?> screen, Map<Slot, List<ItemStack>> choices) {

		ContainerScreenAccess access = (ContainerScreenAccess) screen;
		choices.forEach((gridSlot, stacks) -> {
			Slot source = gridSlot.hasItem() ? null : findIngredient(screen, stacks);
			if (source != null) {
				access.vanillaExtras$clickSlot(source, LEFT_CLICK, ContainerInput.PICKUP);
				access.vanillaExtras$clickSlot(gridSlot, RIGHT_CLICK, ContainerInput.PICKUP);
				access.vanillaExtras$clickSlot(source, LEFT_CLICK, ContainerInput.PICKUP);
			}
		});
	}


	private static Slot findIngredient(AbstractContainerScreen<?> screen, List<ItemStack> choices) {

		for (Slot slot : screen.getMenu().slots) {
			boolean isUsable = ContainerSlots.isStorageSlot(slot) && slot.hasItem() && Inventory.isUsableForCrafting(slot.getItem());
			if (isUsable && choices.stream().anyMatch(choice -> ItemStack.isSameItem(choice, slot.getItem()))) {
				return slot;
			}
		}

		return null;
	}
}
