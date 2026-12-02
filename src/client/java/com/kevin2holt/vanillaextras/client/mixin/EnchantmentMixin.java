package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// Regular Numbers (enchantments): "Sharpness 5" instead of "Sharpness V". Also fixes levels past
// 10, which vanilla shows as a raw text key.
@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
	private static final String LEVEL_KEY_PREFIX = "enchantment.level.";


	@Redirect(method = "getFullname", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
	private static MutableComponent useRegularNumber(String key) {

		if (key.startsWith(LEVEL_KEY_PREFIX) && FeatureGate.isActive(GuiFixes.NUMERIC_ENCHANTMENT_LEVELS)) {
			return Component.literal(key.substring(LEVEL_KEY_PREFIX.length()));
		}

		return Component.translatable(key);
	}
}
