package com.kevin2holt.vanillaextras.client.settings;

import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.Feature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// Entry point for the in-game settings menu. Features with options call registerPage once from
// onInitializeClient; each page becomes a button on the root screen, after the feature toggles.
public final class SettingsMenu {
	public static final Component MENU_TITLE = Component.literal("Vanilla Extras");
	public static final Component OPTIONS_BUTTON_LABEL = Component.literal("Extras");

	// Config-only: adds an "Extras" button to the vanilla Options screen
	public static final BooleanSetting SHOW_OPTIONS_SCREEN_BUTTON = new BooleanSetting("settingsMenu", "showOptionsScreenButton", false);

	private static final List<SettingsPage> REGISTERED_PAGES = new ArrayList<>();


	private SettingsMenu() {
	}


	// contents runs every time the page opens, so it always shows current values
	public static void registerPage(Component title, Consumer<SettingsPageBuilder> contents) {

		REGISTERED_PAGES.add(new SettingsPage(title, null, contents));
	}


	// A page for one feature: titled with its name, with a note at the top while gating or
	// Safe-Mode is holding the feature off
	public static void registerPage(Feature feature, Consumer<SettingsPageBuilder> contents) {

		REGISTERED_PAGES.add(new SettingsPage(Component.literal(feature.displayName()), feature, contents));
	}


	public static List<SettingsPage> getRegisteredPages() {

		return List.copyOf(REGISTERED_PAGES);
	}


	public static Screen createRootScreen(Screen parentScreen) {

		return new ExtrasSettingsScreen(parentScreen);
	}


	public static void openScreen(Screen screen) {

		Minecraft.getInstance().gui.setScreen(screen);
	}



	// feature: the feature this page belongs to, or null for a page that isn't one feature's
	public record SettingsPage(Component title, Feature feature, Consumer<SettingsPageBuilder> contents) {
	}
}
