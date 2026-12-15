package com.uxplima.levels.adapter;

import java.util.Locale;
import java.util.Objects;
import java.util.function.BiFunction;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.common.Numbers;
import com.uxplima.uxmlib.text.Text;

public final class TrackText {

    private static volatile BiFunction<Audience, String, String> words = (viewer, line) -> line;

    private TrackText() {}

    public static void readWordsWith(BiFunction<Audience, String, String> read) {
        words = Objects.requireNonNull(read, "read");
    }

    public static String read(Audience viewer, String line) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(line, "line");
        return words.apply(viewer, line);
    }

    public static Component nameOf(Track track, Audience viewer) {
        Objects.requireNonNull(track, "track");
        return Text.mini(read(viewer, track.displayName()));
    }

    public static TagResolver[] tagsOf(ViewProgress.View view, Audience viewer) {
        Objects.requireNonNull(view, "view");
        long cost = view.into() + view.toNext();
        return new TagResolver[] {
            Text.component("track", nameOf(view.track(), viewer)),
            Text.placeholder("track_id", view.track().id().value()),
            Text.placeholder("level", String.valueOf(view.level())),
            Text.placeholder("maximum", String.valueOf(view.maximumLevel())),
            Text.placeholder("experience", Numbers.grouped(view.experience())),
            Text.placeholder("into", Numbers.grouped(view.into())),
            Text.placeholder("cost", Numbers.grouped(cost)),
            Text.placeholder("next", Numbers.grouped(view.toNext())),
            Text.placeholder("percent", String.valueOf(view.percent())),
            Text.placeholder("prestige", String.valueOf(view.prestige())),
            Text.component("badge", Text.mini(view.badge())),
            Text.placeholder("multiplier", decimal(view.multiplier())),
        };
    }

    public static TagResolver[] tagsOf(Track track, Audience viewer) {
        Objects.requireNonNull(track, "track");
        return new TagResolver[] {
            Text.component("track", nameOf(track, viewer)),
            Text.placeholder("track_id", track.id().value()),
            Text.placeholder("maximum", String.valueOf(track.curve().maximumLevel())),
        };
    }

    public static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
