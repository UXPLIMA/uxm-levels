package com.uxplima.levels.adapter.inbound.gui;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.bukkit.entity.Player;

import com.uxplima.levels.application.port.Leaderboard;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class LeaderboardMenu {

    public static final String MENU = "top";

    public static final int ROWS = 6;

    private final Windows windows;
    private final Leaderboard leaderboard;

    private final int depth;

    public LeaderboardMenu(MenuBindings bindings, Windows windows, Leaderboard leaderboard, int depth) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
        if (depth < 1) {
            throw new IllegalArgumentException("a leaderboard holds at least one place, got: " + depth);
        }
        this.depth = depth;

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("levels:standings", LeaderboardMenu::rows);
        bindings.condition("levels:nobody", LeaderboardMenu::nobody);
    }

    public void open(Player player, Track track) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        List<Leaderboard.Standing> standings = leaderboard.top(track.id(), depth);
        windows.open(player, MENU, new Rows.Page.Top(track, standings));
    }

    private static List<Leaderboard.Standing> rows(MenuContext context) {
        return context.subject(Rows.Page.Top.class).rows();
    }

    private static boolean nobody(MenuContext context, Map<String, String> arguments) {
        return rows(context).isEmpty();
    }
}
