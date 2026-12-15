package com.uxplima.levels.domain;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record Reward(
        String id,
        TrackId track,
        int level,
        String icon,
        String name,
        List<String> lore,
        List<String> actions,
        ClaimMode claim) {

    private static final Pattern ID_SHAPE = Pattern.compile("[a-z0-9]([a-z0-9-]{0,46}[a-z0-9])?");

    public Reward {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(lore, "lore");
        Objects.requireNonNull(actions, "actions");
        Objects.requireNonNull(claim, "claim");
        if (!ID_SHAPE.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    "a reward id is 1 to 48 lower-case letters, digits and hyphens, got: " + id);
        }
        if (level < LevelCurve.FIRST_LEVEL) {
            throw new IllegalArgumentException("a reward level must be at least " + LevelCurve.FIRST_LEVEL);
        }
        if (icon.isBlank()) {
            throw new IllegalArgumentException("the icon of reward " + id + " must not be blank");
        }
        lore = List.copyOf(lore);
        actions = List.copyOf(actions);
    }

    public String claimKey() {
        return id.toLowerCase(Locale.ROOT);
    }

    public boolean isReachedAt(int level) {
        return level >= this.level;
    }
}
