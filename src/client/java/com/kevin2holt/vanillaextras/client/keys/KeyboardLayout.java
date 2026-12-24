package com.kevin2holt.vanillaextras.client.keys;

import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.config.BooleanSetting;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.kevin2holt.vanillaextras.feature.QuickFixes;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLKeyboard;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

// Quick Fixes: Alternate Keyboard Layouts. Minecraft stores key bindings as key positions named
// after QWERTY, and almost every key is meant to stay in its position. The few named after what they
// type (LETTER_KEYS) shouldn't: on other layouts a default like "/" sits on whatever key is at
// QWERTY's "/". This asks the system which key types each of those letters or symbols, and moves
// the default there.
//
// Keys the player picks are positions already, and stay exactly where they were pressed. For a
// letter key, a stored value means:
//
//     The default					= the key that types the default's letter
//     The key that types it		= the default's QWERTY position (the two trade places, so
//     								  both can still be picked)
//     Anything else				= that position
public final class KeyboardLayout {

	// The character a key position types, with or without Shift. Tests put a pretend layout here.
	public interface KeyReader {

		int getCharacter(int position, boolean isShiftDown);
	}


	// Whether the saved bindings are in the form described above. They're converted once each time
	// the fix is turned on or off.
	private static final BooleanSetting IS_CONVERTED = new BooleanSetting(ModFeatures.QUICK_FIXES.configKey(), "keyboardLayoutBindingsConverted", false);

	// 0.2.3 moved every key but the movement keys. This records that its bindings were put back.
	private static final BooleanSetting IS_POSITIONS_RESTORED = new BooleanSetting(ModFeatures.QUICK_FIXES.configKey(), "keyboardLayoutPositionsRestored", false);
	private static final Set<String> OLD_POSITION_KEYS = Set.of("key.forward", "key.left", "key.back", "key.right");

	// The keys that follow their letter or symbol. Every other key, vanilla's or ours, is a position.
	private static final Set<String> LETTER_KEYS = Set.of("key.command", ModKeys.ZOOM.getName());

	private static final int REFRESH_INTERVAL_TICKS = 20;
	private static final short NO_MODIFIERS = 0;
	private static final short SHIFT_MODIFIER = 1;

	// Every key position that types a character, and what each types on QWERTY
	private static final int FIRST_LETTER_POSITION = InputConstants.KEY_A;
	private static final int EXTRA_ISO_POSITION = 100;// next to left Shift on European keyboards
	private static final Map<Integer, Integer> QWERTY_CHARACTERS = new HashMap<>();
	private static final String QWERTY_LETTERS_AND_DIGITS = "abcdefghijklmnopqrstuvwxyz1234567890";
	private static final Map<Integer, Character> QWERTY_SYMBOLS = Map.ofEntries(
		Map.entry(45, '-'), Map.entry(46, '='), Map.entry(47, '['), Map.entry(48, ']'), Map.entry(49, '\\'),
		Map.entry(51, ';'), Map.entry(52, '\''), Map.entry(53, '`'), Map.entry(54, ','), Map.entry(55, '.'), Map.entry(56, '/'));

	static {
		for (int index = 0; index < QWERTY_LETTERS_AND_DIGITS.length(); index++) {
			QWERTY_CHARACTERS.put(FIRST_LETTER_POSITION + index, (int) QWERTY_LETTERS_AND_DIGITS.charAt(index));
		}
		QWERTY_SYMBOLS.forEach((position, symbol) -> QWERTY_CHARACTERS.put(position, (int) symbol));
	}

	private static KeyReader keyReader = KeyboardLayout::readSystemCharacter;
	private static int[] lastCharacters = {};
	private static Map<Integer, Integer> layoutPositions = Map.of();// QWERTY position -> position on this layout
	private static int ticksUntilRefresh;


	private KeyboardLayout() {
	}


