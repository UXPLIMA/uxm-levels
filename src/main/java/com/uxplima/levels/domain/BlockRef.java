package com.uxplima.levels.domain;

import java.util.Objects;

public record BlockRef(String world, int x, int y, int z) {

    public BlockRef {
        Objects.requireNonNull(world, "world");
        if (world.isBlank()) {
            throw new IllegalArgumentException("a world name must not be blank");
        }
    }
}
