package com.kevin2holt.vanillaextras.client.settings;

import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.config.IntSetting;
import com.kevin2holt.vanillaextras.feature.SubFeature;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;

// Collects the rows of one settings page, top to bottom. Tooltips are optional (null for none).
public final class SettingsPageBuilder {
	private final List<SettingsEntry> entries = new ArrayList<>();


	public SettingsPageBuilder addHeader(Component text) {

		this.entries.add(new SettingsEntry.Header(text));
		return this;
	}


	public SettingsPageBuilder addSlider(IntSetting setting, Component label) {

		return this.addSlider(setting, label, value -> Component.literal(Integer.toString(value)), null);
	}


	public SettingsPageBuilder addSlider(IntSetting setting, Component label, Component tooltip) {

		return this.addSlider(setting, label, value -> Component.literal(Integer.toString(value)), tooltip);
	}


	// valueText turns the current number into what the slider shows after "label: "
	public SettingsPageBuilder addSlider(IntSetting setting, Component label, IntFunction<Component> valueText) {

		return this.addSlider(setting, label, valueText, null);
	}


	public SettingsPageBuilder addSlider(IntSetting setting, Component label, IntFunction<Component> valueText, Component tooltip) {

		this.entries.add(new SettingsEntry.Slider(setting, label, valueText, tooltip));
		return this;
	}


	public SettingsPageBuilder addToggle(BooleanSetting setting, Component label) {

		return this.addToggle(setting, label, null);
	}


	public SettingsPageBuilder addToggle(BooleanSetting setting, Component label, Component tooltip) {

		this.entries.add(new SettingsEntry.Toggle(setting, label, tooltip));
		return this;
	}


	// A sub-feature's on/off switch, marked when gating or Safe-Mode is holding it off
	public SettingsPageBuilder addSubFeatureToggle(SubFeature subFeature, Component tooltip) {

		this.entries.add(new SettingsEntry.SubFeatureToggle(subFeature, tooltip));
		return this;
	}


	// A button that cycles an IntSetting through choiceNames (value 0 = first name)
	public SettingsPageBuilder addChoice(IntSetting setting, Component label, List<Component> choiceNames, Component tooltip) {

		this.entries.add(new SettingsEntry.Choice(setting, label, choiceNames, tooltip));
		return this;
	}


	// A button that opens another screen; the factory gets the current screen as its parent
	public SettingsPageBuilder addScreenButton(Component label, Function<Screen, Screen> screenFactory, Component tooltip) {

		this.entries.add(new SettingsEntry.ScreenButton(label, screenFactory, tooltip));
		return this;
	}


	// A collapsible heading; its rows are hidden until the heading is clicked
	public SettingsPageBuilder addSection(Component title, Consumer<SettingsPageBuilder> contents) {

		SettingsPageBuilder sectionBuilder = new SettingsPageBuilder();
		contents.accept(sectionBuilder);
		this.entries.add(new SettingsEntry.Section(title, sectionBuilder.getEntries()));
		return this;
	}


	List<SettingsEntry> getEntries() {

		return List.copyOf(this.entries);
	}



	sealed interface SettingsEntry {
		record Header(Component text) implements SettingsEntry {
		}

		record Slider(IntSetting setting, Component label, IntFunction<Component> valueText, Component tooltip) implements SettingsEntry {
		}

		record Toggle(BooleanSetting setting, Component label, Component tooltip) implements SettingsEntry {
		}

		record SubFeatureToggle(SubFeature subFeature, Component tooltip) implements SettingsEntry {
		}

		record Choice(IntSetting setting, Component label, List<Component> choiceNames, Component tooltip) implements SettingsEntry {
		}

		record ScreenButton(Component label, Function<Screen, Screen> screenFactory, Component tooltip) implements SettingsEntry {
		}

		record Section(Component title, List<SettingsEntry> entries) implements SettingsEntry {
		}
	}
}
