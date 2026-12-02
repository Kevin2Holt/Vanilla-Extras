package com.kevin2holt.vanillaextras.client.sound;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.keys.ModKeys;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.config.IntSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedSet;

// Turn individual sounds down or off, everywhere or only near chosen spots (anchors). Sounds
// heard recently are listed in the Sound Muffler screen with a volume slider and a play button.
// Opens from a key (unbound by default) or a small button on the inventory screen.
public final class SoundMuffler {
	private static final String FEATURE_KEY = ModFeatures.SOUND_MUFFLER.configKey();
	private static final int RECENT_LIMIT = 50;
	private static final int BUTTON_SIZE = 20;
	private static final int BUTTON_MARGIN = 4;

	// Button corner values
	public static final int CORNER_TOP_LEFT = 0;
	public static final int CORNER_TOP_RIGHT = 1;
	public static final int CORNER_BOTTOM_LEFT = 2;
	public static final int CORNER_BOTTOM_RIGHT = 3;

	public static final BooleanSetting SHOW_INVENTORY_BUTTON = new BooleanSetting(FEATURE_KEY, "showInventoryButton", true);
	public static final IntSetting BUTTON_CORNER = new IntSetting(FEATURE_KEY, "buttonCorner", CORNER_TOP_LEFT, CORNER_TOP_LEFT, CORNER_BOTTOM_RIGHT);
	public static final IntSetting DEFAULT_VOLUME = new IntSetting(FEATURE_KEY, "newAnchorVolume", 30, 0, 100);

	private static final SequencedSet<Identifier> RECENT_SOUNDS = new LinkedHashSet<>();


	private SoundMuffler() {
	}


	public static void register() {

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (ModKeys.OPEN_SOUND_MUFFLER.consumeClick()) {
				if (FeatureGate.isActive(ModFeatures.SOUND_MUFFLER) && client.gui.screen() == null) {
					client.gui.setScreen(new SoundMufflerScreen(null));
				}
			}
		});

		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof InventoryScreen && FeatureGate.isActive(ModFeatures.SOUND_MUFFLER) && SHOW_INVENTORY_BUTTON.get()) {
				Screens.getWidgets(screen).add(createInventoryButton(screen, width, height));
			}
		});

		SettingsMenu.registerPage(ModFeatures.SOUND_MUFFLER, page -> {
			page.addScreenButton(Component.literal("Open Sound Muffler"), SoundMufflerScreen::new, null);
			page.addSlider(DEFAULT_VOLUME, Component.literal("New anchor volume"), value -> Component.literal(value + "%"),
				Component.literal("How loud sounds near a newly added anchor are."));
			page.addToggle(SHOW_INVENTORY_BUTTON, Component.literal("Inventory button"));
			page.addChoice(BUTTON_CORNER, Component.literal("Button corner"),
				List.of(Component.literal("Top left"), Component.literal("Top right"), Component.literal("Bottom left"), Component.literal("Bottom right")),
				null);
		});
	}


	// Called for every sound that starts playing
	public static synchronized void onSoundPlayed(SoundInstance sound) {

		Identifier soundId = sound.getIdentifier();
		RECENT_SOUNDS.remove(soundId);
		RECENT_SOUNDS.addFirst(soundId);
		while (RECENT_SOUNDS.size() > RECENT_LIMIT) {
			RECENT_SOUNDS.removeLast();
		}
	}


	public static synchronized List<Identifier> getRecentSounds() {

		return new ArrayList<>(RECENT_SOUNDS);
	}


	// Multiplier for a sound's volume: its own setting times every anchor it is inside
	public static float getVolumeFactor(SoundInstance sound) {

		if (!FeatureGate.isActive(ModFeatures.SOUND_MUFFLER)) {
			return 1;
		}

		SoundMufflerData.SavedData data = SoundMufflerData.get();
		float factor = data.soundVolumes.getOrDefault(sound.getIdentifier().toString(), SoundMufflerData.FULL_VOLUME) / (float) SoundMufflerData.FULL_VOLUME;

		if (!data.anchors.isEmpty() && !sound.isRelative()) {
			factor *= getAnchorFactor(data, sound.getX(), sound.getY(), sound.getZ());
		}

		return factor;
	}



	private static float getAnchorFactor(SoundMufflerData.SavedData data, double x, double y, double z) {

		Minecraft client = Minecraft.getInstance();
		if (client.level == null) {
			return 1;
		}

		String dimension = client.level.dimension().identifier().toString();
		float factor = 1;
		for (SoundMufflerData.Anchor anchor : data.anchors) {
			if (!dimension.equals(anchor.dimension)) {
				continue;
			}

			double distanceSquared = (anchor.x - x) * (anchor.x - x) + (anchor.y - y) * (anchor.y - y) + (anchor.z - z) * (anchor.z - z);
			if (distanceSquared <= (double) anchor.radius * anchor.radius) {
				factor *= anchor.volume / (float) SoundMufflerData.FULL_VOLUME;
			}
		}

		return factor;
	}


	private static Button createInventoryButton(Screen screen, int width, int height) {

		int corner = BUTTON_CORNER.get();
		boolean isRight = corner == CORNER_TOP_RIGHT || corner == CORNER_BOTTOM_RIGHT;
		boolean isBottom = corner == CORNER_BOTTOM_LEFT || corner == CORNER_BOTTOM_RIGHT;
		int x = isRight ? width - BUTTON_SIZE - BUTTON_MARGIN : BUTTON_MARGIN;
		int y = isBottom ? height - BUTTON_SIZE - BUTTON_MARGIN : BUTTON_MARGIN;

		Button button = Button.builder(Component.literal("♪"), clicked -> Minecraft.getInstance().gui.setScreen(new SoundMufflerScreen(screen)))
			.bounds(x, y, BUTTON_SIZE, BUTTON_SIZE)
			.build();
		button.setTooltip(Tooltip.create(Component.literal("Sound Muffler")));
		return button;
	}
}
