package com.kevin2holt.vanillaextras.client.account;

import com.kevin2holt.vanillaextras.client.mixin.MinecraftAccountAccessor;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;

import java.util.Optional;

// Puts a freshly signed-in account into the running game: the session used to join servers,
// plus the services tied to its token (chat signing keys and reporting), as the launcher would
// have set them up at startup
public final class AccountSession {

	private AccountSession() {
	}


	// Must run on the client thread
	public static void apply(MicrosoftSignIn.SignInResult result) {

		Minecraft client = Minecraft.getInstance();
		MinecraftAccountAccessor accessor = (MinecraftAccountAccessor) client;
		User oldUser = client.getUser();

		User newUser = new User(result.playerName(), result.playerId(), result.minecraftToken(), oldUser.getXuid(), oldUser.getClientId());
		UserApiService userApiService = MinecraftServicesDiscoveryService.create(accessor.vanillaExtras$getProxy(), true, SharedConstants.getCurrentVersion().id()).createUserApiService(result.minecraftToken());

		accessor.vanillaExtras$setUser(newUser);
		accessor.vanillaExtras$setUserApiService(userApiService);
		accessor.vanillaExtras$setProfileKeyPairManager(ProfileKeyPairManager.create(userApiService, newUser, client.gameDirectory.toPath()));
		accessor.vanillaExtras$setReportingContext(ReportingContext.create(ReportEnvironment.local(), userApiService));
	}
}
