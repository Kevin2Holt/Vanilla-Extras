package com.kevin2holt.vanillaextras.client.settings;

import com.kevin2holt.vanillaextras.config.GlobalSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

// Root of the settings menu: the feature toggles first, then Anticheat Safe-Mode, then one
// button per registered page
public class ExtrasSettingsScreen extends OptionsSubScreen {
	private static final Component FEATURE_TOGGLES_TITLE = Component.literal("Feature Toggles");
	private static final Component SAFE_MODE_LABEL = Component.literal("Anticheat Safe-Mode");
	private static final Component SAFE_MODE_TOOLTIP = Component.literal(
		"Temporarily turns off every feature that could set off a server's anticheat (Mouse Tweaks, "
		+ "Move in Menus, Accurate Block Placement, Fast Block Breaking, Allow Menus in Portals, Auto Sprint, "
		+ "and Auto-Run). Your own toggles are kept and come back when this is turned off.");
	private static final Component PAGES_HEADER = Component.literal("Feature Settings");


	public ExtrasSettingsScreen(Screen parentScreen) {

		super(parentScreen, Minecraft.getInstance().options, SettingsMenu.MENU_TITLE);
	}


	@Override
	protected void addOptions() {

		this.list.addBig(this.createPageButton(FEATURE_TOGGLES_TITLE, () -> new FeatureTogglesScreen(this, FEATURE_TOGGLES_TITLE)));
		this.list.addBig(SettingsWidgets.createToggle(
			SettingsWidgets.FULL_WIDTH,
			GlobalSettings.ANTICHEAT_SAFE_MODE::get,
			GlobalSettings.ANTICHEAT_SAFE_MODE::set,
			isOn -> SettingsWidgets.formatOnOff(SAFE_MODE_LABEL, isOn),
			SAFE_MODE_TOOLTIP
		));

		this.list.addHeader(PAGES_HEADER);
		for (SettingsMenu.SettingsPage page : SettingsMenu.getRegisteredPages()) {
			this.list.addBig(this.createPageButton(page.title(), () -> new SettingsPageScreen(this, page)));
		}
	}


	private Button createPageButton(Component title, Supplier<Screen> screenFactory) {

		return Button.builder(title, button -> SettingsMenu.openScreen(screenFactory.get()))
			.width(SettingsWidgets.FULL_WIDTH)
			.build();
	}
}
