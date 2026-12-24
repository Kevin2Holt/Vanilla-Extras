package com.kevin2holt.vanillaextras.client.shulker;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

// Draws a ContainerPreviewTooltip as rows of inventory-style slots, with the selected slot
// outlined, and the selected shulker box's contents (if any) as a second grid underneath
public final class ClientContainerPreviewTooltip implements ClientTooltipComponent {
	private static final int COLUMNS = 9;
	private static final int SLOT_SIZE = 18;
	private static final int ITEM_INSET = 1;
	private static final int GAP_BELOW_GRID = 2;
	private static final int NESTED_TITLE_HEIGHT = 11;

	private static final int GRID_BORDER_COLOR = 0xFF373737;
	private static final int SLOT_COLOR = 0xFF8B8B8B;
	private static final int SELECTED_OUTLINE_COLOR = 0xFFFFFFFF;
	private static final int SELECTED_SLOT_COLOR = 0xFFC6C6C6;
	private static final int TITLE_COLOR = 0xFFFFFFFF;

	private final ContainerPreviewTooltip tooltip;


	public ClientContainerPreviewTooltip(ContainerPreviewTooltip tooltip) {

		this.tooltip = tooltip;
	}


	@Override
	public int getHeight(Font font) {

		int height = getGridHeight(this.tooltip) + GAP_BELOW_GRID;
		if (this.tooltip.nested() != null) {
			height += NESTED_TITLE_HEIGHT + getGridHeight(this.tooltip.nested()) + GAP_BELOW_GRID;
		}

		return height;
	}


	@Override
	public int getWidth(Font font) {

		int width = getGridWidth(this.tooltip);
		return this.tooltip.nested() == null ? width : Math.max(width, getGridWidth(this.tooltip.nested()));
	}


	@Override
	public boolean showTooltipWithItemInHand() {

		return true;
	}


	@Override
	public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor graphics) {

		drawGrid(this.tooltip, font, x, y, graphics);

		if (this.tooltip.nested() != null) {
			int nestedY = y + getGridHeight(this.tooltip) + GAP_BELOW_GRID;
			if (this.tooltip.nestedTitle() != null) {
				graphics.text(font, this.tooltip.nestedTitle(), x, nestedY + 1, TITLE_COLOR);
			}
			drawGrid(this.tooltip.nested(), font, x, nestedY + NESTED_TITLE_HEIGHT, graphics);
		}
	}



	private static int getGridWidth(ContainerPreviewTooltip grid) {

		return Math.min(grid.items().size(), COLUMNS) * SLOT_SIZE;
	}


	private static int getGridHeight(ContainerPreviewTooltip grid) {

		int rows = (grid.items().size() + COLUMNS - 1) / COLUMNS;
		return rows * SLOT_SIZE;
	}


	private static void drawGrid(ContainerPreviewTooltip grid, Font font, int x, int y, GuiGraphicsExtractor graphics) {

		graphics.fill(x, y, x + getGridWidth(grid), y + getGridHeight(grid), GRID_BORDER_COLOR);

		for (int index = 0; index < grid.items().size(); index++) {
			int slotX = x + (index % COLUMNS) * SLOT_SIZE;
			int slotY = y + (index / COLUMNS) * SLOT_SIZE;
			boolean isSelected = index == grid.selectedIndex();

			if (isSelected) {
				graphics.fill(slotX, slotY, slotX + SLOT_SIZE, slotY + SLOT_SIZE, SELECTED_OUTLINE_COLOR);
			}
			graphics.fill(slotX + ITEM_INSET, slotY + ITEM_INSET, slotX + SLOT_SIZE - ITEM_INSET, slotY + SLOT_SIZE - ITEM_INSET, isSelected ? SELECTED_SLOT_COLOR : SLOT_COLOR);

			ItemStack stack = grid.items().get(index);
			if (!stack.isEmpty()) {
				graphics.item(stack, slotX + ITEM_INSET, slotY + ITEM_INSET);
				graphics.itemDecorations(font, stack, slotX + ITEM_INSET, slotY + ITEM_INSET);
			}
		}
	}
}
