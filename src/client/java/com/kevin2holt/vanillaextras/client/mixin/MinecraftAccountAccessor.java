package com.kevin2holt.vanillaextras.client.mixin;

import com.mojang.authlib.minecraft.UserApiService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.net.Proxy;

// Account Re-Login: swaps the signed-in account and the services built from its token
@Mixin(Minecraft.class)
public interface MinecraftAccountAccessor {

	@Mutable
	@Accessor("user")
	void vanillaExtras$setUser(User user);


	@Mutable
	@Accessor("userApiService")
	void vanillaExtras$setUserApiService(UserApiService userApiService);


	@Mutable
	@Accessor("profileKeyPairManager")
	void vanillaExtras$setProfileKeyPairManager(ProfileKeyPairManager profileKeyPairManager);


	@Accessor("reportingContext")
	void vanillaExtras$setReportingContext(ReportingContext reportingContext);


	@Accessor("proxy")
	Proxy vanillaExtras$getProxy();
}
