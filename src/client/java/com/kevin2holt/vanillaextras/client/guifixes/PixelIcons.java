package com.kevin2holt.vanillaextras.client.guifixes;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

// Small 9x9 HUD icons drawn pixel by pixel, so they can take any color (Stacked Stat Bars'
// extra layers and the toughness bar). Mask key:
//
//     O	= outline (a darker shade of the color)
//     F	= fill (the color)
//     H	= highlight (a lighter shade)
//     .	= nothing
public final class PixelIcons {
	public static final int ICON_SIZE = 9;
	private static final float OUTLINE_SHADE = 0.45F;
	private static final float HIGHLIGHT_MIX = 0.5F;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int HALF_ICON_COLUMNS = 5;

	public static final String[] HEART = {
		".OO...OO.",
		"OHFO.OFFO",
		"OHFFOFFFO",
		"OFFFFFFFO",
		".OFFFFFO.",
		"..OFFFO..",
		"...OFO...",
		"....O....",
		"........."
	};

	public static final String[] CHESTPLATE = {
		".OO...OO.",
		"OHFOOOFFO",
		"OHFFFFFFO",
		".OFFFFFO.",
		".OFFFFFO.",
		".OFFFFFO.",
		".OFFFFFO.",
		".OOOOOOO.",
		"........."
	};

	public static final String[] SHIELD = {
		"..OOOOO..",
		".OHFFFFO.",
		"OHFFFFFFO",
		"OHFFFFFFO",
		"OFFFFFFFO",
		".OFFFFFO.",
		"..OFFFO..",
		"...OFO...",
		"....O...."
	};


	private PixelIcons() {
	}


	public static void drawIcon(GuiGraphicsExtractor graphics, String[] mask, int x, int y, int color, boolean isHalf) {

		int outlineColor = ARGB.color(ARGB.alpha(color), (int) (ARGB.red(color) * OUTLINE_SHADE), (int) (ARGB.green(color) * OUTLINE_SHADE), (int) (ARGB.blue(color) * OUTLINE_SHADE));
		int highlightColor = ARGB.srgbLerp(HIGHLIGHT_MIX, color, WHITE);
		int lastColumn = isHalf ? HALF_ICON_COLUMNS : ICON_SIZE;

		for (int row = 0; row < mask.length; row++) {
			String line = mask[row];
			int runStart = 0;

			// Merge runs of the same pixel type into one fill each
			while (runStart < lastColumn) {
				char pixel = line.charAt(runStart);
				int runEnd = runStart + 1;
				while (runEnd < lastColumn && line.charAt(runEnd) == pixel) {
					runEnd++;
				}

				int pixelColor = switch (pixel) {
					case 'O' -> outlineColor;
					case 'F' -> color;
					case 'H' -> highlightColor;
					default -> 0;
				};
				if (pixelColor != 0) {
					graphics.fill(x + runStart, y + row, x + runEnd, y + row + 1, pixelColor);
				}
				runStart = runEnd;
			}
		}
	}


	// Just the outline, for an empty slot in a bar
	public static void drawOutline(GuiGraphicsExtractor graphics, String[] mask, int x, int y, int color) {

		for (int row = 0; row < mask.length; row++) {
			for (int column = 0; column < ICON_SIZE; column++) {
				char pixel = mask[row].charAt(column);
				if (pixel == 'O') {
					graphics.fill(x + column, y + row, x + column + 1, y + row + 1, color);
				} else if (pixel != '.') {
					graphics.fill(x + column, y + row, x + column + 1, y + row + 1, ARGB.color(ARGB.alpha(color) / 3, 0, 0, 0));
				}
			}
		}
	}
}
