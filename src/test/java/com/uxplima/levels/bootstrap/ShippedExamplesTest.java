package com.uxplima.levels.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ShippedExamplesTest {

    @Test
    void aServerWithNoTracksFolderGetsTheExamples(@TempDir Path data) {
        assertThat(ShippedExamples.wanted(data.resolve("tracks"))).isTrue();
    }

    @Test
    void aTrackTheOperatorDeletedIsNotPutBack(@TempDir Path data) throws IOException {
        Path tracks = Files.createDirectories(data.resolve("tracks"));
        Files.writeString(tracks.resolve("lobby.conf"), "maximum-level = 100\n");

        assertThat(ShippedExamples.wanted(tracks))
                .as("global, mining and combat were removed and the folder holds only the operator's track")
                .isFalse();
    }

    @Test
    void anEmptiedFolderStaysEmpty(@TempDir Path data) throws IOException {
        assertThat(ShippedExamples.wanted(Files.createDirectories(data.resolve("events"))))
                .isFalse();
    }
}
