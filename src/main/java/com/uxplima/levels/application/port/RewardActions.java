package com.uxplima.levels.application.port;

import java.util.UUID;

import com.uxplima.levels.domain.Reward;

@FunctionalInterface
public interface RewardActions {

    void give(UUID player, Reward reward);
}
