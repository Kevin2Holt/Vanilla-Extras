package com.kevin2holt.vanillaextras.clientsmoke;

import com.kevin2holt.vanillaextras.client.guifixes.PixelIcon;
import com.kevin2holt.vanillaextras.client.guifixes.StatBars;
import com.kevin2holt.vanillaextras.client.guifixes.StatIcons;
import com.kevin2holt.vanillaextras.client.keys.KeyboardLayout;
import com.kevin2holt.vanillaextras.client.refill.RemainingCount;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.refill.AutoRefillSettings;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.client.movement.MoveInMenus;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.client.settings.SettingsPageScreen;
import com.kevin2holt.vanillaextras.feature.Feature;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.toolsaver.ToolSaver;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

// CI-only checks of single features, driven by real mouse and key input. Every check starts from
// an empty survival inventory on a flat platform, and all of them run even when one fails.
// Set SMOKE_ONLY to a comma-separated list of check names to run just those.
public class ClientFeatureTests implements FabricClientGameTest {
	private static final String ONLY_VARIABLE = "SMOKE_ONLY";
	private static final int INPUT_WAIT_TICKS = 10;// also keeps two presses from counting as a double press
	private static final int FUZZ_STEPS = 100;
	private static final long FUZZ_SEED = 26_41;
	private static final int BEACON_WAIT_TICKS = 90;// beacons look at their base, and give effects, every 80 ticks
	private static final int LOW_AIR_TICKS = 150;
	private static final int RESPAWN_WAIT_TICKS = 100;

	private final Map<String, Check> checks = new LinkedHashMap<>();


	public ClientFeatureTests() {

		this.checks.put("settingsToggles", ClientFeatureTests::checkSettingsToggles);
		this.checks.put("toolSaverMining", ClientFeatureTests::checkToolSaverMining);
		this.checks.put("respawnSprint", ClientFeatureTests::checkRespawnSprint);
		this.checks.put("blockSweep", ClientFeatureTests::checkBlockSweep);
		this.checks.put("statBars", ClientFeatureTests::checkStatBars);
		this.checks.put("mountHud", ClientFeatureTests::checkMountHud);
		this.checks.put("foodPreview", ClientFeatureTests::checkFoodPreview);
		this.checks.put("remainingCount", ClientFeatureTests::checkRemainingCount);
		this.checks.put("wheel", ClientContainerTests::checkWheel);
		this.checks.put("drags", ClientContainerTests::checkDrags);
		this.checks.put("doubleClick", ClientContainerTests::checkDoubleClick);
		this.checks.put("creative", ClientContainerTests::checkCreative);
		this.checks.put("recipeBook", ClientContainerTests::checkRecipeBook);
		this.checks.put("containerItems", ClientContainerTests::checkContainerItems);
		this.checks.put("beaconTiers", ClientFeatureTests::checkBeaconTiers);
		this.checks.put("toolSaverChoices", ClientFeatureTests::checkToolSaverChoices);
		this.checks.put("autoRun", ClientFeatureTests::checkAutoRun);
		this.checks.put("typingInMenus", ClientFeatureTests::checkTypingInMenus);
		this.checks.put("keyboardLayout", ClientFeatureTests::checkKeyboardLayout);
		this.checks.put("mapCount", ClientFeatureTests::checkMapCount);
		this.checks.put("mapFuzz", ClientFeatureTests::checkMapsUnderRandomInput);
	}


	static boolean isLimitedToOneCheck() {

		return System.getenv(ONLY_VARIABLE) != null;
	}


	@Override
	public void runTest(ClientGameTestContext context) {

		List<String> onlyNames = isLimitedToOneCheck() ? List.of(System.getenv(ONLY_VARIABLE).split(",")) : List.copyOf(this.checks.keySet());
		List<String> failures = new ArrayList<>();

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();

			// Command replies would cover the HUD in screenshots
			server.runCommand("gamerule send_command_feedback false");

			this.checks.forEach((name, check) -> {
				if (!onlyNames.contains(name)) {
					return;
				}

				try {
					resetWorld(context, server);
					check.run(context, server);
					System.out.println("CLIENT SMOKE passed: " + name);
				} catch (AssertionError | RuntimeException failure) {
					failures.add(name);
					System.out.println("CLIENT SMOKE FAILED: " + name + ": " + failure);
					failure.printStackTrace(System.out);
					context.takeScreenshot("failed_" + name);
				}
			});
			context.setScreen(() -> null);
		}

