package com.kevin2holt.vanillaextras.client.toolsaver;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.ServerFeatures;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.client.settings.SettingsPageBuilder;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.config.IntSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.toolsaver.ToolSaver;
import com.kevin2holt.vanillaextras.toolsaver.ToolSaverTier;
import com.kevin2holt.vanillaextras.toolsaver.ToolSaverType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// Tool Saver, client side: the low-durability and saved-item warnings (which work on any server),
// the settings page, and the client's copy of the "is this item saved" check, so its own
// predictions match the server's.
public final class ToolSaverClient {
	private static final String FEATURE_KEY = ModFeatures.TOOL_SAVER.configKey();

	// Warning threshold modes, stored in WARNING_MODE
	private static final int MODE_PERCENT = 0;
	private static final int MODE_FLAT = 1;

	public static final BooleanSetting WARNINGS = new BooleanSetting(FEATURE_KEY, "lowDurabilityWarning", true);
	public static final IntSetting WARNING_MODE = new IntSetting(FEATURE_KEY, "warningMode", MODE_PERCENT, MODE_PERCENT, MODE_FLAT);
	public static final IntSetting WARNING_PERCENT = new IntSetting(FEATURE_KEY, "warningPercent", 1, 1, 50);
	public static final IntSetting WARNING_FLAT = new IntSetting(FEATURE_KEY, "warningDurability", 10, 2, 250);
	public static final BooleanSetting BREAK_SOUND = new BooleanSetting(FEATURE_KEY, "breakSound", false);
	public static final BooleanSetting SHOW_DURABILITY = new BooleanSetting(FEATURE_KEY, "showDurability", true);

	private static final List<EquipmentSlot> WATCHED_SLOTS = List.of(
		EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

	private static final float DING_PITCH = 1.6F;
	private static final float DING_VOLUME = 0.7F;
	private static final int PERCENT_SCALE = 100;
	private static final int USE_REMINDER_COOLDOWN_TICKS = 60;

	private static final Map<EquipmentSlot, Durability> LAST_DURABILITY = new EnumMap<>(EquipmentSlot.class);
	private static int useReminderCooldownTicks;


	private ToolSaverClient() {
	}


	public static void register() {

		ToolSaver.setClientCheck(ToolSaverClient::isHiddenOnClient);
		ClientTickEvents.END_CLIENT_TICK.register(ToolSaverClient::tick);
		ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> addDurabilityLine(stack, type, lines));
		SettingsMenu.registerPage(ModFeatures.TOOL_SAVER, ToolSaverClient::buildPage);
	}


	// Saving needs the server; without it, only the warnings run
	public static boolean isSavingActive() {

		return FeatureGate.isActive(ModFeatures.TOOL_SAVER) && ServerFeatures.isServerModPresent() && ServerFeatures.isEnabledOnServer(ModFeatures.TOOL_SAVER);
	}



	private static boolean isHiddenOnClient(Player player, ItemStack stack) {

		return player == Minecraft.getInstance().player && isSavingActive() && ToolSaver.isCovered(stack, BooleanSetting::get);
	}


	private static void tick(Minecraft minecraft) {

		LocalPlayer player = minecraft.player;
		if (player == null || !FeatureGate.isActive(ModFeatures.TOOL_SAVER)) {
			LAST_DURABILITY.clear();
			return;
		}

		for (EquipmentSlot slot : WATCHED_SLOTS) {
			checkSlot(minecraft, slot, ToolSaver.getRealItem(player, slot));
		}

		if (useReminderCooldownTicks > 0) {
			useReminderCooldownTicks--;
		}
		remindOnUse(minecraft, ToolSaver.getRealItem(player, EquipmentSlot.MAINHAND));
	}


	// Warns once when an item drops past the threshold, and again when it reaches 1 durability
	private static void checkSlot(Minecraft minecraft, EquipmentSlot slot, ItemStack stack) {

		if (stack.isEmpty() || !stack.isDamageableItem() || !ToolSaver.isCovered(stack, BooleanSetting::get)) {
			LAST_DURABILITY.remove(slot);
			return;
		}

		Durability current = new Durability(stack.getItem(), ToolSaver.getDurabilityLeft(stack));
		Durability last = LAST_DURABILITY.put(slot, current);
		if (last == null || last.item() != current.item() || current.left() >= last.left()) {
			return;
		}

		if (current.left() <= ToolSaver.SAVED_DURABILITY) {
			alertSaved(minecraft, stack, true);
		} else if (WARNINGS.get() && current.left() <= getWarningThreshold(stack) && last.left() > getWarningThreshold(stack)) {
			playDing(minecraft);
			showMessage(minecraft, Component.empty()
				.append(stack.getHoverName())
				.append(" is low: " + current.left() + " durability left")
				.withStyle(ChatFormatting.YELLOW));
		}
	}


