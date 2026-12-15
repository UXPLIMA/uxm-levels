package com.uxplima.levels.application.port;

import java.util.UUID;

import com.uxplima.levels.domain.TrackId;

public interface PermissionMultipliers {

    double bestFor(UUID player);

    boolean mayEarn(UUID player, TrackId track);

    void refresh(UUID player);

    void forget(UUID player);
}
