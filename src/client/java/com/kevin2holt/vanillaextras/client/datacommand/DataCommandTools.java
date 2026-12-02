package com.kevin2holt.vanillaextras.client.datacommand;

import com.kevin2holt.vanillaextras.VanillaExtras;
import com.kevin2holt.vanillaextras.client.FeatureGate;
import com.kevin2holt.vanillaextras.client.settings.SettingsMenu;
import com.kevin2holt.vanillaextras.feature.ModFeatures;
import com.mojang.brigadier.Message;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.predicates.NbtPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

// Data Command Tools:
//     Click to Copy		= /data get results can be clicked to copy the data to the clipboard
//     Data Tag Suggestions	= typing an NBT path in a command suggests the keys the target actually has,
//     						  with their types. The data comes from the client's own copy of the entity
//     						  or block entity (the same way /data reads it), so no key list goes stale
//     						  between Minecraft versions. Values the server never sends the client
//     						  (like a chest's items) can be missing from the suggestions.
public final class DataCommandTools {
	private static final List<String> QUERY_KEYS = List.of("commands.data.entity.query", "commands.data.block.query", "commands.data.storage.query");
	private static final Pattern PLAIN_KEY = Pattern.compile("[A-Za-z0-9_\\-+]+");
	private static final Component COPY_HINT = Component.literal("Click to copy");


	private DataCommandTools() {
	}


	public static void register() {

		ClientReceiveMessageEvents.MODIFY_GAME.register((message, isOverlay) -> isOverlay ? message : addCopyClick(message));

		SettingsMenu.registerPage(ModFeatures.DATA_COMMAND_TOOLS, page -> {
			page.addSubFeatureToggle(ModFeatures.NBT_COPY, Component.literal("Click a /data get result in chat to copy the data."));
			page.addSubFeatureToggle(ModFeatures.NBT_AUTOCOMPLETE,
				Component.literal("Suggests data tag names (with their types) while typing a path in /data and /execute ... data."));
		});
	}


	// Suggestions for an NBT path argument; empty when the target can't be worked out
	public static CompletableFuture<Suggestions> suggestPath(SuggestionsBuilder builder) {

		if (!FeatureGate.isActive(ModFeatures.NBT_AUTOCOMPLETE)) {
			return builder.buildFuture();
		}

		try {
			String commandBefore = builder.getInput().substring(0, builder.getStart());
			CompoundTag targetData = findTargetData(commandBefore.trim().split("\\s+"));
			if (targetData != null) {
				addKeySuggestions(builder, targetData);
			}
		} catch (RuntimeException exception) {
			// A half-typed command can fail to parse in many ways; suggesting nothing is the right answer then
			VanillaExtras.LOGGER.debug("No data tag suggestions", exception);
		}

		return builder.buildFuture();
	}



	private static Component addCopyClick(Component message) {

		if (!FeatureGate.isActive(ModFeatures.NBT_COPY) || !(message.getContents() instanceof TranslatableContents translatable)) {
			return message;
		}
		if (!QUERY_KEYS.contains(translatable.getKey()) || translatable.getArgs().length == 0) {
			return message;
		}

		Object dataArgument = translatable.getArgs()[translatable.getArgs().length - 1];
		String dataText = dataArgument instanceof Component component ? component.getString() : String.valueOf(dataArgument);

		return message.copy().withStyle(style -> style
			.withClickEvent(new ClickEvent.CopyToClipboard(dataText))
			.withHoverEvent(new HoverEvent.ShowText(COPY_HINT.copy().withStyle(ChatFormatting.GRAY))));
	}


	// Finds the last "entity <target>" or "block <x> <y> <z>" before the path and reads that target's data
	private static CompoundTag findTargetData(String[] tokens) {

		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.level == null) {
			return null;
		}

		for (int index = tokens.length - 2; index >= 0; index--) {
			if (tokens[index].equals("entity")) {
				Entity entity = resolveEntity(client, tokens[index + 1]);
				return entity == null ? null : NbtPredicate.getEntityTagToCompare(entity);
			}
			if (tokens[index].equals("block") && index + 3 < tokens.length) {
				BlockPos pos = resolveBlockPos(client, tokens[index + 1], tokens[index + 2], tokens[index + 3]);
				BlockEntity blockEntity = pos == null ? null : client.level.getBlockEntity(pos);
				return blockEntity == null ? null : blockEntity.saveWithFullMetadata(client.level.registryAccess());
			}
		}

		return null;
	}


	// @s and @p mean you, a name or UUID finds that entity, and any other selector uses whatever
	// you're looking at (falling back to yourself), since only the server can run selectors
	private static Entity resolveEntity(Minecraft client, String targetText) {

		if (targetText.equals("@s") || targetText.equals("@p")) {
			return client.player;
		}

		for (Player player : client.level.players()) {
			if (player.getGameProfile().name().equalsIgnoreCase(targetText)) {
				return player;
			}
		}

		try {
			UUID uuid = UUID.fromString(targetText);
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity.getUUID().equals(uuid)) {
					return entity;
				}
			}
		} catch (IllegalArgumentException notUuid) {
			// Not a UUID; fall through to the crosshair target
		}

		return client.crosshairPickEntity != null ? client.crosshairPickEntity : client.player;
	}


	// Handles plain and ~relative coordinates (^local ones fall back to where you stand)
	private static BlockPos resolveBlockPos(Minecraft client, String xText, String yText, String zText) {

		BlockPos playerPos = client.player.blockPosition();
		return new BlockPos(
			resolveCoordinate(xText, playerPos.getX()),
			resolveCoordinate(yText, playerPos.getY()),
			resolveCoordinate(zText, playerPos.getZ())
		);
	}


	private static int resolveCoordinate(String text, int playerValue) {

		if (text.startsWith("~") || text.startsWith("^")) {
			String offset = text.substring(1);
			return playerValue + (offset.isEmpty() || text.startsWith("^") ? 0 : (int) Math.floor(Double.parseDouble(offset)));
		}

		return (int) Math.floor(Double.parseDouble(text));
	}


	private static void addKeySuggestions(SuggestionsBuilder builder, CompoundTag rootData) {

		String typed = builder.getRemaining();
		int lastDot = typed.lastIndexOf('.');
		String parentPath = lastDot < 0 ? "" : typed.substring(0, lastDot);
		String keyStart = lastDot < 0 ? typed : typed.substring(lastDot + 1);

		CompoundTag parent = rootData;
		if (!parentPath.isEmpty()) {
			try {
				NbtPathArgument.NbtPath path = NbtPathArgument.nbtPath().parse(new StringReader(parentPath));
				List<Tag> found = path.get(rootData);
				if (found.isEmpty() || !(found.getFirst() instanceof CompoundTag compound)) {
					return;
				}
				parent = compound;
			} catch (CommandSyntaxException invalidPath) {
				return;
			}
		}

		String prefix = parentPath.isEmpty() ? "" : parentPath + ".";
		for (String key : parent.keySet().stream().sorted().toList()) {
			if (!key.toLowerCase(Locale.ROOT).startsWith(keyStart.toLowerCase(Locale.ROOT).replace("\"", ""))) {
				continue;
			}

			Tag value = parent.get(key);
			Message typeName = Component.literal(value == null ? "" : value.getType().getPrettyName());
			builder.suggest(prefix + quoteIfNeeded(key), typeName);
		}
	}


	private static String quoteIfNeeded(String key) {

		if (PLAIN_KEY.matcher(key).matches()) {
			return key;
		}

		return "\"" + key.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
	}
}
