package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.guifixes.ServerPackControl;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

// Server Pack Control: remembers which server packs you turned off in the pack menu
@Mixin(PackSelectionModel.class)
public abstract class PackSelectionModelMixin {
	@Shadow
	@Final
	private List<Pack> selected;

	@Shadow
	@Final
	private List<Pack> unselected;


	@Inject(method = "updateRepoSelectedList", at = @At("HEAD"))
	private void rememberServerPackChoices(CallbackInfo callbackInfo) {

		if (ServerPackControl.isActive()) {
			ServerPackControl.rememberSelection(this.selected, this.unselected);
		}
	}
}
