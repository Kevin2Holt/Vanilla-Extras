package com.kevin2holt.vanillaextras.feature;

import java.util.List;

// Every feature in the mod; each one gets an on/off entry in config/vanilla-extras.json.
// Sub-features (the individual fixes inside an umbrella feature) live in their own classes:
// GuiFixes, QuickFixes, and the parts listed at the bottom of this file.
public final class ModFeatures {
	public static final Feature SATURATION_BEACON = Feature.builder("saturationBeacon", "Saturation Beacon").build();
	public static final Feature PICKAXE_TORCHES = Feature.builder("pickaxeTorches", "Pickaxe Torches").syncedToClient().build();
	public static final Feature AUTO_REFILL = Feature.builder("autoRefill", "Auto-Refill").serverRequired().build();
	public static final Feature AUTO_COLLECT = Feature.builder("autoCollect", "Auto-Collect").serverRequired().build();
	public static final Feature TOOL_SAVER = Feature.builder("toolSaver", "Tool Saver").syncedToClient().build();
	public static final Feature MOUSE_TWEAKS = Feature.builder("mouseTweaks", "Mouse Tweaks").anticheatRisky().build();
	public static final Feature GUI_FIXES = Feature.builder("guiFixes", "GUI Fixes").build();
	public static final Feature QUICK_FIXES = Feature.builder("quickFixes", "Quick Fixes").build();
	public static final Feature DATA_COMMAND_TOOLS = Feature.builder("dataCommandTools", "Data Command Tools").build();
	public static final Feature ACCURATE_BLOCK_PLACEMENT = Feature.builder("accurateBlockPlacement", "Accurate Block Placement").anticheatRisky().build();
	public static final Feature ACCOUNT_RE_LOGIN = Feature.builder("accountReLogin", "Account Re-Login").build();
	public static final Feature QUICK_CONTAINER_ACCESS = Feature.builder("quickShulkerAccess", "Quick Container Access").syncedToClient().build();
	public static final Feature SOUND_MUFFLER = Feature.builder("soundMuffler", "Sound Muffler").build();
	public static final Feature ALLOW_MENUS_IN_PORTALS = Feature.builder("allowMenusInPortals", "Allow Menus in Portals").anticheatRisky().build();
	public static final Feature ZOOM = Feature.builder("zoom", "Zoom").build();
	public static final Feature MOVE_IN_MENUS = Feature.builder("moveInMenus", "Move in Menus").anticheatRisky().build();
	public static final Feature AUTO_RUN = Feature.builder("autoRun", "Auto-Run").anticheatRisky().build();
	public static final Feature LARGER_PACKET_LIMIT = Feature.builder("largerPacketLimit", "Larger Packet Limit").restartRequired().build();

	public static final List<Feature> ALL_FEATURES = List.of(
		SATURATION_BEACON,
		PICKAXE_TORCHES,
		AUTO_REFILL,
		AUTO_COLLECT,
		TOOL_SAVER,
		MOUSE_TWEAKS,
		GUI_FIXES,
		QUICK_FIXES,
		DATA_COMMAND_TOOLS,
		ACCURATE_BLOCK_PLACEMENT,
		ACCOUNT_RE_LOGIN,
		QUICK_CONTAINER_ACCESS,
		SOUND_MUFFLER,
		ALLOW_MENUS_IN_PORTALS,
		ZOOM,
		MOVE_IN_MENUS,
		AUTO_RUN,
		LARGER_PACKET_LIMIT
	);


	// Parts of standalone features that get their own toggle
	public static final SubFeature FAST_BLOCK_BREAKING = SubFeature.create(ACCURATE_BLOCK_PLACEMENT, "fastBlockBreaking", "Fast Block Breaking", false).anticheatRisky();
	public static final SubFeature NBT_COPY = SubFeature.create(DATA_COMMAND_TOOLS, "copy", "Click to Copy /data Output", true);
	public static final SubFeature NBT_AUTOCOMPLETE = SubFeature.create(DATA_COMMAND_TOOLS, "autocomplete", "Data Tag Suggestions", true);


	private ModFeatures() {
	}


	// Reads every toggle once so the config file lists all features after the first launch
	public static void loadAllToggles() {

		for (Feature feature : ALL_FEATURES) {
			feature.isEnabled();
		}

		for (SubFeature subFeature : getAllSubFeatures()) {
			subFeature.toggle().get();
		}
	}


	public static List<SubFeature> getAllSubFeatures() {

		List<SubFeature> subFeatures = new java.util.ArrayList<>();
		subFeatures.add(FAST_BLOCK_BREAKING);
		subFeatures.add(NBT_COPY);
		subFeatures.add(NBT_AUTOCOMPLETE);
		GuiFixes.ALL_GROUPS.forEach(group -> subFeatures.addAll(group.fixes()));
		subFeatures.addAll(QuickFixes.ALL_FIXES);
		return subFeatures;
	}
}
