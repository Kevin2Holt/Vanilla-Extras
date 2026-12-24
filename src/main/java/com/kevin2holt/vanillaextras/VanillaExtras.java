package com.kevin2holt.vanillaextras;

import com.kevin2holt.vanillaextras.beacon.SaturationBeacon;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.network.FeatureSync;
import com.kevin2holt.vanillaextras.network.PlayerOptions;
import com.kevin2holt.vanillaextras.packets.LargePackets;
import com.kevin2holt.vanillaextras.refill.AutoRefill;
import com.kevin2holt.vanillaextras.shulker.QuickContainerAccess;
import com.kevin2holt.vanillaextras.toolsaver.ToolSaver;
import com.kevin2holt.vanillaextras.guifixes.FoodStatsSync;
import com.kevin2holt.vanillaextras.guifixes.LoadedArrowSync;
import com.kevin2holt.vanillaextras.guifixes.StatisticsSharing;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VanillaExtras implements ModInitializer {
	public static final String MOD_ID = "vanilla-extras";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {

		ModFeatures.loadAllToggles();
		FeatureSync.register();
		PlayerOptions.register();
		LargePackets.register();
		AutoRefill.register();
		SaturationBeacon.register();
		QuickContainerAccess.register();
		FoodStatsSync.register();
		StatisticsSharing.register();
		LoadedArrowSync.register();
		ToolSaver.register();

		LOGGER.info("Vanilla Extras initialized");
	}
}
