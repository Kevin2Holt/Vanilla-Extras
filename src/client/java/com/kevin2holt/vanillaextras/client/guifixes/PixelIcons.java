package com.kevin2holt.vanillaextras.client.guifixes;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

// Small 9x9 HUD icons drawn pixel by pixel, so they can take any color (Stacked Stat Bars'
// extra layers and the toughness bar). Mask key:
//
//     O	= outline (a darker shade of the color)
//     F	= fill (the color)
//     H	= highlight (a lighter shade)
//     S	= shadow (a slightly darker shade)
//     .	= nothing
public final class PixelIcons {
	public static final int ICON_SIZE = 9;
	private static final float OUTLINE_SHADE = 0.45F;
	private static final float SHADOW_SHADE = 0.7F;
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
		".OOOOOOO.",
		"OHHHFFFFO",
		"OHFFFFFSO",
		"OHFFFFFSO",
		"OFFFFFFSO",
		".OFFFFSO.",
		"..OFFSO..",
		"...OSO...",
		"....O...."
	};

	// Vanilla's armor bar colors, so new icons can sit next to it
	public static final Palette ARMOR_PALETTE = new Palette(0xFF000000, 0xFFB8B9C4, 0xFFE6E7F2, 0xFF696A70);
	public static final Palette EMPTY_ARMOR_PALETTE = new Palette(0xFF000000, 0xFF3D3D3D, 0xFF3D3D3D, 0xFF3D3D3D);


	private PixelIcons() {
	}


	public static void drawIcon(GuiGraphicsExtractor graphics, String[] mask, int x, int y, int color, boolean isHalf) {

		drawIcon(graphics, mask, x, y, Palette.of(color), isHalf);
	}


	public static void drawIcon(GuiGraphicsExtractor graphics, String[] mask, int x, int y, Palette palette, boolean isHalf) {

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
					case 'O' -> palette.outline();
					case 'F' -> palette.fill();
					case 'H' -> palette.highlight();
					case 'S' -> palette.shadow();
					default -> 0;
				};
				if (pixelColor != 0) {
					graphics.fill(x + runStart, y + row, x + runEnd, y + row + 1, pixelColor);
				}
				runStart = runEnd;
			}
		}
	}



	public record Palette(int outline, int fill, int highlight, int shadow) {

		// Shades of one color
		static Palette of(int color) {

			return new Palette(darken(color, OUTLINE_SHADE), color, ARGB.srgbLerp(HIGHLIGHT_MIX, color, WHITE), darken(color, SHADOW_SHADE));
		}


		private static int darken(int color, float shade) {

			return ARGB.color(ARGB.alpha(color), (int) (ARGB.red(color) * shade), (int) (ARGB.green(color) * shade), (int) (ARGB.blue(color) * shade));
		}
	}
}
