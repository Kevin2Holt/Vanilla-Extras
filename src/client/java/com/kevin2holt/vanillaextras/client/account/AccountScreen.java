package com.kevin2holt.vanillaextras.client.account;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.client.settings.SettingsWidgets;
import com.mojang.blaze3d.Blaze3D;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.net.URI;
import java.util.concurrent.CompletableFuture;

// Shows who is signed in and whether the session still works, and signs in again:
//     One-click re-login		= uses the saved sign-in token (if One-click re-login is on)
//     Sign in with Microsoft	= shows a code to enter at microsoft.com/link (opened in the browser)
public class AccountScreen extends OptionsSubScreen {
	private static final Component TITLE = Component.literal("Account");

	private static volatile String sessionStatus = "Checking session...";
	private static volatile String progressMessage = "";
	private static volatile boolean isBusy;


	public AccountScreen(Screen parentScreen) {

		super(parentScreen, Minecraft.getInstance().options, TITLE);
		this.checkSession();
	}


	@Override
	protected void addOptions() {

		this.list.addHeader(Component.literal("Signed in as " + this.minecraft.getUser().getName()));
		this.list.addHeader(Component.literal(sessionStatus).withStyle(ChatFormatting.GRAY));
		if (!progressMessage.isEmpty()) {
			this.list.addHeader(Component.literal(progressMessage).withStyle(ChatFormatting.YELLOW));
		}

		if (!AccountReLogin.hasAppId()) {
			this.list.addHeader(Component.literal("Signing in from inside the game needs a Mojang-approved app ID,"));
			this.list.addHeader(Component.literal("which isn't set up. To fix an expired session, close the game"));
			this.list.addHeader(Component.literal("and start it again from the Minecraft Launcher."));
			return;
		}

		Button reLoginButton = Button.builder(Component.literal("One-click re-login"), clicked -> this.runSignIn(this::signInWithSavedToken))
			.width(SettingsWidgets.FULL_WIDTH)
			.build();
		reLoginButton.active = !isBusy && AccountReLogin.REMEMBER_SIGN_IN.get() && TokenStore.hasSavedToken();
		this.list.addBig(reLoginButton);

		Button signInButton = Button.builder(Component.literal("Sign in with Microsoft"), clicked -> this.runSignIn(this::signInWithDeviceCode))
			.width(SettingsWidgets.FULL_WIDTH)
			.build();
		signInButton.active = !isBusy;
		this.list.addBig(signInButton);

		Button forgetButton = Button.builder(Component.literal("Forget saved sign-in"), clicked -> {
			TokenStore.forget();
			this.rebuildWidgets();
		}).width(SettingsWidgets.FULL_WIDTH).build();
		forgetButton.active = TokenStore.hasSavedToken();
		this.list.addBig(forgetButton);
	}



	private void checkSession() {

		Minecraft client = Minecraft.getInstance();
		String token = client.getUser().getAccessToken();
		CompletableFuture.supplyAsync(() -> {
			try {
				return MicrosoftSignIn.isMinecraftTokenValid(token) ? "Session is working" : "Session expired: sign in again to join servers";
			} catch (Exception exception) {
				return "Couldn't check the session (no connection?)";
			}
		}, Util.nonCriticalIoPool()).thenAccept(status -> client.execute(() -> {
			sessionStatus = status;
			this.refreshIfOpen();
		}));
	}


	private interface SignInTask {

		MicrosoftSignIn.SignInResult run() throws Exception;
	}


	private void runSignIn(SignInTask task) {

		isBusy = true;
		progressMessage = "Signing in...";
		this.rebuildWidgets();

		CompletableFuture.runAsync(() -> {
			try {
				MicrosoftSignIn.SignInResult result = task.run();
				this.minecraft.execute(() -> {
					AccountSession.apply(result);
					if (AccountReLogin.REMEMBER_SIGN_IN.get()) {
						TokenStore.save(result.refreshToken());
					}
					progressMessage = "Signed in as " + result.playerName();
					sessionStatus = "Session is working";
					isBusy = false;
					this.refreshIfOpen();
				});
			} catch (Exception exception) {
				VanillaExtras.LOGGER.warn("Sign-in failed", exception);
				this.minecraft.execute(() -> {
					progressMessage = "Sign-in failed: " + exception.getMessage();
					isBusy = false;
					this.refreshIfOpen();
				});
			}
		}, Util.nonCriticalIoPool());
	}


	private MicrosoftSignIn.SignInResult signInWithSavedToken() throws Exception {

		String refreshToken = TokenStore.load();
		if (refreshToken == null) {
			throw new IllegalStateException("No saved sign-in");
		}

		return MicrosoftSignIn.refresh(AccountReLogin.APP_ID.get().trim(), refreshToken);
	}


	private MicrosoftSignIn.SignInResult signInWithDeviceCode() throws Exception {

		String appId = AccountReLogin.APP_ID.get().trim();
		MicrosoftSignIn.DeviceCode code = MicrosoftSignIn.requestDeviceCode(appId);

		this.minecraft.execute(() -> {
			this.minecraft.keyboardHandler.setClipboard(code.userCode());
			progressMessage = "Enter code " + code.userCode() + " at " + code.verificationUri() + " (copied; opening your browser)";
			Blaze3D.openUri(URI.create(code.verificationUri()));
			this.refreshIfOpen();
		});

		return MicrosoftSignIn.finishDeviceCode(appId, code);
	}


	private void refreshIfOpen() {

		if (this.minecraft.gui.screen() == this) {
			this.rebuildWidgets();
		}
	}
}
