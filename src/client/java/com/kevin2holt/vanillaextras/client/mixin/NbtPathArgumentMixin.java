package com.kevin2holt.vanillaextras.client.mixin;

import com.kevin2holt.vanillaextras.client.datacommand.DataCommandTools;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import org.spongepowered.asm.mixin.Mixin;

import java.util.concurrent.CompletableFuture;

// Data Tag Suggestions: vanilla's NBT path argument suggests nothing; this adds the target's keys
@Mixin(NbtPathArgument.class)
public abstract class NbtPathArgumentMixin {

	public CompletableFuture<Suggestions> listSuggestions(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {

		return DataCommandTools.suggestPath(builder);
	}
}
