package com.uxplima.levels.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;

import org.bukkit.entity.Player;

import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.application.port.Leaderboard;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.common.Numbers;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.runtime.MenuActionContext;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class MainMenu {

    public static final String MENU = "main";

    public static final int ROWS = 5;

    private final Windows windows;
    private final ViewProgress views;
    private final RewardsMenu rewards;
    private final LeaderboardMenu leaderboard;

    public MainMenu(
            MenuBindings bindings,
            Windows windows,
            ViewProgress views,
            RewardsMenu rewards,
            LeaderboardMenu leaderboard) {
        this.windows = Objects.requireNonNull(windows, "windows");
        this.views = Objects.requireNonNull(views, "views");
        this.rewards = Objects.requireNonNull(rewards, "rewards");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");

        Objects.requireNonNull(bindings, "bindings");
        bindings.list("levels:tracks", this::tracks);
        bindings.action("levels:rewards", this::openRewards);
        bindings.action("levels:top", this::openLeaderboard);
        registerTrackValues(bindings);
        registerStandingValues(bindings);
    }

    public void open(Player player) {
        Objects.requireNonNull(player, "player");
        windows.open(player, MENU, null);
    }

    private List<Rows.TrackRow> tracks(MenuContext context) {
        List<Rows.TrackRow> rows = new ArrayList<>();
        for (ViewProgress.View view : views.all(context.viewer().getUniqueId())) {
            rows.add(new Rows.TrackRow(rows.size(), view));
        }
        return List.copyOf(rows);
    }

    private void openRewards(MenuActionContext context) {
        Rows.trackRowOf(context.context())
                .ifPresent(row -> rewards.open(context.player(), row.view().track()));
    }

    private void openLeaderboard(MenuActionContext context) {
        Rows.trackRowOf(context.context())
                .ifPresent(row -> leaderboard.open(context.player(), row.view().track()));
    }

    private void registerTrackValues(MenuBindings bindings) {
        bindings.placeholder(
                "track", context -> ofTrack(context, track -> TrackText.read(context.viewer(), track.displayName())));
        bindings.placeholder(
                "track_id", context -> ofTrack(context, track -> track.id().value()));
        bindings.placeholder("track_icon", context -> ofTrack(context, Track::icon));
        bindings.placeholder(
                "maximum",
                context -> ofTrack(context, track -> text(track.curve().maximumLevel())));
        bindings.placeholder(
                "track_position",
                context ->
                        Rows.trackRowOf(context).map(row -> text(row.index())).orElse(""));
        bindings.placeholder("badge", context -> ofView(context, ViewProgress.View::badge));
        bindings.placeholder("level", context -> count(context, ViewProgress.View::level));
        bindings.placeholder("percent", context -> count(context, ViewProgress.View::percent));
        bindings.placeholder("prestige", context -> count(context, ViewProgress.View::prestige));
        bindings.placeholder("experience", context -> grouped(context, ViewProgress.View::experience));
        bindings.placeholder("into", context -> grouped(context, ViewProgress.View::into));
        bindings.placeholder("next", context -> grouped(context, ViewProgress.View::toNext));
        bindings.placeholder("cost", context -> grouped(context, view -> view.into() + view.toNext()));
        bindings.placeholder("multiplier", context -> ofView(context, view -> TrackText.decimal(view.multiplier())));
    }

    private void registerStandingValues(MenuBindings bindings) {
        bindings.placeholder("player", context -> ofStanding(context, standing -> standing.name()));
        bindings.placeholder(
                "player_id",
                context -> ofStanding(context, standing -> standing.player().toString()));
        bindings.placeholder("position", context -> ofStanding(context, standing -> text(standing.position())));
        bindings.placeholder(
                "top_experience", context -> ofStanding(context, standing -> Numbers.grouped(standing.experience())));
        bindings.placeholder("top_prestige", context -> ofStanding(context, standing -> text(standing.prestige())));
        bindings.placeholder("top_level", MainMenu::topLevel);
    }

    private static String topLevel(MenuContext context) {
        return Rows.trackOf(context)
                .flatMap(track -> Rows.standingOf(context)
                        .map(standing -> text(track.curve().levelFor(standing.experience()))))
                .orElse("");
    }

    private static String ofTrack(MenuContext context, Function<Track, String> of) {
        return Rows.trackOf(context).map(of).orElse("");
    }

    private static String ofView(MenuContext context, Function<ViewProgress.View, String> of) {
        return Rows.viewOf(context).map(of).orElse("");
    }

    private static String ofStanding(MenuContext context, Function<Leaderboard.Standing, String> of) {
        return Rows.standingOf(context).map(of).orElse("");
    }

    private static String count(MenuContext context, ToIntFunction<ViewProgress.View> of) {
        return ofView(context, view -> text(of.applyAsInt(view)));
    }

    private static String grouped(MenuContext context, ToLongFunction<ViewProgress.View> of) {
        return ofView(context, view -> Numbers.grouped(of.applyAsLong(view)));
    }

    private static String text(int number) {
        return String.valueOf(number);
    }
}
