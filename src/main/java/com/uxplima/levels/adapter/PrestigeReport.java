package com.uxplima.levels.adapter;

import java.util.Objects;

import org.bukkit.entity.Player;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.levels.application.RunPrestige;
import com.uxplima.levels.application.message.Keys;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.common.Numbers;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class PrestigeReport {

    private PrestigeReport() {}

    public static void send(Messages messages, Player player, Track track, RunPrestige.Outcome outcome) {
        Objects.requireNonNull(messages, "messages");
        Objects.requireNonNull(player, "player");
        messages.send(player, keyOf(outcome), tagsOf(track, outcome, player));
    }

    public static Keys keyOf(RunPrestige.Outcome outcome) {
        Objects.requireNonNull(outcome, "outcome");
        return switch (outcome) {
            case RunPrestige.Outcome.Prestiged ignored -> Keys.PRESTIGE_DONE;
            case RunPrestige.Outcome.LevelTooLow ignored -> Keys.PRESTIGE_LEVEL_TOO_LOW;
            case RunPrestige.Outcome.MaximumReached ignored -> Keys.PRESTIGE_MAXIMUM;
            case RunPrestige.Outcome.NotEnoughExperience ignored -> Keys.PRESTIGE_NOT_ENOUGH_EXPERIENCE;
            case RunPrestige.Outcome.NoEconomy ignored -> Keys.PRESTIGE_NO_ECONOMY;
            case RunPrestige.Outcome.CannotAfford ignored -> Keys.PRESTIGE_CANNOT_AFFORD;
            case RunPrestige.Outcome.UnknownTrack ignored -> Keys.UNKNOWN_TRACK;
        };
    }

    public static TagResolver[] tagsOf(Track track, RunPrestige.Outcome outcome, Audience reader) {
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(outcome, "outcome");
        TagResolver named = TagResolver.resolver(
                Text.component("track", TrackText.nameOf(track, reader)),
                Text.placeholder("track_id", track.id().value()));
        TagResolver numbers =
                switch (outcome) {
                    case RunPrestige.Outcome.Prestiged done ->
                        TagResolver.resolver(
                                Text.placeholder("prestige", String.valueOf(done.prestige())),
                                Text.placeholder("multiplier", TrackText.decimal(done.multiplier())),
                                Text.component("badge", Text.mini(done.badge())));
                    case RunPrestige.Outcome.LevelTooLow low ->
                        TagResolver.resolver(
                                Text.placeholder("level", String.valueOf(low.required())),
                                Text.placeholder("held", String.valueOf(low.held())));
                    case RunPrestige.Outcome.MaximumReached top ->
                        Text.placeholder("maximum", String.valueOf(top.maximum()));
                    case RunPrestige.Outcome.NotEnoughExperience lacking ->
                        TagResolver.resolver(
                                Text.placeholder("required", Numbers.grouped(lacking.required())),
                                Text.placeholder("experience", Numbers.grouped(lacking.held())));
                    case RunPrestige.Outcome.NoEconomy none -> Text.placeholder("cost", TrackText.decimal(none.cost()));
                    case RunPrestige.Outcome.CannotAfford dear ->
                        Text.placeholder("cost", TrackText.decimal(dear.cost()));
                    case RunPrestige.Outcome.UnknownTrack ignored -> TagResolver.empty();
                };
        return new TagResolver[] {named, numbers};
    }
}
