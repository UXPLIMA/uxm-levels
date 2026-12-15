package com.uxplima.levels.adapter.outbound;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.levels.application.TrackBoards;
import com.uxplima.levels.application.message.Keys;
import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.BoardText;
import org.jspecify.annotations.Nullable;

public final class LevelsBoardText implements BoardText {

    @FunctionalInterface
    public interface Words {
        String of(Keys key, @Nullable UUID reader, Map<String, String> values);
    }

    private final Words words;
    private final TrackBoards tracks;

    public LevelsBoardText(Words words, TrackBoards tracks) {
        this.words = Objects.requireNonNull(words, "words");
        this.tracks = Objects.requireNonNull(tracks, "tracks");
    }

    @Override
    public String nobody(@Nullable UUID reader) {
        return words.of(Keys.PLACEHOLDER_NOBODY, reader, Map.of());
    }

    @Override
    public String none(@Nullable UUID reader) {
        return words.of(Keys.PLACEHOLDER_NONE, reader, Map.of());
    }

    @Override
    public String resets(@Nullable UUID reader, Left left) {
        return switch (left) {
            case Left.Days days ->
                words.of(
                        Keys.PLACEHOLDER_RESETS_DAYS,
                        reader,
                        Map.of("days", String.valueOf(days.days()), "hours", String.valueOf(days.hours())));
            case Left.Hours hours ->
                words.of(
                        Keys.PLACEHOLDER_RESETS_HOURS,
                        reader,
                        Map.of("hours", String.valueOf(hours.hours()), "minutes", String.valueOf(hours.minutes())));
            case Left.Minutes minutes ->
                words.of(Keys.PLACEHOLDER_RESETS_MINUTES, reader, Map.of("minutes", String.valueOf(minutes.minutes())));
        };
    }

    @Override
    public String score(Board board, BoardPeriod period, long score, @Nullable UUID reader) {
        if (period != BoardPeriod.ALLTIME) {
            return Long.toString(score);
        }
        return tracks.trackOf(board)
                .map(track -> String.valueOf(track.curve().levelFor(score)))
                .orElseGet(() -> Long.toString(score));
    }
}
