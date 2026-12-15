package com.uxplima.levels.domain;

public record HudSurfaces(boolean experienceBar, boolean bossBar, boolean actionBar) {

    private static final HudSurfaces NONE = new HudSurfaces(false, false, false);

    public static HudSurfaces none() {
        return NONE;
    }

    public boolean any() {
        return experienceBar || bossBar || actionBar;
    }
}
