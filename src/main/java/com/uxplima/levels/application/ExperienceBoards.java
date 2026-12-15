package com.uxplima.levels.application;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.board.Board;

public final class ExperienceBoards {

    @FunctionalInterface
    public interface Counter {
        void add(UUID player, Board board, long amount);
    }

    private final TrackBoards tracks;
    private final Counter counter;
    private final Consumer<UUID> eraser;

    public ExperienceBoards(TrackBoards tracks, Counter counter, Consumer<UUID> eraser) {
        this.tracks = Objects.requireNonNull(tracks, "tracks");
        this.counter = Objects.requireNonNull(counter, "counter");
        this.eraser = Objects.requireNonNull(eraser, "eraser");
    }

    public void earned(UUID player, TrackId track, long experience) {
        Objects.requireNonNull(player, "player");
        if (experience > 0) {
            counter.add(player, tracks.board(track), experience);
        }
    }

    public void erase(UUID player) {
        eraser.accept(Objects.requireNonNull(player, "player"));
    }
}
