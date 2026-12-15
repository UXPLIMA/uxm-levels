package com.uxplima.levels.domain;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.function.DoubleSupplier;
import java.util.regex.Pattern;

public record ExperienceEvent(
        String id,
        TrackId track,
        ExperienceTrigger trigger,
        ExperienceAmount amount,
        double chance,
        Duration cooldown,
        boolean actionBar) {

    private static final Pattern ID_SHAPE = Pattern.compile("[a-z0-9]([a-z0-9-]{0,46}[a-z0-9])?");

    public ExperienceEvent {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(trigger, "trigger");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(cooldown, "cooldown");
        if (!ID_SHAPE.matcher(id).matches()) {
            throw new IllegalArgumentException(
                    "an event id is 1 to 48 lower-case letters, digits and hyphens, got: " + id);
        }
        if (!Double.isFinite(chance) || chance < 0.0d || chance > 1.0d) {
            throw new IllegalArgumentException("chance must be between 0.0 and 1.0, got: " + chance);
        }
        if (cooldown.isNegative()) {
            throw new IllegalArgumentException("a cooldown must not be negative, got: " + cooldown);
        }
    }

    public String cooldownKey() {
        return track.value() + "/" + id.toLowerCase(Locale.ROOT);
    }

    public OptionalLong payFor(Occurrence occurrence, DoubleSupplier random) {
        Objects.requireNonNull(occurrence, "occurrence");
        Objects.requireNonNull(random, "random");
        if (!trigger.matches(occurrence)) {
            return OptionalLong.empty();
        }
        if (chance < 1.0d && random.getAsDouble() >= chance) {
            return OptionalLong.empty();
        }
        long paid = amount.roll(random);
        if (occurrence instanceof Occurrence.Crafted crafted) {
            return OptionalLong.of(paid * crafted.amount());
        }
        return OptionalLong.of(paid);
    }
}
