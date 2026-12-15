package com.uxplima.levels.domain;

import java.util.Objects;

public record Track(TrackId id, String displayName, String icon, LevelCurve curve, HudSurfaces hud) {

    public Track {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(displayName, "displayName");
        Objects.requireNonNull(icon, "icon");
        Objects.requireNonNull(curve, "curve");
        Objects.requireNonNull(hud, "hud");
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("the display name of track " + id + " must not be blank");
        }
        if (icon.isBlank()) {
            throw new IllegalArgumentException("the icon of track " + id + " must not be blank");
        }
    }

    public String earnPermission() {
        return "uxmlevels.track." + id.value();
    }
}
