package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.client.mixin.SpriteContentsAccessor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

// A small square HUD icon held as pixels, so it can be recolored and decorated. It's always drawn
// 9x9, but can hold more pixels than that when a resource pack's icons do. Every change returns a
// new icon.
public final class PixelIcon {
	public static final int ICON_SIZE = 9;
	private static final int CLEAR = 0;
	private static final int DOT_RING_COLOR = 0xFF000000;
	private static final int DOT_CENTER = 4;
	private static final int DOT_RING_DISTANCE = 2;

	private final int size;
	private final int[] pixels;// ARGB, row by row
	private List<PixelRun> runs;// same-colored pixels side by side, found on the first draw


	private PixelIcon(int size, int[] pixels) {

		this.size = size;
		this.pixels = pixels;
	}


	public static SpriteContents findSprite(Identifier spriteId) {

		return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(spriteId).contents();
	}


	// The loaded texture, whichever resource pack it comes from
	public static PixelIcon ofSprite(Identifier spriteId) {

		SpriteContents contents = findSprite(spriteId);
		NativeImage image = ((SpriteContentsAccessor) contents).vanillaExtras$getOriginalImage();
		int size = Math.max(ICON_SIZE, contents.width());

		return create(size, (x, y) -> image.getPixel(x * contents.width() / size, y * contents.height() / size));
	}


	// colorByKey: the color for each character of the mask
	public static PixelIcon ofMask(String[] mask, IntUnaryOperator colorByKey) {

		return create(ICON_SIZE, (x, y) -> colorByKey.applyAsInt(mask[y].charAt(x)));
	}


	public PixelIcon recolor(IntUnaryOperator newColor) {

		return create(this.size, (x, y) -> isClear(x, y) ? CLEAR : newColor.applyAsInt(this.getPixel(x, y)));
	}


	public PixelIcon over(PixelIcon below) {

		int commonSize = Math.max(this.size, below.size);
		return create(commonSize, (x, y) -> {
			int top = this.getPixel(x * this.size / commonSize, y * this.size / commonSize);
			int bottom = below.getPixel(x * below.size / commonSize, y * below.size / commonSize);
			return ARGB.alpha(bottom) == 0 ? top : ARGB.alphaBlend(bottom, top);
		});
	}


	// Everything on the icon's edge, one icon pixel thick
	public PixelIcon withOutline(int color) {

		return create(this.size, (x, y) -> this.isEdge(x, y) ? color : this.getPixel(x, y));
	}


	// A 5-pixel plus in the middle, with a black ring so it shows on any color
	public PixelIcon withDot(int color) {

		return create(this.size, (x, y) -> {
			int distance = Math.abs(this.toIconPixel(x) - DOT_CENTER) + Math.abs(this.toIconPixel(y) - DOT_CENTER);
			if (this.isClear(x, y) || distance > DOT_RING_DISTANCE) {
				return this.getPixel(x, y);
			}
			return distance == DOT_RING_DISTANCE ? DOT_RING_COLOR : color;
		});
	}


	// One solid column, where the icon isn't clear
	public PixelIcon withColumn(int iconColumn, int color) {

		return create(this.size, (x, y) -> !this.isClear(x, y) && this.toIconPixel(x) == iconColumn ? color : this.getPixel(x, y));
	}


	public PixelIcon keepLeft(int iconColumns) {

		return create(this.size, (x, y) -> this.toIconPixel(x) < iconColumns ? this.getPixel(x, y) : CLEAR);
	}


	public void draw(GuiGraphicsExtractor graphics, int x, int y) {

		if (this.runs == null) {
			this.runs = this.findRuns();
		}

		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale((float) ICON_SIZE / this.size, (float) ICON_SIZE / this.size);
		for (PixelRun run : this.runs) {
			graphics.fill(run.start(), run.row(), run.end(), run.row() + 1, run.color());
		}
		graphics.pose().popMatrix();
	}



	private interface PixelReader {

		int getColor(int x, int y);
	}


	private static PixelIcon create(int size, PixelReader reader) {

		int[] pixels = new int[size * size];
		for (int index = 0; index < pixels.length; index++) {
			pixels[index] = reader.getColor(index % size, index / size);
		}

		return new PixelIcon(size, pixels);
	}


	private int getPixel(int x, int y) {

		return this.pixels[y * this.size + x];
	}


	private int toIconPixel(int position) {

		return position * ICON_SIZE / this.size;
	}


	private boolean isClear(int x, int y) {

		return x < 0 || y < 0 || x >= this.size || y >= this.size || ARGB.alpha(this.getPixel(x, y)) == 0;
	}


	private boolean isEdge(int x, int y) {

		if (this.isClear(x, y)) {
			return false;
		}

		for (int distance = 1; distance <= this.size / ICON_SIZE; distance++) {
			if (this.isClear(x - distance, y) || this.isClear(x + distance, y) || this.isClear(x, y - distance) || this.isClear(x, y + distance)) {
				return true;
			}
		}

		return false;
	}


	private List<PixelRun> findRuns() {

		List<PixelRun> found = new ArrayList<>();
		for (int row = 0; row < this.size; row++) {
			int start = 0;
			while (start < this.size) {
				int color = this.getPixel(start, row);
				int end = start + 1;
				while (end < this.size && this.getPixel(end, row) == color) {
					end++;
				}
				if (ARGB.alpha(color) != 0) {
					found.add(new PixelRun(row, start, end, color));
				}
				start = end;
			}
		}

		return found;
	}



	private record PixelRun(int row, int start, int end, int color) {
	}
}
