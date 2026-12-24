package com.kevin2holt.vanillaextras.shulker;

import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.inventory.CarriedItemSearch;
import com.kevin2holt.vanillaextras.network.PlayerOptions;
import com.kevin2holt.vanillaextras.refill.AutoRefillSettings;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

// Quick Container Access, server side: shulker boxes and ender chest items in your inventory work
// like bundles. Right-click one with an item to put it in; right-click it with an empty cursor
// to take out the picked stack (picked by scrolling over it). Holding a shulker box,
// right-click a slot to put that slot's items in, or an empty slot to take the picked stack out.
// Bundles need nothing here: the client turns their clicks into the ones vanilla already has.
//
// Only for players whose modded client turned it on: a vanilla client would get out of step,
// since it expects vanilla's swap. The client predicts the same moves through clientPermission.
public final class QuickContainerAccess {
	public static final int SHULKER_SIZE = 27;
	private static final int SYNC_INTERVAL_TICKS = 10;
	public static final int NO_SELECTION = -1;
	public static final int CURSOR_SLOT = -1;// stands in for the menu slot when the container is on the cursor

	// Which stored stack each player picked, by the container's menu slot. In singleplayer both
	// sides run in one program, so each needs its own copy.
	private static final Map<UUID, Map<Integer, Integer>> SERVER_SELECTIONS = new ConcurrentHashMap<>();
	private static final Map<UUID, Map<Integer, Integer>> CLIENT_SELECTIONS = new ConcurrentHashMap<>();
	private static final Map<UUID, List<ItemStack>> LAST_SENT_ENDER_CHEST = new ConcurrentHashMap<>();

	// Set by the client: whether its own (predicted) clicks should act like the server's
	private static BooleanSupplier clientPermission = () -> false;


	private QuickContainerAccess() {
	}


