package com.kevin2holt.vanillaextras.clientsmoke;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.MixinEnvironment;

// CI-only client checks (never shipped): every mixin applies, a world loads with the mod, and
// the settings screens open. Screenshots are uploaded so the UI can be looked at.
public class ClientSmokeTests implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {

		// Loads every mixin target now, so a wrong method name fails here instead of in play
		context.runOnClient(client -> MixinEnvironment.getCurrentEnvironment().audit());
		System.out.println("CLIENT SMOKE mixin audit passed");

		context.setScreen(() -> new TitleScreen());
		context.takeScreenshot("title_screen");

		context.setScreen(() -> SettingsMenu.createRootScreen(null));
		context.takeScreenshot("settings_root");

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getClientWorld().waitForChunksRender();
			context.waitTicks(40);

			boolean isModSeen = context.computeOnClient(client -> FeatureGate.isServerModPresent());
			if (!isModSeen) {
				throw new AssertionError("Singleplayer server was not detected as having the mod");
			}
			System.out.println("CLIENT SMOKE singleplayer server detected");

			context.takeScreenshot("in_world_hud");

			context.setScreen(() -> new InventoryScreen(context.computeOnClient(client -> client.player)));
			context.takeScreenshot("inventory");

			context.setScreen(() -> SettingsMenu.createRootScreen(null));
			context.takeScreenshot("settings_root_in_world");
			context.setScreen(() -> null);
		}

		System.out.println("CLIENT SMOKE DONE all passed");
	}
}
