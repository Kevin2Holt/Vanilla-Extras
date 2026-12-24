package com.kevin2holt.vanillaextras.client.sound;

import com.kevin2holt.vanillaextras.client.settings.SettingsWidgets;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// The Sound Muffler screen: a volume slider and play button for every recently heard or
// already muffled sound, then the anchors
public class SoundMufflerScreen extends OptionsSubScreen {
	private static final Component TITLE = Component.literal("Sound Muffler");
	private static final Component PLAY_LABEL = Component.literal("Play");
	private static final float PREVIEW_VOLUME = 0.5F;
	private static final int ANCHOR_RADIUS_MIN = 2;
	private static final int ANCHOR_RADIUS_MAX = 64;


	public SoundMufflerScreen(Screen parentScreen) {

		super(parentScreen, Minecraft.getInstance().options, TITLE);
	}


	@Override
	protected void addOptions() {

		SoundMufflerData.SavedData data = SoundMufflerData.get();
		List<Identifier> recentSounds = SoundMuffler.getRecentSounds();

		this.list.addHeader(Component.literal("Recent sounds, newest first"));
		if (recentSounds.isEmpty()) {
			this.list.addHeader(Component.literal("Nothing heard yet").withStyle(ChatFormatting.GRAY));
		}
		for (Identifier soundId : recentSounds) {
			this.addSoundRow(data, soundId);
		}

		List<Identifier> otherMuffled = new ArrayList<>();
		for (String soundText : data.soundVolumes.keySet()) {
			Identifier soundId = Identifier.tryParse(soundText);
			if (soundId != null && !recentSounds.contains(soundId)) {
				otherMuffled.add(soundId);
			}
		}
		if (!otherMuffled.isEmpty()) {
			this.list.addHeader(Component.literal("Other muffled sounds"));
			for (Identifier soundId : otherMuffled) {
				this.addSoundRow(data, soundId);
			}
		}

		this.addAnchorRows(data);
	}



	private void addSoundRow(SoundMufflerData.SavedData data, Identifier soundId) {

		String key = soundId.toString();
		int currentVolume = data.soundVolumes.getOrDefault(key, SoundMufflerData.FULL_VOLUME);

		AbstractWidget slider = SettingsWidgets.createSlider(
			SettingsWidgets.HALF_WIDTH, 0, SoundMufflerData.FULL_VOLUME, currentVolume,
			volume -> {
				if (volume >= SoundMufflerData.FULL_VOLUME) {
					data.soundVolumes.remove(key);
				} else {
					data.soundVolumes.put(key, volume);
				}
				SoundMufflerData.save();
			},
			Component.literal(getShortName(soundId)),
			volume -> Component.literal(volume == 0 ? "Off" : volume + "%"),
			Component.literal(key)
		);

		Button playButton = Button.builder(PLAY_LABEL, clicked -> playPreview(soundId)).width(SettingsWidgets.HALF_WIDTH).build();
		this.list.addSmall(slider, playButton);
	}


	private void addAnchorRows(SoundMufflerData.SavedData data) {

		this.list.addHeader(Component.literal("Anchors (turn down every sound nearby)"));

		for (int index = 0; index < data.anchors.size(); index++) {
			SoundMufflerData.Anchor anchor = data.anchors.get(index);
			int anchorIndex = index;

			this.list.addHeader(Component.literal(anchor.name + String.format(Locale.ROOT, " at %d, %d, %d (%s)",
				(int) Math.floor(anchor.x), (int) Math.floor(anchor.y), (int) Math.floor(anchor.z), anchor.dimension)).withStyle(ChatFormatting.GRAY));

			AbstractWidget volumeSlider = SettingsWidgets.createSlider(SettingsWidgets.HALF_WIDTH, 0, SoundMufflerData.FULL_VOLUME, anchor.volume,
				volume -> {
					anchor.volume = volume;
					SoundMufflerData.save();
				},
				Component.literal("Volume"), volume -> Component.literal(volume + "%"), null);
			AbstractWidget radiusSlider = SettingsWidgets.createSlider(SettingsWidgets.HALF_WIDTH, ANCHOR_RADIUS_MIN, ANCHOR_RADIUS_MAX, anchor.radius,
				radius -> {
					anchor.radius = radius;
					SoundMufflerData.save();
				},
				Component.literal("Radius"), radius -> Component.literal(radius + " blocks"), null);
			this.list.addSmall(volumeSlider, radiusSlider);

			Button moveButton = Button.builder(Component.literal("Move here"), clicked -> {
				if (this.setToPlayerPosition(anchor)) {
					SoundMufflerData.save();
					this.rebuildWidgets();
				}
			}).width(SettingsWidgets.HALF_WIDTH).build();
			Button removeButton = Button.builder(Component.literal("Remove"), clicked -> {
				data.anchors.remove(anchorIndex);
				SoundMufflerData.save();
				this.rebuildWidgets();
			}).width(SettingsWidgets.HALF_WIDTH).build();
			this.list.addSmall(moveButton, removeButton);
		}

		boolean canAdd = data.anchors.size() < SoundMufflerData.MAX_ANCHORS && this.minecraft.player != null;
		Button addButton = Button.builder(Component.literal("Add anchor where you stand"), clicked -> {
			SoundMufflerData.Anchor anchor = new SoundMufflerData.Anchor();
			anchor.name = "Anchor " + (data.anchors.size() + 1);
			anchor.volume = SoundMuffler.DEFAULT_VOLUME.get();
			if (this.setToPlayerPosition(anchor)) {
				data.anchors.add(anchor);
				SoundMufflerData.save();
				this.rebuildWidgets();
			}
		}).width(SettingsWidgets.FULL_WIDTH).build();
		addButton.active = canAdd;
		this.list.addBig(addButton);
	}


	private boolean setToPlayerPosition(SoundMufflerData.Anchor anchor) {

		if (this.minecraft.player == null || this.minecraft.level == null) {
			return false;
		}

		Vec3 position = this.minecraft.player.position();
		anchor.x = position.x;
		anchor.y = position.y;
		anchor.z = position.z;
		anchor.dimension = this.minecraft.level.dimension().identifier().toString();
		return true;
	}


	// "minecraft:entity.zombie.ambient" -> "zombie.ambient", so it fits on a half-width slider
	private static String getShortName(Identifier soundId) {

		String path = soundId.getPath();
		int firstDot = path.indexOf('.');
		return firstDot > 0 && firstDot < path.length() - 1 ? path.substring(firstDot + 1) : path;
	}


	private static void playPreview(Identifier soundId) {

		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(SoundEvent.createVariableRangeEvent(soundId)), 1.0F, PREVIEW_VOLUME));
	}
}
