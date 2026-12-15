package com.uxplima.levels.application.port;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

import com.uxplima.levels.domain.Progress;
import com.uxplima.levels.domain.TrackId;

public interface ProgressRepository {

    record Applied(Progress before, Progress after) {

        public Applied {
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
        }
    }

    Progress find(UUID owner, TrackId track);

    Optional<Progress> peek(UUID owner, TrackId track);

    Map<TrackId, Progress> findAll(UUID owner);

    Applied apply(UUID owner, TrackId track, UnaryOperator<Progress> change);

    void rememberName(UUID owner, String name);
}
