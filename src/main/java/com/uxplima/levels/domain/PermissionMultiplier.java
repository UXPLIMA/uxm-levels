package com.uxplima.levels.domain;

import java.util.Objects;

public record PermissionMultiplier(String node, double value) {

    public PermissionMultiplier {
        Objects.requireNonNull(node, "node");
        if (node.isBlank()) {
            throw new IllegalArgumentException("a permission node must not be blank");
        }
        if (!Double.isFinite(value) || value <= 0.0d) {
            throw new IllegalArgumentException("a multiplier must be a finite number above zero, got: " + value);
        }
    }
}
