package com.uxplima.levels.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.levels.application.port.BoostStore;

public final class GrantBoost {

    public sealed interface Outcome {

        record Started(double multiplier, Instant expiresAt) implements Outcome {

            public Started {
                Objects.requireNonNull(expiresAt, "expiresAt");
            }
        }

        record Stopped(double multiplier) implements Outcome {}

        record NothingRunning() implements Outcome {}
    }

    private final BoostStore boosts;
    private final Clock clock;

    public GrantBoost(BoostStore boosts, Clock clock) {
        this.boosts = Objects.requireNonNull(boosts, "boosts");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Outcome start(UUID player, double multiplier, Duration duration) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(duration, "duration");
        if (duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException("a boost duration must be positive, got: " + duration);
        }
        Instant expiresAt = clock.instant().plus(duration);
        boosts.put(player, new BoostStore.Boost(multiplier, expiresAt));
        return new Outcome.Started(multiplier, expiresAt);
    }

    public Outcome stop(UUID player) {
        Objects.requireNonNull(player, "player");
        Optional<BoostStore.Boost> running = boosts.find(player).filter(boost -> boost.isLiveAt(clock.instant()));
        if (running.isEmpty()) {
            return new Outcome.NothingRunning();
        }
        boosts.clear(player);
        return new Outcome.Stopped(running.get().multiplier());
    }

    public Optional<BoostStore.Boost> running(UUID player) {
        Objects.requireNonNull(player, "player");
        return boosts.find(player).filter(boost -> boost.isLiveAt(clock.instant()));
    }
}
