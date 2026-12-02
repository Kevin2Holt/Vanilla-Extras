package com.kevin2holt.vanillaextras.client.shulker;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.ServerFeatures;
import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScreenAccess;
import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScrollHandlers;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.inventory.CarriedItemSearch;
import com.kevin2holt.vanillaextras.shulker.ContainerItemSelectPayload;
import com.kevin2holt.vanillaextras.shulker.EnderChestContentsPayload;
import com.kevin2holt.vanillaextras.shulker.QuickShulkerAccess;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Quick Shulker Access, client side:
//
//     Preview		= hovering a shulker box shows its contents as a grid (client-only). Hovering
//     				  the ender chest item shows the ender chest too, when the server sends it.
//     Scroll		= scrolling over one picks a stack; right-click with an empty cursor takes it.
//     				  In the ender chest, picking a non-empty shulker box previews that box under it
//     				  (view only, Kevin's rule).
//     Clicks		= bundle-style put in / take out; needs the server mod (QuickShulkerAccess).
//     Fill bar		= a bar under shulker boxes showing how many of the 27 slots are used.
public final class QuickShulkerAccessClient {
	private static final String FEATURE_KEY = ModFeatures.QUICK_SHULKER_ACCESS.configKey();
	public static final BooleanSetting PREVIEW = new BooleanSetting(FEATURE_KEY, "preview", true);
	public static final BooleanSetting FILL_BAR = new BooleanSetting(FEATURE_KEY, "fillBar", true);

	private static final int FILL_BAR_MAX_WIDTH = 13;
	private static final int FILL_BAR_COLOR = 0x5C8FFF;
	private static final int FILL_BAR_FULL_COLOR = 0xFF5555;

	private static volatile @Nullable List<ItemStack> enderChestContents;

	// The stack the player last scrolled over and which of its stored stacks is picked
	private static @Nullable ItemStack selectedContainer;
	private static int selectedIndex = QuickShulkerAccess.NO_SELECTION;


	private QuickShulkerAccessClient() {
	}


