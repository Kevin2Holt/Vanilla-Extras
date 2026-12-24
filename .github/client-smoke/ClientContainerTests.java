package com.kevin2holt.vanillaextras.clientsmoke;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;

import java.util.ArrayList;
import java.util.List;

// CI-only checks of Mouse Tweaks, the recipe book controls, and Quick Container Access, driven by
// real mouse input. Each one compares the server's whole menu against what should be in it.
final class ClientContainerTests {
	private static final int SETTLE_TICKS = 6;
	private static final int CRAFT_TICKS = 25;
	private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
	private static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;
	private static final int NUDGE_PIXELS = 2;
	private static final int NO_MODIFIERS = 0;
	static final int SHIFT_MODIFIER = 1;

	// First menu slots of the player's inventory
	private static final int CHEST_MAIN = 27;
	private static final int CHEST_HOTBAR = 54;
	private static final int INVENTORY_MAIN = 9;
	private static final int INVENTORY_HOTBAR = 36;
	private static final int CREATIVE_SLOTS_LEFT_OUT = 5;// the crafting grid and its result


	private ClientContainerTests() {
	}


	static void checkWheel(ClientGameTestContext context, TestServerContext server) {

		openChest(context, server, "0=diamond:5", "27=diamond:3", "54=dirt:1");
		scrollOver(context, 0, 1);
		assertMenu(server, "up over the chest pulls into it", "0=diamond:6 27=diamond:2 54=dirt:1");
		scrollOver(context, 0, -1);
		assertMenu(server, "down over the chest", "0=diamond:5 27=diamond:3 54=dirt:1");
		scrollOver(context, 27, 1);
		assertMenu(server, "up over the inventory", "0=diamond:6 27=diamond:2 54=dirt:1");
		scrollOver(context, 27, -1);
		assertMenu(server, "down over the inventory", "0=diamond:5 27=diamond:3 54=dirt:1");
		scrollOver(context, 54, 1);
		assertMenu(server, "up from the hotbar into the chest", "0=diamond:5 1=dirt:1 27=diamond:3");

		openInventory(context, server, "36=diamond:5");
		scrollOver(context, 36, 1);
		assertMenu(server, "up out of the hotbar", "9=diamond:1 36=diamond:4");
		scrollOver(context, 36, -1);
		assertMenu(server, "down into the hotbar", "36=diamond:5");
	}


	static void checkDrags(ClientGameTestContext context, TestServerContext server) {

		openInventory(context, server, "9=diamond:8", "10=diamond:5", "20=dirt:3");
		drag(context, LEFT, 9, 10, 11);
		assertMenu(server, "left-drag with an empty cursor moves nothing but the first pick-up", "10=diamond:5 20=dirt:3 cursor=diamond:8");
		drag(context, LEFT, 9, 10, 11);
		assertMenu(server, "left-drag spreads, matching stacks included", "9=diamond:2 10=diamond:7 11=diamond:2 20=dirt:3 cursor=diamond:2");
		drag(context, RIGHT, 12, 13);
		assertMenu(server, "right-drag drops one per slot", "9=diamond:2 10=diamond:7 11=diamond:2 12=diamond:1 13=diamond:1 20=dirt:3");

		openChest(context, server, "27=diamond:5", "28=dirt:3", "29=diamond:60", "54=diamond:2", "30=stick:4");
		click(context, 30, LEFT);
		dragWithShift(context, LEFT, 27, 28);
		assertMenu(server, "Shift + left-drag moves stacks while holding items", "0=diamond:5 1=dirt:3 29=diamond:60 54=diamond:2 cursor=stick:4");
		click(context, 30, LEFT);

		click(context, 54, LEFT);
		dragWithShift(context, RIGHT, 0, 1, 29);
		assertMenu(server, "Shift + right-drag gathers up to a full stack", "1=dirt:3 29=diamond:3 30=stick:4 cursor=diamond:64");
	}


