package com.uxplima.levels.domain;

import java.util.function.DoubleSupplier;

public sealed interface ExperienceAmount {

    long roll(DoubleSupplier random);

    long ceiling();

    record Fixed(long amount) implements ExperienceAmount {

        public Fixed {
            if (amount < 0L) {
                throw new IllegalArgumentException("a fixed amount must not be negative, got: " + amount);
            }
        }

        @Override
        public long roll(DoubleSupplier random) {
            return amount;
        }

        @Override
        public long ceiling() {
            return amount;
        }
    }

    record Range(long minimum, long maximum) implements ExperienceAmount {

        public Range {
            if (minimum < 0L) {
                throw new IllegalArgumentException("a minimum amount must not be negative, got: " + minimum);
            }
            if (maximum < minimum) {
                throw new IllegalArgumentException(
                        "a maximum amount must not be below its minimum, got: " + minimum + " to " + maximum);
            }
        }

        @Override
        public long roll(DoubleSupplier random) {
            long span = maximum - minimum + 1L;
            long drawn = (long) (random.getAsDouble() * (double) span);
            return minimum + Math.min(drawn, span - 1L);
        }

        @Override
        public long ceiling() {
            return maximum;
        }
    }
}
