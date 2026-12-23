package com.kevin2holt.vanillaextras.client.account;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.mixin.DisconnectedScreenAccessor;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.config.StringSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

// Account Re-Login: sign back in to Microsoft without restarting when a server says
// "invalid session". Adds an Account button to the Multiplayer screen and a "Sign in again"
// button to the invalid-session error screen.
//
// Signing in from inside the game needs an Azure app ID that Mojang has approved for Minecraft
// (settings.accountReLogin.appId). Without one, the screens explain how to sign in again
// through the launcher instead.
public final class AccountReLogin {
	private static final String FEATURE_KEY = ModFeatures.ACCOUNT_RE_LOGIN.configKey();
	private static final String INVALID_SESSION_KEY = "disconnect.loginFailedInfo.invalidSession";
	private static final int ACCOUNT_BUTTON_WIDTH = 80;
	private static final int BUTTON_HEIGHT = 20;
	private static final int MARGIN = 5;

	public static final StringSetting APP_ID = new StringSetting(FEATURE_KEY, "appId", "");
	public static final BooleanSetting REMEMBER_SIGN_IN = new BooleanSetting(FEATURE_KEY, "rememberSignIn", false);


	private AccountReLogin() {
	}


	public static void register() {

		ScreenEvents.AFTER_INIT.register(AccountReLogin::addButtons);

		SettingsMenu.registerPage(ModFeatures.ACCOUNT_RE_LOGIN, page -> {
			page.addScreenButton(Component.literal("Account"), AccountScreen::new, null);
			page.addToggle(REMEMBER_SIGN_IN, Component.literal("One-click re-login"),
				Component.literal("Saves your Microsoft sign-in token on this computer (encrypted) so you can sign in again with one click. "
					+ "Your password is never seen or saved. The token is only ever sent to Microsoft."));
		});
	}


	public static boolean hasAppId() {

		return !APP_ID.get().isBlank();
	}



	private static void addButtons(Minecraft client, Screen screen, int width, int height) {

		if (!FeatureGate.isActive(ModFeatures.ACCOUNT_RE_LOGIN)) {
			return;
		}

		if (screen instanceof JoinMultiplayerScreen) {
			Button accountButton = Button.builder(Component.literal("Account"), clicked -> client.gui.setScreen(new AccountScreen(screen)))
				.bounds(MARGIN, MARGIN, ACCOUNT_BUTTON_WIDTH, BUTTON_HEIGHT)
				.build();
			Screens.getWidgets(screen).add(accountButton);
		} else if (screen instanceof DisconnectedScreen && isInvalidSession(((DisconnectedScreenAccessor) screen).vanillaExtras$getDetails().reason())) {
			Button signInButton = Button.builder(Component.literal("Sign in again"), clicked -> client.gui.setScreen(new AccountScreen(screen)))
				.bounds((width - 200) / 2, MARGIN, 200, BUTTON_HEIGHT)
				.build();
			Screens.getWidgets(screen).add(signInButton);
		}
	}


	private static boolean isInvalidSession(Component reason) {

		if (reason.getContents() instanceof TranslatableContents translatable) {
			for (Object argument : translatable.getArgs()) {
				if (argument instanceof Component component && component.getContents() instanceof TranslatableContents inner && INVALID_SESSION_KEY.equals(inner.getKey())) {
					return true;
				}
			}
			return INVALID_SESSION_KEY.equals(translatable.getKey());
		}

		return false;
	}
}
