package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.client.guifixes.StatBars;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Mount HUD Overlap Fix:
//
//     The food bar shows while riding (StatBars moves the mount's hearts above it).
//     On a jumping mount, the jump bar takes the experience bar's place only while a jump is
//     charging (or cooling down), so your level stays visible otherwise.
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


	@Definition(id = "vehicleHearts", local = @Local(type = int.class, name = "vehicleHearts"))
	@Expression("vehicleHearts == 0")
	@ModifyExpressionValue(method = "extractPlayerHealth", at = @At("MIXINEXTRAS:EXPRESSION"))
	private boolean showFoodWhileRiding(boolean isFoodShown) {

		return isFoodShown || StatBars.isMountAboveFood();
	}
}
