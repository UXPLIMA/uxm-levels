package com.uxplima.levels.application.port;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.levels.domain.TrackId;

public interface Leaderboard {

    record Standing(int position, UUID player, String name, long experience, int prestige) {

        public Standing {
            Objects.requireNonNull(player, "player");
            Objects.requireNonNull(name, "name");
            if (position < 1) {
                throw new IllegalArgumentException("a position starts at 1, got: " + position);
            }
            if (experience < 0L) {
                throw new IllegalArgumentException("experience must not be negative, got: " + experience);
            }
            if (prestige < 0) {
                throw new IllegalArgumentException("prestige must not be negative, got: " + prestige);
            }
        }
    }

    List<Standing> top(TrackId track, int limit);

    OptionalInt positionOf(UUID player, TrackId track);
}
