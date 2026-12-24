package com.kevin2holt.vanillaextras.clientsmoke;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.toolsaver.ToolSaver;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.util.List;

// CI-only client checks (never shipped): every mixin applies, a world loads with the mod, and
// the settings screens open. Screenshots are uploaded so the UI can be looked at.
public class ClientSmokeTests implements FabricClientGameTest {
	private static final int HOTBAR_MENU_SLOT = 36;// first hotbar slot in the inventory screen
	private static final int INPUT_WAIT_TICKS = 10;// also keeps two presses from counting as a double press

	@Override
	public void runTest(ClientGameTestContext context) {

		if (ClientFeatureTests.isLimitedToOneCheck()) {
			return;
		}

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
				"attribute @p minecraft:max_health base set 64",
				"effect give @a minecraft:instant_health 1 20",
				"effect give @a minecraft:absorption 120 5",
				"attribute @p minecraft:armor base set 30",
				"attribute @p minecraft:armor_toughness base set 20",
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

			// Tool Saver: a pickaxe and chestplate at 1 durability are hidden, a fresh one is not
			runCommands(server,
				"clear @a",
				"item replace entity @a weapon.mainhand with minecraft:diamond_pickaxe[minecraft:damage=1560,minecraft:custom_name=Tester]",
				"item replace entity @a armor.chest with minecraft:diamond_chestplate[minecraft:damage=527,minecraft:custom_name=Tester]",
				"item replace entity @a weapon.offhand with minecraft:iron_pickaxe");
			context.waitTicks(20);
			String toolSaverResult = server.computeOnServer(minecraftServer -> {
				ServerPlayer player = minecraftServer.getPlayerList().getPlayers().getFirst();
				boolean isHandHidden = player.getMainHandItem().isEmpty() && !ToolSaver.getRealItem(player, EquipmentSlot.MAINHAND).isEmpty();
				boolean isChestHidden = player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && !ToolSaver.getRealItem(player, EquipmentSlot.CHEST).isEmpty();
				boolean isOffhandShown = !player.getOffhandItem().isEmpty();
				return isHandHidden + " " + isChestHidden + " " + isOffhandShown;
			});
			if (!toolSaverResult.equals("true true true")) {
				throw new AssertionError("Tool Saver did not hide saved items (hand, chest, fresh offhand): " + toolSaverResult);
			}
			System.out.println("CLIENT SMOKE tool saver hides saved items");
			context.takeScreenshot("tool_saver");

			// Items group and Quick Container Access tooltips/models
			runCommands(server,
				"clear @a",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=lucy]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=wild]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=gold]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=cyan]",
				"give @p minecraft:axolotl_bucket[minecraft:axolotl/variant=blue]",
				"give @p minecraft:crossbow[minecraft:charged_projectiles=[{id:\"minecraft:tipped_arrow\",components:{\"minecraft:potion_contents\":{potion:\"minecraft:poison\"}}}]]",
				"give @p minecraft:crossbow[minecraft:charged_projectiles=[{id:\"minecraft:spectral_arrow\"}]]",
				"give @p minecraft:shulker_box[minecraft:container=[{slot:0,item:{id:\"minecraft:diamond\",count:5}},{slot:4,item:{id:\"minecraft:torch\",count:64}}]]",
				"give @p minecraft:diamond_sword[minecraft:enchantments={\"minecraft:sharpness\":5}]",
				"give @p minecraft:potion[minecraft:potion_contents={potion:\"minecraft:strong_strength\"}]");
			context.waitTicks(10);

			context.setScreen(() -> new InventoryScreen(context.computeOnClient(client -> client.player)));
			context.takeScreenshot("inventory");

			checkContainerInput(context, server);

			server.runCommand("statistics @p minecraft.custom:minecraft.jump");
			System.out.println("CLIENT SMOKE /statistics runs");

			context.setScreen(() -> new PauseScreen(true));
			context.takeScreenshot("pause_menu");
			checkReportButtonHidden(context);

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



	// The button is found by its text key, so a renamed key would otherwise leave it showing unnoticed
	// (a disabled button's text is styled gray, so only the contents are compared)
	private static void checkReportButtonHidden(ClientGameTestContext context) {

		context.runOnClient(client -> {
			List<AbstractWidget> widgets = Screens.getWidgets(client.gui.screen());
			AbstractWidget reportButton = widgets.stream()
				.filter(widget -> widget.getMessage().getContents().equals(Component.translatable("menu.other_players").getContents()))
				.findFirst()
				.orElseThrow(() -> new AssertionError("No Other Players button in the pause menu"));
			if (reportButton.isVisible()) {
				throw new AssertionError("No Report Button left the button showing");
			}

			List<AbstractWidget> row = widgets.stream().filter(widget -> widget.isVisible() && widget.getY() == reportButton.getY()).toList();
			int rowLeft = row.stream().mapToInt(AbstractWidget::getX).min().orElseThrow();
			int rowRight = row.stream().mapToInt(widget -> widget.getX() + widget.getWidth()).max().orElseThrow();
			if (Math.abs(rowLeft + rowRight - client.gui.screen().width) > 2) {
				throw new AssertionError("Pause menu icon row is off center: " + rowLeft + " to " + rowRight);
			}
		});
		System.out.println("CLIENT SMOKE report button hidden");
	}


	// Mouse Tweaks and Move in Menus, driven by real mouse and key input in the inventory screen
	private static void checkContainerInput(ClientGameTestContext context, TestServerContext server) {

		server.runCommand("gamemode survival @a");
		server.runCommand("clear @a");
		server.runCommand("item replace entity @p hotbar.0 with minecraft:diamond 5");
		context.waitTicks(INPUT_WAIT_TICKS);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(INPUT_WAIT_TICKS);

		TestInput input = context.getInput();
		moveCursorToSlot(context, HOTBAR_MENU_SLOT);
		input.scroll(1);
		context.waitTicks(INPUT_WAIT_TICKS);
		assertDiamonds(server, "wheel moves one item", 0, 4, 9, 1);

		input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(INPUT_WAIT_TICKS);
		moveCursorToSlot(context, 20);
		input.holdMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(1);
		moveCursorToSlot(context, 21);
		context.waitTicks(1);
		input.releaseMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(INPUT_WAIT_TICKS);
		assertDiamonds(server, "right-drag drops one per slot", 0, 0, 20, 1, 21, 1);

		moveCursorToSlot(context, HOTBAR_MENU_SLOT);
		input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(INPUT_WAIT_TICKS);
		assertDiamonds(server, "stack put back", 0, 2);

		// Enter picks up the selected slot; Space is the jump key, so Move in Menus keeps it from doing the same
		context.runOnClient(client -> {
			for (GuiEventListener child : client.gui.screen().children()) {
				if (child instanceof SlotGroup group && findSlotWidget(group, HOTBAR_MENU_SLOT) != null) {
					client.gui.screen().setFocused(group);
					group.setFocused(findSlotWidget(group, HOTBAR_MENU_SLOT));
				}
			}
		});
		input.pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(INPUT_WAIT_TICKS);
		assertDiamonds(server, "Enter picks up the selected slot", 0, 0);
		input.pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(INPUT_WAIT_TICKS);
		assertDiamonds(server, "Enter puts it back", 0, 2);
		input.pressKey(InputConstants.KEY_SPACE);
		context.waitTicks(INPUT_WAIT_TICKS);
		assertDiamonds(server, "Space leaves the selected slot alone", 0, 2);
	}


	static void moveCursorToSlot(ClientGameTestContext context, int menuSlot) {

		moveCursorToSlot(context, menuSlot, 0);
	}


	static void moveCursorToSlot(ClientGameTestContext context, int menuSlot, int pixelsFromCenter) {

		double[] cursorPos = context.computeOnClient(client -> {
			for (GuiEventListener child : client.gui.screen().children()) {
				SlotWidget widget = child instanceof SlotGroup group ? findSlotWidget(group, menuSlot) : null;
				if (widget != null) {
					double scale = client.getWindow().getGuiScale();
					return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
				}
			}
			throw new AssertionError("No slot " + menuSlot + " on screen");
		});
		context.getInput().setCursorPos(cursorPos[0] + pixelsFromCenter, cursorPos[1] + pixelsFromCenter);
	}


	static SlotWidget findSlotWidget(SlotGroup group, int menuSlot) {

		return group.children().stream().filter(widget -> widget.slot().index == menuSlot).findFirst().orElse(null);
	}


	// slotsAndCounts: inventory slot, expected diamond count, repeated
	private static void assertDiamonds(TestServerContext server, String checkName, int... slotsAndCounts) {

		String mismatches = server.computeOnServer(minecraftServer -> {
			ServerPlayer player = minecraftServer.getPlayerList().getPlayers().getFirst();
			StringBuilder found = new StringBuilder();
			for (int index = 0; index < slotsAndCounts.length; index += 2) {
				int count = player.getInventory().getItem(slotsAndCounts[index]).getCount();
				if (count != slotsAndCounts[index + 1]) {
					found.append(" slot ").append(slotsAndCounts[index]).append(" has ").append(count).append(", expected ").append(slotsAndCounts[index + 1]);
				}
			}
			return found.toString();
		});
		if (!mismatches.isEmpty()) {
			throw new AssertionError(checkName + ":" + mismatches);
		}
		System.out.println("CLIENT SMOKE " + checkName);
	}


	// A failed command is logged, not fatal: these only set up screenshots
	static void runCommands(TestServerContext server, String... commands) {

		for (String command : commands) {
			try {
				server.runCommand(command);
			} catch (RuntimeException exception) {
				System.out.println("CLIENT SMOKE command failed: " + command + " (" + exception.getMessage() + ")");
			}
		}
	}
}
