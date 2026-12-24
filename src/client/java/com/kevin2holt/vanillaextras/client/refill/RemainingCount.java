package com.kevin2holt.vanillaextras.client.refill;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.client.shulker.QuickContainerAccessClient;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.inventory.CarriedItemSearch;
import com.kevin2holt.vanillaextras.inventory.ItemSource;
import com.kevin2holt.vanillaextras.refill.AutoRefillSettings;
import com.kevin2holt.vanillaextras.refill.RefillRules;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

// Auto-Refill's remaining count, to the right of the hotbar: "S+I", where S is full stacks and I is
// the items left over. It adds up the hand and everything Auto-Refill would refill that hand with.
// The off hand is counted when the main hand holds nothing that stacks.
//
// It shows on servers without the mod too, just without the ender chest, which only a server with
// the mod can tell the client about.
public final class RemainingCount {
	private static final Identifier REMAINING_COUNT = Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "refill_remaining_count");

	private static final int HOTBAR_HALF_WIDTH = 91;
	private static final int TEXT_GAP = 5;
	private static final int TEXT_Y_FROM_BOTTOM = 15;
	private static final int TEXT_COLOR = 0xFFFFFFFF;

	// Vanilla can draw one of these right after the hotbar
	private static final int OFFHAND_SLOT_WIDTH = 29;
	private static final int ATTACK_INDICATOR_WIDTH = 24;

	private static String countText = "";// empty when there's nothing to show


	private RemainingCount() {
	}


	public static void register() {

		// Counted once a tick, since opening every carried container each frame would be slow
		ClientTickEvents.END_CLIENT_TICK.register(client -> countText = client.player == null ? "" : describeRemaining(client.player));
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, REMAINING_COUNT, RemainingCount::draw);
	}


	public static String getCountText() {

		return countText;
	}



	private static String describeRemaining(LocalPlayer player) {

		if (!ModFeatures.AUTO_REFILL.isEnabled() || !AutoRefillSettings.SHOW_REMAINING.get() || player.isCreative() || player.isSpectator()) {
			return "";
		}

		Inventory inventory = player.getInventory();
		int slot = inventory.getSelectedItem().isStackable() ? inventory.getSelectedSlot() : Inventory.SLOT_OFFHAND;
		ItemStack heldStack = inventory.getItem(slot);
		if (heldStack.isEmpty() || !heldStack.isStackable()) {
			return "";
		}

		int count = heldStack.getCount();
		for (ItemSource source : CarriedItemSearch.getSources(player, slot, AutoRefillSettings.FROM_CONTAINERS.get(), getEnderChest())) {
			count += source.count(stack -> RefillRules.isRefillMatch(heldStack, stack));
		}

		int maxStackSize = heldStack.getMaxStackSize();
		return count / maxStackSize + "+" + count % maxStackSize;
	}


	private static SimpleContainer getEnderChest() {

		List<ItemStack> contents = QuickContainerAccessClient.getEnderChestContents();
		return contents == null ? new SimpleContainer() : new SimpleContainer(contents.toArray(ItemStack[]::new));
	}


	private static void draw(GuiGraphicsExtractor graphics) {

		Minecraft minecraft = Minecraft.getInstance();
		if (countText.isEmpty() || minecraft.player == null || minecraft.getCameraEntity() != minecraft.player) {
			return;
		}

		int x = graphics.guiWidth() / 2 + HOTBAR_HALF_WIDTH + getUsedWidth(minecraft) + TEXT_GAP;
		graphics.text(minecraft.font, countText, x, graphics.guiHeight() - TEXT_Y_FROM_BOTTOM, TEXT_COLOR, true);
	}


	// Room for the attack indicator is kept even while it's hidden, so attacking doesn't move the text
	private static int getUsedWidth(Minecraft minecraft) {

		if (minecraft.player.getMainArm() == HumanoidArm.LEFT) {
			return minecraft.player.getOffhandItem().isEmpty() ? 0 : OFFHAND_SLOT_WIDTH;
		}

		return minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR ? ATTACK_INDICATOR_WIDTH : 0;
	}
}
