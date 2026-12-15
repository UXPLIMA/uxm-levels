package com.uxplima.levels.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class PrestigeRuleTest {

    @Test
    void theDefaultBadgeReadsTheCount() {
        PrestigeRule rule = rule(Map.of());

        assertThat(rule.badgeAt(1)).isEqualTo("<warn>[1]");
        assertThat(rule.badgeAt(7)).isEqualTo("<warn>[7]");
    }

    @Test
    void aNamedBadgeReadsTheCountToo() {
        PrestigeRule rule = rule(Map.of(5, "<good>★ <prestige>"));

        assertThat(rule.badgeAt(5)).isEqualTo("<good>★ 5");
    }

    @Test
    void noPrestigeHasNoBadge() {
        assertThat(rule(Map.of()).badgeAt(0)).isEmpty();
    }

    private static PrestigeRule rule(Map<Integer, String> badges) {
        return new PrestigeRule(100, 0, 0, 10, 0.1, badges, "<warn>[<prestige>]");
    }
}
