package com.kevin2holt.vanillaextras.client.movement;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.world.entity.player.Input;

// Walk, jump, and sprint while a menu that doesn't pause the game is open. Opening a screen
// releases every key binding, so movement is read straight from the keyboard instead; the
// key bindings themselves are left alone. Typing in a text box stops movement.
public final class MoveInMenus {
	private static final String FEATURE_KEY = ModFeatures.MOVE_IN_MENUS.configKey();

	public static final BooleanSetting ALLOW_JUMP = new BooleanSetting(FEATURE_KEY, "allowJump", true);
	public static final BooleanSetting ALLOW_SNEAK = new BooleanSetting(FEATURE_KEY, "allowSneak", false);
	public static final BooleanSetting HIDE_BACKGROUND = new BooleanSetting(FEATURE_KEY, "hideBackground", true);


	private MoveInMenus() {
	}


	// The movement keys as physically held, or null when movement in this screen isn't allowed
	public static Input readHeldKeys(Minecraft client) {

		Screen screen = client.gui.screen();
		if (!isMovementAllowed(screen)) {
			return null;
		}

		Options options = client.options;
		return new Input(
			isPhysicallyDown(options.keyUp),
			isPhysicallyDown(options.keyDown),
			isPhysicallyDown(options.keyLeft),
			isPhysicallyDown(options.keyRight),
			ALLOW_JUMP.get() && isPhysicallyDown(options.keyJump),
			ALLOW_SNEAK.get() && isPhysicallyDown(options.keyShift),
			isPhysicallyDown(options.keySprint)
		);
	}


	// Menus also use Space and the arrow keys to select and move between slots and buttons. While
	// one of those keys is moving the player, the menu must not react to it as well.
	public static boolean shouldHideKeyFromMenu(Minecraft client, KeyEvent event) {

		boolean isMenuKey = event.isSelection() || event.isLeft() || event.isRight() || event.isUp() || event.isDown();
		Screen screen = client.gui.screen();
		if (!isMenuKey || !isMovementAllowed(screen) || screen.isInputCaptured()) {
			return false;
		}

		Options options = client.options;
		return options.keyUp.matches(event) || options.keyDown.matches(event) || options.keyLeft.matches(event) || options.keyRight.matches(event)
			|| (ALLOW_JUMP.get() && options.keyJump.matches(event))
			|| (ALLOW_SNEAK.get() && options.keyShift.matches(event));
	}


	public static boolean shouldHideBackground(Screen screen) {

		return HIDE_BACKGROUND.get() && isMovementAllowed(screen);
	}



	private static boolean isMovementAllowed(Screen screen) {

		if (screen == null || screen.isPauseScreen() || !FeatureGate.isActive(ModFeatures.MOVE_IN_MENUS)) {
			return false;
		}
		if (Minecraft.getInstance().player == null) {
			return false;
		}

		// Keys typed into a text box (chat, anvil name, creative search) must not move the player
		return !(screen.getFocused() instanceof EditBox);
	}


	private static boolean isPhysicallyDown(KeyMapping keyMapping) {

		InputConstants.Key boundKey = KeyMappingHelper.getBoundKeyOf(keyMapping);
		if (boundKey.getType() != InputConstants.Type.KEYBOARD || boundKey.getValue() == InputConstants.UNKNOWN.getValue()) {
			return false;
		}

		return InputConstants.isKeyDown(boundKey.getValue());
	}
}