		if (!failures.isEmpty()) {
			throw new AssertionError("Failed client checks: " + failures);
		}
		System.out.println("CLIENT SMOKE FEATURES DONE all passed");
	}



	// The accordion's rebuild used to leave an invisible copy of the list on top, eating every click
	private static void checkSettingsToggles(ClientGameTestContext context, TestServerContext server) {

		SettingsMenu.SettingsPage page = SettingsMenu.getRegisteredPages().stream()
			.filter(candidate -> candidate.feature() == ModFeatures.GUI_FIXES)
			.findFirst()
			.orElseThrow();
		context.setScreen(() -> new SettingsPageScreen(null, page));
		context.waitTicks(INPUT_WAIT_TICKS);

		boolean wasOn = GuiFixes.NO_TRANSITIONS.toggle().get();
		clickWidget(context, "▶ Screens");
		clickWidget(context, "No Transitions");
		assertEquals("first click flips the toggle", !wasOn, GuiFixes.NO_TRANSITIONS.toggle().get());
		context.takeScreenshot("settings_toggle_flipped");

		clickWidget(context, "▶ HUD");
		clickWidget(context, "▼ HUD");
		clickWidget(context, "No Transitions");
		assertEquals("second click flips it back", wasOn, GuiFixes.NO_TRANSITIONS.toggle().get());
		clickWidget(context, "▼ Screens");
	}


	// A saved pickaxe has to mine like a fist: slow, and stone drops nothing
	private static void checkToolSaverMining(ClientGameTestContext context, TestServerContext server) {

		ClientSmokeTests.runCommands(server, "item replace entity @p weapon.mainhand with minecraft:iron_pickaxe[minecraft:damage=249,minecraft:custom_name=Tester]");
		context.waitTicks(INPUT_WAIT_TICKS);

		Predicate<net.minecraft.world.entity.player.Player> isLikeEmptyHand = player ->
			player.getDestroySpeed(Blocks.STONE.defaultBlockState()) <= 1 && !player.hasCorrectToolForDrops(Blocks.STONE.defaultBlockState());
		assertEquals("client mines like an empty hand", true, context.computeOnClient(client -> isLikeEmptyHand.test(client.player)));
		assertEquals("server mines like an empty hand", true, server.computeOnServer(minecraftServer -> isLikeEmptyHand.test(getPlayer(minecraftServer))));

		// Cleared first, since nothing may overwrite a saved item
		ClientSmokeTests.runCommands(server, "clear @a", "item replace entity @p weapon.mainhand with minecraft:iron_pickaxe[minecraft:damage=100,minecraft:custom_name=Tester]");
		context.waitTicks(INPUT_WAIT_TICKS);
		assertEquals("a worn pickaxe still works", false, context.computeOnClient(client -> isLikeEmptyHand.test(client.player)));
	}


	private static void checkRespawnSprint(ClientGameTestContext context, TestServerContext server) {

		context.runOnClient(client -> client.options.toggleSprint().set(true));
		try {
			for (boolean isSprintOn : new boolean[] {true, false}) {
				if (isSprintOn != isSprintKeyDown(context)) {
					context.getInput().pressKey(options -> options.keySprint);
				}
				context.waitTicks(INPUT_WAIT_TICKS);
				assertEquals("sprint toggled before dying", isSprintOn, isSprintKeyDown(context));

				server.runCommand("kill @a");
				context.waitForScreen(DeathScreen.class);
				context.waitTicks(30);
				context.runOnClient(client -> client.player.respawn());
				context.waitFor(client -> client.gui.screen() == null && client.player.isAlive(), RESPAWN_WAIT_TICKS);
				context.waitTicks(INPUT_WAIT_TICKS);
				assertEquals("sprint toggle after respawning", isSprintOn, isSprintKeyDown(context));
			}
		} finally {
			context.runOnClient(client -> client.options.toggleSprint().set(false));
		}
	}


	// A quarter-turn along a wall in a few ticks has to leave no gaps and not build toward the player
	private static void checkBlockSweep(ClientGameTestContext context, TestServerContext server) {

		TestInput input = context.getInput();
		ClientSmokeTests.runCommands(server,
			"execute at @p run fill ~-6 ~ ~2 ~6 ~4 ~2 minecraft:stone",
			"item replace entity @p weapon.mainhand with minecraft:oak_planks 64");
		input.lookAt(-45, 0);
		context.waitTicks(INPUT_WAIT_TICKS);

		input.holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(2);
		for (int yaw_deg = -45; yaw_deg <= 45; yaw_deg += 30) {
			input.lookAt(yaw_deg, 0);
			context.waitTicks(1);
		}
		input.releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(INPUT_WAIT_TICKS);
		context.takeScreenshot("block_sweep");

		// Row in front of the wall at eye height, then the row one block closer
		String rows = server.computeOnServer(minecraftServer -> {
			ServerPlayer player = getPlayer(minecraftServer);
			StringBuilder found = new StringBuilder();
			for (int distance = 1; distance >= 0; distance--) {
				for (int side = 1; side >= -1; side--) {
					BlockPos pos = player.blockPosition().offset(side, 1, distance);
					found.append(player.level().getBlockState(pos).is(Blocks.OAK_PLANKS) ? '#' : '.');
				}
				found.append(' ');
			}
			return found.toString().trim();
		});
		ClientSmokeTests.runCommands(server, "execute at @p run fill ~-6 ~ ~1 ~6 ~4 ~2 minecraft:air");
		assertEquals("planks along the wall, then in front of them", "### ...", rows);
	}


	// Looked at by eye: toughness above armor, and extra hearts that flash in one row when lost
	private static void checkStatBars(ClientGameTestContext context, TestServerContext server) {

		ClientSmokeTests.runCommands(server,
			"attribute @p minecraft:armor base set 15",
			"attribute @p minecraft:armor_toughness base set 11",
			"effect give @a minecraft:health_boost 100 7",
			"effect give @a minecraft:absorption 100 1",
			"effect give @a minecraft:instant_health 1 20");
		context.waitTicks(30);
		context.takeScreenshot("bars_with_extra_hearts");

		ClientSmokeTests.runCommands(server, "effect clear @a");
		for (int shot = 0; shot < 6; shot++) {
			context.waitTicks(shot == 5 ? 30 : 4);
			context.takeScreenshot("bars_losing_hearts_" + shot);
		}

		ClientSmokeTests.runCommands(server, "attribute @p minecraft:armor base set 0", "attribute @p minecraft:armor_toughness base set 27");
		context.waitTicks(INPUT_WAIT_TICKS);
		context.takeScreenshot("bars_toughness_only");

		// Odd amounts, so each has a half icon, and no empty ones after it
		ClientSmokeTests.runCommands(server, "attribute @p minecraft:armor base set 7", "attribute @p minecraft:armor_toughness base set 5");
		context.waitTicks(INPUT_WAIT_TICKS);
		context.takeScreenshot("bars_half_armor");

		// 11 layers of hearts, so the top one is outlined, in each state, without the count
		ClientSmokeTests.runCommands(server, "attribute @p minecraft:armor base set 27", "attribute @p minecraft:max_health base set 215", "effect give @a minecraft:absorption 100 9", "effect give @a minecraft:instant_health 1 20");
		context.waitTicks(30);
		context.takeScreenshot("bars_many_layers");
		context.runOnClient(client -> StatBars.SHOW_LAYER_COUNT.set(false));
		try {
			for (String effect : new String[] {"poison", "wither"}) {
				ClientSmokeTests.runCommands(server, "effect give @a minecraft:" + effect + " 100 0");
				context.waitTicks(5);
				context.takeScreenshot("bars_many_layers_" + effect);
				ClientSmokeTests.runCommands(server, "effect clear @a minecraft:" + effect);
			}
		} finally {
			context.runOnClient(client -> StatBars.SHOW_LAYER_COUNT.set(true));
			ClientSmokeTests.runCommands(server, "attribute @p minecraft:armor base set 0", "attribute @p minecraft:armor_toughness base set 0", "attribute @p minecraft:max_health base set 20", "effect clear @a");
		}

		context.setScreen(StatIconGallery::new);
		context.waitTicks(3);
		context.takeScreenshot("stat_icon_gallery");
		context.setScreen(() -> null);
	}


	// Every layer's icon, since vanilla's limits keep armor and toughness from getting this high
	private static final class StatIconGallery extends net.minecraft.client.gui.screens.Screen {
		private static final int LAYERS = 40;
		private static final int SPACING = 10;
		private static final int MARGIN = 8;


		StatIconGallery() {

			super(net.minecraft.network.chat.Component.literal("Stat icons"));
		}


		@Override
		public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {

			graphics.fill(0, 0, this.width, this.height, 0xFF4A4E48);
			int row = 0;
			for (boolean isHalf : new boolean[] {false, true}) {
				for (StatIcons.HeartState state : StatIcons.HeartState.values()) {
					drawRow(graphics, row++, layer -> StatIcons.getHeart(layer, state, false, isHalf));
				}
				drawRow(graphics, row++, layer -> StatIcons.getHeart(layer, StatIcons.HeartState.NORMAL, true, isHalf));
				drawRow(graphics, row++, layer -> StatIcons.getAbsorptionHeart(layer, false, false, isHalf));
				drawRow(graphics, row++, layer -> StatIcons.getAbsorptionHeart(layer, true, false, isHalf));
				drawRow(graphics, row++, layer -> StatIcons.getArmor(layer, isHalf));
				drawRow(graphics, row++, layer -> StatIcons.getToughness(layer, isHalf));
			}
		}


		private static void drawRow(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int row, java.util.function.IntFunction<PixelIcon> icons) {

			for (int layer = 0; layer < LAYERS; layer++) {
				icons.apply(layer).draw(graphics, MARGIN + layer * SPACING, MARGIN + row * SPACING);
			}
		}
	}


	// The count beside the hotbar adds up everything Auto-Refill would use, and moves out of the way
	private static void checkRemainingCount(ClientGameTestContext context, TestServerContext server) {

		String planks = "{slot:%d,item:{id:\"minecraft:oak_planks\",count:%d}}";
		String box = "minecraft:shulker_box[minecraft:container=[" + planks.formatted(0, 64) + "," + planks.formatted(5, 10) + "]%s]";
		ClientSmokeTests.runCommands(server,
			"item replace entity @p hotbar.0 with minecraft:oak_planks 30",
			"item replace entity @p hotbar.1 with minecraft:ender_pearl 5",
			"item replace entity @p hotbar.2 with minecraft:iron_pickaxe",
			"item replace entity @p inventory.0 with minecraft:oak_planks 20",
			"item replace entity @p inventory.1 with minecraft:ender_pearl 16",
			"item replace entity @p inventory.2 with minecraft:spruce_planks 64",
			"item replace entity @p inventory.3 with " + box.formatted(""),
			"item replace entity @p enderchest.0 with minecraft:oak_planks 40",
			"item replace entity @p enderchest.1 with " + box.formatted(",minecraft:custom_name=Refill"),
			"item replace entity @p enderchest.2 with " + box.formatted(""));
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		context.waitTicks(20);
		assertEquals("hand 30, inventory 20, shulker box 74", "1+60", getCountText(context));

		// Carrying an ender chest adds 40 loose and 74 in the "Refill" box, but not the other box
		ClientSmokeTests.runCommands(server, "item replace entity @p inventory.4 with minecraft:ender_chest");
		context.waitTicks(20);
		assertEquals("with the ender chest", "3+46", getCountText(context));
		context.takeScreenshot("remaining_count");

		context.runOnClient(client -> AutoRefillSettings.FROM_CONTAINERS.set(false));
		context.waitTicks(3);
		assertEquals("without containers", "0+50", getCountText(context));
		context.runOnClient(client -> AutoRefillSettings.FROM_CONTAINERS.set(true));

		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
		context.waitTicks(3);
		assertEquals("ender pearls stack to 16", "1+5", getCountText(context));
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(2));
		context.waitTicks(3);
		assertEquals("a pickaxe has no count", "", getCountText(context));

		// Left-handed players have their off hand where the count goes, and others the attack indicator
		ClientSmokeTests.runCommands(server, "item replace entity @p weapon.offhand with minecraft:torch 12");
		context.runOnClient(client -> client.options.attackIndicator().set(net.minecraft.client.AttackIndicatorStatus.HOTBAR));
		context.waitTicks(INPUT_WAIT_TICKS);
		assertEquals("off-hand torches behind a pickaxe", "0+12", getCountText(context));
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		context.takeScreenshot("remaining_count_attack_indicator");
		context.runOnClient(client -> client.options.mainHand().set(net.minecraft.world.entity.HumanoidArm.LEFT));
		context.runOnClient(client -> client.options.broadcastOptions());
		context.waitTicks(INPUT_WAIT_TICKS);
		context.takeScreenshot("remaining_count_left_handed");
		context.runOnClient(client -> {
			client.options.mainHand().set(net.minecraft.world.entity.HumanoidArm.RIGHT);
			client.options.broadcastOptions();
			client.options.attackIndicator().set(net.minecraft.client.AttackIndicatorStatus.CROSSHAIR);
		});

		// Refilling moves items between places, so the total may only change by what was used
		ClientSmokeTests.runCommands(server, "clear @a", "item replace entity @p hotbar.0 with minecraft:oak_planks 9", "item replace entity @p inventory.4 with minecraft:ender_chest");
		context.getInput().lookAt(0, 35);// far enough away not to place it inside the player
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		context.waitTicks(20);
		assertEquals("before placing", "1+59", getCountText(context));
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		List<String> texts = new ArrayList<>();
		for (int tick = 0; tick < 15; tick++) {
			context.waitTicks(1);
			if (!texts.contains(getCountText(context))) {
				texts.add(getCountText(context));
			}
		}
		assertEquals("hand refilled", 63 + 1, context.computeOnClient(client -> client.player.getMainHandItem().getCount()));
		assertEquals("count while placing one and refilling", List.of("1+58"), texts);

		ClientSmokeTests.runCommands(server, "gamemode creative @a");
		context.waitTicks(INPUT_WAIT_TICKS);
		assertEquals("no count in Creative", "", getCountText(context));
		ClientSmokeTests.runCommands(server, "item replace entity @p enderchest.0 with minecraft:air", "item replace entity @p enderchest.1 with minecraft:air", "item replace entity @p enderchest.2 with minecraft:air");
	}


	private static String getCountText(ClientGameTestContext context) {

		return context.computeOnClient(client -> RemainingCount.getCountText());
	}


	// Looked at by eye: food in its usual place, then the mount's hearts, then air bubbles
	private static void checkMountHud(ClientGameTestContext context, TestServerContext server) {

		ClientSmokeTests.runCommands(server,
			"summon minecraft:horse ~ ~ ~ {Tame:1b,attributes:[{id:\"minecraft:max_health\",base:50}],Health:47f,equipment:{saddle:{id:\"minecraft:saddle\",count:1}}}",
			"ride @p mount @e[type=minecraft:horse,limit=1,sort=nearest]");
		context.waitTicks(20);
		context.takeScreenshot("mount_survival");

		// Set directly, since water would make the horse throw its rider
		server.runOnServer(minecraftServer -> getPlayer(minecraftServer).setAirSupply(LOW_AIR_TICKS));
		context.waitTicks(4);
		context.takeScreenshot("mount_with_air_bubbles");
		ClientSmokeTests.runCommands(server, "gamemode creative @a");
		context.waitTicks(20);
		context.takeScreenshot("mount_creative");
		context.getInput().holdKey(options -> options.keyJump);
		context.waitTicks(6);
		context.takeScreenshot("mount_creative_jumping");
		context.getInput().releaseKey(options -> options.keyJump);
		ClientSmokeTests.runCommands(server, "ride @p dismount");
	}


	private static void checkFoodPreview(ClientGameTestContext context, TestServerContext server) {

		server.runOnServer(minecraftServer -> {
			getPlayer(minecraftServer).getFoodData().setFoodLevel(9);
			getPlayer(minecraftServer).getFoodData().setSaturation(3);
			getPlayer(minecraftServer).getFoodData().addExhaustion(3);
		});
		ClientSmokeTests.runCommands(server, "item replace entity @p weapon.mainhand with minecraft:bread 5");
		context.waitTicks(20);

		// Half a blink apart, so one shot is near full and the other near faded
		for (int shot = 0; shot < 3; shot++) {
			context.takeScreenshot("food_preview_" + shot);
			context.waitTicks(5);
		}
		server.runOnServer(minecraftServer -> getPlayer(minecraftServer).getFoodData().setFoodLevel(20));

		// Tooltips: a half drumstick, more saturation than hunger, and more hunger than saturation
		String[] foods = {"bread", "golden_carrot", "cookie", "cooked_beef"};
		for (int slot = 0; slot < foods.length; slot++) {
			ClientSmokeTests.runCommands(server, "item replace entity @p inventory." + slot + " with minecraft:" + foods[slot]);
		}
		context.waitTicks(INPUT_WAIT_TICKS);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(INPUT_WAIT_TICKS);
		for (int slot = 0; slot < foods.length; slot++) {
			ClientSmokeTests.moveCursorToSlot(context, 9 + slot);
			context.waitTicks(3);
			context.takeScreenshot("food_tooltip_" + foods[slot]);
		}
		context.setScreen(() -> null);
	}


	// Which worn-out pickaxes are saved, for every pairing of "only named" and "only enchanted"
	private static void checkToolSaverChoices(ClientGameTestContext context, TestServerContext server) {

		String name = "minecraft:custom_name=Tester";
		String enchantment = "minecraft:enchantments={\"minecraft:unbreaking\":1}";
		String[] variants = {"", "," + name, "," + enchantment, "," + name + "," + enchantment};
		Map<List<Boolean>, String> savedBySettings = Map.of(
			List.of(false, false), "true true true true",
			List.of(true, false), "false true false true",
			List.of(false, true), "false false true true",
			List.of(true, true), "false false false true");

		boolean wasNamedOnly = ToolSaver.NAMED_ONLY.get();
		boolean wasEnchantedOnly = ToolSaver.ENCHANTED_ONLY.get();
		assertEquals("defaults: named only, enchanted only", "true false", wasNamedOnly + " " + wasEnchantedOnly);
		try {
			savedBySettings.forEach((settings, expected) -> {
				context.runOnClient(client -> {
					ToolSaver.NAMED_ONLY.set(settings.get(0));
					ToolSaver.ENCHANTED_ONLY.set(settings.get(1));
				});
				List<String> results = new ArrayList<>();
				for (String variant : variants) {
					ClientSmokeTests.runCommands(server, "clear @a", "item replace entity @p weapon.mainhand with minecraft:iron_pickaxe[minecraft:damage=249" + variant + "]");
					context.waitTicks(INPUT_WAIT_TICKS);
					boolean isSaved = server.computeOnServer(minecraftServer -> getPlayer(minecraftServer).getMainHandItem().isEmpty());
					results.add(String.valueOf(isSaved));
				}
				assertEquals("saved plain, named, enchanted, both, with settings " + settings, expected, String.join(" ", results));
			});
		} finally {
			context.runOnClient(client -> {
				ToolSaver.NAMED_ONLY.set(wasNamedOnly);
				ToolSaver.ENCHANTED_ONLY.set(wasEnchantedOnly);
			});
		}

		for (boolean isAdvanced : new boolean[] {false, true}) {
			List<String> lines = context.computeOnClient(client -> {
				ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
				pickaxe.setDamageValue(100);
				var flag = isAdvanced ? net.minecraft.world.item.TooltipFlag.ADVANCED : net.minecraft.world.item.TooltipFlag.NORMAL;
				return pickaxe.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(client.level), client.player, flag).stream().map(line -> line.getString()).toList();
			});
			assertEquals("durability lines, advanced " + isAdvanced + ", in " + lines, 1L, lines.stream().filter(line -> line.contains("150 / 250")).count());
		}
	}


	private static void checkAutoRun(ClientGameTestContext context, TestServerContext server) {

		TestInput input = context.getInput();
		input.lookAt(180, 0);
		context.runOnClient(client -> {
			client.options.autoJump().set(false);
			client.options.toggleSprint().set(false);
		});

		pressAutoRun(context);
		context.takeScreenshot("auto_run_on");
		context.waitTicks(20);
		assertEquals("running: moving, sprinting, auto-jump", "true false true", describeRun(context));

		// The borrowed auto-jump must not reach options.txt
		String savedAutoJump = context.computeOnClient(client -> {
			client.options.save();
			try {
				return java.nio.file.Files.readAllLines(client.gameDirectory.toPath().resolve("options.txt")).stream().filter(line -> line.startsWith("autoJump:")).findFirst().orElseThrow();
			} catch (java.io.IOException exception) {
				throw new AssertionError("Couldn't read options.txt", exception);
			}
		});
		assertEquals("saved auto-jump", "autoJump:false", savedAutoJump);

		input.pressKey(options -> options.keySprint);
		context.waitTicks(INPUT_WAIT_TICKS);
		assertEquals("after pressing sprint", "true true true", describeRun(context));
		input.pressKey(options -> options.keySprint);
		context.waitTicks(3);
		assertEquals("after pressing sprint again", "true false true", describeRun(context));
		assertEquals("Sprint is still set to Hold", false, context.computeOnClient(client -> client.options.toggleSprint().get()));

		pressAutoRun(context);
		context.takeScreenshot("auto_run_off");
		context.waitTicks(20);
		assertEquals("stopped", "false false false", describeRun(context));

		// Turned off by hand mid-run, it stays off; on before the run, it stays on after
		pressAutoRun(context);
		context.runOnClient(client -> client.options.autoJump().set(false));
		context.waitTicks(INPUT_WAIT_TICKS);
		assertEquals("turned off by hand", "true false false", describeRun(context));
		pressAutoRun(context);
		context.runOnClient(client -> client.options.autoJump().set(true));
		pressAutoRun(context);
		input.pressKey(options -> options.keyUp);
		context.waitTicks(20);
		assertEquals("pressing forward stops the run and leaves the player's own auto-jump", "false false true", describeRun(context));
		context.runOnClient(client -> client.options.autoJump().set(false));
		ClientSmokeTests.runCommands(server, "tp @p 0 ~ 0");
	}


	private static void pressAutoRun(ClientGameTestContext context) {

		context.getInput().pressKey(ModKeys.AUTO_RUN);
		context.waitTicks(3);
	}


	private static String describeRun(ClientGameTestContext context) {

		return context.computeOnClient(client -> client.player.input.hasForwardImpulse() + " " + client.player.isSprinting() + " " + client.options.autoJump().get());
	}


	// The dark tint has to match where the keys go: over the menu while typing, gone while walking
	private static void checkTypingInMenus(ClientGameTestContext context, TestServerContext server) {

		TestInput input = context.getInput();
		server.runCommand("gamemode creative @a");
		context.waitTicks(INPUT_WAIT_TICKS);
		context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(Minecraft.getInstance().player, Minecraft.getInstance().player.connection.enabledFeatures(), true));
		context.waitTicks(INPUT_WAIT_TICKS);
		context.takeScreenshot("creative_tab_walking");
		assertEquals("tint in a normal tab", 0F, getTintOpacity(context));

		ClientContainerTests.openCreativeTab(context, net.minecraft.world.item.CreativeModeTabs.SEARCH);
		context.waitTicks(2);
		double[] searchBoxPos = context.computeOnClient(client -> {
			double scale = client.getWindow().getGuiScale();
			return new double[] {(client.gui.screen().width / 2.0 + 20) * scale, (client.gui.screen().height / 2.0 - 58) * scale};
		});
		input.setCursorPos(searchBoxPos[0], searchBoxPos[1]);
		input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		context.takeScreenshot("creative_search_fading");
		context.waitTicks(INPUT_WAIT_TICKS);
		context.takeScreenshot("creative_search_typing");
		assertEquals("tint while typing", 1F, getTintOpacity(context));

		// An item, then an empty part of the window
		double[] center = context.computeOnClient(client -> new double[] {client.getWindow().getScreenWidth() / 2.0, client.getWindow().getScreenHeight() / 2.0});
		input.setCursorPos(center[0], center[1]);
		input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(INPUT_WAIT_TICKS);
		context.takeScreenshot("creative_search_clicked");
		assertEquals("tint after clicking an item", 1F, getTintOpacity(context));
		double startX = context.computeOnClient(client -> client.player.getX());
		input.typeChars("w");
		input.holdKeyFor(options -> options.keyUp, INPUT_WAIT_TICKS);
		assertEquals("typed keys don't move the player", startX, context.computeOnClient(client -> client.player.getX()));

		ClientContainerTests.openCreativeTab(context, net.minecraft.world.item.CreativeModeTabs.INVENTORY);
		context.waitTicks(INPUT_WAIT_TICKS);
		assertEquals("tint back in the Survival Inventory tab", 0F, getTintOpacity(context));
	}


	// A pretend layout (Dvorak): "/" and Zoom follow what they type, the rest keep their QWERTY
	// positions, picked keys stick, and bindings from 0.2.3 (which moved nearly every key) go back
	private static void checkKeyboardLayout(ClientGameTestContext context, TestServerContext server) {

		TestInput input = context.getInput();
		String qwertyKeys = "abcdefghijklmnopqrstuvwxyz1234567890-=[]\\;'`,./";
		String dvorakKeys = "axje.uidchtnmbrl'poygk,qf;1234567890[]/=\\s-`wvz";
		Map<Integer, Character> dvorakByPosition = new HashMap<>();
		for (int index = 0; index < qwertyKeys.length(); index++) {
			dvorakByPosition.put(findQwertyPosition(qwertyKeys.charAt(index)), dvorakKeys.charAt(index));
		}

		try {
			context.runOnClient(client -> KeyboardLayout.setKeyReader((position, isShiftDown) -> isShiftDown ? 0 : dvorakByPosition.getOrDefault(position, '\0')));
			context.waitTicks(3);

			// Dvorak's "/" is on QWERTY's "[", and its E on QWERTY's D
			input.pressKey(findQwertyPosition('/'));
			context.waitTicks(3);
			assertEquals("QWERTY's / does nothing", true, context.computeOnClient(client -> client.gui.screen() == null));
			input.pressKey(findQwertyPosition('['));
			context.waitTicks(3);
			assertEquals("Dvorak's / opens the command box", true, context.computeOnClient(client -> client.gui.screen() instanceof net.minecraft.client.gui.screens.ChatScreen));
			context.setScreen(() -> null);

			// Dvorak's Z is on QWERTY's "/"
			for (var entry : getExpectedKeys().entrySet()) {
				assertEquals(entry.getKey() + " position", findQwertyPosition(entry.getValue()), context.computeOnClient(client -> getPosition(findMapping(entry.getKey()))));
			}

			// Zoom's own Z, which now types "/"'s neighbor, and any other key, can both be picked
			for (char pickedKey : new char[] {'z', '/', 'n'}) {
				context.setScreen(() -> new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(null, Minecraft.getInstance().options));
				context.waitTicks(INPUT_WAIT_TICKS);
				if (pickedKey == 'z') {
					context.runOnClient(client -> findKeyBindsList(client.gui.screen()).setScrollAmount(0));
					context.waitTicks(3);
					context.takeScreenshot("keybinds_layout_movement");
					context.runOnClient(client -> findKeyBindsList(client.gui.screen()).setScrollAmount(230));
					context.waitTicks(3);
					context.takeScreenshot("keybinds_layout_inventory");
				}
				context.runOnClient(client -> ((net.minecraft.client.gui.screens.options.controls.KeyBindsScreen) client.gui.screen()).selectedKey = ModKeys.ZOOM);
				input.pressKey(findQwertyPosition(pickedKey));
				context.waitTicks(3);
				context.setScreen(() -> null);
				assertEquals("Zoom after picking " + pickedKey, findQwertyPosition(pickedKey), context.computeOnClient(client -> getPosition(ModKeys.ZOOM)));
			}
			input.pressKey(findQwertyPosition('e'));
			context.waitTicks(3);
			assertEquals("QWERTY's E opens the inventory", true, context.computeOnClient(client -> client.gui.screen() instanceof InventoryScreen));
			context.setScreen(() -> null);

			// As 0.2.3 saved them: inventory picked on QWERTY's E, which it stored as Dvorak's E, drop on
			// a key of the player's own, and the rest untouched
			context.runOnClient(client -> {
				KeyboardLayout.setKeyReader((position, isShiftDown) -> 0);
				ModKeys.ZOOM.setKey(ModKeys.ZOOM.getDefaultKey());
			});
			context.waitTicks(3);
			context.runOnClient(client -> {
				client.options.keyInventory.setKey(getKeyAt('d'));
				client.options.keyDrop.setKey(getKeyAt('n'));
				new BooleanSetting(ModFeatures.QUICK_FIXES.configKey(), "keyboardLayoutBindingsConverted", false).set(true);
				new BooleanSetting(ModFeatures.QUICK_FIXES.configKey(), "keyboardLayoutPositionsRestored", false).set(false);
				KeyboardLayout.setKeyReader((position, isShiftDown) -> isShiftDown ? 0 : dvorakByPosition.getOrDefault(position, '\0'));
			});
			context.waitTicks(3);
			Map<String, Character> expectedKeys = getExpectedKeys();
			expectedKeys.put("key.drop", 'n');
			for (var entry : expectedKeys.entrySet()) {
				assertEquals(entry.getKey() + " position after updating", findQwertyPosition(entry.getValue()), context.computeOnClient(client -> getPosition(findMapping(entry.getKey()))));
			}
		} finally {
			context.runOnClient(client -> {
				for (var mapping : List.of(client.options.keyInventory, client.options.keyDrop, ModKeys.ZOOM)) {
					mapping.setKey(mapping.getDefaultKey());
				}
				KeyboardLayout.setKeyReader((position, isShiftDown) -> org.lwjgl.sdl.SDLKeyboard.SDL_GetKeyFromScancode(position, (short) (isShiftDown ? 1 : 0), !isShiftDown));
			});
			context.waitTicks(3);
		}

		// The real system layout here is QWERTY, where nothing may move
		String moved = context.computeOnClient(client -> String.join(" ", java.util.Arrays.stream(client.options.keyMappings)
			.filter(mapping -> !KeyboardLayout.getPhysicalKey(mapping, mapping.getDefaultKey()).equals(mapping.getDefaultKey()))
			.map(net.minecraft.client.KeyMapping::getName)
			.toList()));
		assertEquals("keys moved on QWERTY", "", moved);
	}


	// Where each key should be on Dvorak, named by the QWERTY key in that spot
	private static Map<String, Character> getExpectedKeys() {

		return new HashMap<>(Map.of(
			"key.forward", 'w', "key.right", 'd', "key.inventory", 'e', "key.drop", 'q', "key.chat", 't', "key.swapOffhand", 'f',
			ModKeys.AUTO_RUN.getName(), 'v', ModKeys.ZOOM.getName(), '/', "key.command", '['));
	}


	private static net.minecraft.client.KeyMapping findMapping(String name) {

		return java.util.Arrays.stream(Minecraft.getInstance().options.keyMappings).filter(mapping -> mapping.getName().equals(name)).findFirst().orElseThrow();
	}


	private static InputConstants.Key getKeyAt(char qwertyKey) {

		return InputConstants.Type.KEYBOARD.getOrCreate(findQwertyPosition(qwertyKey));
	}


	private static net.minecraft.client.gui.screens.options.controls.KeyBindsList findKeyBindsList(ContainerEventHandler parent) {

		return (net.minecraft.client.gui.screens.options.controls.KeyBindsList) parent.children().stream()
			.filter(child -> child instanceof net.minecraft.client.gui.screens.options.controls.KeyBindsList).findFirst().orElseThrow();
	}


	private static int getPosition(net.minecraft.client.KeyMapping mapping) {

		return KeyboardLayout.getPhysicalKey(mapping, InputConstants.getKey(mapping.saveString())).getValue();
	}


	private static int findQwertyPosition(char character) {

		String lettersAndDigits = "abcdefghijklmnopqrstuvwxyz1234567890";
		String symbols = "-=[]\\\0;'`,./";// from position 45 on; 50 is a key QWERTY doesn't have
		int index = lettersAndDigits.indexOf(character);
		return index >= 0 ? InputConstants.KEY_A + index : 45 + symbols.indexOf(character);
	}


	private static float getTintOpacity(ClientGameTestContext context) {

		return context.computeOnClient(client -> MoveInMenus.getTintOpacity(client.gui.screen()));
	}


	// A real beacon next to a real player: which healing effect arrives, and at what level
	private static void checkBeaconTiers(ClientGameTestContext context, TestServerContext server) {

		ClientSmokeTests.runCommands(server,
			"execute at @p run fill ~-4 ~1 ~2 ~4 ~4 ~10 minecraft:netherite_block",
			"execute at @p run setblock ~ ~5 ~6 minecraft:beacon");
		String[][] basesAndEffects = {
			{"minecraft:netherite_block", "effect.minecraft.saturation 0"},
			{"minecraft:diamond_block", "effect.minecraft.regeneration 1"},
			{"minecraft:iron_block", "effect.minecraft.regeneration 0"}
		};

		try {
			for (String[] baseAndEffect : basesAndEffects) {
				ClientSmokeTests.runCommands(server,
					"execute at @p run fill ~-4 ~1 ~2 ~4 ~4 ~10 " + baseAndEffect[0],
					"execute at @p run data merge block ~ ~5 ~6 {primary_effect:\"minecraft:speed\",secondary_effect:\"minecraft:regeneration\"}");
				context.waitTicks(BEACON_WAIT_TICKS);
				server.runCommand("effect clear @a");
				context.waitTicks(BEACON_WAIT_TICKS);

				String healingEffects = server.computeOnServer(minecraftServer -> String.join(", ", getPlayer(minecraftServer).getActiveEffects().stream()
					.filter(effect -> !effect.getDescriptionId().contains("speed"))
					.map(effect -> effect.getDescriptionId() + " " + effect.getAmplifier())
					.toList()));
				assertEquals("healing effect from " + baseAndEffect[0], baseAndEffect[1], healingEffects);

				server.runOnServer(minecraftServer -> {
					ServerPlayer player = getPlayer(minecraftServer);
					BlockPos beaconPos = player.blockPosition().offset(0, 5, 6);
					player.openMenu((net.minecraft.world.MenuProvider) player.level().getBlockEntity(beaconPos));
				});
				context.waitTicks(INPUT_WAIT_TICKS);
				double[] cursorPos = context.computeOnClient(client -> {
					double scale = client.getWindow().getGuiScale();
					return new double[] {(client.gui.screen().width / 2.0 + 46) * scale, (client.gui.screen().height / 2.0 - 52) * scale};
				});
				context.getInput().setCursorPos(cursorPos[0], cursorPos[1]);
				context.waitTicks(INPUT_WAIT_TICKS);
				context.takeScreenshot("beacon_" + baseAndEffect[0].replace("minecraft:", ""));
				context.setScreen(() -> null);
			}
		} finally {
			ClientSmokeTests.runCommands(server, "execute at @p run fill ~-4 ~1 ~2 ~4 ~5 ~10 minecraft:air", "effect clear @a");
		}
	}


	// Scrolling the hotbar with maps made in Creative must never make more of them
	private static void checkMapCount(ClientGameTestContext context, TestServerContext server) {

		for (boolean isAutoRefillOn : new boolean[] {true, false}) {
			boolean wasAutoRefillOn = setFeature(context, ModFeatures.AUTO_REFILL, isAutoRefillOn);
			try {
				ClientSmokeTests.runCommands(server, "gamemode creative @a", "clear @a", "item replace entity @p hotbar.0 with minecraft:map 3");
				context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
				context.getInput().lookAt(0, -60);
				context.waitTicks(INPUT_WAIT_TICKS);
				for (int use = 0; use < 2; use++) {
					context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
					context.waitTicks(INPUT_WAIT_TICKS);
				}

				server.runCommand("gamemode survival @a");
				context.waitTicks(INPUT_WAIT_TICKS);
				String before = describeItems(server);
				for (int turn = 0; turn < 20; turn++) {
					context.getInput().scroll(turn < 10 ? -1 : 1);
					context.waitTicks(turn % 3 + 1);
				}
				context.waitTicks(INPUT_WAIT_TICKS);
				assertEquals("items after scrolling, Auto-Refill " + isAutoRefillOn, before, describeItems(server));
				assertEquals("client agrees with server", before, context.computeOnClient(client -> describeItems(client.player)));

				// Use the maps up in Survival too, scrolling right after each use
				context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
				context.waitTicks(INPUT_WAIT_TICKS);
				int totalBefore = countItems(server);
				for (int use = 0; use < 3; use++) {
					context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
					context.getInput().scroll(-1);
					context.waitTicks(3);
					context.getInput().scroll(1);
					context.waitTicks(3);
				}
				context.waitTicks(INPUT_WAIT_TICKS);
				assertEquals("map total after using them, Auto-Refill " + isAutoRefillOn, totalBefore, countItems(server));
				System.out.println("CLIENT SMOKE maps: " + before + " -> " + describeItems(server));
			} finally {
				setFeature(context, ModFeatures.AUTO_REFILL, wasAutoRefillOn);
			}
		}
	}



	// Random hotbar scrolling, map use, hand swaps, drops, and inventory clicks, moving between
	// Creative and Survival. Every filled map has its own id, so an id seen twice is a copied item.
	private static void checkMapsUnderRandomInput(ClientGameTestContext context, TestServerContext server) {

		Random random = new Random(FUZZ_SEED);
		TestInput input = context.getInput();
		ClientSmokeTests.runCommands(server, "gamemode creative @a", "item replace entity @p hotbar.0 with minecraft:map 8");
		input.lookAt(0, -60);

		for (int step = 0; step < FUZZ_STEPS; step++) {
			switch (random.nextInt(12)) {
				case 0, 1, 2, 3 -> input.scroll(random.nextBoolean() ? 1 : -1);
				case 4, 5, 6 -> input.pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
				case 7 -> input.pressKey(options -> options.keySwapOffhand);
				case 8 -> input.pressKey(options -> options.keyDrop);
				case 9 -> server.runCommand("gamemode " + (random.nextInt(4) == 0 ? "creative" : "survival") + " @a");
				default -> {
					context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
					context.waitTicks(1);
					if (context.computeOnClient(client -> client.gui.screen() instanceof InventoryScreen)) {
						ClientSmokeTests.moveCursorToSlot(context, 9 + random.nextInt(36));
						input.scroll(random.nextBoolean() ? 1 : -1);
						ClientContainerTests.pressMouse(context, InputConstants.MOUSE_BUTTON_LEFT, ClientContainerTests.SHIFT_MODIFIER);
						context.waitTicks(1);
					}
					context.setScreen(() -> null);
				}
			}
			context.waitTicks(random.nextInt(4));

			String copiedIds = server.computeOnServer(minecraftServer -> {
				Map<String, Integer> countById = new HashMap<>();
				ServerPlayer player = getPlayer(minecraftServer);
				for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
					ItemStack stack = player.getInventory().getItem(slot);
					if (stack.has(DataComponents.MAP_ID)) {
						countById.merge(stack.get(DataComponents.MAP_ID).toString(), stack.getCount(), Integer::sum);
					}
				}
				countById.values().removeIf(count -> count == 1);
				return countById.toString();
			});
			assertEquals("copied map ids at step " + step, "{}", copiedIds);
		}
		System.out.println("CLIENT SMOKE map fuzz ended with: " + describeItems(server));
	}



	private static void resetWorld(ClientGameTestContext context, TestServerContext server) {

		context.setScreen(() -> null);
		ClientSmokeTests.runCommands(server,
			"gamemode survival @a",
			"clear @a",
			"effect clear @a",
			"time set noon",
			"kill @e[type=!minecraft:player]");
		context.waitTicks(INPUT_WAIT_TICKS);
	}


	static ServerPlayer getPlayer(net.minecraft.server.MinecraftServer minecraftServer) {

		return minecraftServer.getPlayerList().getPlayers().getFirst();
	}


	private static boolean isSprintKeyDown(ClientGameTestContext context) {

		return context.computeOnClient(client -> client.options.keySprint.isDown());
	}


	// Returns the value it had
	private static boolean setFeature(ClientGameTestContext context, Feature feature, boolean isOn) {

		return context.computeOnClient(client -> {
			boolean wasOn = feature.isEnabledInConfig();
			feature.setEnabled(isOn);
			return wasOn;
		});
	}


	private static String describeItems(TestServerContext server) {

		return server.computeOnServer(minecraftServer -> describeItems(getPlayer(minecraftServer)));
	}


	private static String describeItems(net.minecraft.world.entity.player.Player player) {

		StringBuilder description = new StringBuilder();
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (!stack.isEmpty()) {
				description.append(slot).append('=').append(stack).append(stack.getComponentsPatch()).append(' ');
			}
		}

		return description.toString();
	}


	private static int countItems(TestServerContext server) {

		return server.computeOnServer(minecraftServer -> {
			int count = 0;
			for (ItemStack stack : getPlayer(minecraftServer).getInventory().getNonEquipmentItems()) {
				count += stack.getCount();
			}
			return count;
		});
	}


	// Clicks the first visible widget whose text starts with `text`, wherever it is on the screen
	static void clickWidget(ClientGameTestContext context, String text) {

		double[] cursorPos = context.computeOnClient(client -> {
			AbstractWidget widget = findWidget(client.gui.screen(), text);
			if (widget == null) {
				throw new AssertionError("No widget \"" + text + "\" on " + client.gui.screen());
			}
			double scale = client.getWindow().getGuiScale();
			return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
		});
		TestInput input = context.getInput();
		input.setCursorPos(cursorPos[0], cursorPos[1]);
		context.waitTicks(1);
		input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(INPUT_WAIT_TICKS);
	}


	// Searches the newest children first, since those are the ones drawn on top
	private static AbstractWidget findWidget(ContainerEventHandler parent, String text) {

		for (GuiEventListener child : parent.children().reversed()) {
			if (child instanceof AbstractWidget widget && widget.isVisible() && widget.getMessage().getString().startsWith(text)) {
				return widget;
			}
			AbstractWidget nested = child instanceof ContainerEventHandler container ? findWidget(container, text) : null;
			if (nested != null) {
				return nested;
			}
		}

		return null;
	}


	static void assertEquals(String description, Object expected, Object actual) {

		if (!expected.equals(actual)) {
			throw new AssertionError(description + ": expected " + expected + ", got " + actual);
		}
	}



	private interface Check {

		void run(ClientGameTestContext context, TestServerContext server);
	}
}
