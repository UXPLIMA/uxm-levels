package com.uxplima.levels.domain;

import java.util.Objects;
import java.util.UUID;

public record Progress(UUID owner, TrackId track, long experience, int prestige) {

    public Progress {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(track, "track");
        if (experience < 0L) {
            throw new IllegalArgumentException("experience must not be negative, got: " + experience);
        }
        if (prestige < 0) {
            throw new IllegalArgumentException("prestige must not be negative, got: " + prestige);
        }
    }

    public static Progress empty(UUID owner, TrackId track) {
        return new Progress(owner, track, 0L, 0);
    }

    public int levelOn(LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        return curve.levelFor(experience);
    }

    public boolean isAtMaximum(LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        return experience >= curve.maximumTotal();
    }

    public Progress plus(long amount, LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        if (amount < 0L) {
            throw new IllegalArgumentException("an added amount must not be negative, got: " + amount);
        }
        long ceiling = curve.maximumTotal();
        long raised = experience > ceiling - amount ? ceiling : experience + amount;
        return new Progress(owner, track, Math.min(raised, ceiling), prestige);
    }

    public Progress minus(long amount) {
        if (amount < 0L) {
            throw new IllegalArgumentException("a removed amount must not be negative, got: " + amount);
        }
        return new Progress(owner, track, Math.max(0L, experience - amount), prestige);
    }

    public Progress atLevel(int level, LevelCurve curve) {
        Objects.requireNonNull(curve, "curve");
        return new Progress(owner, track, curve.totalFor(level), prestige);
    }

    public Progress prestiged() {
        return new Progress(owner, track, 0L, prestige + 1);
    }
}
