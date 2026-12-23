package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;

// Player Ping Display: each player's ping in the tab list as a colored number of milliseconds
public final class PlayerPingDisplay {
	private static final String WIDEST_TEXT = "9999ms";
	private static final int VANILLA_ICON_WIDTH = 10;
	private static final int RIGHT_PADDING = 1;

	// Upper bounds (ms) for each color, matching vanilla's signal-bar steps
	private static final int[] PING_LIMITS_MS = { 150, 300, 600, 1000 };
	private static final int[] PING_COLORS = { 0xFF55FF55, 0xFFFFFF55, 0xFFFFAA00, 0xFFFF5555 };
	private static final int VERY_HIGH_PING_COLOR = 0xFFAA0000;
	private static final int UNKNOWN_PING_COLOR = 0xFFAAAAAA;


	private PlayerPingDisplay() {
	}


	public static int getExtraColumnWidth() {

		if (!FeatureGate.isActive(GuiFixes.PLAYER_PING_DISPLAY)) {
			return 0;
		}

		return Minecraft.getInstance().font.width(WIDEST_TEXT) - VANILLA_ICON_WIDTH;
	}


	// Returns true when it drew the ping (in place of vanilla's icon)
	public static boolean drawPing(GuiGraphicsExtractor graphics, int slotWidth, int xo, int yo, PlayerInfo info) {

		if (!FeatureGate.isActive(GuiFixes.PLAYER_PING_DISPLAY)) {
			return false;
		}

		int latency = info.getLatency();
		String text = latency < 0 ? "?" : latency + "ms";
		int color = latency < 0 ? UNKNOWN_PING_COLOR : getPingColor(latency);
		Minecraft minecraft = Minecraft.getInstance();
		graphics.text(minecraft.font, text, xo + slotWidth - RIGHT_PADDING - minecraft.font.width(text), yo, color, true);
		return true;
	}



	private static int getPingColor(int latencyMs) {

		for (int step = 0; step < PING_LIMITS_MS.length; step++) {
			if (latencyMs < PING_LIMITS_MS[step]) {
				return PING_COLORS[step];
			}
		}

		return VERY_HIGH_PING_COLOR;
	}
}
