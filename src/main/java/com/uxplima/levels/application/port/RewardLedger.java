package com.uxplima.levels.application.port;

import java.util.Set;
import java.util.UUID;

import com.uxplima.levels.domain.TrackId;

public interface RewardLedger {

    Set<String> claimed(UUID owner, TrackId track);

    boolean claim(UUID owner, TrackId track, String rewardId);

    void clear(UUID owner, TrackId track);
}
