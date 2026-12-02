package com.kevin2holt.vanillaextras.clientsmoke;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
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
			singleplayer.getConnection().waitForChunksRender();
			context.waitTicks(40);

			boolean isModSeen = context.computeOnClient(client -> FeatureGate.isServerModPresent());
			if (!isModSeen) {
				throw new AssertionError("Singleplayer server was not detected as having the mod");
			}
			System.out.println("CLIENT SMOKE singleplayer server detected");

			context.takeScreenshot("in_world_hud");

			// GUI Fixes HUD: stacked health, absorption, armor, and toughness, plus effect timers
			TestServerContext server = singleplayer.getServer();
			runCommands(server,
				"attribute @a minecraft:max_health base set 64",
				"effect give @a minecraft:instant_health 1 20",
				"effect give @a minecraft:absorption 120 5",
				"attribute @a minecraft:armor base set 34",
				"attribute @a minecraft:armor_toughness base set 26",
				"effect give @a minecraft:speed 300 1",
				"effect give @a minecraft:hunger 10 60",
				"item replace entity @a weapon.mainhand with minecraft:cooked_beef");
			context.waitTicks(60);
			context.takeScreenshot("stacked_bars_and_food");

			// Mount HUD: food stays visible while riding
			runCommands(server,
				"summon minecraft:horse ~ ~ ~ {Tame:1b}",
				"ride @p mount @e[type=minecraft:horse,limit=1,sort=nearest]");
			context.waitTicks(20);
			context.takeScreenshot("riding_horse");
			runCommands(server, "ride @p dismount");

			// Items group and Quick Shulker Access tooltips/models
			runCommands(server,
				"clear @a",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=lucy]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=wild]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=gold]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=cyan]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=blue]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=blue,minecraft:bucket_entity_data={Age:-24000}]",
				"give @p minecraft:crossbow[minecraft:charged_projectiles=[{id:\"minecraft:tipped_arrow\",components:{\"minecraft:potion_contents\":{potion:\"minecraft:poison\"}}}]]",
				"give @p minecraft:crossbow[minecraft:charged_projectiles=[{id:\"minecraft:spectral_arrow\"}]]",
				"give @p minecraft:shulker_box[minecraft:container=[{slot:0,item:{id:\"minecraft:diamond\",count:5}},{slot:4,item:{id:\"minecraft:torch\",count:64}}]]",
				"give @p minecraft:diamond_sword[minecraft:enchantments={\"minecraft:sharpness\":5}]",
				"give @p minecraft:potion[minecraft:potion_contents={potion:\"minecraft:strong_strength\"}]");
			context.waitTicks(10);

			context.setScreen(() -> new InventoryScreen(context.computeOnClient(client -> client.player)));
			context.takeScreenshot("inventory");

			context.setScreen(() -> new PauseScreen(true));
			context.takeScreenshot("pause_menu");

			context.setScreen(() -> new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements()));
			context.waitTicks(10);
			context.takeScreenshot("advancements");

			context.setScreen(() -> new StatsScreen(null, Minecraft.getInstance().player.getStats()));
			context.waitTicks(20);
			context.takeScreenshot("statistics");

			context.setScreen(() -> SettingsMenu.createRootScreen(null));
			context.takeScreenshot("settings_root_in_world");
			context.setScreen(() -> null);
		}

		System.out.println("CLIENT SMOKE DONE all passed");
	}



	// A failed command is logged, not fatal: these only set up screenshots
	private static void runCommands(TestServerContext server, String... commands) {

		for (String command : commands) {
			try {
				server.runCommand(command);
			} catch (RuntimeException exception) {
				System.out.println("CLIENT SMOKE command failed: " + command + " (" + exception.getMessage() + ")");
			}
		}
	}
}
