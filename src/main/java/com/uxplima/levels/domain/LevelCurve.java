package com.uxplima.levels.domain;

import java.util.Arrays;
import java.util.Objects;

public final class LevelCurve {

    public static final int FIRST_LEVEL = 1;

    public static final int LEVEL_CEILING = 10_000;

    private final int maximumLevel;
    private final long baseCost;
    private final double growth;

    private final long[] totals;

    private LevelCurve(int maximumLevel, long baseCost, double growth, long[] totals) {
        this.maximumLevel = maximumLevel;
        this.baseCost = baseCost;
        this.growth = growth;
        this.totals = totals;
    }

    public static LevelCurve of(int maximumLevel, long baseCost, double growth) {
        if (maximumLevel < 2 || maximumLevel > LEVEL_CEILING) {
            throw new IllegalArgumentException(
                    "maximum-level must be between 2 and " + LEVEL_CEILING + ", got: " + maximumLevel);
        }
        if (baseCost < 1L) {
            throw new IllegalArgumentException("base-cost must be at least 1, got: " + baseCost);
        }
        if (!Double.isFinite(growth) || growth < 1.0d) {
            throw new IllegalArgumentException("growth must be a finite number of at least 1.0, got: " + growth);
        }

        long[] totals = new long[maximumLevel];
        long step = baseCost;
        for (int level = FIRST_LEVEL; level < maximumLevel; level++) {
            if (level > FIRST_LEVEL) {
                step = nextStep(step, growth);
            }
            try {
                totals[level] = Math.addExact(totals[level - 1], step);
            } catch (ArithmeticException tooLarge) {
                throw new IllegalArgumentException(
                        "the curve overflows at level " + (level + 1) + "; lower growth or maximum-level", tooLarge);
            }
        }
        return new LevelCurve(maximumLevel, baseCost, growth, totals);
    }

    private static long nextStep(long step, double growth) {
        double raised = (double) step * growth;
        if (raised >= (double) Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }
        return Math.max(1L, Math.round(raised));
    }

    public int maximumLevel() {
        return maximumLevel;
    }

    public long baseCost() {
        return baseCost;
    }

    public double growth() {
        return growth;
    }

    public long costOf(int level) {
        requireLevel(level);
        if (level == maximumLevel) {
            return 0L;
        }
        return totals[level] - totals[level - 1];
    }

    public long totalFor(int level) {
        requireLevel(level);
        return totals[level - 1];
    }

    public long maximumTotal() {
        return totals[maximumLevel - 1];
    }

    public int levelFor(long total) {
        if (total < 0L) {
            throw new IllegalArgumentException("a total must not be negative, got: " + total);
        }
        int found = Arrays.binarySearch(totals, total);
        if (found >= 0) {
            return found + 1;
        }
        return -found - 1;
    }

    public long progressInto(long total) {
        int level = levelFor(total);
        if (level == maximumLevel) {
            return 0L;
        }
        return total - totals[level - 1];
    }

    public long remainingToNext(long total) {
        int level = levelFor(total);
        if (level == maximumLevel) {
            return 0L;
        }
        return totals[level] - total;
    }

    public double fractionInto(long total) {
        int level = levelFor(total);
        if (level == maximumLevel) {
            return 1.0d;
        }
        long cost = costOf(level);
        return (double) progressInto(total) / (double) cost;
    }

    private void requireLevel(int level) {
        if (level < FIRST_LEVEL || level > maximumLevel) {
            throw new IllegalArgumentException(
                    "a level must be between " + FIRST_LEVEL + " and " + maximumLevel + ", got: " + level);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof LevelCurve curve
                && maximumLevel == curve.maximumLevel
                && baseCost == curve.baseCost
                && Double.compare(growth, curve.growth) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(maximumLevel, baseCost, growth);
    }

    @Override
    public String toString() {
        return "LevelCurve[maximumLevel=" + maximumLevel + ", baseCost=" + baseCost + ", growth=" + growth + "]";
    }
}
