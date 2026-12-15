package com.uxplima.levels.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.application.port.Leaderboard;
import com.uxplima.levels.domain.Reward;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.menu.runtime.MenuContext;

public final class Rows {

    private Rows() {}

    public record TrackRow(int index, ViewProgress.View view) {

        public TrackRow {
            Objects.requireNonNull(view, "view");
            if (index < 0) {
                throw new IllegalArgumentException("a row index starts at zero, got: " + index);
            }
        }
    }

    public record RewardRow(int index, Reward reward, int level, boolean taken) {

        public RewardRow {
            Objects.requireNonNull(reward, "reward");
            if (index < 0) {
                throw new IllegalArgumentException("a row index starts at zero, got: " + index);
            }
        }
    }

    public sealed interface Page {

        Track track();

        record Rewards(Track track, List<RewardRow> rows) implements Page {

            public Rewards {
                Objects.requireNonNull(track, "track");
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }
        }

        record Top(Track track, List<Leaderboard.Standing> rows) implements Page {

            public Top {
                Objects.requireNonNull(track, "track");
                rows = List.copyOf(Objects.requireNonNull(rows, "rows"));
            }
        }
    }

    public static Optional<Leaderboard.Standing> standingOf(MenuContext context) {
        Objects.requireNonNull(context, "context");
        return context.entry().filter(Leaderboard.Standing.class::isInstance).map(Leaderboard.Standing.class::cast);
    }

    public static Optional<TrackRow> trackRowOf(MenuContext context) {
        Objects.requireNonNull(context, "context");
        return context.entry().filter(TrackRow.class::isInstance).map(TrackRow.class::cast);
    }

    public static Optional<RewardRow> rewardRowOf(MenuContext context) {
        Objects.requireNonNull(context, "context");
        return context.entry().filter(RewardRow.class::isInstance).map(RewardRow.class::cast);
    }

    public static Optional<ViewProgress.View> viewOf(MenuContext context) {
        return trackRowOf(context).map(TrackRow::view);
    }

    public static Optional<Track> trackOf(MenuContext context) {
        Objects.requireNonNull(context, "context");
        Optional<Track> ofRow = viewOf(context).map(ViewProgress.View::track);
        if (ofRow.isPresent()) {
            return ofRow;
        }
        return context.subjectRaw()
                .filter(Page.class::isInstance)
                .map(Page.class::cast)
                .map(Page::track);
    }
}
