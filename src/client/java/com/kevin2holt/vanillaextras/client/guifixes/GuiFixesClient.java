package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.client.settings.SettingsPageBuilder;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.feature.SubFeature;
import net.minecraft.network.chat.Component;

import java.util.Map;

// GUI Fixes, client side: registers every fix and the settings page, where each group of fixes
// is a collapsible section
public final class GuiFixesClient {

	private static final Map<SubFeature, String> FIX_DESCRIPTIONS = Map.ofEntries(
		Map.entry(GuiFixes.MOUNT_HUD, "While riding, your food bar stays in its usual place with the mount's hearts above it, and the jump bar replaces the experience bar only while you charge a jump."),
		Map.entry(GuiFixes.STACKED_STAT_BARS, "Health, absorption, armor, and toughness past 20 stack in one row in a new color per layer, with a count. Lost extra hearts flash before they go. Adds a toughness bar above the armor bar."),
		Map.entry(GuiFixes.FOOD_STATS_PREVIEW, "Food tooltips show hunger and saturation as icons. The hunger bar shows saturation (gold outline), exhaustion (gray bar), and flashes what held food would add. Exact values need the mod on the server."),
		Map.entry(GuiFixes.EFFECT_TIMERS, "Time left under each effect icon in the top-right corner."),
		Map.entry(GuiFixes.PLAYER_PING_DISPLAY, "The tab list shows each player's ping in milliseconds, color-coded, instead of signal bars."),
		Map.entry(GuiFixes.SLEEP_COUNTDOWN, "When a bed says you can only sleep at night, it also says how long until you can."),
		Map.entry(GuiFixes.HELD_ITEMS_IN_BOATS, "Rowing a boat no longer hides the items in your hands."),
		Map.entry(GuiFixes.IMPROVED_ADVANCEMENTS, "The advancements window grows to fill the screen."),
		Map.entry(GuiFixes.IMPROVED_STATISTICS, "A statistics screen with search and sorting, and a Share button. Sharing needs the mod on the server, which also adds /statistics."),
		Map.entry(GuiFixes.KEEP_SERVER_LIST_SCROLL, "Refreshing the Multiplayer screen keeps your place in the server list."),
		Map.entry(GuiFixes.NO_TRANSITIONS, "Skips the title screen fade-in and the loading screen fades."),
		Map.entry(GuiFixes.DARK_LOADING_SCREEN, "The loading screen uses a dark gray background and bar instead of red."),
		Map.entry(GuiFixes.NO_REPORT_BUTTON, "Removes the Player Reporting button from the pause menu."),
		Map.entry(GuiFixes.HIDE_REALMS_NOTIFICATIONS, "Hides the Realms notification icons on the title screen. The Realms button stays."),
		Map.entry(GuiFixes.HIDE_PACK_VERSION_WARNINGS, "Resource packs made for other versions no longer get the red warning or the confirm popup."),
		Map.entry(GuiFixes.SERVER_PACK_CONTROL, "A server's resource pack shows in the pack menu like any other, so you can move it or turn it off."),
		Map.entry(GuiFixes.FASTER_SERVER_PINGING, "Servers added by IP address ping faster by skipping a slow reverse DNS lookup."),
		Map.entry(GuiFixes.ACCURATE_ARROW_TIPS, "Bows and crossbows show the arrow they'll fire: tipped arrows in their potion color, or spectral. Other players' bows need the mod on the server."),
		Map.entry(GuiFixes.MAP_SLOT_PREVIEWS, "Filled maps show their picture in inventory and hotbar slots (for maps your game has loaded)."),
		Map.entry(GuiFixes.AXOLOTL_BUCKET_VARIANTS, "Buckets of axolotl show the axolotl's color, using the vanilla bucket art recolored."),
		Map.entry(GuiFixes.NUMERIC_ENCHANTMENT_LEVELS, "Enchantment levels show as 1, 2, 3 instead of I, II, III."),
		Map.entry(GuiFixes.NUMERIC_EFFECT_LEVELS, "Effect levels show as 1, 2, 3 instead of I, II, III.")
	);


	private GuiFixesClient() {
	}


	public static void register() {

		StatBars.register();
		FoodStatsPreview.register();
		EffectTimers.register();
		SleepCountdown.register();
		ServerPackControl.register();
		MenuCleanup.register();
		ItemFixes.register();

		SettingsMenu.registerPage(ModFeatures.GUI_FIXES, page -> {
			for (GuiFixes.Group group : GuiFixes.ALL_GROUPS) {
				page.addSection(Component.literal(group.title()), section -> addGroup(section, group));
			}
		});
	}



	private static void addGroup(SettingsPageBuilder section, GuiFixes.Group group) {

		for (SubFeature fix : group.fixes()) {
			section.addSubFeatureToggle(fix, Component.literal(FIX_DESCRIPTIONS.getOrDefault(fix, "")));

			if (fix == GuiFixes.STACKED_STAT_BARS) {
				section.addToggle(StatBars.SHOW_LAYER_COUNT, Component.literal("  Layer count"),
					Component.literal("Shows how many layers a stacked bar has, like \"x2\", to its left."));
			}
			if (fix == GuiFixes.FOOD_STATS_PREVIEW) {
				section.addToggle(FoodStatsPreview.APPROXIMATE_SATURATION, Component.literal("  Approximate saturation"),
					Component.literal("On servers without the mod, show the saturation your game last heard about. It can be out of date, since vanilla rarely sends it."));
			}
		}
	}
}
