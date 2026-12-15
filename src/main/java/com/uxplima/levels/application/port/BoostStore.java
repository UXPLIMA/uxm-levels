package com.uxplima.levels.application.port;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public interface BoostStore {

    record Boost(double multiplier, Instant expiresAt) {

        public Boost {
            Objects.requireNonNull(expiresAt, "expiresAt");
            if (!Double.isFinite(multiplier) || multiplier <= 0.0d) {
                throw new IllegalArgumentException(
                        "a boost multiplier must be a finite number above zero, got: " + multiplier);
            }
        }

        public boolean isLiveAt(Instant now) {
            Objects.requireNonNull(now, "now");
            return now.isBefore(expiresAt);
        }
    }

    Optional<Boost> find(UUID owner);

    void put(UUID owner, Boost boost);

    void clear(UUID owner);
}
