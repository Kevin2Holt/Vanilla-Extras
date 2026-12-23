package com.kevin2holt.vanillaextras.client.keys;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

// Every key binding the mod adds, under its own "Vanilla Extras" section of the Controls screen.
// Key values are SDL scancodes (26.x input), via InputConstants.
public final class ModKeys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(VanillaExtras.MOD_ID, "main"));
	private static final int UNBOUND = InputConstants.UNKNOWN.getValue();

	public static final KeyMapping ZOOM = register("zoom", InputConstants.KEY_C);
	public static final KeyMapping AUTO_RUN = register("autoRun", InputConstants.KEY_V);
	public static final KeyMapping TOGGLE_AUTO_SPRINT = register("toggleAutoSprint", UNBOUND);
	public static final KeyMapping TOGGLE_FAST_BREAKING = register("toggleFastBreaking", UNBOUND);
	public static final KeyMapping OPEN_SOUND_MUFFLER = register("openSoundMuffler", UNBOUND);


	private ModKeys() {
	}


	// Touching the class registers the keys; call once from onInitializeClient
	public static void register() {
	}



	private static KeyMapping register(String name, int defaultKey) {

		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key." + VanillaExtras.MOD_ID + "." + name, defaultKey, CATEGORY));
	}
}
