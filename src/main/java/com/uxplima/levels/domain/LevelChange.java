package com.uxplima.levels.domain;

import java.util.Objects;
import java.util.stream.IntStream;

public record LevelChange(Progress before, Progress after, LevelCurve curve) {

    public LevelChange {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(after, "after");
        Objects.requireNonNull(curve, "curve");
        if (!before.owner().equals(after.owner()) || !before.track().equals(after.track())) {
            throw new IllegalArgumentException("a change must be about one player on one track");
        }
    }

    public int levelBefore() {
        return before.levelOn(curve);
    }

    public int levelAfter() {
        return after.levelOn(curve);
    }

    public long delta() {
        return after.experience() - before.experience();
    }

    public boolean isLevelUp() {
        return levelAfter() > levelBefore();
    }

    public IntStream levelsGained() {
        return isLevelUp() ? IntStream.rangeClosed(levelBefore() + 1, levelAfter()) : IntStream.empty();
    }
}
