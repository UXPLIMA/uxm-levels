package com.uxplima.levels.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.levels.application.port.ProgressRepository;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.LevelChange;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;

public final class AdjustExperience {

    public sealed interface Outcome {

        record Adjusted(LevelChange change) implements Outcome {

            public Adjusted {
                Objects.requireNonNull(change, "change");
            }
        }

        record UnknownTrack(TrackId track) implements Outcome {

            public UnknownTrack {
                Objects.requireNonNull(track, "track");
            }
        }

        record LevelOutOfRange(TrackId track, int asked, int maximum) implements Outcome {

            public LevelOutOfRange {
                Objects.requireNonNull(track, "track");
            }
        }
    }

    private final RulesSource rules;
    private final ProgressRepository repository;

    public AdjustExperience(RulesSource rules, ProgressRepository repository) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    public Outcome take(UUID player, TrackId track, long amount) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        if (amount < 0L) {
            throw new IllegalArgumentException("a removed amount must not be negative, got: " + amount);
        }
        Optional<Track> found = rules.current().track(track);
        if (found.isEmpty()) {
            return new Outcome.UnknownTrack(track);
        }
        ProgressRepository.Applied applied = repository.apply(player, track, before -> before.minus(amount));
        return new Outcome.Adjusted(
                new LevelChange(applied.before(), applied.after(), found.get().curve()));
    }

    public Outcome setLevel(UUID player, TrackId track, int level) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        Optional<Track> found = rules.current().track(track);
        if (found.isEmpty()) {
            return new Outcome.UnknownTrack(track);
        }
        Track subject = found.get();
        int maximum = subject.curve().maximumLevel();
        if (level < com.uxplima.levels.domain.LevelCurve.FIRST_LEVEL || level > maximum) {
            return new Outcome.LevelOutOfRange(track, level, maximum);
        }
        ProgressRepository.Applied applied =
                repository.apply(player, track, before -> before.atLevel(level, subject.curve()));
        return new Outcome.Adjusted(new LevelChange(applied.before(), applied.after(), subject.curve()));
    }
}
