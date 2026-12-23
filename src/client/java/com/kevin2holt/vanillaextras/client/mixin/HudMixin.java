package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Mount HUD Overlap Fix: while riding a jumping mount, the jump bar takes the experience bar's
// place only while a jump is charging (or cooling down), so your level stays visible otherwise
@Mixin(Hud.class)
public abstract class HudMixin {

	@Shadow
	protected abstract boolean willPrioritizeJumpInfo();


	@ModifyVariable(method = "nextContextualInfoState", at = @At("STORE"), ordinal = 1)
	private boolean showJumpBarOnlyWhileJumping(boolean canShowVehicleJumpInfo) {

		if (canShowVehicleJumpInfo && FeatureGate.isActive(GuiFixes.MOUNT_HUD)) {
			return this.willPrioritizeJumpInfo();
		}

		return canShowVehicleJumpInfo;
	}
}
