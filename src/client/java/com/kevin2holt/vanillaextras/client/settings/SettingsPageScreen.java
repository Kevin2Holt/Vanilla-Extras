package com.kevin2holt.vanillaextras.client.settings;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// One feature's options page, built from what the feature registered with SettingsMenu.
// Sections start collapsed; which ones are open is remembered until the game closes.
public class SettingsPageScreen extends OptionsSubScreen {
	private static final Set<String> EXPANDED_SECTIONS = new HashSet<>();
	private static final String EXPANDED_ARROW = "▼ ";
	private static final String COLLAPSED_ARROW = "▶ ";

	private final SettingsMenu.SettingsPage page;


	public SettingsPageScreen(Screen parentScreen, SettingsMenu.SettingsPage page) {

		super(parentScreen, Minecraft.getInstance().options, page.title());
		this.page = page;
	}


	@Override
	protected void addOptions() {

		if (this.page.feature() != null) {
			Component gateNote = SettingsWidgets.describeGateState(FeatureGate.getState(this.page.feature()));
			if (gateNote != null) {
				this.list.addHeader(gateNote);
			}
		}

		SettingsPageBuilder builder = new SettingsPageBuilder();
		this.page.contents().accept(builder);
		this.addEntries(builder.getEntries());
	}



	private void addEntries(List<SettingsPageBuilder.SettingsEntry> entries) {

		for (SettingsPageBuilder.SettingsEntry entry : entries) {
			switch (entry) {
				case SettingsPageBuilder.SettingsEntry.Header header -> this.list.addHeader(header.text());
				case SettingsPageBuilder.SettingsEntry.Slider slider -> this.list.addBig(SettingsWidgets.createSlider(
					SettingsWidgets.FULL_WIDTH, slider.setting(), slider.label(), slider.valueText(), slider.tooltip()));
				case SettingsPageBuilder.SettingsEntry.Toggle toggle -> this.list.addBig(SettingsWidgets.createToggle(
					SettingsWidgets.FULL_WIDTH, toggle.setting()::get, toggle.setting()::set,
					isOn -> SettingsWidgets.formatOnOff(toggle.label(), isOn), toggle.tooltip()));
				case SettingsPageBuilder.SettingsEntry.SubFeatureToggle subToggle -> this.list.addBig(SettingsWidgets.createSubFeatureToggle(
					SettingsWidgets.FULL_WIDTH, subToggle.subFeature(), subToggle.tooltip()));
				case SettingsPageBuilder.SettingsEntry.Choice choice -> this.list.addBig(SettingsWidgets.createChoice(
					SettingsWidgets.FULL_WIDTH, choice.setting(), choice.label(), choice.choiceNames(), choice.tooltip()));
				case SettingsPageBuilder.SettingsEntry.ScreenButton screenButton -> {
					Button button = Button.builder(screenButton.label(), clicked -> SettingsMenu.openScreen(screenButton.screenFactory().apply(this)))
						.width(SettingsWidgets.FULL_WIDTH)
						.build();
					SettingsWidgets.applyTooltip(button, screenButton.tooltip());
					this.list.addBig(button);
				}
				case SettingsPageBuilder.SettingsEntry.Section section -> this.addSection(section);
			}
		}
	}


	private void addSection(SettingsPageBuilder.SettingsEntry.Section section) {

		String sectionId = this.page.title().getString() + "/" + section.title().getString();
		boolean isExpanded = EXPANDED_SECTIONS.contains(sectionId);
		Component label = Component.literal(isExpanded ? EXPANDED_ARROW : COLLAPSED_ARROW).append(section.title());

		this.list.addBig(Button.builder(label, clicked -> {
			if (!EXPANDED_SECTIONS.remove(sectionId)) {
				EXPANDED_SECTIONS.add(sectionId);
			}
			this.rebuildKeepingScroll();
		}).width(SettingsWidgets.FULL_WIDTH).build());

		if (isExpanded) {
			this.addEntries(section.entries());
		}
	}


	private void rebuildKeepingScroll() {

		double scrollAmount = this.list == null ? 0 : this.list.scrollAmount();
		// Vanilla only empties the screen, not this layout, and would add a second list under the old one
		this.layout.removeChildren();
		this.rebuildWidgets();
		if (this.list != null) {
			this.list.setScrollAmount(scrollAmount);
		}
	}
}
