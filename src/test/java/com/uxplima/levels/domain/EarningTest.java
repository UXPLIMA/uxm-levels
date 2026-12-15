package com.uxplima.levels.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.junit.jupiter.api.Test;

class EarningTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final TrackId MAIN = TrackId.of("main");

    @Test
    void multipliersMultiplyAndRoundDown() {
        Multipliers boosted = Multipliers.none().withPermission(1.5).withTemporary(2.0);

        assertThat(boosted.total()).isEqualTo(3.0);
        assertThat(boosted.apply(33)).isEqualTo(99);
        assertThat(Multipliers.none().withPermission(1.25).apply(3)).isEqualTo(3);
        assertThatThrownBy(() -> Multipliers.none().withPrestige(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void aRangeRollsInsideItsBounds() {
        ExperienceAmount range = new ExperienceAmount.Range(5, 10);

        assertThat(range.roll(() -> 0.0)).isEqualTo(5);
        assertThat(range.roll(() -> 0.9999999)).isEqualTo(10);
        assertThat(range.roll(() -> 1.0)).isEqualTo(10);
        assertThat(new ExperienceAmount.Fixed(7).roll(() -> 0.5)).isEqualTo(7);
        assertThatThrownBy(() -> new ExperienceAmount.Range(10, 5)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theWindowGrantsUpToItsCeilingAndForgetsOldEarnings() {
        EarningWindow window = new EarningWindow(60_000);

        assertThat(window.allow(PLAYER, MAIN, 80, 0, 100)).isEqualTo(80);
        assertThat(window.allow(PLAYER, MAIN, 80, 1_000, 100)).isEqualTo(20);
        assertThat(window.allow(PLAYER, MAIN, 10, 2_000, 100)).isZero();
        assertThat(window.spent(PLAYER, MAIN, 2_000)).isEqualTo(100);

        assertThat(window.allow(PLAYER, MAIN, 50, 60_500, 100)).isEqualTo(50);
        assertThat(window.spent(PLAYER, MAIN, 60_500)).isEqualTo(70);
    }

    @Test
    void aCeilingOfZeroIsNoCeiling() {
        EarningWindow window = new EarningWindow(60_000);

        assertThat(window.allow(PLAYER, MAIN, 1_000_000, 0, 0)).isEqualTo(1_000_000);
        assertThat(window.tracked()).isZero();
    }
}
