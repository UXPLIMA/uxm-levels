package com.uxplima.levels.domain;

import java.util.Map;
import java.util.Objects;

public record PrestigeRule(
        int requiredLevel,
        double moneyCost,
        long experienceCost,
        int maximumPrestige,
        double bonusPerPrestige,
        Map<Integer, String> badges,
        String defaultBadge) {

    private static final String PRESTIGE_TAG = "<prestige>";

    public PrestigeRule {
        Objects.requireNonNull(badges, "badges");
        Objects.requireNonNull(defaultBadge, "defaultBadge");
        if (requiredLevel < LevelCurve.FIRST_LEVEL) {
            throw new IllegalArgumentException("prestige.required-level must be at least " + LevelCurve.FIRST_LEVEL);
        }
        if (!Double.isFinite(moneyCost) || moneyCost < 0.0d) {
            throw new IllegalArgumentException("prestige.money-cost must not be negative, got: " + moneyCost);
        }
        if (experienceCost < 0L) {
            throw new IllegalArgumentException("prestige.experience-cost must not be negative, got: " + experienceCost);
        }
        if (maximumPrestige < 1) {
            throw new IllegalArgumentException("prestige.maximum must be at least 1, got: " + maximumPrestige);
        }
        if (!Double.isFinite(bonusPerPrestige) || bonusPerPrestige < 0.0d) {
            throw new IllegalArgumentException(
                    "prestige.bonus-per-prestige must not be negative, got: " + bonusPerPrestige);
        }
        badges = Map.copyOf(badges);
    }

    public double multiplierAt(int prestige) {
        if (prestige < 0) {
            throw new IllegalArgumentException("a prestige count must not be negative, got: " + prestige);
        }
        return 1.0d + bonusPerPrestige * prestige;
    }

    public String badgeAt(int prestige) {
        if (prestige < 0) {
            throw new IllegalArgumentException("a prestige count must not be negative, got: " + prestige);
        }
        if (prestige == 0) {
            return "";
        }
        String named = badges.get(prestige);
        return (named != null ? named : defaultBadge).replace(PRESTIGE_TAG, Integer.toString(prestige));
    }

    public boolean hasRoom(Progress progress) {
        Objects.requireNonNull(progress, "progress");
        return progress.prestige() < maximumPrestige;
    }
}
