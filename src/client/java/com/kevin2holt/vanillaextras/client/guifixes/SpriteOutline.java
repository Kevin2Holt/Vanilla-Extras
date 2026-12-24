package com.kevin2holt.vanillaextras.client.guifixes;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

// Traces the edge of a 9x9 HUD icon in a solid color. The shape comes from the loaded texture, so
// the outline follows whatever icon the current resource pack uses.
public final class SpriteOutline {
	private static final int FIRST_FRAME = 0;

	private final Identifier spriteId;
	private SpriteContents tracedContents;// what `runs` was made from; replaced when packs reload
	private List<PixelRun> runs = List.of();


	public SpriteOutline(Identifier spriteId) {

		this.spriteId = spriteId;
	}


	// firstColumn: icon columns (0 to 8) left of this are skipped, for half icons
	public void draw(GuiGraphicsExtractor graphics, int x, int y, int firstColumn, int color) {

		SpriteContents contents = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI).getSprite(this.spriteId).contents();
		if (contents != this.tracedContents) {
			this.tracedContents = contents;
			this.runs = traceEdge(contents);
		}

		int firstPixel = firstColumn * contents.width() / PixelIcons.ICON_SIZE;
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale((float) PixelIcons.ICON_SIZE / contents.width(), (float) PixelIcons.ICON_SIZE / contents.height());
		for (PixelRun run : this.runs) {
			int start = Math.max(run.start(), firstPixel);
			if (start < run.end()) {
				graphics.fill(start, run.row(), run.end(), run.row() + 1, color);
			}
		}
		graphics.pose().popMatrix();
	}



	private static List<PixelRun> traceEdge(SpriteContents contents) {

		// One icon pixel thick, whatever the pack's resolution
		int thickness = Math.max(1, contents.width() / PixelIcons.ICON_SIZE);

		List<PixelRun> runs = new ArrayList<>();
		for (int row = 0; row < contents.height(); row++) {
			int runStart = -1;
			for (int column = 0; column <= contents.width(); column++) {
				boolean isEdge = column < contents.width() && isEdge(contents, column, row, thickness);
				if (isEdge && runStart < 0) {
					runStart = column;
				} else if (!isEdge && runStart >= 0) {
					runs.add(new PixelRun(row, runStart, column));
					runStart = -1;
				}
			}
		}

		return runs;
	}


	private static boolean isEdge(SpriteContents contents, int x, int y, int thickness) {

		if (isClear(contents, x, y)) {
			return false;
		}

		for (int distance = 1; distance <= thickness; distance++) {
			if (isClear(contents, x - distance, y) || isClear(contents, x + distance, y) || isClear(contents, x, y - distance) || isClear(contents, x, y + distance)) {
				return true;
			}
		}

		return false;
	}


	private static boolean isClear(SpriteContents contents, int x, int y) {

		return x < 0 || y < 0 || x >= contents.width() || y >= contents.height() || contents.isTransparent(FIRST_FRAME, x, y);
	}



	private record PixelRun(int row, int start, int end) {
	}
}
