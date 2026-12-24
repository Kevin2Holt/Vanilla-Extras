package com.kevin2holt.vanillaextras.client.guifixes;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

// The icons of every Stacked Stat Bars layer. Hearts and chestplates are the loaded textures in
// other colors, so they keep the shape a resource pack gives them; the shield is our own.
//
// The layers of each bar go through its colors, then through them again with a gold outline. After
// that, both repeat with a small dot in the middle, whose color changes with each repeat.
public final class StatIcons {
	private static final int BLACK = 0xFF000000;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int ORANGE = 0xFFFF8C1A;
	private static final int YELLOW = 0xFFF5E033;
	private static final int GREEN = 0xFF4CD964;
	private static final int CYAN = 0xFF33CCE6;
	private static final int BLUE = 0xFF4D7CFF;
	private static final int PURPLE = 0xFFB05CFF;
	private static final int PINK = 0xFFFF66CC;

	private static final int OUTLINE_COLOR = 0xFFFFC421;
	private static final int DEEP_OUTLINE_COLOR = 0xFFC98A00;// for yellow and gold icons, where the other blends in
	private static final int[] DOT_COLORS = {0xFFFF2020, ORANGE, YELLOW, GREEN, CYAN, BLUE, PURPLE, PINK};
	private static final int NO_DOT = -1;
	private static final int ROWS_PER_DOT = 2;// plain, then outlined

	private static final int HALF_ICON_COLUMNS = 5;
	private static final int HALF_LINE_COLUMN = 4;// the black line down the middle of vanilla's half armor

	// The first color of each is the texture itself, which these recolor for the layers after it
	private static final int[] HEART_COLORS = {0xFFFF1313, ORANGE, YELLOW, GREEN, CYAN, BLUE, PURPLE, PINK, 0xFFF0F0F0};
	private static final float ABSORPTION_PALENESS = 0.5F;
	private static final int GOLD_HEART_COLOR = 0xFFD4AF37;
	private static final int[] ABSORPTION_COLORS = {
		GOLD_HEART_COLOR, makePale(ORANGE), makePale(YELLOW), makePale(GREEN), makePale(CYAN), makePale(BLUE), makePale(PURPLE), makePale(PINK)
	};

	private static final Tones IRON = new Tones(0xFFB8B9C4, 0xFFE6E7F2, 0xFF696A70);
	private static final Tones EMPTY = new Tones(0xFF3D3D3D, 0xFF3D3D3D, 0xFF3D3D3D);
	private static final Tones[] ARMOR_TONES = {
		IRON,
		new Tones(0xFF4AEDD9, 0xFFD5FFF6, 0xFF1AAAA7),// diamond
		new Tones(0xFF54494F, 0xFF8B7C88, 0xFF2B2224),// netherite
		Tones.of(0xFFFF3030), Tones.of(ORANGE), Tones.of(YELLOW), Tones.of(GREEN), Tones.of(CYAN), Tones.of(BLUE), Tones.of(PURPLE), Tones.of(PINK)
	};

	private static final Identifier ARMOR_FULL_SPRITE = Identifier.withDefaultNamespace("hud/armor_full");
	private static final Identifier ARMOR_HALF_SPRITE = Identifier.withDefaultNamespace("hud/armor_half");

	// O = outline, F = fill, H = highlight, S = shadow
	private static final String[] SHIELD = {
		".OOOOOOO.",
		"OHHHFFFFO",
		"OHFFFFFSO",
		"OHFFFFFSO",
		"OFFFFFFSO",
		".OFFFFSO.",
		".OFFFFSO.",
		"..OFFSO..",
		"...OOO..."
	};

	// Vanilla's heart colors, with the hardcore eyes, and how the poison and wither ones are remade
	private static final int HEART_FILL = 0xFFFF1313;
	private static final int HEART_SHINE = 0xFFFFC8C8;
	private static final int HEART_SHADOW = 0xFFBB1313;
	private static final int HEART_EYES = 0xFF600707;
	private static final int POISON_FILL = 0xFF8B8712;
	private static final int POISON_SPOTS = 0xFF947818;
	private static final int POISON_SHINE = 0xFFAC7BA2;
	private static final int POISON_SHADOW = 0xFF685308;
	private static final int POISON_EYES = 0xFF605753;
	private static final int POISON_TINT = 0xFF6B7316;
	private static final int WITHER_SHINE = 0xFFCBCBCB;
	private static final int WITHER_SHINE_GRAY = 0xFF969696;
	private static final int WITHER_COLORED_MIN_SPREAD = 8;// between a pixel's channels; less than this is gray
	private static final float WITHER_BRIGHTEST = 0.2314F;// the brightest colored pixel

	private static final Map<IconKey, PixelIcon> ICONS = new HashMap<>();
	private static SpriteContents cachedPackSprite;// replaced when resource packs reload


