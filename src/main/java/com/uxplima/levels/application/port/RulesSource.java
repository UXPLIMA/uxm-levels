package com.uxplima.levels.application.port;

import com.uxplima.levels.domain.LevelsRules;

@FunctionalInterface
public interface RulesSource {

    LevelsRules current();
}
