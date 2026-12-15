package com.uxplima.levels.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class LevelCurveTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final TrackId MAIN = TrackId.of("main");

    private final LevelCurve curve = LevelCurve.of(5, 100, 2.0);

    @Test
    void eachLevelCostsTheLastOneTimesTheGrowth() {
        assertThat(curve.costOf(1)).isEqualTo(100);
        assertThat(curve.costOf(4)).isEqualTo(800);
        assertThat(curve.costOf(5)).isZero();
        assertThat(curve.totalFor(4)).isEqualTo(700);
        assertThat(curve.maximumTotal()).isEqualTo(1500);
    }

    @Test
    void aTotalReadsBackAsItsLevelOnTheBoundary() {
        assertThat(curve.levelFor(0)).isEqualTo(1);
        assertThat(curve.levelFor(99)).isEqualTo(1);
        assertThat(curve.levelFor(100)).isEqualTo(2);
        assertThat(curve.levelFor(299)).isEqualTo(2);
        assertThat(curve.levelFor(1500)).isEqualTo(5);
        assertThat(curve.levelFor(9_999_999)).isEqualTo(5);
    }

    @Test
    void progressIsMeasuredInsideTheLevel() {
        assertThat(curve.progressInto(400)).isEqualTo(100);
        assertThat(curve.remainingToNext(400)).isEqualTo(300);
        assertThat(curve.fractionInto(500)).isEqualTo(0.5);
        assertThat(curve.fractionInto(1500)).isEqualTo(1.0);
    }

    @Test
    void aCurveThatCannotBeBuiltIsRefused() {
        assertThatThrownBy(() -> LevelCurve.of(1, 100, 1.5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LevelCurve.of(5, 0, 1.5)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LevelCurve.of(5, 100, 0.9)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LevelCurve.of(200, 1_000_000_000L, 2.0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("overflows");
    }

    @Test
    void experienceStopsAtTheTopAndNeverGoesBelowZero() {
        Progress progress = Progress.empty(PLAYER, MAIN).plus(5000, curve);

        assertThat(progress.experience()).isEqualTo(1500);
        assertThat(progress.isAtMaximum(curve)).isTrue();
        assertThat(progress.plus(Long.MAX_VALUE, curve).experience()).isEqualTo(1500);
        assertThat(progress.minus(9999).experience()).isZero();
        assertThat(progress.atLevel(3, curve).experience()).isEqualTo(300);
    }

    @Test
    void aChangeListsEveryLevelGained() {
        Progress before = Progress.empty(PLAYER, MAIN);
        LevelChange change = new LevelChange(before, before.plus(750, curve), curve);

        assertThat(change.isLevelUp()).isTrue();
        assertThat(change.levelsGained()).containsExactly(2, 3, 4);
        assertThat(change.delta()).isEqualTo(750);
    }

    @Test
    void prestigeResetsExperienceAndRaisesTheBonus() {
        PrestigeRule rule = new PrestigeRule(5, 0, 0, 3, 0.1, Map.of(1, "<gold>I"), "<gray>*");
        Progress prestiged = Progress.empty(PLAYER, MAIN).plus(1500, curve).prestiged();

        assertThat(prestiged.experience()).isZero();
        assertThat(prestiged.prestige()).isEqualTo(1);
        assertThat(rule.multiplierAt(2)).isEqualTo(1.2);
        assertThat(rule.badgeAt(0)).isEmpty();
        assertThat(rule.badgeAt(1)).isEqualTo("<gold>I");
        assertThat(rule.badgeAt(2)).isEqualTo("<gray>*");
        assertThat(rule.hasRoom(new Progress(PLAYER, MAIN, 0, 3))).isFalse();
    }
}
