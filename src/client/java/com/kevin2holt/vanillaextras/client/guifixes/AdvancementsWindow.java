package com.kevin2holt.vanillaextras.client.guifixes;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.feature.GuiFixes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

// Improved Advancements Screen: the advancements window's size, which the advancement screen
// mixins use in place of vanilla's fixed 252x140. With the fix on, the window grows to fill
// the screen (leaving room for the title, Done button, and tabs); the frame is drawn in
// stretched-by-tiling pieces of vanilla's window texture.
public final class AdvancementsWindow {
	public static final int VANILLA_WIDTH = 252;
	public static final int VANILLA_HEIGHT = 140;
	private static final int INSIDE_MARGIN_X = 18;
	private static final int INSIDE_MARGIN_Y = 27;
	private static final int TILE_SIZE = 16;

	private static final int HEADER_AND_FOOTER_HEIGHT = 33;
	private static final int TAB_ROOM = 28;
	private static final int SIDE_ROOM = 32;

	private static final Identifier WINDOW_TEXTURE = Identifier.withDefaultNamespace("textures/gui/advancements/window.png");
	private static final int TEXTURE_SIZE = 256;
	private static final int FRAME_LEFT = 16;
	private static final int FRAME_RIGHT = 16;
	private static final int FRAME_TOP = 24;
	private static final int FRAME_BOTTOM = 16;

	private static int windowWidth = VANILLA_WIDTH;
	private static int windowHeight = VANILLA_HEIGHT;


	private AdvancementsWindow() {
	}


	public static void update(int screenWidth, int screenHeight) {

		if (!FeatureGate.isActive(GuiFixes.IMPROVED_ADVANCEMENTS)) {
			windowWidth = VANILLA_WIDTH;
			windowHeight = VANILLA_HEIGHT;
			return;
		}

		windowWidth = Math.max(VANILLA_WIDTH, screenWidth - SIDE_ROOM * 2);
		windowHeight = Math.max(VANILLA_HEIGHT, screenHeight - (HEADER_AND_FOOTER_HEIGHT + TAB_ROOM) * 2);
	}


	public static int getWidth() {

		return windowWidth;
	}


	public static int getHeight() {

		return windowHeight;
	}


	public static int getInsideWidth() {

		return windowWidth - INSIDE_MARGIN_X;
	}


	public static int getInsideHeight() {

		return windowHeight - INSIDE_MARGIN_Y;
	}


	// Background tiles needed across / down the inside (vanilla loops to 15 and 8)
	public static int getTileColumns() {

		return getInsideWidth() / TILE_SIZE + 1;
	}


	public static int getTileRows() {

		return getInsideHeight() / TILE_SIZE + 1;
	}


	public static boolean isResized() {

		return windowWidth != VANILLA_WIDTH || windowHeight != VANILLA_HEIGHT;
	}


	public static void drawFrame(GuiGraphicsExtractor graphics, int x, int y) {

		int middleSourceWidth = VANILLA_WIDTH - FRAME_LEFT - FRAME_RIGHT;
		int middleSourceHeight = VANILLA_HEIGHT - FRAME_TOP - FRAME_BOTTOM;
		int rightX = x + windowWidth - FRAME_RIGHT;
		int bottomY = y + windowHeight - FRAME_BOTTOM;
		int rightU = VANILLA_WIDTH - FRAME_RIGHT;
		int bottomV = VANILLA_HEIGHT - FRAME_BOTTOM;

		drawPiece(graphics, x, y, 0, 0, FRAME_LEFT, FRAME_TOP);
		drawPiece(graphics, rightX, y, rightU, 0, FRAME_RIGHT, FRAME_TOP);
		drawPiece(graphics, x, bottomY, 0, bottomV, FRAME_LEFT, FRAME_BOTTOM);
		drawPiece(graphics, rightX, bottomY, rightU, bottomV, FRAME_RIGHT, FRAME_BOTTOM);

		for (int offsetX = FRAME_LEFT; offsetX < windowWidth - FRAME_RIGHT; offsetX += middleSourceWidth) {
			int pieceWidth = Math.min(middleSourceWidth, windowWidth - FRAME_RIGHT - offsetX);
			drawPiece(graphics, x + offsetX, y, FRAME_LEFT, 0, pieceWidth, FRAME_TOP);
			drawPiece(graphics, x + offsetX, bottomY, FRAME_LEFT, bottomV, pieceWidth, FRAME_BOTTOM);
		}

		for (int offsetY = FRAME_TOP; offsetY < windowHeight - FRAME_BOTTOM; offsetY += middleSourceHeight) {
			int pieceHeight = Math.min(middleSourceHeight, windowHeight - FRAME_BOTTOM - offsetY);
			drawPiece(graphics, x, y + offsetY, 0, FRAME_TOP, FRAME_LEFT, pieceHeight);
			drawPiece(graphics, rightX, y + offsetY, rightU, FRAME_TOP, FRAME_RIGHT, pieceHeight);
		}
	}



	private static void drawPiece(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {

		graphics.blit(RenderPipelines.GUI_TEXTURED, WINDOW_TEXTURE, x, y, u, v, width, height, TEXTURE_SIZE, TEXTURE_SIZE);
	}
}
