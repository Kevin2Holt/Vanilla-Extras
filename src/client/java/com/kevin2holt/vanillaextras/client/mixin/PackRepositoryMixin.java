package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.ServerPackControl;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// Server Pack Control: a server pack you turned off isn't forced back on
@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {

	@Redirect(method = "rebuildSelected", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/Pack;isRequired()Z"))
	private boolean skipTurnedOffServerPacks(Pack pack) {

		return pack.isRequired() && !ServerPackControl.isTurnedOff(pack);
	}
}
