package com.uxplima.levels.domain;

import java.util.Objects;
import java.util.Optional;

public sealed interface Occurrence {

    Optional<String> subject();

    record Played() implements Occurrence {

        @Override
        public Optional<String> subject() {
            return Optional.empty();
        }
    }

    record Mined(String block, BlockRef where, boolean playerPlaced) implements Occurrence {

        public Mined {
            Objects.requireNonNull(block, "block");
            Objects.requireNonNull(where, "where");
        }

        @Override
        public Optional<String> subject() {
            return Optional.of(block);
        }
    }

    record Killed(String victim) implements Occurrence {

        public Killed {
            Objects.requireNonNull(victim, "victim");
        }

        @Override
        public Optional<String> subject() {
            return Optional.of(victim);
        }
    }

    record Fished(String caught) implements Occurrence {

        public Fished {
            Objects.requireNonNull(caught, "caught");
        }

        @Override
        public Optional<String> subject() {
            return Optional.of(caught);
        }
    }

    record Ate(String food) implements Occurrence {

        public Ate {
            Objects.requireNonNull(food, "food");
        }

        @Override
        public Optional<String> subject() {
            return Optional.of(food);
        }
    }

    record Crafted(String result, int amount) implements Occurrence {

        public Crafted {
            Objects.requireNonNull(result, "result");
            if (amount < 1) {
                throw new IllegalArgumentException("a crafted amount must be at least 1, got: " + amount);
            }
        }

        @Override
        public Optional<String> subject() {
            return Optional.of(result);
        }
    }

    record Spoke(int length) implements Occurrence {

        public Spoke {
            if (length < 0) {
                throw new IllegalArgumentException("a message length must not be negative, got: " + length);
            }
        }

        @Override
        public Optional<String> subject() {
            return Optional.empty();
        }
    }
}
