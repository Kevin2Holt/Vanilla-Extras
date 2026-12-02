package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.sound.SoundMuffler;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Sound Muffler: remembers each sound as it starts, for the recent-sounds list
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {

	@Inject(method = "play", at = @At("HEAD"))
	private void rememberSound(SoundInstance sound, CallbackInfoReturnable<?> callbackInfo) {

		SoundMuffler.onSoundPlayed(sound);
	}
}