	public static void register() {

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (ticksUntilRefresh-- <= 0) {
				ticksUntilRefresh = REFRESH_INTERVAL_TICKS;
				refresh(client);
			}
		});
	}


	public static void setKeyReader(KeyReader reader) {

		keyReader = reader;
		ticksUntilRefresh = 0;
	}


	// The key to press for a binding's stored value
	public static InputConstants.Key getPhysicalKey(KeyMapping mapping, InputConstants.Key storedKey) {

		return tradePlaces(mapping, storedKey);
	}


	// The value to store for a key the player pressed
	public static InputConstants.Key getStoredKey(KeyMapping mapping, InputConstants.Key pressedKey) {

		return tradePlaces(mapping, pressedKey);
	}



	private static boolean isLetterKey(KeyMapping mapping) {

		return LETTER_KEYS.contains(mapping.getName());
	}


	private static boolean isOldLetterKey(KeyMapping mapping) {

		return !OLD_POSITION_KEYS.contains(mapping.getName());
	}


	// Swaps the default with the key that types its letter, both ways, and leaves other keys alone
	private static InputConstants.Key tradePlaces(KeyMapping mapping, InputConstants.Key key) {

		InputConstants.Key defaultKey = mapping.getDefaultKey();
		if (layoutPositions.isEmpty() || key.getType() != InputConstants.Type.KEYBOARD || defaultKey.getType() != InputConstants.Type.KEYBOARD || !isLetterKey(mapping)) {
			return key;
		}

		int layoutPosition = layoutPositions.getOrDefault(defaultKey.getValue(), defaultKey.getValue());
		if (key.equals(defaultKey)) {
			return InputConstants.Type.KEYBOARD.getOrCreate(layoutPosition);
		}

		return key.getValue() == layoutPosition ? defaultKey : key;
	}


	// Picks up a changed layout or setting while the game runs
	private static void refresh(Minecraft client) {

		boolean isOn = FeatureGate.isActive(QuickFixes.KEYBOARD_LAYOUT_FIX);
		int[] characters = readCharacters();
		boolean isLayoutChanged = !Arrays.equals(characters, lastCharacters);
		if (!isLayoutChanged && isOn == IS_CONVERTED.get()) {
			return;
		}
		lastCharacters = characters;

		if (!IS_POSITIONS_RESTORED.get()) {
			restorePositions(client);
		}
		if (isOn != IS_CONVERTED.get()) {
			convertBindings(client, isOn);
		}
		layoutPositions = isOn ? findLayoutPositions(client, KeyboardLayout::isLetterKey) : Map.of();
		KeyMapping.releaseAll();
		KeyMapping.resetMapping();
	}


	// Bindings saved by 0.2.3, for keys that are positions again. Untouched defaults are right as they
	// are. The layout's own spot for the default meant the default's QWERTY position, so it becomes
	// the default. Every other key was a position already.
	private static void restorePositions(Minecraft client) {

		if (IS_CONVERTED.get()) {
			resetKeysOnLayoutPosition(client, findLayoutPositions(client, KeyboardLayout::isOldLetterKey), mapping -> isOldLetterKey(mapping) && !isLetterKey(mapping));
		}
		IS_POSITIONS_RESTORED.set(true);
	}


	// Both ways, a key stored as the layout's own spot for the default becomes the default: turning
	// the fix on, it was a workaround for this very problem; turning it off, it meant the QWERTY spot
	private static void convertBindings(Minecraft client, boolean isOn) {

		resetKeysOnLayoutPosition(client, findLayoutPositions(client, KeyboardLayout::isLetterKey), KeyboardLayout::isLetterKey);
		IS_CONVERTED.set(isOn);
	}


	// Sets the chosen mappings that are stored as the layout's spot for their default back to the default
	private static void resetKeysOnLayoutPosition(Minecraft client, Map<Integer, Integer> positions, Predicate<KeyMapping> filter) {

		boolean isAnyChanged = false;
		for (KeyMapping mapping : client.options.keyMappings) {
			InputConstants.Key defaultKey = mapping.getDefaultKey();
			Integer layoutPosition = defaultKey.getType() == InputConstants.Type.KEYBOARD ? positions.get(defaultKey.getValue()) : null;
			boolean isOnLayoutPosition = layoutPosition != null && mapping.saveString().equals(InputConstants.Type.KEYBOARD.getOrCreate(layoutPosition).getName());
			if (isOnLayoutPosition && !mapping.isDefault() && filter.test(mapping)) {
				mapping.setKey(defaultKey);
				isAnyChanged = true;
			}
		}

		if (isAnyChanged) {
			client.options.save();
		}
	}


	// Where this layout types each QWERTY character, for those that moved. `isMoving` tells which
	// mappings follow their letter, and so which keys the others need.
	private static Map<Integer, Integer> findLayoutPositions(Minecraft client, Predicate<KeyMapping> isMoving) {

		Map<Integer, Integer> positionsByCharacter = new HashMap<>();
		Map<Integer, Integer> positionsByShiftedCharacter = new HashMap<>();
		for (int position : getCharacterPositions()) {
			positionsByCharacter.putIfAbsent(keyReader.getCharacter(position, false), position);
			positionsByShiftedCharacter.putIfAbsent(keyReader.getCharacter(position, true), position);
		}

		Map<Integer, Integer> positions = new HashMap<>();
		QWERTY_CHARACTERS.forEach((qwertyPosition, character) -> {
			Integer position = positionsByCharacter.get(character);
			if (position != null && !position.equals(qwertyPosition)) {
				positions.put(qwertyPosition, position);
			}
		});

		// Symbols that need Shift move only to keys nothing else uses. German's "/" is on 7, for
		// one, and that has to stay hotbar slot 7.
		Set<Integer> usedPositions = findDefaultPositions(client, positions, isMoving);
		QWERTY_SYMBOLS.forEach((qwertyPosition, symbol) -> {
			Integer position = positionsByShiftedCharacter.get((int) symbol);
			if (!positionsByCharacter.containsKey((int) symbol) && position != null && !usedPositions.contains(position)) {
				positions.put(qwertyPosition, position);
			}
		});

		return positions;
	}


	private static Set<Integer> findDefaultPositions(Minecraft client, Map<Integer, Integer> positions, Predicate<KeyMapping> isMoving) {

		return Arrays.stream(client.options.keyMappings)
			.filter(mapping -> mapping.getDefaultKey().getType() == InputConstants.Type.KEYBOARD)
			.map(mapping -> {
				int defaultPosition = mapping.getDefaultKey().getValue();
				return isMoving.test(mapping) ? positions.getOrDefault(defaultPosition, defaultPosition) : defaultPosition;
			})
			.collect(java.util.stream.Collectors.toSet());
	}


	private static int[] readCharacters() {

		return getCharacterPositions().stream()
			.flatMap(position -> java.util.stream.Stream.of(keyReader.getCharacter(position, false), keyReader.getCharacter(position, true)))
			.mapToInt(Integer::intValue)
			.toArray();
	}


	private static List<Integer> getCharacterPositions() {

		return java.util.stream.Stream.concat(QWERTY_CHARACTERS.keySet().stream().sorted(), java.util.stream.Stream.of(EXTRA_ISO_POSITION)).toList();
	}


	// Unshifted, asked the way key presses are: layouts without Latin letters (Russian, Greek, and
	// so on) then answer as QWERTY, and French number keys answer with their digits
	private static int readSystemCharacter(int position, boolean isShiftDown) {

		return SDLKeyboard.SDL_GetKeyFromScancode(position, isShiftDown ? SHIFT_MODIFIER : NO_MODIFIERS, !isShiftDown);
	}
}
