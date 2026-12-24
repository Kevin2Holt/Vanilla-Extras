package com.kevin2holt.vanillaextras.client.shulker;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.ServerFeatures;
import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScreenAccess;
import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerScrollHandlers;
import com.kevin2holt.vanillaextras.client.mousetweaks.ContainerSlots;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.inventory.CarriedItemSearch;
import com.kevin2holt.vanillaextras.shulker.ContainerItemSelectPayload;
import com.kevin2holt.vanillaextras.shulker.EnderChestContentsPayload;
import com.kevin2holt.vanillaextras.shulker.QuickContainerAccess;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// Quick Container Access, client side:
//
//     Preview		= hovering a shulker box shows its contents as a grid (client-only). Hovering
//     				  the ender chest item shows the ender chest too, when the server sends it.
//     Scroll		= scrolling over one picks a stack; right-click with an empty cursor takes it.
//     				  In the ender chest, picking a non-empty shulker box previews that box under it
//     				  (view only).
//     Clicks		= bundle-style put in / take out; needs the server mod (QuickContainerAccess).
//     Drags		= right-dragging with one on the cursor does the same to every slot crossed
//     				  (ContainerItemDrag).
//     Bundles		= right-clicks put in and take out, and left-clicks are normal clicks, like the
//     				  others. Works on every server, since vanilla has a click for each of these.
//     Other blocks	= chests, barrels, hoppers, and so on that carry items get the preview only.
//     Fill bar		= a bar under shulker boxes showing how many of the 27 slots are used.
public final class QuickContainerAccessClient {
	private static final String FEATURE_KEY = ModFeatures.QUICK_CONTAINER_ACCESS.configKey();
	public static final BooleanSetting PREVIEW = new BooleanSetting(FEATURE_KEY, "preview", true);
	public static final BooleanSetting BUNDLES = new BooleanSetting(FEATURE_KEY, "bundles", true);
	public static final BooleanSetting FILL_BAR = new BooleanSetting(FEATURE_KEY, "fillBar", true);

	private static final int FILL_BAR_MAX_WIDTH = 13;
	private static final int FILL_BAR_COLOR = 0x5C8FFF;
	private static final int FILL_BAR_FULL_COLOR = 0xFF5555;

	private static volatile @Nullable List<ItemStack> enderChestContents;

	// The stack the player last scrolled over and which of its stored stacks is picked
	private static @Nullable ItemStack selectedContainer;
	private static int selectedIndex = QuickContainerAccess.NO_SELECTION;
	private static ItemStack selectedContainerCopy = ItemStack.EMPTY;// still matches once it's on the cursor

	private static final Map<Item, Integer> CONTAINER_SIZES = new HashMap<>();
	private static final int UNKNOWN_SIZE = 0;
	private static final int LEFT_CLICK = 0;// the button numbers a slot click sends
	private static final int RIGHT_CLICK = 1;


	private QuickContainerAccessClient() {
	}


