package com.kevin2holt.vanillaextras.client.settings;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.config.IntSetting;
import com.kevin2holt.vanillaextras.feature.SubFeature;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Supplier;

// Widget factories shared by every settings screen
public final class SettingsWidgets {
	public static final int FULL_WIDTH = 310;// matches vanilla's wide option rows
	public static final int HALF_WIDTH = 150;// matches vanilla's two-column option rows
	public static final int ROW_HEIGHT = 20;

	private static final Component GATED_MARKER = Component.literal(" (temporarily off)").withStyle(ChatFormatting.YELLOW);


	private SettingsWidgets() {
	}


	public static Component formatLabeledValue(Component label, Component value) {

		return CommonComponents.optionNameValue(label, value);
	}


	public static Component formatOnOff(Component label, boolean isOn) {

		return formatLabeledValue(label, isOn ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
	}


	public static void applyTooltip(AbstractWidget widget, Component tooltip) {

		if (tooltip != null) {
			widget.setTooltip(Tooltip.create(tooltip));
		}
	}


	// An on/off button. messageForValue builds the button text, so callers can add markers
	// (like a restart note) without a separate widget.
	public static Button createToggle(int width, Supplier<Boolean> currentValue, Consumer<Boolean> valueSetter, Function<Boolean, Component> messageForValue, Component tooltip) {

		Button toggle = Button.builder(messageForValue.apply(currentValue.get()), button -> {
			boolean newValue = !currentValue.get();
			valueSetter.accept(newValue);
			button.setMessage(messageForValue.apply(newValue));
		}).width(width).build();

		applyTooltip(toggle, tooltip);
		return toggle;
	}


	// A note explaining why something that is turned on isn't running, or null when nothing is holding it off
	public static Component describeGateState(FeatureGate.State state) {

		return switch (state) {
			case NO_SERVER_MOD -> Component.literal("Temporarily disabled: this server doesn't have Vanilla Extras.").withStyle(ChatFormatting.YELLOW);
			case OFF_ON_SERVER -> Component.literal("Temporarily disabled: this server has it turned off.").withStyle(ChatFormatting.YELLOW);
			case SAFE_MODE -> Component.literal("Temporarily disabled by Anticheat Safe-Mode.").withStyle(ChatFormatting.YELLOW);
			case ACTIVE, TURNED_OFF -> null;
		};
	}


	// Appends the "(temporarily off)" marker to a toggle's text when it is on but held off
	public static Component markIfGated(Component message, boolean isOn, FeatureGate.State state) {

		if (isOn && describeGateState(state) != null) {
			return message.copy().append(GATED_MARKER);
		}

		return message;
	}


	// Joins the gating reason (if any) under the regular tooltip
	public static Component combineTooltip(Component tooltip, FeatureGate.State state) {

		Component gateNote = describeGateState(state);
		if (gateNote == null) {
			return tooltip;
		}
		if (tooltip == null) {
			return gateNote;
		}

		return tooltip.copy().append("\n\n").append(gateNote);
	}


	public static Button createSubFeatureToggle(int width, SubFeature subFeature, Component tooltip) {

		Component label = Component.literal(subFeature.displayName());
		return createToggle(
			width,
			subFeature.toggle()::get,
			subFeature.toggle()::set,
			isOn -> markIfGated(formatOnOff(label, isOn), isOn, getOwnGateState(subFeature)),
			combineTooltip(tooltip, getOwnGateState(subFeature))
		);
	}


	// A button that steps through choiceNames each click, saving the index in the setting
	public static Button createChoice(int width, IntSetting setting, Component label, List<Component> choiceNames, Component tooltip) {

		Button choice = Button.builder(formatChoice(label, choiceNames, setting.get()), button -> {
			int nextValue = (setting.get() + 1) % choiceNames.size();
			setting.set(nextValue);
			button.setMessage(formatChoice(label, choiceNames, nextValue));
		}).width(width).build();

		applyTooltip(choice, tooltip);
		return choice;
	}


	public static AbstractWidget createSlider(int width, IntSetting setting, Component label, IntFunction<Component> valueText, Component tooltip) {

		IntSettingSlider slider = new IntSettingSlider(width, setting, label, valueText);
		applyTooltip(slider, tooltip);
		return slider;
	}



	private static Component formatChoice(Component label, List<Component> choiceNames, int value) {

		return formatLabeledValue(label, choiceNames.get(Math.clamp(value, 0, choiceNames.size() - 1)));
	}


	// The sub-feature's state, ignoring its parent being switched off (the parent has its own toggle)
	private static FeatureGate.State getOwnGateState(SubFeature subFeature) {

		FeatureGate.State state = FeatureGate.getState(subFeature);
		return state == FeatureGate.State.TURNED_OFF ? FeatureGate.State.ACTIVE : state;
	}



	// Slider bound to an IntSetting; saves whenever the whole-number value changes
	private static final class IntSettingSlider extends AbstractSliderButton {
		private final IntSetting setting;
		private final Component label;
		private final IntFunction<Component> valueText;
		private int savedValue;


		private IntSettingSlider(int width, IntSetting setting, Component label, IntFunction<Component> valueText) {

			super(0, 0, width, ROW_HEIGHT, Component.empty(), convertToSliderPosition(setting, setting.get()));
			this.setting = setting;
			this.label = label;
			this.valueText = valueText;
			this.savedValue = setting.get();
			this.updateMessage();
		}


		private static double convertToSliderPosition(IntSetting setting, int value) {

			int range = setting.maxValue() - setting.minValue();
			if (range <= 0) {
				return 0;
			}

			return (double) (value - setting.minValue()) / range;
		}


		private int getSelectedValue() {

			int range = this.setting.maxValue() - this.setting.minValue();
			return this.setting.minValue() + (int) Math.round(this.value * range);
		}


		@Override
		protected void updateMessage() {

			this.setMessage(formatLabeledValue(this.label, this.valueText.apply(this.getSelectedValue())));
		}


		@Override
		protected void applyValue() {

			int selectedValue = this.getSelectedValue();
			if (selectedValue != this.savedValue) {
				this.setting.set(selectedValue);
				this.savedValue = selectedValue;
			}
		}
	}
}
