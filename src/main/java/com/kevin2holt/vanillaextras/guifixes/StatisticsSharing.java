package com.kevin2holt.vanillaextras.guifixes;

import com.kevin2holt.vanillaextras.feature.GuiFixes;
import com.kevin2holt.vanillaextras.network.PlayerOptions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ObjectiveCriteriaArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatType;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

// Improved Statistics Screen, server side:
//
//     Sharing			= a modded client's Share button posts one of the player's stats in chat
//     /statistics		= "/statistics <players> <stat>" shows players' stats (any player for
//     					  themselves; others' stats need command permission). <stat> uses the
//     					  scoreboard's stat names, e.g. minecraft.mined:minecraft.stone
public final class StatisticsSharing {
	private static final long SHARE_COOLDOWN_MS = 3000;
	private static final SimpleCommandExceptionType NOT_A_STAT = new SimpleCommandExceptionType(Component.literal("That isn't a statistic"));
	private static final SimpleCommandExceptionType NO_PERMISSION = new SimpleCommandExceptionType(Component.literal("You can only look up your own statistics"));

	private static final Map<UUID, Long> LAST_SHARE_TIMES = new ConcurrentHashMap<>();


	// Hides /statistics while the fix is off. The game only accepts PermissionChecks as command
	// requirements, and rejects plain conditions when the world loads.
	private static final class FeatureEnabledCheck implements PermissionCheck {
		private static final FeatureEnabledCheck INSTANCE = new FeatureEnabledCheck();
		private static final MapCodec<FeatureEnabledCheck> MAP_CODEC = MapCodec.unit(INSTANCE);


		@Override
		public boolean check(PermissionSet source) {

			return GuiFixes.IMPROVED_STATISTICS.isEnabled();
		}


		@Override
		public MapCodec<FeatureEnabledCheck> codec() {

			return MAP_CODEC;
		}
	}


	private StatisticsSharing() {
	}


	public static void register() {

		PayloadTypeRegistry.serverboundPlay().register(ShareStatPayload.TYPE, ShareStatPayload.STREAM_CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ShareStatPayload.TYPE, (payload, context) -> shareStat(context.player(), payload.stat()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_SHARE_TIMES.remove(handler.player.getUUID()));

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommand(dispatcher));
	}


	// "Stone (Mined)" style name for any stat
	public static MutableComponent getStatName(Stat<?> stat) {

		Object value = stat.getValue();
		if (stat.getType() == Stats.CUSTOM && value instanceof Identifier id) {
			return Component.translatable("stat." + id.toString().replace(':', '.'));
		}

		Component valueName = switch (value) {
			case Block block -> block.getName();
			case Item item -> item.getName(item.getDefaultInstance());
			case EntityType<?> entityType -> entityType.getDescription();
			default -> Component.literal(String.valueOf(value));
		};

		return valueName.copy().append(Component.literal(" (")).append(stat.getType().getDisplayName()).append(Component.literal(")"));
	}



	private static void shareStat(ServerPlayer player, Stat<?> stat) {

		if (!GuiFixes.IMPROVED_STATISTICS.isEnabled() || !PlayerOptions.isSubFeatureOn(player, GuiFixes.IMPROVED_STATISTICS)) {
			return;
		}

		long now = System.currentTimeMillis();
		Long lastShare = LAST_SHARE_TIMES.get(player.getUUID());
		if (lastShare != null && now - lastShare < SHARE_COOLDOWN_MS) {
			return;
		}
		LAST_SHARE_TIMES.put(player.getUUID(), now);

		int value = player.getStats().getValue(stat);
		Component message = Component.empty()
			.append(player.getDisplayName())
			.append(Component.literal(" shared a statistic: ").withStyle(ChatFormatting.GRAY))
			.append(getStatName(stat).withStyle(ChatFormatting.YELLOW))
			.append(Component.literal(" = ").withStyle(ChatFormatting.GRAY))
			.append(Component.literal(stat.format(value)).withStyle(ChatFormatting.GREEN));

		player.level().getServer().getPlayerList().broadcastSystemMessage(message, false);
	}


	private static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {

		dispatcher.register(Commands.literal("statistics")
			.requires(Commands.hasPermission(FeatureEnabledCheck.INSTANCE))
			.then(Commands.argument("targets", EntityArgument.players())
				.then(Commands.argument("stat", ObjectiveCriteriaArgument.criteria())
					.executes(StatisticsSharing::runStatisticsCommand))));
	}


	private static int runStatisticsCommand(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {

		CommandSourceStack source = context.getSource();
		Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
		ObjectiveCriteria criteria = ObjectiveCriteriaArgument.getCriteria(context, "stat");
		if (!(criteria instanceof Stat<?> stat)) {
			throw NOT_A_STAT.create();
		}

		boolean isGamemaster = Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS).test(source);
		for (ServerPlayer target : targets) {
			if (!isGamemaster && target != source.getPlayer()) {
				throw NO_PERMISSION.create();
			}
		}

		for (ServerPlayer target : targets) {
			int value = target.getStats().getValue(stat);
			Component line = Component.empty()
				.append(target.getDisplayName())
				.append(Component.literal(": "))
				.append(getStatName(stat))
				.append(Component.literal(" = " + stat.format(value)));
			source.sendSuccess(() -> line, false);
		}

		return targets.size();
	}
}