	static void checkDoubleClick(ClientGameTestContext context, TestServerContext server) {

		openChest(context, server, "27=diamond:5", "28=dirt:3", "40=diamond:60", "54=diamond:2", "30=stick:4", "1=diamond:1");
		click(context, 30, LEFT);
		context.waitTicks(SETTLE_TICKS * 2);
		doubleClickWithShift(context, 27);
		assertMenu(server, "Shift + double-click moves every item like the clicked one", "0=diamond:4 1=diamond:64 28=dirt:3 cursor=stick:4");

		openInventory(context, server, "9=diamond:5", "10=diamond:3", "36=stick:4", "20=dirt:1");
		click(context, 36, LEFT);
		context.waitTicks(SETTLE_TICKS * 2);
		doubleClickWithShift(context, 9);
		assertMenu(server, "with no container, only the clicked stack moves", "10=diamond:3 20=dirt:1 36=diamond:5 cursor=stick:4");
	}


	static void checkCreative(ClientGameTestContext context, TestServerContext server) {

		server.runCommand("gamemode creative @a");
		fillInventory(context, server, "36=diamond:5", "10=dirt:7");
		context.setScreen(() -> new CreativeModeInventoryScreen(Minecraft.getInstance().player, Minecraft.getInstance().player.connection.enabledFeatures(), true));
		context.waitTicks(SETTLE_TICKS);
		openCreativeTab(context, CreativeModeTabs.INVENTORY);
		context.waitTicks(SETTLE_TICKS);

		moveCursorToInventorySlot(context, 0);
		context.getInput().scroll(1);
		context.waitTicks(SETTLE_TICKS);
		assertMenu(server, "Creative: up out of the hotbar", "9=diamond:1 10=dirt:7 36=diamond:4");
		context.getInput().scroll(-1);
		context.waitTicks(SETTLE_TICKS);
		assertMenu(server, "Creative: down into the hotbar", "10=dirt:7 36=diamond:5");

		context.getInput().pressMouse(LEFT);
		context.waitTicks(SETTLE_TICKS);
		moveCursorToInventorySlot(context, 20);
		context.getInput().holdMouse(RIGHT);
		context.waitTicks(1);
		moveCursorToInventorySlot(context, 21);
		context.waitTicks(1);
		context.getInput().releaseMouse(RIGHT);
		context.waitTicks(SETTLE_TICKS);
		context.takeScreenshot("creative_right_drag");
		assertMenu(server, "Creative: right-drag drops one per slot", "10=dirt:7 20=diamond:1 21=diamond:1");
	}


	static void checkRecipeBook(ClientGameTestContext context, TestServerContext server) {

		server.runCommand("recipe give @a *");

		// Left-click: one craft, however often it's clicked
		openCraftingTable(context, server, "10=oak_planks:40", "11=stick:20");
		searchRecipe(context, "wooden pickaxe");
		clickRecipe(context, LEFT, false);
		clickRecipe(context, LEFT, false);
		assertMenu(server, "left-click places one", "0=wooden_pickaxe:1 1=oak_planks:1 2=oak_planks:1 3=oak_planks:1 5=stick:1 8=stick:1 10=oak_planks:37 11=stick:18");
		clickRecipe(context, LEFT, true);
		assertMenu(server, "Shift + left-click places as many as fit", "0=wooden_pickaxe:1 1=oak_planks:10 2=oak_planks:10 3=oak_planks:10 5=stick:10 8=stick:10 10=oak_planks:10");

		// Right-click: one onto the cursor, ingredients back in the inventory
		openCraftingTable(context, server, "10=oak_planks:40", "11=stick:20");
		searchRecipe(context, "wooden pickaxe");
		clickRecipe(context, RIGHT, false);
		assertMenu(server, "right-click crafts one onto the cursor", "10=oak_planks:37 11=stick:18 cursor=wooden_pickaxe:1");

		// Missing ingredients: what's there is placed, the rest are ghosts
		openCraftingTable(context, server, "10=oak_planks:5", "11=stick:1");
		searchRecipe(context, "wooden pickaxe");
		clickRecipe(context, LEFT, false);
		assertMenu(server, "left-click places what there is", "1=oak_planks:1 2=oak_planks:1 3=oak_planks:1 5=stick:1 10=oak_planks:2");
		context.takeScreenshot("recipe_missing_ghosts");

		// Shift + right-click: a whole stack, over more than one grid's worth when needed
		openCraftingTable(context, server, "10=gunpowder:64", "11=paper:64", "12=gunpowder:64");
		searchRecipe(context, "firework rocket");
		context.takeScreenshot("recipe_rocket");
		openCraftingTable(context, server, "10=glowstone_dust:64", "11=glowstone_dust:64", "12=glowstone_dust:64", "13=glowstone_dust:64", "14=glowstone_dust:64");
		searchRecipe(context, "glowstone");
		clickRecipe(context, RIGHT, true);
		assertMenu(server, "Shift + right-click crafts a stack of 64", summarize("glowstone", 64, "glowstone_dust", 64), true);

		openCraftingTable(context, server, "10=snowball:16", "11=snowball:16", "12=snowball:16", "13=snowball:16", "14=snowball:16", "15=snowball:16", "16=snowball:16", "17=snowball:16");
		searchRecipe(context, "snow block");
		clickRecipe(context, RIGHT, true);
		assertMenu(server, "runs short after two rounds and keeps what it made", summarize("snow_block", 32), true);

		// Unstackable: every free slot, with the leftovers back in the inventory
		openCraftingTable(context, server, "10=oak_planks:64", "11=oak_planks:64", "12=stick:64", "13=oak_planks:64");
		searchRecipe(context, "wooden pickaxe");
		clickRecipe(context, RIGHT, true);
		context.waitTicks(CRAFT_TICKS);
		context.takeScreenshot("recipe_unstackable");
		assertLeftoversAndResults(server);

		// Full inventory: crafted and thrown
		List<String> fullInventory = new ArrayList<>(List.of("10=oak_planks:64", "11=stick:64"));
		for (int slot = 12; slot < 46; slot++) {
			fullInventory.add(slot + "=wooden_sword:1");
		}
		openCraftingTable(context, server, fullInventory.toArray(String[]::new));
		searchRecipe(context, "wooden pickaxe");
		clickRecipe(context, RIGHT, true);
		context.waitTicks(CRAFT_TICKS);
		int thrownCount = server.computeOnServer(minecraftServer -> ClientFeatureTests.getPlayer(minecraftServer).level()
			.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, ClientFeatureTests.getPlayer(minecraftServer).getBoundingBox().inflate(8), entity -> entity.getItem().is(Items.WOODEN_PICKAXE)).size());
		ClientFeatureTests.assertEquals("full inventory throws one", 1, thrownCount);

