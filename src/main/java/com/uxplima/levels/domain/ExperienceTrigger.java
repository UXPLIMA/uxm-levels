package com.uxplima.levels.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public sealed interface ExperienceTrigger {

    String keyword();

    default boolean matches(Occurrence occurrence) {
        Objects.requireNonNull(occurrence, "occurrence");
        return switch (this) {
            case Playtime ignored -> occurrence instanceof Occurrence.Played;
            case Mining mining ->
                occurrence instanceof Occurrence.Mined mined && accepts(mining.blocks(), mined.block());
            case Combat combat ->
                occurrence instanceof Occurrence.Killed killed && accepts(combat.victims(), killed.victim());
            case Fishing fishing ->
                occurrence instanceof Occurrence.Fished fished && accepts(fishing.catches(), fished.caught());
            case Eating eating -> occurrence instanceof Occurrence.Ate ate && accepts(eating.foods(), ate.food());
            case Crafting crafting ->
                occurrence instanceof Occurrence.Crafted crafted && accepts(crafting.results(), crafted.result());
            case Chat chat -> occurrence instanceof Occurrence.Spoke spoke && spoke.length() >= chat.minimumLength();
        };
    }

    private static boolean accepts(Set<String> filter, String subject) {
        return filter.isEmpty() || filter.contains(subject.toLowerCase(Locale.ROOT));
    }

    private static Set<String> normalise(Set<String> filter) {
        Objects.requireNonNull(filter, "filter");
        return filter.stream()
                .map(entry -> entry.trim().toLowerCase(Locale.ROOT))
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    record Playtime() implements ExperienceTrigger {

        @Override
        public String keyword() {
            return "playtime";
        }
    }

    record Mining(Set<String> blocks) implements ExperienceTrigger {

        public Mining {
            blocks = normalise(blocks);
        }

        @Override
        public String keyword() {
            return "mining";
        }
    }

    record Combat(Set<String> victims) implements ExperienceTrigger {

        public Combat {
            victims = normalise(victims);
        }

        @Override
        public String keyword() {
            return "combat";
        }
    }

    record Fishing(Set<String> catches) implements ExperienceTrigger {

        public Fishing {
            catches = normalise(catches);
        }

        @Override
        public String keyword() {
            return "fishing";
        }
    }

    record Eating(Set<String> foods) implements ExperienceTrigger {

        public Eating {
            foods = normalise(foods);
        }

        @Override
        public String keyword() {
            return "eating";
        }
    }

    record Crafting(Set<String> results) implements ExperienceTrigger {

        public Crafting {
            results = normalise(results);
        }

        @Override
        public String keyword() {
            return "crafting";
        }
    }

    record Chat(int minimumLength) implements ExperienceTrigger {

        public Chat {
            if (minimumLength < 0) {
                throw new IllegalArgumentException("a minimum length must not be negative, got: " + minimumLength);
            }
        }

        @Override
        public String keyword() {
            return "chat";
        }
    }
}