	public static void register() {

		ClientPlayNetworking.registerGlobalReceiver(EnderChestContentsPayload.TYPE, (payload, context) -> {
			enderChestContents = List.copyOf(payload.contents());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clearState());
		ClientPlayConnectionEvents.INIT.register((handler, client) -> clearState());

		QuickShulkerAccess.setClientPermission(QuickShulkerAccessClient::isClickingActive);
		ContainerScrollHandlers.addPriorityHandler(QuickShulkerAccessClient::onScroll);

		ClientTooltipComponentCallback.EVENT.register(component -> {
			return component instanceof ContainerPreviewTooltip preview ? new ClientContainerPreviewTooltip(preview) : null;
		});

		SettingsMenu.registerPage(ModFeatures.QUICK_SHULKER_ACCESS, page -> {
			page.addToggle(PREVIEW, Component.literal("Contents preview"),
				Component.literal("Hovering a shulker box shows its contents as a grid. Scroll over it to pick a stack. With the mod on the server, the ender chest item shows your ender chest too."));
			page.addToggle(FILL_BAR, Component.literal("Fill bar"),
				Component.literal("Shows a bar under shulker boxes for how many of the 27 slots are used."));
		});
	}


	// Bundle-style clicking needs the server to agree, so it runs only where the server has it on
	public static boolean isClickingActive() {

		return FeatureGate.isActive(ModFeatures.QUICK_SHULKER_ACCESS) && ServerFeatures.isServerModPresent()
			&& ServerFeatures.isEnabledOnServer(ModFeatures.QUICK_SHULKER_ACCESS);
	}


	// Null when the item isn't a container this feature knows, or its contents aren't available
	public static @Nullable List<ItemStack> getContents(ItemStack stack) {

		if (CarriedItemSearch.isShulkerBox(stack)) {
			return QuickShulkerAccess.readShulker(stack);
		}
		if (stack.getItem() == Items.ENDER_CHEST && isClickingActive()) {
			return enderChestContents;
		}

		return null;
	}


	// Called from ItemClientMixin in place of the item's own tooltip image
	public static Optional<TooltipComponent> getTooltipImage(ItemStack stack) {

		if (!FeatureGate.isActive(ModFeatures.QUICK_SHULKER_ACCESS) || !PREVIEW.get()) {
			return Optional.empty();
		}

		List<ItemStack> contents = getContents(stack);
		if (contents == null || !hasAnyItem(contents)) {
			return Optional.empty();
		}

		int shownSelection = stack == selectedContainer ? selectedIndex : QuickShulkerAccess.NO_SELECTION;
		ContainerPreviewTooltip nested = null;
		Component nestedTitle = null;

		if (stack.getItem() == Items.ENDER_CHEST && shownSelection >= 0 && shownSelection < contents.size()) {
			ItemStack picked = contents.get(shownSelection);
			if (CarriedItemSearch.isShulkerBox(picked)) {
				List<ItemStack> pickedContents = QuickShulkerAccess.readShulker(picked);
				if (hasAnyItem(pickedContents)) {
					nested = new ContainerPreviewTooltip(pickedContents, QuickShulkerAccess.NO_SELECTION, null, null);
					nestedTitle = picked.getHoverName();
				}
			}
		}

		return Optional.of(new ContainerPreviewTooltip(contents, shownSelection, nestedTitle, nested));
	}


	// Fill bar values, or -1 when the item gets no fill bar
	public static int getFillBarWidth(ItemStack stack) {

		if (!FeatureGate.isActive(ModFeatures.QUICK_SHULKER_ACCESS) || !FILL_BAR.get() || !CarriedItemSearch.isShulkerBox(stack)) {
			return -1;
		}

		List<ItemStack> contents = QuickShulkerAccess.readShulker(stack);
		int usedSlots = countUsedSlots(contents);
		if (usedSlots == 0) {
			return -1;
		}

		return Math.max(1, Math.round((float) FILL_BAR_MAX_WIDTH * usedSlots / contents.size()));
	}


	public static int getFillBarColor(ItemStack stack) {

		List<ItemStack> contents = QuickShulkerAccess.readShulker(stack);
		return countUsedSlots(contents) >= contents.size() ? FILL_BAR_FULL_COLOR : FILL_BAR_COLOR;
	}



	private static boolean onScroll(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY) {

		if (!FeatureGate.isActive(ModFeatures.QUICK_SHULKER_ACCESS) || !PREVIEW.get() || scrollY == 0) {
			return false;
		}

		Slot slot = ((ContainerScreenAccess) screen).vanillaExtras$getSlotAt(mouseX, mouseY);
		if (slot == null || !slot.hasItem()) {
			return false;
		}

		ItemStack stack = slot.getItem();
		List<ItemStack> contents = getContents(stack);
		if (contents == null || !QuickShulkerAccess.isEligible(stack)) {
			return false;
		}

		List<Integer> filledIndexes = new ArrayList<>();
		for (int index = 0; index < contents.size(); index++) {
			if (!contents.get(index).isEmpty()) {
				filledIndexes.add(index);
			}
		}
		if (filledIndexes.isEmpty()) {
			return false;
		}

		int position = stack == selectedContainer ? filledIndexes.indexOf(selectedIndex) : -1;
		// Scrolling down moves forward through the stored stacks, like a bundle
		int step = scrollY < 0 ? 1 : -1;
		position = position < 0 ? (step > 0 ? 0 : filledIndexes.size() - 1) : Math.floorMod(position + step, filledIndexes.size());

		selectedContainer = stack;
		selectedIndex = filledIndexes.get(position);
		sendSelection(slot.index, selectedIndex);
		return true;
	}


	private static void sendSelection(int menuSlot, int contentIndex) {

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null) {
			QuickShulkerAccess.setSelection(minecraft.player.getUUID(), menuSlot, contentIndex);
		}
		if (isClickingActive() && ClientPlayNetworking.canSend(ContainerItemSelectPayload.TYPE)) {
			ClientPlayNetworking.send(new ContainerItemSelectPayload(menuSlot, contentIndex));
		}
	}


	private static boolean hasAnyItem(List<ItemStack> stacks) {

		return countUsedSlots(stacks) > 0;
	}


	private static int countUsedSlots(List<ItemStack> stacks) {

		int usedSlots = 0;
		for (ItemStack stack : stacks) {
			if (!stack.isEmpty()) {
				usedSlots++;
			}
		}

		return usedSlots;
	}


	private static void clearState() {

		enderChestContents = null;
		selectedContainer = null;
		selectedIndex = QuickShulkerAccess.NO_SELECTION;
	}
}
