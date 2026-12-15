package com.uxplima.levels.adapter;

import java.util.Objects;
import java.util.Set;

public final class ValueNames {

    private static final Set<String> SUPPLIED = Set.of("level");

    private ValueNames() {}

    public static boolean supplied(String name) {
        return SUPPLIED.contains(Objects.requireNonNull(name, "name"));
    }
}
