package com.kevin2holt.vanillaextras.client.sound;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.kevin2holt.vanillaextras.VanillaExtras;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Sound Muffler's saved choices, kept in their own file (config/vanilla-extras-sound-muffler.json)
// since they are a growing list rather than fixed options:
//
//     soundVolumes	= sound ID -> volume percent (0 mutes it); sounds not listed play at 100%
//     anchors			= up to MAX_ANCHORS spots that turn down every sound within their radius
public final class SoundMufflerData {
	public static final int MAX_ANCHORS = 10;
	public static final int FULL_VOLUME = 100;

	private static final Path FILE_PATH = FabricLoader.getInstance().getConfigDir().resolve(VanillaExtras.MOD_ID + "-sound-muffler.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static SavedData data;


	private SoundMufflerData() {
	}


	public static synchronized SavedData get() {

		if (data == null) {
			data = load();
		}

		return data;
	}


	public static synchronized void save() {

		try {
			Files.createDirectories(FILE_PATH.getParent());
			Files.writeString(FILE_PATH, GSON.toJson(get()), StandardCharsets.UTF_8);
		} catch (IOException exception) {
			VanillaExtras.LOGGER.error("Could not write {}", FILE_PATH, exception);
		}
	}



	private static SavedData load() {

		if (!Files.exists(FILE_PATH)) {
			return new SavedData();
		}

		try {
			SavedData loaded = GSON.fromJson(Files.readString(FILE_PATH, StandardCharsets.UTF_8), SavedData.class);
			if (loaded != null) {
				loaded.fillMissing();
				return loaded;
			}
		} catch (IOException | JsonParseException exception) {
			VanillaExtras.LOGGER.error("Could not read {}; starting with no muffled sounds", FILE_PATH, exception);
		}

		return new SavedData();
	}



	// Field names are the JSON keys
	public static final class SavedData {
		public Map<String, Integer> soundVolumes = new LinkedHashMap<>();
		public List<Anchor> anchors = new ArrayList<>();


		private void fillMissing() {

			if (this.soundVolumes == null) {
				this.soundVolumes = new LinkedHashMap<>();
			}
			if (this.anchors == null) {
				this.anchors = new ArrayList<>();
			}
			this.anchors.removeIf(anchor -> anchor == null || anchor.dimension == null);
		}
	}



	public static final class Anchor {
		public String name;
		public String dimension;
		public double x;
		public double y;
		public double z;
		public int radius = 16;
		public int volume = 30;
	}
}