	public static void register() {

		ClientPlayNetworking.registerGlobalReceiver(EnderChestContentsPayload.TYPE, (payload, context) -> {
			enderChestContents = List.copyOf(payload.contents());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clearState());
		ClientPlayConnectionEvents.INIT.register((handler, client) -> clearState());

		QuickContainerAccess.setClientPermission(QuickContainerAccessClient::isClickingActive);
		ContainerScrollHandlers.addPriorityHandler(QuickContainerAccessClient::onScroll);

		ClientTooltipComponentCallback.EVENT.register(component -> {
			return component instanceof ContainerPreviewTooltip preview ? new ClientContainerPreviewTooltip(preview) : null;
		});

		SettingsMenu.registerPage(ModFeatures.QUICK_CONTAINER_ACCESS, page -> {
			page.addToggle(PREVIEW, Component.literal("Contents preview"),
				Component.literal("Hovering a shulker box, or any other block that carries items, shows its contents as a grid. Scroll over a shulker box to pick a stack. With the mod on the server, the ender chest item shows your ender chest too."));
			page.addToggle(BUNDLES, Component.literal("Bundles work the same way"),
				Component.literal("Right-click puts items into a bundle and takes them out, and left-click is a normal click. Hold a bundle and right-drag to fill or empty it over many slots. Works on every server."));
			page.addToggle(FILL_BAR, Component.literal("Fill bar"),
				Component.literal("Shows a bar under shulker boxes for how many of the 27 slots are used."));
		});
	}


	// Bundle-style clicking needs the server to agree, so it runs only where the server has it on
	public static boolean isClickingActive() {

		return FeatureGate.isActive(ModFeatures.QUICK_CONTAINER_ACCESS) && ServerFeatures.isServerModPresent()
			&& ServerFeatures.isEnabledOnServer(ModFeatures.QUICK_CONTAINER_ACCESS);
	}


	// Whether right-clicking with this item on the cursor (or on it) puts in and takes out
	public static boolean isClickable(ItemStack stack) {

		return isBundleClickable(stack) || (QuickContainerAccess.isEligible(stack) && isClickingActive());
	}


	// Called for every slot click, just before it's sent. Returns the button to send.
	public static int adjustClick(AbstractContainerScreen<?> screen, @Nullable SlotWidget slotWidget, int button, ContainerInput input) {

		Slot slot = slotWidget == null ? null : slotWidget.slot();
		if (input != ContainerInput.PICKUP || !ContainerSlots.isRealSlot(screen, slot)) {
			return button;
		}

		ItemStack carried = screen.getMenu().getCarried();
		if (button == RIGHT_CLICK && isClickingActive()) {
			sendCurrentSelection(slot, carried);
		}

		// Vanilla puts items into bundles on a left-click, and swaps the two on a right-click
		boolean isBundleInvolved = isBundleClickable(carried) || isBundleClickable(slot.getItem());
		if (isBundleInvolved && !carried.isEmpty() && slot.hasItem()) {
			return button == LEFT_CLICK ? RIGHT_CLICK : LEFT_CLICK;
		}

		return button;
	}


	// Null until the server sends it, and always on servers without the mod
	public static @Nullable List<ItemStack> getEnderChestContents() {

		return enderChestContents;
	}


	// Null when the item isn't a container this feature knows, or its contents aren't available
	public static @Nullable List<ItemStack> getContents(ItemStack stack) {

		if (CarriedItemSearch.isShulkerBox(stack)) {
			return QuickContainerAccess.readShulker(stack);
		}
		if (stack.getItem() == Items.ENDER_CHEST && isClickingActive()) {
			return enderChestContents;
		}

		return stack.has(DataComponents.CONTAINER) ? readBlockContents(stack) : null;
	}


	// Called from ItemClientMixin in place of the item's own tooltip image
	public static Optional<TooltipComponent> getTooltipImage(ItemStack stack) {

		if (!FeatureGate.isActive(ModFeatures.QUICK_CONTAINER_ACCESS) || !PREVIEW.get()) {
			return Optional.empty();
		}

		List<ItemStack> contents = getContents(stack);
		if (contents == null || !hasAnyItem(contents)) {
			return Optional.empty();
		}

		int shownSelection = stack == selectedContainer ? selectedIndex : QuickContainerAccess.NO_SELECTION;
		ContainerPreviewTooltip nested = null;
		Component nestedTitle = null;

		if (stack.getItem() == Items.ENDER_CHEST && shownSelection >= 0 && shownSelection < contents.size()) {
			ItemStack picked = contents.get(shownSelection);
			if (CarriedItemSearch.isShulkerBox(picked)) {
				List<ItemStack> pickedContents = QuickContainerAccess.readShulker(picked);
				if (hasAnyItem(pickedContents)) {
					nested = new ContainerPreviewTooltip(pickedContents, QuickContainerAccess.NO_SELECTION, null, null);
					nestedTitle = picked.getHoverName();
				}
			}
		}

		return Optional.of(new ContainerPreviewTooltip(contents, shownSelection, nestedTitle, nested));
	}


	// Fill bar values, or -1 when the item gets no fill bar
	public static int getFillBarWidth(ItemStack stack) {

		if (!FeatureGate.isActive(ModFeatures.QUICK_CONTAINER_ACCESS) || !FILL_BAR.get() || !CarriedItemSearch.isShulkerBox(stack)) {
			return -1;
		}

		List<ItemStack> contents = QuickContainerAccess.readShulker(stack);
		int usedSlots = countUsedSlots(contents);
		if (usedSlots == 0) {
			return -1;
		}

		return Math.max(1, Math.round((float) FILL_BAR_MAX_WIDTH * usedSlots / contents.size()));
	}


	public static int getFillBarColor(ItemStack stack) {

		List<ItemStack> contents = QuickContainerAccess.readShulker(stack);
		return countUsedSlots(contents) >= contents.size() ? FILL_BAR_FULL_COLOR : FILL_BAR_COLOR;
	}



	private static boolean onScroll(AbstractContainerScreen<?> screen, double mouseX, double mouseY, double scrollY) {

		if (!FeatureGate.isActive(ModFeatures.QUICK_CONTAINER_ACCESS) || !PREVIEW.get() || scrollY == 0) {
			return false;
		}

		Slot slot = ((ContainerScreenAccess) screen).vanillaExtras$getSlotAt(mouseX, mouseY);
		if (slot == null || !slot.hasItem()) {
			return false;
		}

		ItemStack stack = slot.getItem();
		List<ItemStack> contents = getContents(stack);
		if (contents == null || !QuickContainerAccess.isEligible(stack)) {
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
		selectedContainerCopy = stack.copy();
		selectedIndex = filledIndexes.get(position);
		return true;
	}


	private static boolean isBundleClickable(ItemStack stack) {

		return stack.has(DataComponents.BUNDLE_CONTENTS) && BUNDLES.get() && FeatureGate.isActive(ModFeatures.QUICK_CONTAINER_ACCESS);
	}


	// Tells the server which stored stack this click should take: the one the player sees picked,
	// or none if the picked container isn't the one being clicked
	private static void sendCurrentSelection(Slot slot, ItemStack carried) {

		if (QuickContainerAccess.isEligible(carried)) {
			boolean isPicked = ItemStack.isSameItemSameComponents(carried, selectedContainerCopy);
			sendSelection(QuickContainerAccess.CURSOR_SLOT, isPicked ? selectedIndex : QuickContainerAccess.NO_SELECTION);
		} else if (QuickContainerAccess.isEligible(slot.getItem())) {
			boolean isPicked = slot.getItem() == selectedContainer;
			sendSelection(ContainerSlots.getMenuIndex(slot), isPicked ? selectedIndex : QuickContainerAccess.NO_SELECTION);
		} else {
			return;
		}
		clearSelection();
	}


	private static void sendSelection(int menuSlot, int contentIndex) {

		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player != null) {
			QuickContainerAccess.setSelection(minecraft.player, menuSlot, contentIndex);
		}
		if (ClientPlayNetworking.canSend(ContainerItemSelectPayload.TYPE)) {
			ClientPlayNetworking.send(new ContainerItemSelectPayload(menuSlot, contentIndex));
		}
	}


	// Any other block item that carries contents, padded to the block's full size
	private static List<ItemStack> readBlockContents(ItemStack stack) {

		List<ItemStack> contents = new ArrayList<>(stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).itemCopies().toList());
		int size = CONTAINER_SIZES.computeIfAbsent(stack.getItem(), QuickContainerAccessClient::findContainerSize);
		while (contents.size() < size) {
			contents.add(ItemStack.EMPTY);
		}

		return contents;
	}


	private static int findContainerSize(Item item) {

		if (item instanceof BlockItem blockItem && blockItem.getBlock() instanceof EntityBlock entityBlock) {
			BlockEntity blockEntity = entityBlock.newBlockEntity(BlockPos.ZERO, blockItem.getBlock().defaultBlockState());
			return blockEntity instanceof Container container ? container.getContainerSize() : UNKNOWN_SIZE;
		}

		return UNKNOWN_SIZE;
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
		clearSelection();
	}


	private static void clearSelection() {

		selectedContainer = null;
		selectedContainerCopy = ItemStack.EMPTY;
		selectedIndex = QuickContainerAccess.NO_SELECTION;
	}
}