	private StatIcons() {
	}


	public enum HeartState {
		NORMAL(""),
		POISONED("poisoned_"),
		WITHERED("withered_"),
		FROZEN("frozen_");

		private final String spritePrefix;


		HeartState(String spritePrefix) {

			this.spritePrefix = spritePrefix;
		}
	}


	public static Identifier getHeartContainerSprite(boolean isHardcore) {

		return Identifier.withDefaultNamespace("hud/heart/container" + (isHardcore ? "_hardcore" : ""));
	}


	// A heart with its container. A half one leaves its right side clear.
	public static PixelIcon getHeart(int layer, HeartState state, boolean isHardcore, boolean isHalf) {

		return getIcon("heart " + state + isHardcore, layer, isHalf, () -> {
			PixelIcon heart = PixelIcon.ofSprite(getHeartSprite(state.spritePrefix, isHardcore));
			int color = layer % HEART_COLORS.length;
			PixelIcon recolored = color == 0 ? heart : recolorHeart(heart, HEART_COLORS[color], state);
			return finish(putInContainer(recolored, isHardcore), layer, HEART_COLORS.length, HEART_COLORS[color] == YELLOW, isHalf);
		});
	}


	// Absorption only has a wither version, like in vanilla
	public static PixelIcon getAbsorptionHeart(int layer, boolean isWithered, boolean isHardcore, boolean isHalf) {

		return getIcon("absorption " + isWithered + isHardcore, layer, isHalf, () -> {
			int color = layer % ABSORPTION_COLORS.length;
			HeartState state = isWithered ? HeartState.WITHERED : HeartState.NORMAL;
			boolean isVanillaGold = color == 0 && !isWithered;
			PixelIcon heart = isVanillaGold
				? PixelIcon.ofSprite(getHeartSprite("absorbing_", isHardcore))
				: recolorHeart(PixelIcon.ofSprite(getHeartSprite(state.spritePrefix, isHardcore)), ABSORPTION_COLORS[color], state);
			boolean isYellowish = color == 0 || ABSORPTION_COLORS[color] == makePale(YELLOW);
			return finish(putInContainer(heart, isHardcore), layer, ABSORPTION_COLORS.length, isYellowish, isHalf);
		});
	}


	// A half first layer has the empty icon behind its right side; the other layers have the one below
	public static PixelIcon getArmor(int layer, boolean isHalf) {

		return getIcon("armor", layer, isHalf, () -> {
			if (layer == 0) {
				return PixelIcon.ofSprite(isHalf ? ARMOR_HALF_SPRITE : ARMOR_FULL_SPRITE);
			}
			Tones tones = ARMOR_TONES[layer % ARMOR_TONES.length];
			PixelIcon armor = PixelIcon.ofSprite(ARMOR_FULL_SPRITE).recolor(mapColors(Map.of(
				BLACK, BLACK, IRON.fill(), tones.fill(), IRON.highlight(), tones.highlight(), IRON.shadow(), tones.shadow())));
			return finishArmor(armor, layer, isHalf);
		});
	}


	public static PixelIcon getToughness(int layer, boolean isHalf) {

		return getIcon("toughness", layer, isHalf, () -> {
			PixelIcon shield = finishArmor(makeShield(ARMOR_TONES[layer % ARMOR_TONES.length]), layer, isHalf);
			return layer == 0 && isHalf ? shield.over(makeShield(EMPTY)) : shield;
		});
	}



	private static PixelIcon getIcon(String name, int layer, boolean isHalf, Supplier<PixelIcon> maker) {

		SpriteContents packSprite = PixelIcon.findSprite(ARMOR_FULL_SPRITE);
		if (packSprite != cachedPackSprite) {
			cachedPackSprite = packSprite;
			ICONS.clear();
		}

		return ICONS.computeIfAbsent(new IconKey(name, layer, isHalf), key -> maker.get());
	}


	private static Identifier getHeartSprite(String prefix, boolean isHardcore) {

		return Identifier.withDefaultNamespace("hud/heart/" + prefix + (isHardcore ? "hardcore_" : "") + "full");
	}


	private static PixelIcon putInContainer(PixelIcon heart, boolean isHardcore) {

		return heart.over(PixelIcon.ofSprite(getHeartContainerSprite(isHardcore)));
	}


	private static PixelIcon makeShield(Tones tones) {

		return PixelIcon.ofMask(SHIELD, key -> switch (key) {
			case 'O' -> BLACK;
			case 'F' -> tones.fill();
			case 'H' -> tones.highlight();
			case 'S' -> tones.shadow();
			default -> 0;
		});
	}


