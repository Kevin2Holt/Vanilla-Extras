package com.kevin2holt.vanillaextras.feature;

import java.util.List;

// The individual fixes inside GUI Fixes, grouped the way the settings page shows them
// (collapsible HUD, Screens, Menu Cleanup, and Items sections).
public final class GuiFixes {
	private static final Feature PARENT = ModFeatures.GUI_FIXES;

	// HUD
	public static final SubFeature MOUNT_HUD = SubFeature.create(PARENT, "mountHud", "Mount HUD Overlap Fix", true);
	public static final SubFeature STACKED_STAT_BARS = SubFeature.create(PARENT, "stackedStatBars", "Stacked Stat Bars", true);
	public static final SubFeature FOOD_STATS_PREVIEW = SubFeature.create(PARENT, "foodStatsPreview", "Food Stats Preview", true);
	public static final SubFeature EFFECT_TIMERS = SubFeature.create(PARENT, "effectTimers", "Effect Timers", true);
	public static final SubFeature PLAYER_PING_DISPLAY = SubFeature.create(PARENT, "playerPingDisplay", "Player Ping Display", true);
	public static final SubFeature SLEEP_COUNTDOWN = SubFeature.create(PARENT, "sleepCountdown", "Sleep Countdown", true);
	public static final SubFeature HELD_ITEMS_IN_BOATS = SubFeature.create(PARENT, "heldItemsInBoats", "Held Items in Boats", true);

	// Screens
	public static final SubFeature IMPROVED_ADVANCEMENTS = SubFeature.create(PARENT, "improvedAdvancementsScreen", "Improved Advancements Screen", true);
	public static final SubFeature IMPROVED_STATISTICS = SubFeature.create(PARENT, "improvedStatisticsScreen", "Improved Statistics Screen", true);
	public static final SubFeature KEEP_SERVER_LIST_SCROLL = SubFeature.create(PARENT, "keepServerListScroll", "Keep Server List Scroll", true);
	public static final SubFeature NO_TRANSITIONS = SubFeature.create(PARENT, "noTransitions", "No Transitions", false);
	public static final SubFeature DARK_LOADING_SCREEN = SubFeature.create(PARENT, "darkLoadingScreen", "Dark Loading Screen", false);

	// Menu Cleanup
	public static final SubFeature NO_REPORT_BUTTON = SubFeature.create(PARENT, "noReportButton", "No Report Button", true);
	public static final SubFeature HIDE_REALMS_NOTIFICATIONS = SubFeature.create(PARENT, "hideRealmsNotifications", "Hide Realms Notifications", true);
	public static final SubFeature HIDE_PACK_VERSION_WARNINGS = SubFeature.create(PARENT, "hidePackVersionWarnings", "Hide Pack Version Warnings", true);
	public static final SubFeature SERVER_PACK_CONTROL = SubFeature.create(PARENT, "serverPackControl", "Server Pack Control", true);
	public static final SubFeature FASTER_SERVER_PINGING = SubFeature.create(PARENT, "fasterServerPinging", "Faster Server Pinging", true);

	// Items
	public static final SubFeature ACCURATE_ARROW_TIPS = SubFeature.create(PARENT, "accurateArrowTips", "Accurate Arrow Tips", true);
	public static final SubFeature MAP_SLOT_PREVIEWS = SubFeature.create(PARENT, "mapSlotPreviews", "Map Slot Previews", true);
	public static final SubFeature AXOLOTL_BUCKET_VARIANTS = SubFeature.create(PARENT, "axolotlBucketVariants", "Axolotl Bucket Variants", true);
	public static final SubFeature NUMERIC_ENCHANTMENT_LEVELS = SubFeature.create(PARENT, "numericEnchantmentLevels", "Regular Numbers: Enchantments", true);
	public static final SubFeature NUMERIC_EFFECT_LEVELS = SubFeature.create(PARENT, "numericEffectLevels", "Regular Numbers: Effects", true);

	public static final List<Group> ALL_GROUPS = List.of(
		new Group("HUD", List.of(MOUNT_HUD, STACKED_STAT_BARS, FOOD_STATS_PREVIEW, EFFECT_TIMERS, PLAYER_PING_DISPLAY, SLEEP_COUNTDOWN, HELD_ITEMS_IN_BOATS)),
		new Group("Screens", List.of(IMPROVED_ADVANCEMENTS, IMPROVED_STATISTICS, KEEP_SERVER_LIST_SCROLL, NO_TRANSITIONS, DARK_LOADING_SCREEN)),
		new Group("Menu Cleanup", List.of(NO_REPORT_BUTTON, HIDE_REALMS_NOTIFICATIONS, HIDE_PACK_VERSION_WARNINGS, SERVER_PACK_CONTROL, FASTER_SERVER_PINGING)),
		new Group("Items", List.of(ACCURATE_ARROW_TIPS, MAP_SLOT_PREVIEWS, AXOLOTL_BUCKET_VARIANTS, NUMERIC_ENCHANTMENT_LEVELS, NUMERIC_EFFECT_LEVELS))
	);


	private GuiFixes() {
	}



	public record Group(String title, List<SubFeature> fixes) {
	}
}
