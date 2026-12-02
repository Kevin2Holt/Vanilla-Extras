package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.ServerPackControl;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.server.packs.PackSelectionConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// Server Pack Control: server packs still start selected, but aren't pinned to the top
@Mixin(DownloadedPackSource.class)
public abstract class DownloadedPackSourceMixin {

	@ModifyArg(method = "loadRequestedPacks", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/Pack;<init>(Lnet/minecraft/server/packs/PackLocationInfo;Lnet/minecraft/server/packs/repository/Pack$ResourcesSupplier;Lnet/minecraft/server/packs/repository/Pack$Metadata;Lnet/minecraft/server/packs/PackSelectionConfig;)V"), index = 3)
	private PackSelectionConfig unpinServerPack(PackSelectionConfig vanillaConfig) {

		if (!ServerPackControl.isActive()) {
			return vanillaConfig;
		}

		return new PackSelectionConfig(vanillaConfig.required(), vanillaConfig.defaultPosition(), false);
	}
}
