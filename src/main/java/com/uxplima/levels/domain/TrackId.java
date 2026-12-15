package com.uxplima.levels.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record TrackId(String value) implements Comparable<TrackId> {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9]([a-z0-9-]{0,30}[a-z0-9])?");

    public TrackId {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "a track id is 1 to 32 lower-case letters, digits and hyphens, and does not start or end "
                            + "with a hyphen, got: " + value);
        }
    }

    public static TrackId of(String text) {
        Objects.requireNonNull(text, "text");
        return new TrackId(text.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    public int compareTo(TrackId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
