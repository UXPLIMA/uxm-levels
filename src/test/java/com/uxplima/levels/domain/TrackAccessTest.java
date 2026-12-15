package com.uxplima.levels.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class TrackAccessTest {

    private static final TrackId MAIN = TrackId.of("main");
    private static final TrackId MINING = TrackId.of("mining");

    private static Track track(TrackId id) {
        return new Track(id, id.value(), "STONE", LevelCurve.of(5, 100, 2.0), HudSurfaces.none());
    }

    private static LevelsRules rules() {
        return new LevelsRules(
                Map.of(MAIN, track(MAIN), MINING, track(MINING)),
                List.of(),
                Map.of(),
                new PrestigeRule(5, 0, 0, 3, 0.1, Map.of(1, "<gold>I"), "<gray>*"),
                1.0,
                List.of(),
                0);
    }

    @Test
    void aPlayerEarnsOnlyOnTheTracksWhoseNodeTheyHold() {
        assertThat(rules().earnableTracks(List.of("uxmlevels.track.main", "some.other.node")))
                .containsExactly(MAIN);
    }

    @Test
    void aPlayerWithNoTrackNodeEarnsNowhere() {
        assertThat(rules().earnableTracks(List.of())).isEmpty();
    }
}
