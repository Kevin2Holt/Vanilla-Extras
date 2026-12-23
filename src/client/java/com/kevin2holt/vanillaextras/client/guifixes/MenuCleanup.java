package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.List;

// No Report Button: hides the button that leads to player reporting in the pause menu (named
// "Other Players" since 26.4) and re-centers the icon buttons left in its row
public final class MenuCleanup {
	private static final String REPORT_BUTTON_KEY = "menu.other_players";


	private MenuCleanup() {
	}


	public static void register() {

		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof PauseScreen && FeatureGate.isActive(GuiFixes.NO_REPORT_BUTTON)) {
				hideReportButton(Screens.getWidgets(screen));
			}
		});
	}



	private static void hideReportButton(List<AbstractWidget> widgets) {

		AbstractWidget reportButton = null;
		for (AbstractWidget widget : widgets) {
			if (widget.getMessage().getContents() instanceof TranslatableContents contents && contents.getKey().equals(REPORT_BUTTON_KEY)) {
				reportButton = widget;
				break;
			}
		}
		if (reportButton == null) {
			return;
		}

		reportButton.setVisible(false);
		reportButton.active = false;

		// Close the gap from both sides, so the row stays centered
		int freedSpace = reportButton.getWidth() + findGapToNeighbor(widgets, reportButton);
		for (AbstractWidget widget : widgets) {
			if (widget == reportButton || widget.getY() != reportButton.getY()) {
				continue;
			}

			boolean isLeftOfButton = widget.getX() < reportButton.getX();
			widget.setX(widget.getX() + (isLeftOfButton ? freedSpace / 2 : -freedSpace / 2));
		}
	}


	// Space between the button and the closest widget in its row, or 0 when it is alone
	private static int findGapToNeighbor(List<AbstractWidget> widgets, AbstractWidget button) {

		int smallestGap = Integer.MAX_VALUE;
		for (AbstractWidget widget : widgets) {
			if (widget == button || widget.getY() != button.getY()) {
				continue;
			}

			boolean isLeftOfButton = widget.getX() < button.getX();
			int gap = isLeftOfButton
				? button.getX() - (widget.getX() + widget.getWidth())
				: widget.getX() - (button.getX() + button.getWidth());
			smallestGap = Math.min(smallestGap, gap);
		}

		return smallestGap == Integer.MAX_VALUE ? 0 : smallestGap;
	}
}
