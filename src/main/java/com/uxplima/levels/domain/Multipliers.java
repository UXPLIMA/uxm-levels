package com.uxplima.levels.domain;

public record Multipliers(double global, double permission, double temporary, double prestige) {

    private static final Multipliers NONE = new Multipliers(1.0d, 1.0d, 1.0d, 1.0d);

    public Multipliers {
        requireUsable("global", global);
        requireUsable("permission", permission);
        requireUsable("temporary", temporary);
        requireUsable("prestige", prestige);
    }

    private static void requireUsable(String name, double value) {
        if (!Double.isFinite(value) || value <= 0.0d) {
            throw new IllegalArgumentException(
                    "the " + name + " multiplier must be a finite number above zero, got: " + value);
        }
    }

    public static Multipliers none() {
        return NONE;
    }

    public double total() {
        return global * permission * temporary * prestige;
    }

    public long apply(long base) {
        if (base < 0L) {
            throw new IllegalArgumentException("a base amount must not be negative, got: " + base);
        }
        double scaled = (double) base * total();
        if (scaled >= (double) Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }
        return (long) Math.floor(scaled);
    }

    public Multipliers withPermission(double value) {
        return new Multipliers(global, value, temporary, prestige);
    }

    public Multipliers withTemporary(double value) {
        return new Multipliers(global, permission, value, prestige);
    }

    public Multipliers withPrestige(double value) {
        return new Multipliers(global, permission, temporary, value);
    }
}
