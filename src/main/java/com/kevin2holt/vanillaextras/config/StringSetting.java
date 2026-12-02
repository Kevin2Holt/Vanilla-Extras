package com.kevin2holt.vanillaextras.config;

// A text option for one feature, stored in config/vanilla-extras.json under
// "settings" -> featureKey -> settingKey
public record StringSetting(String featureKey, String settingKey, String defaultValue) {

	public String get() {

		return FeatureConfig.getStringSetting(this.featureKey, this.settingKey, this.defaultValue);
	}


	public void set(String value) {

		FeatureConfig.setStringSetting(this.featureKey, this.settingKey, value);
	}
}
