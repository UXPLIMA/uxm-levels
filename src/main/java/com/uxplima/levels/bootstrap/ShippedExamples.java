package com.uxplima.levels.bootstrap;

import java.nio.file.Files;
import java.nio.file.Path;

final class ShippedExamples {

    private ShippedExamples() {}

    static boolean wanted(Path folder) {
        return !Files.isDirectory(folder);
    }
}
