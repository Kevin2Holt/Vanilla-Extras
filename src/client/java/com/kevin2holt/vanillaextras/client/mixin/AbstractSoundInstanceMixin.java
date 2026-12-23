package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.sound.SoundMuffler;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Sound Muffler: scales every sound's volume by its muffle setting and nearby anchors
@Mixin(AbstractSoundInstance.class)
public abstract class AbstractSoundInstanceMixin {

	@Inject(method = "getVolume", at = @At("RETURN"), cancellable = true)
	private void applyMuffling(CallbackInfoReturnable<Float> callbackInfo) {

		float factor = SoundMuffler.getVolumeFactor((SoundInstance) this);
		if (factor != 1) {
			callbackInfo.setReturnValue(callbackInfo.getReturnValueF() * factor);
		}
	}
}
