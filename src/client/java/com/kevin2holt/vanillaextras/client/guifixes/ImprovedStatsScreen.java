package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.guifixes.ShareStatPayload;
import com.kevin2holt.vanillaextras.guifixes.StatisticsSharing;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatType;
import net.minecraft.stats.Stats;
import net.minecraft.stats.StatsCounter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

// Improved Statistics Screen: every statistic as one searchable, sortable list, split into
// General / Items / Mobs. Items and mobs get one row per stat (e.g. "Stone (Mined)"), so a
// search like "stone" finds them all. Share posts the picked stat in chat (needs the server mod).
//
// Extends StatsScreen only so vanilla's "stats arrived" call still reaches it.
public class ImprovedStatsScreen extends StatsScreen {
	private static final int HEADER_HEIGHT = 33;
	private static final int FOOTER_HEIGHT = 33;
	private static final int ROW_HEIGHT = 18;
	private static final int ROW_WIDTH = 300;
	private static final int BUTTON_WIDTH = 90;
	private static final int BUTTON_HEIGHT = 20;
	private static final int SEARCH_WIDTH = 140;
	private static final int GAP = 4;
	private static final int ICON_SIZE = 16;
	private static final int TEXT_INSET = 2;
	private static final int ROW_TEXT_COLOR = 0xFFFFFFFF;
	private static final int ROW_ALT_TEXT_COLOR = 0xFFBABABA;
	private static final int PENDING_TEXT_COLOR = 0xFFAAAAAA;

	private static final List<StatType<?>> ITEM_STAT_TYPES = List.of(Stats.BLOCK_MINED, Stats.ITEM_CRAFTED, Stats.ITEM_USED, Stats.ITEM_BROKEN, Stats.ITEM_PICKED_UP, Stats.ITEM_DROPPED);
	private static final List<StatType<?>> MOB_STAT_TYPES = List.of(Stats.ENTITY_KILLED, Stats.ENTITY_KILLED_BY);

	private enum Category {
		GENERAL("General"),
		ITEMS("Items"),
		MOBS("Mobs");

		final String label;


		Category(String label) {

			this.label = label;
		}
	}


	private enum SortOrder {
		NAME("Sort: Name"),
		VALUE("Sort: Highest");

		final String label;


		SortOrder(String label) {

			this.label = label;
		}
	}


	private record StatRow(Stat<?> stat, Component name, String searchName, @Nullable ItemStack icon, int value) {
	}


	private final StatsCounter statsCounter;
	private Category category = Category.GENERAL;
	private SortOrder sortOrder = SortOrder.NAME;
	private String searchText = "";
	private boolean isLoading = true;
	private @Nullable StatList statList;
	private @Nullable Button shareButton;


	public ImprovedStatsScreen(Screen lastScreen, StatsCounter statsCounter) {

		super(lastScreen, statsCounter);
		this.statsCounter = statsCounter;
	}


	@Override
	protected void init() {

		int headerY = (HEADER_HEIGHT - BUTTON_HEIGHT) / 2;
		int rowWidth = BUTTON_WIDTH * 2 + SEARCH_WIDTH + GAP * 2;
		int left = (this.width - rowWidth) / 2;

		this.addRenderableWidget(Button.builder(Component.literal(this.category.label), button -> {
			this.category = Category.values()[(this.category.ordinal() + 1) % Category.values().length];
			button.setMessage(Component.literal(this.category.label));
			this.refreshRows();
		}).bounds(left, headerY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

		EditBox searchBox = new EditBox(this.font, left + BUTTON_WIDTH + GAP, headerY, SEARCH_WIDTH, BUTTON_HEIGHT, Component.literal("Search"));
		searchBox.setHint(Component.literal("Search..."));
		searchBox.setValue(this.searchText);
		searchBox.setResponder(text -> {
			this.searchText = text;
			this.refreshRows();
		});
		this.addRenderableWidget(searchBox);

		this.addRenderableWidget(Button.builder(Component.literal(this.sortOrder.label), button -> {
			this.sortOrder = SortOrder.values()[(this.sortOrder.ordinal() + 1) % SortOrder.values().length];
			button.setMessage(Component.literal(this.sortOrder.label));
			this.refreshRows();
		}).bounds(left + BUTTON_WIDTH + GAP + SEARCH_WIDTH + GAP, headerY, BUTTON_WIDTH, BUTTON_HEIGHT).build());

		this.statList = new StatList(this.minecraft, this.width, this.height - HEADER_HEIGHT - FOOTER_HEIGHT, HEADER_HEIGHT);
		this.addRenderableWidget(this.statList);

		int footerY = this.height - FOOTER_HEIGHT + (FOOTER_HEIGHT - BUTTON_HEIGHT) / 2;
		int footerLeft = this.width / 2 - BUTTON_WIDTH - GAP / 2;
		this.shareButton = Button.builder(Component.literal("Share"), button -> this.shareSelected())
			.bounds(footerLeft, footerY, BUTTON_WIDTH, BUTTON_HEIGHT)
			.build();
		this.addRenderableWidget(this.shareButton);
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
			.bounds(footerLeft + BUTTON_WIDTH + GAP, footerY, BUTTON_WIDTH, BUTTON_HEIGHT)
			.build());

		this.refreshRows();
		if (this.isLoading && this.minecraft.getConnection() != null) {
			this.minecraft.getConnection().send(new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.REQUEST_STATS));
		}
	}


