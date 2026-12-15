package com.uxplima.levels.adapter.inbound.command;

import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.papermc.paper.command.brigadier.CommandSourceStack;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.command.annotation.SuggestionSource;

public final class TrackSuggestions implements SuggestionSource {

    public static final String KEY = "levels-tracks";

    private final RulesSource rules;

    public TrackSuggestions(RulesSource rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public CompletableFuture<Suggestions> suggest(
            CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String typed = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (Track track : rules.current().orderedTracks()) {
            String id = track.id().value();
            if (id.startsWith(typed)) {
                builder.suggest(id);
            }
        }
        return builder.buildFuture();
    }
}
