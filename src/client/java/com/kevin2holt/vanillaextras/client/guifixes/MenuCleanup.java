package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.List;

// No Report Button: hides the Player Reporting button in the pause menu and re-centers the
// icon buttons left in its row
public final class MenuCleanup {
	private static final String REPORT_BUTTON_KEY = "menu.playerReporting";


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

		// Shift the rest of the row by half the space the hidden button left
		AbstractWidget closestLeftNeighbor = null;
		for (AbstractWidget widget : widgets) {
			if (widget != reportButton && widget.getY() == reportButton.getY() && widget.getX() < reportButton.getX()
				&& (closestLeftNeighbor == null || widget.getX() > closestLeftNeighbor.getX())) {
				closestLeftNeighbor = widget;
			}
		}
		if (closestLeftNeighbor == null) {
			return;
		}

		int freedSpace = reportButton.getX() + reportButton.getWidth() - (closestLeftNeighbor.getX() + closestLeftNeighbor.getWidth());
		for (AbstractWidget widget : widgets) {
			if (widget != reportButton && widget.getY() == reportButton.getY() && widget.getX() < reportButton.getX()) {
				widget.setX(widget.getX() + freedSpace / 2);
			}
		}
	}
}
