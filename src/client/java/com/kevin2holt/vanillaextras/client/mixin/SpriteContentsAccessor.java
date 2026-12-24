package com.kevin2holt.vanillaextras.client.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// Stacked Stat Bars: reads the pixels of a loaded HUD icon, to draw it in other colors
@Mixin(SpriteContents.class)
public interface SpriteContentsAccessor {

	@Accessor("originalImage")
	NativeImage vanillaExtras$getOriginalImage();
}
