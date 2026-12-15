package com.uxplima.levels.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.levels.application.port.Leaderboard;
import com.uxplima.levels.application.port.ProgressRepository;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.LevelCurve;
import com.uxplima.levels.domain.LevelsRules;
import com.uxplima.levels.domain.Progress;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;

public final class ViewProgress {

    public record View(
            Track track,
            Progress progress,
            int level,
            long into,
            long toNext,
            double fraction,
            String badge,
            double multiplier,
            OptionalInt position,
            boolean atMaximum) {

        public View {
            Objects.requireNonNull(track, "track");
            Objects.requireNonNull(progress, "progress");
            Objects.requireNonNull(badge, "badge");
            Objects.requireNonNull(position, "position");
        }

        public long experience() {
            return progress.experience();
        }

        public int prestige() {
            return progress.prestige();
        }

        public int maximumLevel() {
            return track.curve().maximumLevel();
        }

        public int percent() {
            return (int) Math.floor(fraction * 100.0d);
        }
    }

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final GrantExperience grants;
    private final Leaderboard leaderboard;

    public ViewProgress(
            RulesSource rules, ProgressRepository repository, GrantExperience grants, Leaderboard leaderboard) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.grants = Objects.requireNonNull(grants, "grants");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
    }

    public Optional<View> of(UUID player, TrackId track) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        LevelsRules current = rules.current();
        return current.track(track).map(subject -> build(player, subject, current));
    }

    public List<View> all(UUID player) {
        Objects.requireNonNull(player, "player");
        LevelsRules current = rules.current();
        List<View> views = new ArrayList<>();
        for (Track track : current.orderedTracks()) {
            views.add(build(player, track, current));
        }
        return List.copyOf(views);
    }

    private View build(UUID player, Track track, LevelsRules current) {
        Progress progress = repository.peek(player, track.id()).orElseGet(() -> Progress.empty(player, track.id()));
        LevelCurve curve = track.curve();
        long experience = progress.experience();
        return new View(
                track,
                progress,
                curve.levelFor(experience),
                curve.progressInto(experience),
                curve.remainingToNext(experience),
                curve.fractionInto(experience),
                current.prestige().badgeAt(progress.prestige()),
                grants.multipliersFor(player, progress, current).total(),
                leaderboard.positionOf(player, track.id()),
                progress.isAtMaximum(curve));
    }
}