	// Trying to use a saved tool explains why nothing happens
	private static void remindOnUse(Minecraft minecraft, ItemStack mainHandStack) {

		if (useReminderCooldownTicks > 0 || minecraft.gui.screen() != null || !isSavingActive()) {
			return;
		}
		if (!ToolSaver.isAtSavedDurability(mainHandStack) || !ToolSaver.isCovered(mainHandStack, BooleanSetting::get)) {
			return;
		}
		if (!minecraft.options.keyAttack.isDown() && !minecraft.options.keyUse.isDown()) {
			return;
		}

		alertSaved(minecraft, mainHandStack, false);
	}


	private static void alertSaved(Minecraft minecraft, ItemStack stack, boolean isJustReached) {

		useReminderCooldownTicks = USE_REMINDER_COOLDOWN_TICKS;
		playDing(minecraft);
		if (isJustReached && BREAK_SOUND.get()) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ITEM_BREAK));
		}

		String detail = isSavingActive() ? " is at 1 durability and put away until repaired" : " is at 1 durability: the next use breaks it";
		showMessage(minecraft, Component.empty().append(stack.getHoverName()).append(detail).withStyle(ChatFormatting.RED));
	}


	// Durability left at or below which the low warning fires (never as low as the saved state)
	private static int getWarningThreshold(ItemStack stack) {

		int threshold = WARNING_MODE.get() == MODE_FLAT
			? WARNING_FLAT.get()
			: (int) Math.ceil(stack.getMaxDamage() * WARNING_PERCENT.get() / (double) PERCENT_SCALE);

		return Math.max(threshold, ToolSaver.SAVED_DURABILITY + 1);
	}


	// Worded like vanilla's own line, which advanced tooltips already add to damaged items
	private static void addDurabilityLine(ItemStack stack, TooltipFlag type, List<Component> lines) {

		boolean isShownByVanilla = type.isAdvanced() && stack.isDamaged();
		if (stack.isDamageableItem() && !isShownByVanilla && SHOW_DURABILITY.get() && FeatureGate.isActive(ModFeatures.TOOL_SAVER)) {
			lines.add(Component.translatable("item.durability", ToolSaver.getDurabilityLeft(stack), stack.getMaxDamage()));
		}
	}


	private static void playDing(Minecraft minecraft) {

		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL, DING_PITCH, DING_VOLUME));
	}


	private static void showMessage(Minecraft minecraft, Component message) {

		minecraft.gui.hud.setOverlayMessage(message, false);
	}


	private static void buildPage(SettingsPageBuilder page) {

		page.addToggle(WARNINGS, Component.literal("Low durability warning"),
			Component.literal("Ding and show a message when an item it saves drops below the threshold."));
		page.addChoice(WARNING_MODE, Component.literal("Warn at"),
			List.of(Component.literal("Percent left"), Component.literal("Durability left")),
			Component.literal("Measure the threshold as a percent of the item's full durability, or as a flat number."));
		page.addSlider(WARNING_PERCENT, Component.literal("Percent"), value -> Component.literal(value + "%"));
		page.addSlider(WARNING_FLAT, Component.literal("Durability"), value -> Component.literal(value + " left"));
		page.addToggle(BREAK_SOUND, Component.literal("Break sound at 1 durability"),
			Component.literal("Also play the item break sound when an item is saved. Nothing actually breaks."));
		page.addToggle(ToolSaver.NAMED_ONLY, Component.literal("Only save named items"),
			Component.literal("Only save items you renamed on an anvil. With \"Only save enchanted items\" also on, an item has to be both."));
		page.addToggle(ToolSaver.ENCHANTED_ONLY, Component.literal("Only save enchanted items"),
			Component.literal("Only save items with an enchantment. With \"Only save named items\" also on, an item has to be both."));
		page.addToggle(SHOW_DURABILITY, Component.literal("Durability in tooltips"),
			Component.literal("Shows the durability left on every tool and armor piece, without the rest of the advanced tooltips (F3 + H)."));

		page.addSection(Component.literal("Materials"), section -> {
			for (ToolSaverTier tier : ToolSaverTier.values()) {
				section.addToggle(ToolSaver.TIER_SETTINGS.get(tier), Component.literal(tier.displayName));
			}
		});
		page.addSection(Component.literal("Item types"), section -> {
			for (ToolSaverType type : ToolSaverType.values()) {
				section.addToggle(ToolSaver.TYPE_SETTINGS.get(type), Component.literal(type.displayName));
			}
		});
	}



	private record Durability(Item item, int left) {
	}
}
