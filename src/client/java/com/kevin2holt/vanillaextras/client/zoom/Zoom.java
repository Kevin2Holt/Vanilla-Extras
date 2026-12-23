package com.kevin2holt.vanillaextras.client.zoom;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

// Hold the zoom key to magnify the view, with no upper limit. Scrolling while zoomed changes the
// magnification. Zooming always eases in and out over a few frames (smooth zoom isn't optional,
// per Kevin). Mouse speed scales down with the zoom so aiming stays steady.
public final class Zoom {
	private static final double SCROLL_STEP = 1.25;// each wheel notch multiplies or divides the magnification by this
	private static final double MAX_MAGNIFICATION = 100_000;// practical limit only, to keep the FOV math finite
	private static final double EASING_PER_TICK = 0.5;// fraction of the remaining distance covered each tick

	private static double targetMagnification = 1;
	private static double currentMagnification = 1;
	private static double previousMagnification = 1;
	private static boolean wasKeyDown;


	private Zoom() {
	}


	public static void register() {

		ClientTickEvents.END_CLIENT_TICK.register(Zoom::onClientTick);

		SettingsMenu.registerPage(ModFeatures.ZOOM, page -> {
			page.addSlider(ZoomSettings.START_MAGNIFICATION, Component.literal("Starting zoom"), value -> Component.literal(value + "x"),
				Component.literal("How far the view zooms in when you press the zoom key. Scroll while zooming to go further in or out."));
			page.addToggle(ZoomSettings.HIDE_HAND, Component.literal("Hide Hand While Zoomed"));
			page.addToggle(ZoomSettings.SCALE_MOUSE, Component.literal("Slower mouse while zoomed"),
				Component.literal("Scales mouse speed down with the zoom so small movements stay precise."));
		});
	}


	public static boolean isZooming() {

		return currentMagnification > 1.001 || targetMagnification > 1;
	}


	// The FOV to use for this frame, given the FOV vanilla worked out
	public static float applyToFov(float fov, float partialTicks) {

		double magnification = Mth.lerp(partialTicks, previousMagnification, currentMagnification);
		if (magnification <= 1) {
			return fov;
		}

		return (float) (fov / magnification);
	}


	// Mouse movement multiplier while zoomed (1 when not)
	public static double getMouseScale() {

		if (!ZoomSettings.SCALE_MOUSE.get() || currentMagnification <= 1) {
			return 1;
		}

		return 1 / currentMagnification;
	}


	public static boolean shouldHideHand() {

		return isZooming() && ZoomSettings.HIDE_HAND.get();
	}


	// Returns true when the scroll was used to change the zoom
	public static boolean onScroll(double scrollY) {

		if (targetMagnification <= 1 || scrollY == 0) {
			return false;
		}

		double factor = scrollY > 0 ? SCROLL_STEP : 1 / SCROLL_STEP;
		targetMagnification = Math.clamp(targetMagnification * factor, 1, MAX_MAGNIFICATION);
		return true;
	}



	private static void onClientTick(Minecraft client) {

		boolean isKeyDown = FeatureGate.isActive(ModFeatures.ZOOM) && client.gui.screen() == null && ModKeys.ZOOM.isDown();

		if (isKeyDown && !wasKeyDown) {
			targetMagnification = ZoomSettings.START_MAGNIFICATION.get();
		} else if (!isKeyDown) {
			targetMagnification = 1;
		}
		wasKeyDown = isKeyDown;

		previousMagnification = currentMagnification;
		currentMagnification += (targetMagnification - currentMagnification) * EASING_PER_TICK;
		if (Math.abs(currentMagnification - targetMagnification) < 0.001) {
			currentMagnification = targetMagnification;
		}
	}
}
