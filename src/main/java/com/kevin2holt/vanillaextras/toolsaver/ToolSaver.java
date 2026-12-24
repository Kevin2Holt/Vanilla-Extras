package com.kevin2holt.vanillaextras.toolsaver;

import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.network.PlayerOptions;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;

// Tool Saver: a covered item left with 1 durability is "saved". Its next use could break it,
// so the player's equipment lookup reports that slot as empty while it stays in the inventory:
//
//     Tools act like an empty hand (no mining speed, damage, or right-click use)
//     Armor gives no protection and no enchantment effects
//     The item isn't drawn on the player model, for everyone watching
//
// The real item can still be moved, repaired, or dropped through the inventory, and Mending still
// repairs it. Which items count is the player's own choice (tiers, types, named or enchanted only), sent to the
// server through PlayerOptions. Only players whose modded client turned it on are affected.
public final class ToolSaver {
	public static final int SAVED_DURABILITY = 1;// durability left when an item is saved

	private static final String FEATURE_KEY = ModFeatures.TOOL_SAVER.configKey();

	public static final BooleanSetting NAMED_ONLY = new BooleanSetting(FEATURE_KEY, "namedOnly", true);
	public static final BooleanSetting ENCHANTED_ONLY = new BooleanSetting(FEATURE_KEY, "enchantedOnly", false);
	public static final Map<ToolSaverTier, BooleanSetting> TIER_SETTINGS = new EnumMap<>(ToolSaverTier.class);
	public static final Map<ToolSaverType, BooleanSetting> TYPE_SETTINGS = new EnumMap<>(ToolSaverType.class);

	// Set while code needs the real item in a saved slot (Mending, swapping hands, the client's own checks)
	private static final ThreadLocal<Boolean> IS_BYPASSED = ThreadLocal.withInitial(() -> false);

	// Set by the client: whether its own player's saved items should be hidden (the server has it on)
	private static BiPredicate<Player, ItemStack> clientCheck = (player, stack) -> false;

	static {
		for (ToolSaverTier tier : ToolSaverTier.values()) {
			TIER_SETTINGS.put(tier, new BooleanSetting(FEATURE_KEY, "tier." + tier.key, true));
		}
		for (ToolSaverType type : ToolSaverType.values()) {
			TYPE_SETTINGS.put(type, new BooleanSetting(FEATURE_KEY, "type." + type.key, true));
		}
	}


	private ToolSaver() {
	}


	public static void register() {

		PlayerOptions.registerSetting(NAMED_ONLY);
		PlayerOptions.registerSetting(ENCHANTED_ONLY);
		TIER_SETTINGS.values().forEach(PlayerOptions::registerSetting);
		TYPE_SETTINGS.values().forEach(PlayerOptions::registerSetting);
	}


	public static void setClientCheck(BiPredicate<Player, ItemStack> check) {

		clientCheck = check;
	}


	public static int getDurabilityLeft(ItemStack stack) {

		return stack.getMaxDamage() - stack.getDamageValue();
	}


	public static boolean isAtSavedDurability(ItemStack stack) {

		return !stack.isEmpty() && stack.isDamageableItem() && getDurabilityLeft(stack) <= SAVED_DURABILITY;
	}


	// Whether the item is one the player chose to save, read through `isSettingOn`
	public static boolean isCovered(ItemStack stack, Predicate<BooleanSetting> isSettingOn) {

		if (!stack.isDamageableItem()) {
			return false;
		}
		if (isSettingOn.test(NAMED_ONLY) && !stack.has(DataComponents.CUSTOM_NAME)) {
			return false;
		}
		if (isSettingOn.test(ENCHANTED_ONLY) && !stack.isEnchanted()) {
			return false;
		}

		return isSettingOn.test(TIER_SETTINGS.get(ToolSaverTier.of(stack))) && isSettingOn.test(TYPE_SETTINGS.get(ToolSaverType.of(stack)));
	}


	// Called for every equipment lookup on a player, so the cheap checks come first
	public static boolean shouldHide(Player player, ItemStack stack) {

		if (!isAtSavedDurability(stack) || IS_BYPASSED.get()) {
			return false;
		}

		if (player instanceof ServerPlayer serverPlayer) {
			return ModFeatures.TOOL_SAVER.isEnabled() && PlayerOptions.isFeatureOn(serverPlayer, ModFeatures.TOOL_SAVER)
				&& isCovered(stack, setting -> PlayerOptions.getBoolean(serverPlayer, setting));
		}

		return player.level().isClientSide() && clientCheck.test(player, stack);
	}


	// The item really in the slot, saved or not
	public static ItemStack getRealItem(Player player, EquipmentSlot slot) {

		return runBypassed(() -> player.getItemBySlot(slot));
	}


	public static <T> T runBypassed(Supplier<T> action) {

		boolean wasBypassed = IS_BYPASSED.get();
		IS_BYPASSED.set(true);
		try {
			return action.get();
		} finally {
			IS_BYPASSED.set(wasBypassed);
		}
	}


	public static void setBypassed(boolean isBypassed) {

		IS_BYPASSED.set(isBypassed);
	}
}