	private static PixelIcon finishArmor(PixelIcon icon, int layer, boolean isHalf) {

		PixelIcon lined = isHalf ? icon.withColumn(HALF_LINE_COLUMN, BLACK) : icon;
		return finish(lined, layer, ARMOR_TONES.length, ARMOR_TONES[layer % ARMOR_TONES.length].fill() == YELLOW, isHalf);
	}


	// Adds the outline and dot that tell repeats of the same color apart
	private static PixelIcon finish(PixelIcon icon, int layer, int colorCount, boolean isYellowish, boolean isHalf) {

		int row = layer / colorCount;
		boolean isOutlined = row % ROWS_PER_DOT == 1;
		int dot = row / ROWS_PER_DOT + NO_DOT;

		PixelIcon finished = icon;
		if (isOutlined) {
			finished = finished.withOutline(isYellowish ? DEEP_OUTLINE_COLOR : OUTLINE_COLOR);
		}
		if (dot != NO_DOT) {
			finished = finished.withDot(DOT_COLORS[dot % DOT_COLORS.length]);
		}

		return isHalf ? finished.keepLeft(HALF_ICON_COLUMNS) : finished;
	}


	private static PixelIcon recolorHeart(PixelIcon heart, int color, HeartState state) {

		return switch (state) {
			case NORMAL -> heart.recolor(mapColors(Map.of(
				HEART_FILL, color,
				HEART_SHINE, mix(color, WHITE, 0.78F),
				HEART_SHADOW, darken(color, 0.73F),
				HEART_EYES, darken(color, 0.38F))));
			case POISONED -> {
				int dingyColor = mix(color, POISON_TINT, 0.4F);
				yield heart.recolor(mapColors(Map.of(
					POISON_FILL, dingyColor,
					POISON_SPOTS, mix(darken(dingyColor, 0.9F), POISON_SPOTS, 0.25F),
					POISON_SHINE, mix(dingyColor, WHITE, 0.4F),
					POISON_SHADOW, darken(dingyColor, 0.62F),
					POISON_EYES, mix(darken(dingyColor, 0.5F), POISON_EYES, 0.5F))));
			}
			case WITHERED -> heart.recolor(pixel -> witherPixel(pixel, color));
			case FROZEN -> heart;
		};
	}


	private static int witherPixel(int pixel, int color) {

		if (pixel == WITHER_SHINE) {
			return mix(mix(color, WHITE, 0.6F), WITHER_SHINE_GRAY, 0.45F);
		}

		int brightest = Math.max(ARGB.red(pixel), Math.max(ARGB.green(pixel), ARGB.blue(pixel)));
		int darkest = Math.min(ARGB.red(pixel), Math.min(ARGB.green(pixel), ARGB.blue(pixel)));
		if (brightest - darkest > WITHER_COLORED_MIN_SPREAD) {
			return darken(color, 0.46F * brightest / 255 / WITHER_BRIGHTEST);
		}

		return mix(darken(color, 0.27F), pixel, 0.45F);
	}


	// Swaps vanilla's colors for new ones. Other colors, from a resource pack, go by the closest.
	private static IntUnaryOperator mapColors(Map<Integer, Integer> newColors) {

		return pixel -> {
			int closest = newColors.keySet().stream()
				.min(java.util.Comparator.comparingInt(color -> getColorDistance(color, pixel)))
				.orElseThrow();
			return ARGB.color(ARGB.alpha(pixel), newColors.get(closest));
		};
	}


	private static int getColorDistance(int color, int otherColor) {

		int red = ARGB.red(color) - ARGB.red(otherColor);
		int green = ARGB.green(color) - ARGB.green(otherColor);
		int blue = ARGB.blue(color) - ARGB.blue(otherColor);
		return red * red + green * green + blue * blue;
	}


	private static int makePale(int color) {

		return mix(color, WHITE, ABSORPTION_PALENESS);
	}


	private static int mix(int color, int otherColor, float amount) {

		return ARGB.color(
			mixChannel(ARGB.red(color), ARGB.red(otherColor), amount),
			mixChannel(ARGB.green(color), ARGB.green(otherColor), amount),
			mixChannel(ARGB.blue(color), ARGB.blue(otherColor), amount));
	}


	private static int mixChannel(int channel, int otherChannel, float amount) {

		return Math.round(channel + (otherChannel - channel) * amount);
	}


	private static int darken(int color, float brightness) {

		return ARGB.color(
			Math.min(255, Math.round(ARGB.red(color) * brightness)),
			Math.min(255, Math.round(ARGB.green(color) * brightness)),
			Math.min(255, Math.round(ARGB.blue(color) * brightness)));
	}



	private record IconKey(String name, int layer, boolean isHalf) {
	}



	private record Tones(int fill, int highlight, int shadow) {

		static Tones of(int color) {

			return new Tones(color, mix(color, WHITE, 0.6F), darken(color, 0.58F));
		}
	}
}