	public static void register() {

		PayloadTypeRegistry.serverboundPlay().register(ContainerItemSelectPayload.TYPE, ContainerItemSelectPayload.STREAM_CODEC);
		PayloadTypeRegistry.clientboundPlay().register(EnderChestContentsPayload.TYPE, EnderChestContentsPayload.STREAM_CODEC);

		ServerPlayNetworking.registerGlobalReceiver(ContainerItemSelectPayload.TYPE, (payload, context) -> {
			boolean isRealSlot = payload.menuSlot() >= CURSOR_SLOT && payload.menuSlot() < context.player().containerMenu.slots.size();
			if (isRealSlot) {
				setSelection(context.player(), payload.menuSlot(), payload.contentIndex());
			}
		});

		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			SERVER_SELECTIONS.remove(handler.player.getUUID());
			LAST_SENT_ENDER_CHEST.remove(handler.player.getUUID());
		});

		ServerTickEvents.END_SERVER_TICK.register(QuickContainerAccess::syncEnderChests);
	}


	// Sends the player their ender chest's contents, if their client uses them and they changed
	public static void syncEnderChest(ServerPlayer player) {

		if (!isEnderChestWanted(player) || !ServerPlayNetworking.canSend(player, EnderChestContentsPayload.TYPE)) {
			return;
		}

		List<ItemStack> current = copyContents(player.getEnderChestInventory());
		List<ItemStack> lastSent = LAST_SENT_ENDER_CHEST.get(player.getUUID());
		if (lastSent != null && ItemStack.listMatches(lastSent, current)) {
			return;
		}

		LAST_SENT_ENDER_CHEST.put(player.getUUID(), current);
		ServerPlayNetworking.send(player, new EnderChestContentsPayload(current));
	}


	public static void setClientPermission(BooleanSupplier permission) {

		clientPermission = permission;
	}


	// Also called by the client for its own predicted clicks, so both sides take the same stack
	public static void setSelection(Player player, int menuSlot, int contentIndex) {

		getSelections(player).computeIfAbsent(player.getUUID(), uuid -> new ConcurrentHashMap<>()).put(menuSlot, contentIndex);
	}


	public static boolean isEligible(ItemStack stack) {

		return stack.getCount() == 1 && (CarriedItemSearch.isShulkerBox(stack) || stack.getItem() == Items.ENDER_CHEST);
	}


	// The shulker box (or ender chest item) sits in the slot and the player clicks it holding `carried`
	public static boolean onClickContainerInSlot(ItemStack self, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess carriedAccess) {

		if (action != ClickAction.SECONDARY || !isEligible(self) || !isAllowed(player) || !slot.allowModification(player)) {
			return false;
		}

		StoredContents contents = StoredContents.of(self, player);
		if (contents == null) {
			// The client can't see the ender chest; let the server do it and send the result
			return true;
		}

		if (!carried.isEmpty()) {
			int moved = contents.insert(carried);
			playSound(player, moved > 0);
		} else {
			ItemStack taken = contents.takeSelected(useSelection(player, slot.index));
			if (!taken.isEmpty()) {
				carriedAccess.set(taken);
				playSound(player, true);
			}
		}

		broadcastChanges(player);
		return true;
	}


	// The player holds the shulker box (or ender chest item) and clicks a slot with it
	public static boolean onClickSlotWithContainer(ItemStack self, Slot slot, ClickAction action, Player player) {

		if (action != ClickAction.SECONDARY || !isEligible(self) || !isAllowed(player)) {
			return false;
		}

		StoredContents contents = StoredContents.of(self, player);
		if (contents == null) {
			return true;
		}

		ItemStack slotStack = slot.getItem();
		if (!slotStack.isEmpty()) {
			if (!slot.mayPickup(player) || !slot.allowModification(player)) {
				return true;
			}
			ItemStack moving = slotStack.copy();
			int moved = contents.insert(moving);
			if (moved > 0) {
				slot.remove(moved);
				slot.setChanged();
			}
			playSound(player, moved > 0);
		} else {
			ItemStack taken = contents.takeSelected(useSelection(player, CURSOR_SLOT));
			if (!taken.isEmpty()) {
				ItemStack remainder = slot.safeInsert(taken);
				if (!remainder.isEmpty()) {
					contents.insert(remainder);
				}
				playSound(player, true);
			}
		}

		broadcastChanges(player);
		return true;
	}



	// A shulker box item's contents, padded with empty stacks to the full 27 slots
	public static List<ItemStack> readShulker(ItemStack shulker) {

		List<ItemStack> stacks = new ArrayList<>(shulker.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).itemCopies().toList());
		while (stacks.size() < SHULKER_SIZE) {
			stacks.add(ItemStack.EMPTY);
		}

		return stacks;
	}


	// Moves as much of `stack` into a shulker box item as fits (shrinking it); returns how many moved
	public static int insertIntoShulker(ItemStack shulker, ItemStack stack) {

		return new ShulkerContents(shulker).insert(stack);
	}


	private static boolean isAllowed(Player player) {

		if (!ModFeatures.QUICK_CONTAINER_ACCESS.isEnabled()) {
			return false;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			return PlayerOptions.isFeatureOn(serverPlayer, ModFeatures.QUICK_CONTAINER_ACCESS);
		}

		return player.level().isClientSide() && clientPermission.getAsBoolean();
	}


	private static Map<UUID, Map<Integer, Integer>> getSelections(Player player) {

		return player.level().isClientSide() ? CLIENT_SELECTIONS : SERVER_SELECTIONS;
	}


	// Each pick counts once: after its stack comes out, the next one is the default again
	private static int useSelection(Player player, int menuSlot) {

		Map<Integer, Integer> playerSelections = getSelections(player).get(player.getUUID());
		Integer contentIndex = playerSelections == null ? null : playerSelections.remove(menuSlot);
		return contentIndex == null ? NO_SELECTION : contentIndex;
	}


	private static void playSound(Player player, boolean isSuccess) {

		player.playSound(isSuccess ? SoundEvents.BUNDLE_INSERT : SoundEvents.BUNDLE_INSERT_FAIL, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
	}


	private static void broadcastChanges(Player player) {

		if (player.containerMenu != null) {
			player.containerMenu.slotsChanged(player.getInventory());
		}
	}


	private static void syncEnderChests(MinecraftServer server) {

		if (server.getTickCount() % SYNC_INTERVAL_TICKS != 0) {
			return;
		}

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			syncEnderChest(player);
		}
	}


	// This feature's previews need the contents, and so does Auto-Refill's remaining count
	private static boolean isEnderChestWanted(ServerPlayer player) {

		boolean isWantedForAccess = ModFeatures.QUICK_CONTAINER_ACCESS.isEnabled() && PlayerOptions.isFeatureOn(player, ModFeatures.QUICK_CONTAINER_ACCESS);
		boolean isWantedForCount = ModFeatures.AUTO_REFILL.isEnabled() && PlayerOptions.isFeatureOn(player, ModFeatures.AUTO_REFILL)
			&& PlayerOptions.getBoolean(player, AutoRefillSettings.SHOW_REMAINING);
		return isWantedForAccess || isWantedForCount;
	}


	private static List<ItemStack> copyContents(Container container) {

		List<ItemStack> copies = new ArrayList<>(container.getContainerSize());
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			copies.add(container.getItem(slot).copy());
		}

		return copies;
	}



	// The items stored in a shulker box item or in the player's ender chest
	private abstract static class StoredContents {

		// Null when the contents aren't available here (an ender chest on the client)
		static StoredContents of(ItemStack containerItem, Player player) {

			if (containerItem.getItem() == Items.ENDER_CHEST) {
				return player.level().isClientSide() ? null : new EnderChestContents(player.getEnderChestInventory());
			}

			return new ShulkerContents(containerItem);
		}


		abstract List<ItemStack> read();


		abstract void write(List<ItemStack> stacks);


		abstract boolean canHold(ItemStack stack);


		// Moves as much of `stack` in as fits (shrinking it) and returns how many moved
		int insert(ItemStack stack) {

			if (stack.isEmpty() || !this.canHold(stack)) {
				return 0;
			}

			List<ItemStack> stacks = this.read();
			int startCount = stack.getCount();

			for (ItemStack stored : stacks) {
				if (!stored.isEmpty() && ItemStack.isSameItemSameComponents(stored, stack) && stored.getCount() < stored.getMaxStackSize()) {
					int moving = Math.min(stack.getCount(), stored.getMaxStackSize() - stored.getCount());
					stored.grow(moving);
					stack.shrink(moving);
				}
			}
			for (int index = 0; index < stacks.size() && !stack.isEmpty(); index++) {
				if (stacks.get(index).isEmpty()) {
					stacks.set(index, stack.split(stack.getMaxStackSize()));
				}
			}

			int moved = startCount - stack.getCount();
			if (moved > 0) {
				this.write(stacks);
			}

			return moved;
		}


		// Takes out the selected stack, or the last stored stack if none is selected
		ItemStack takeSelected(int selectedIndex) {

			List<ItemStack> stacks = this.read();
			int index = selectedIndex;
			if (index < 0 || index >= stacks.size() || stacks.get(index).isEmpty()) {
				index = stacks.size() - 1;
				while (index >= 0 && stacks.get(index).isEmpty()) {
					index--;
				}
			}
			if (index < 0) {
				return ItemStack.EMPTY;
			}

			ItemStack taken = stacks.get(index);
			stacks.set(index, ItemStack.EMPTY);
			this.write(stacks);
			return taken;
		}
	}



	private static final class ShulkerContents extends StoredContents {
		private final ItemStack shulker;


		ShulkerContents(ItemStack shulker) {

			this.shulker = shulker;
		}


		@Override
		List<ItemStack> read() {

			return readShulker(this.shulker);
		}


		@Override
		void write(List<ItemStack> stacks) {

			this.shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(stacks));
		}


		@Override
		boolean canHold(ItemStack stack) {

			return stack.getItem().canFitInsideContainerItems();
		}
	}



	private static final class EnderChestContents extends StoredContents {
		private final Container enderChest;


		EnderChestContents(Container enderChest) {

			this.enderChest = enderChest;
		}


		@Override
		List<ItemStack> read() {

			return copyContents(this.enderChest);
		}


		@Override
		void write(List<ItemStack> stacks) {

			for (int slot = 0; slot < stacks.size(); slot++) {
				this.enderChest.setItem(slot, stacks.get(slot));
			}
			this.enderChest.setChanged();
		}


		@Override
		boolean canHold(ItemStack stack) {

			return true;
		}
	}
}
