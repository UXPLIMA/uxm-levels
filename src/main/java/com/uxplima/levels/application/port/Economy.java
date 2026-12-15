package com.uxplima.levels.application.port;

import java.util.UUID;

public interface Economy {

    boolean isPresent();

    boolean has(UUID player, double amount);

    boolean withdraw(UUID player, double amount);
}