		// Variants: right-click opens the picker, and a variant there takes the same clicks
		openCraftingTable(context, server, "10=oak_planks:64", "11=birch_planks:64");
		searchRecipe(context, "chest");
		context.takeScreenshot("recipe_search_chest");
		openCraftingTable(context, server, "10=oak_log:64", "11=birch_log:64");
		searchRecipe(context, "planks");
		clickRecipe(context, RIGHT, false);
		context.takeScreenshot("recipe_picker");
		context.getInput().pressMouse(RIGHT);
		context.waitTicks(CRAFT_TICKS);
		context.takeScreenshot("recipe_picker_right_clicked");

		// Wheel turns pages
		openCraftingTable(context, server, "10=oak_log:64");
		searchRecipe(context, "");
		moveCursorToRecipe(context, 0);
		String firstPage = getFirstRecipe(context);
		context.getInput().scroll(-1);
		context.waitTicks(SETTLE_TICKS);
		String secondPage = getFirstRecipe(context);
		ClientFeatureTests.assertEquals("wheel down turns the page", false, firstPage.equals(secondPage));
		context.getInput().scroll(1);
		context.waitTicks(SETTLE_TICKS);
		ClientFeatureTests.assertEquals("wheel up turns it back", firstPage, getFirstRecipe(context));
	}


	static void checkContainerItems(ClientGameTestContext context, TestServerContext server) {

		String box = "shulker_box[container=[{slot:0,item:{id:\"diamond\",count:5}},{slot:1,item:{id:\"torch\",count:64}},{slot:2,item:{id:\"stick\",count:9}}]]";

		// Pick the first stack by scrolling, pick the box up, and empty it over three slots
		openInventoryWithCommands(context, server, "hotbar.0 with " + box, "inventory.5 with dirt 3");
		ClientSmokeTests.moveCursorToSlot(context, INVENTORY_HOTBAR);
		context.waitTicks(1);
		context.getInput().scroll(-1);
		context.waitTicks(SETTLE_TICKS);
		click(context, INVENTORY_HOTBAR, LEFT);
		drag(context, RIGHT, 12, 13, 14, 15, 16);
		assertMenu(server, "right-drag empties a box, picked stack first", "12=diamond:5 13=stick:9 14=dirt:3 15=torch:64 cursor=shulker_box:1()");
		drag(context, RIGHT, 12, 13, 14, 15, 16);
		assertMenu(server, "right-drag fills a box", "cursor=shulker_box:1(diamond:5 stick:9 dirt:3 torch:64)");

		// Bundles: right puts in and takes out, left swaps
		openInventoryWithCommands(context, server, "hotbar.0 with bundle", "inventory.0 with diamond 5", "inventory.1 with torch 20", "inventory.2 with stick 3");
		click(context, INVENTORY_HOTBAR, LEFT);
		drag(context, RIGHT, 9, 10, 20);
		assertMenu(server, "right-drag fills a bundle", "11=stick:3 cursor=bundle:1(torch:20 diamond:5)");
		click(context, 11, LEFT);
		assertMenu(server, "left-click swaps a bundle with an item", "11=bundle:1(torch:20 diamond:5) cursor=stick:3");
		click(context, 11, RIGHT);
		assertMenu(server, "right-click puts the held item into the bundle", "11=bundle:1(stick:3 torch:20 diamond:5)");
		click(context, 11, LEFT);
		drag(context, RIGHT, 9, 10);
		assertMenu(server, "right-drag empties a bundle", "9=stick:3 10=torch:20 cursor=bundle:1(diamond:5)");

		// Ender chest items take the same drags
		server.runOnServer(minecraftServer -> ClientFeatureTests.getPlayer(minecraftServer).getEnderChestInventory().clearContent());
		openInventoryWithCommands(context, server, "hotbar.0 with ender_chest", "inventory.0 with diamond 5", "inventory.1 with torch 20");
		click(context, INVENTORY_HOTBAR, LEFT);
		drag(context, RIGHT, 9, 10);
		assertMenu(server, "right-drag fills the ender chest", "cursor=ender_chest:1");
		context.waitTicks(20);
		drag(context, RIGHT, 9, 10);
		assertMenu(server, "right-drag empties the ender chest", "9=torch:20 10=diamond:5 cursor=ender_chest:1");

		// Previews, looked at by eye. Only shulker boxes, ender chests, and bundles take clicks.
		String contents = "[container=[{slot:0,item:{id:\"diamond\",count:5}},{slot:3,item:{id:\"torch\",count:64}}]]";
		openInventoryWithCommands(context, server, "hotbar.0 with hopper" + contents, "hotbar.1 with chest" + contents, "hotbar.2 with dispenser" + contents, "hotbar.3 with " + box);
		for (int hotbarSlot = 0; hotbarSlot < 4; hotbarSlot++) {
			ClientSmokeTests.moveCursorToSlot(context, INVENTORY_HOTBAR + hotbarSlot);
			context.waitTicks(SETTLE_TICKS);
			context.takeScreenshot("container_preview_" + hotbarSlot);
		}
		click(context, INVENTORY_HOTBAR + 1, RIGHT);
		assertMenu(server, "a filled chest is only picked up", "36=hopper:1 38=dispenser:1 39=shulker_box:1(diamond:5 torch:64 stick:9) cursor=chest:1");
	}



	// Puts "menu slot=item:count" into a fresh chest screen and the player's inventory
	private static void openChest(ClientGameTestContext context, TestServerContext server, String... contents) {

		openMenu(context, server, contents, player -> player.openMenu(new SimpleMenuProvider((containerId, inventory, menuPlayer) ->
			ChestMenu.threeRows(containerId, inventory, new SimpleContainer(CHEST_MAIN)), Component.literal("Test chest"))));
	}


	private static void openCraftingTable(ClientGameTestContext context, TestServerContext server, String... contents) {

		// The menu only works out results for a real table in reach
		server.runCommand("execute at @p run setblock ~2 ~ ~ minecraft:crafting_table");
		openMenu(context, server, contents, player -> player.openMenu(new SimpleMenuProvider((containerId, inventory, menuPlayer) ->
			new CraftingMenu(containerId, inventory, ContainerLevelAccess.create(player.level(), player.blockPosition().offset(2, 0, 0))), Component.literal("Test table"))));
		boolean isBookOpen = context.computeOnClient(client -> findRecipeButton(client.gui.screen(), 0) != null);
		if (!isBookOpen) {
			context.runOnClient(client -> {
				for (GuiEventListener child : client.gui.screen().children()) {
					if (child instanceof net.minecraft.client.gui.components.ImageButton button) {
						button.onPress(new MouseButtonInfo(LEFT, 0));
						return;
					}
				}
			});
			context.waitTicks(SETTLE_TICKS);
		}
	}


	private static void openMenu(ClientGameTestContext context, TestServerContext server, String[] contents, java.util.function.Consumer<ServerPlayer> opener) {

		closeScreen(context, server);
		server.runOnServer(minecraftServer -> {
			ServerPlayer player = ClientFeatureTests.getPlayer(minecraftServer);
			opener.accept(player);
			fillMenu(player, contents);
		});
		context.waitForScreen(AbstractContainerScreen.class);
		context.waitTicks(SETTLE_TICKS);
	}


	private static void openInventory(ClientGameTestContext context, TestServerContext server, String... contents) {

		fillInventory(context, server, contents);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(SETTLE_TICKS);
	}


	private static void openInventoryWithCommands(ClientGameTestContext context, TestServerContext server, String... slotsAndItems) {

		closeScreen(context, server);
		for (String slotAndItem : slotsAndItems) {
			server.runCommand("item replace entity @p " + slotAndItem);
		}
		context.waitTicks(SETTLE_TICKS);
		context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		context.waitTicks(SETTLE_TICKS);
	}


	private static void fillInventory(ClientGameTestContext context, TestServerContext server, String... contents) {

		closeScreen(context, server);
		server.runOnServer(minecraftServer -> fillMenu(ClientFeatureTests.getPlayer(minecraftServer), contents));
		context.waitTicks(SETTLE_TICKS);
	}


	private static void closeScreen(ClientGameTestContext context, TestServerContext server) {

		context.runOnClient(client -> {
			if (client.player.containerMenu != client.player.inventoryMenu || client.gui.screen() != null) {
				client.player.closeContainer();
			}
		});
		context.waitTicks(SETTLE_TICKS);
		ClientSmokeTests.runCommands(server, "clear @a", "kill @e[type=item]");
		context.waitTicks(1);
	}


	private static void fillMenu(ServerPlayer player, String[] contents) {

		for (String entry : contents) {
			String[] parts = entry.split("[=:]");
			Item item = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(parts[1]));
			player.containerMenu.getSlot(Integer.parseInt(parts[0])).set(new ItemStack(item, Integer.parseInt(parts[2])));
		}
		player.containerMenu.broadcastChanges();
	}


	private static void click(ClientGameTestContext context, int menuSlot, int button) {

		ClientSmokeTests.moveCursorToSlot(context, menuSlot);
		context.waitTicks(SETTLE_TICKS * 2);// so two clicks never count as a double-click
		context.getInput().pressMouse(button);
		context.waitTicks(SETTLE_TICKS);
	}


	private static void drag(ClientGameTestContext context, int button, int... menuSlots) {

		dragWithModifiers(context, button, NO_MODIFIERS, menuSlots);
	}


	private static void dragWithShift(ClientGameTestContext context, int button, int... menuSlots) {

		dragWithModifiers(context, button, SHIFT_MODIFIER, menuSlots);
	}


	private static void dragWithModifiers(ClientGameTestContext context, int button, int modifiers, int... menuSlots) {

		ClientSmokeTests.moveCursorToSlot(context, menuSlots[0]);
		context.waitTicks(SETTLE_TICKS * 2);
		setMouseButton(context, button, modifiers, true);
		// A real hand always moves a little within the first slot, and vanilla only counts slots moved in
		ClientSmokeTests.moveCursorToSlot(context, menuSlots[0], NUDGE_PIXELS);
		context.waitTicks(1);
		for (int menuSlot : menuSlots) {
			ClientSmokeTests.moveCursorToSlot(context, menuSlot);
			context.waitTicks(1);
		}
		setMouseButton(context, button, modifiers, false);
		context.waitTicks(SETTLE_TICKS);
	}


	// The test input's own mouse clicks never carry modifier keys
	static void setMouseButton(ClientGameTestContext context, int button, int modifiers, boolean isPressed) {

		context.runOnClient(client -> client.mouseHandler.onButton(client.getWindow().handle(), new MouseButtonInfo(button, modifiers), isPressed ? InputConstants.PRESS : InputConstants.RELEASE));
	}


	static void pressMouse(ClientGameTestContext context, int button, int modifiers) {

		setMouseButton(context, button, modifiers, true);
		setMouseButton(context, button, modifiers, false);
	}


	private static void doubleClickWithShift(ClientGameTestContext context, int menuSlot) {

		ClientSmokeTests.moveCursorToSlot(context, menuSlot);
		context.waitTicks(1);
		pressMouse(context, LEFT, SHIFT_MODIFIER);
		pressMouse(context, LEFT, SHIFT_MODIFIER);
		context.waitTicks(SETTLE_TICKS);
	}


	private static void scrollOver(ClientGameTestContext context, int menuSlot, int amount) {

		ClientSmokeTests.moveCursorToSlot(context, menuSlot);
		context.waitTicks(1);
		context.getInput().scroll(amount);
		context.waitTicks(SETTLE_TICKS);
	}


	// Creative's screen numbers its slots differently, so this finds one by inventory slot
	private static void moveCursorToInventorySlot(ClientGameTestContext context, int inventorySlot) {

		int menuSlot = (inventorySlot < 9 ? INVENTORY_HOTBAR + inventorySlot : inventorySlot) - CREATIVE_SLOTS_LEFT_OUT;
		double[] cursorPos = context.computeOnClient(client -> {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.gui.screen();
			for (GuiEventListener child : screen.children()) {
				if (child instanceof net.minecraft.client.gui.components.inventory.SlotGroup group) {
					for (var widget : group.children()) {
						if (widget.slot() == screen.getMenu().slots.get(menuSlot)) {
							return getCenter(client, widget);
						}
					}
				}
			}
			throw new AssertionError("No inventory slot " + inventorySlot + " on screen");
		});
		context.getInput().setCursorPos(cursorPos[0], cursorPos[1]);
		context.waitTicks(1);
	}


	static void openCreativeTab(ClientGameTestContext context, ResourceKey<CreativeModeTab> tab) {

		context.runOnClient(client -> {
			try {
				var selectTab = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", CreativeModeTab.class);
				selectTab.setAccessible(true);
				selectTab.invoke(client.gui.screen(), BuiltInRegistries.CREATIVE_MODE_TAB.getValue(tab));
			} catch (ReflectiveOperationException exception) {
				throw new AssertionError("Couldn't open the " + tab + " tab", exception);
			}
		});
	}


	private static void searchRecipe(ClientGameTestContext context, String text) {

		context.runOnClient(client -> {
			net.minecraft.client.gui.components.EditBox searchBox = findChild((ContainerEventHandler) client.gui.screen(), net.minecraft.client.gui.components.EditBox.class, 0);
			if (searchBox == null) {
				throw new AssertionError("No recipe search box");
			}
			searchBox.setValue(text);
			client.gui.screen().setFocused(null);
		});
		// The book only reads its search box after a key or character
		context.runOnClient(client -> {
			if (client.gui.screen() instanceof AbstractRecipeBookScreen<?> screen) {
				screen.recipesUpdated();
			}
		});
		context.waitTicks(SETTLE_TICKS);
	}


	private static void clickRecipe(ClientGameTestContext context, int button, boolean isShiftDown) {

		moveCursorToRecipe(context, 0);
		context.waitTicks(SETTLE_TICKS * 2);
		pressMouse(context, button, isShiftDown ? SHIFT_MODIFIER : NO_MODIFIERS);
		context.waitTicks(CRAFT_TICKS);
	}


	private static void moveCursorToRecipe(ClientGameTestContext context, int index) {

		double[] cursorPos = context.computeOnClient(client -> {
			RecipeButton button = findRecipeButton(client.gui.screen(), index);
			if (button == null) {
				throw new AssertionError("No recipe " + index + " showing");
			}
			return getCenter(client, button);
		});
		context.getInput().setCursorPos(cursorPos[0], cursorPos[1]);
		context.waitTicks(1);
	}


	private static String getFirstRecipe(ClientGameTestContext context) {

		return context.computeOnClient(client -> findRecipeButton(client.gui.screen(), 0).getDisplayStack().toString());
	}


	private static RecipeButton findRecipeButton(ContainerEventHandler parent, int index) {

		return findChild(parent, RecipeButton.class, index);
	}


	private static <T extends AbstractWidget> T findChild(ContainerEventHandler parent, Class<T> type, int index) {

		List<T> found = new ArrayList<>();
		collectChildren(parent, type, found);
		return index < found.size() ? found.get(index) : null;
	}


	private static <T extends AbstractWidget> void collectChildren(ContainerEventHandler parent, Class<T> type, List<T> found) {

		for (GuiEventListener child : parent.children()) {
			if (child instanceof AbstractWidget widget && !widget.isVisible()) {
				continue;
			}
			if (type.isInstance(child)) {
				found.add(type.cast(child));
			} else if (child instanceof ContainerEventHandler container) {
				collectChildren(container, type, found);
			}
		}
	}


	private static double[] getCenter(Minecraft client, AbstractWidget widget) {

		double scale = client.getWindow().getGuiScale();
		return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
	}


	private static void assertMenu(TestServerContext server, String description, String expected) {

		assertMenu(server, description, expected, false);
	}


	// isTotalOnly compares item totals wherever they are
	private static void assertMenu(TestServerContext server, String description, String expected, boolean isTotalOnly) {

		String actual = server.computeOnServer(minecraftServer -> {
			ServerPlayer player = ClientFeatureTests.getPlayer(minecraftServer);
			return isTotalOnly ? describeTotals(player) : describeMenu(player);
		});
		ClientFeatureTests.assertEquals(description, expected, actual);
		System.out.println("CLIENT SMOKE " + description);
	}


	private static String describeMenu(ServerPlayer player) {

		StringBuilder description = new StringBuilder();
		for (Slot slot : player.containerMenu.slots) {
			if (slot.hasItem()) {
				description.append(slot.index).append('=').append(describeStack(slot.getItem())).append(' ');
			}
		}
		if (!player.containerMenu.getCarried().isEmpty()) {
			description.append("cursor=").append(describeStack(player.containerMenu.getCarried()));
		}

		return description.toString().trim();
	}


	private static String describeStack(ItemStack stack) {

		StringBuilder description = new StringBuilder(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()).append(':').append(stack.getCount());
		List<ItemStack> contents = null;
		if (stack.is(Items.SHULKER_BOX)) {
			contents = stack.get(DataComponents.CONTAINER).itemCopies().filter(stored -> !stored.isEmpty()).toList();
		} else if (stack.has(DataComponents.BUNDLE_CONTENTS)) {
			contents = new ArrayList<>();
			for (ItemStack stored : stack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY).itemCopies().toList()) {
				contents.add(stored);
			}
		}
		if (contents != null) {
			description.append('(').append(String.join(" ", contents.stream().map(ClientContainerTests::describeStack).toList())).append(')');
		}

		return description.toString();
	}


	private static String describeTotals(ServerPlayer player) {

		java.util.TreeMap<String, Integer> totals = new java.util.TreeMap<>();
		for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
			if (!stack.isEmpty()) {
				totals.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), stack.getCount(), Integer::sum);
			}
		}

		return player.containerMenu.getCarried().isEmpty() ? totals.toString() : totals + " cursor " + describeStack(player.containerMenu.getCarried()) + " in " + describeMenu(player);
	}


	private static String summarize(Object... itemsAndCounts) {

		java.util.TreeMap<String, Integer> totals = new java.util.TreeMap<>();
		for (int index = 0; index < itemsAndCounts.length; index += 2) {
			totals.put((String) itemsAndCounts[index], (Integer) itemsAndCounts[index + 1]);
		}

		return totals.toString();
	}


	private static void assertLeftoversAndResults(TestServerContext server) {

		String problems = server.computeOnServer(minecraftServer -> {
			ServerPlayer player = ClientFeatureTests.getPlayer(minecraftServer);
			int pickaxes = 0;
			int planks = 0;
			int sticks = 0;
			for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
				pickaxes += stack.is(Items.WOODEN_PICKAXE) ? stack.getCount() : 0;
				planks += stack.is(Items.OAK_PLANKS) ? stack.getCount() : 0;
				sticks += stack.is(Items.STICK) ? stack.getCount() : 0;
			}
			boolean isGridEmpty = ((CraftingMenu) player.containerMenu).getInputGridSlots().stream().noneMatch(Slot::hasItem);
			boolean isBalanced = planks == 192 - 3 * pickaxes && sticks == 64 - 2 * pickaxes;
			System.out.println("CLIENT SMOKE pickaxes " + pickaxes + ", planks " + planks + ", sticks " + sticks);
			return isGridEmpty && isBalanced && pickaxes >= 30 ? "" : "grid empty " + isGridEmpty + ", balanced " + isBalanced + ", pickaxes " + pickaxes;
		});
		ClientFeatureTests.assertEquals("unstackable results fill the slots", "", problems);
	}
}