	@Override
	public void onStatsUpdated() {

		this.isLoading = false;
		this.refreshRows();
	}


	@Override
	protected void repositionElements() {

		this.rebuildWidgets();
	}


	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {

		if (this.shareButton != null) {
			this.shareButton.active = this.getSelectedRow() != null && ClientPlayNetworking.canSend(ShareStatPayload.TYPE);
		}

		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		if (this.isLoading) {
			graphics.centeredText(this.font, Component.translatable("multiplayer.downloadingStats"), this.width / 2, this.height / 2, PENDING_TEXT_COLOR);
		}
	}



	private @Nullable StatRow getSelectedRow() {

		if (this.statList == null || this.statList.getSelected() == null) {
			return null;
		}

		return this.statList.getSelected().row;
	}


	private void shareSelected() {

		StatRow row = this.getSelectedRow();
		if (row != null && ClientPlayNetworking.canSend(ShareStatPayload.TYPE)) {
			ClientPlayNetworking.send(new ShareStatPayload(row.stat()));
		}
	}


	private void refreshRows() {

		if (this.statList == null) {
			return;
		}

		List<StatRow> rows = this.isLoading ? new ArrayList<>() : this.collectRows();
		String search = this.searchText.toLowerCase(Locale.ROOT).trim();
		if (!search.isEmpty()) {
			rows.removeIf(row -> !row.searchName().contains(search));
		}

		Comparator<StatRow> byName = Comparator.comparing(StatRow::searchName);
		rows.sort(this.sortOrder == SortOrder.VALUE ? Comparator.comparingInt(StatRow::value).reversed().thenComparing(byName) : byName);

		this.statList.setRows(rows);
	}


	private List<StatRow> collectRows() {

		List<StatRow> rows = new ArrayList<>();

		switch (this.category) {
			case GENERAL -> {
				for (Stat<?> stat : Stats.CUSTOM) {
					rows.add(this.createRow(stat, null));
				}
			}
			case ITEMS -> {
				for (StatType<?> type : ITEM_STAT_TYPES) {
					this.addNonZeroRows(rows, type);
				}
			}
			case MOBS -> {
				for (StatType<?> type : MOB_STAT_TYPES) {
					this.addNonZeroRows(rows, type);
				}
			}
		}

		return rows;
	}


	private void addNonZeroRows(List<StatRow> rows, StatType<?> type) {

		for (Stat<?> stat : type) {
			if (this.statsCounter.getValue(stat) <= 0) {
				continue;
			}

			ItemStack icon = switch (stat.getValue()) {
				case Block block -> new ItemStack(block.asItem());
				case Item item -> new ItemStack(item);
				default -> null;
			};
			rows.add(this.createRow(stat, icon));
		}
	}


	private StatRow createRow(Stat<?> stat, @Nullable ItemStack icon) {

		Component name = StatisticsSharing.getStatName(stat);
		return new StatRow(stat, name, name.getString().toLowerCase(Locale.ROOT), icon == null || icon.isEmpty() ? null : icon, this.statsCounter.getValue(stat));
	}



	private class StatList extends ObjectSelectionList<StatList.RowEntry> {

		StatList(Minecraft minecraft, int width, int height, int y) {

			super(minecraft, width, height, y, ROW_HEIGHT);
		}


		void setRows(List<StatRow> rows) {

			List<RowEntry> entries = new ArrayList<>(rows.size());
			for (StatRow row : rows) {
				entries.add(new RowEntry(row));
			}
			this.replaceEntries(entries);
			this.setScrollAmount(0);
		}


		@Override
		public int getRowWidth() {

			return ROW_WIDTH;
		}



		class RowEntry extends ObjectSelectionList.Entry<RowEntry> {
			final StatRow row;


			RowEntry(StatRow row) {

				this.row = row;
			}


			@Override
			public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float partialTick) {

				int index = StatList.this.children().indexOf(this);
				int color = index % 2 == 0 ? ROW_TEXT_COLOR : ROW_ALT_TEXT_COLOR;
				int textY = this.getContentYMiddle() - ImprovedStatsScreen.this.font.lineHeight / 2;
				int textX = this.getContentX() + TEXT_INSET;

				if (this.row.icon() != null) {
					graphics.item(this.row.icon(), textX, this.getContentYMiddle() - ICON_SIZE / 2);
					textX += ICON_SIZE + TEXT_INSET;
				}

				graphics.text(ImprovedStatsScreen.this.font, this.row.name(), textX, textY, color);
				String valueText = this.row.stat().format(this.row.value());
				graphics.text(ImprovedStatsScreen.this.font, valueText, this.getContentRight() - ImprovedStatsScreen.this.font.width(valueText) - TEXT_INSET, textY, color);
			}


			@Override
			public Component getNarration() {

				return Component.empty().append(this.row.name()).append(CommonComponents.SPACE).append(this.row.stat().format(this.row.value()));
			}
		}
	}
}
