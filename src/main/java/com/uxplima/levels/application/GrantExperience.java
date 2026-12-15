package com.uxplima.levels.application;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.levels.application.port.BoostStore;
import com.uxplima.levels.application.port.PermissionMultipliers;
import com.uxplima.levels.application.port.ProgressRepository;
import com.uxplima.levels.application.port.RewardActions;
import com.uxplima.levels.application.port.RewardLedger;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.ClaimMode;
import com.uxplima.levels.domain.EarningWindow;
import com.uxplima.levels.domain.LevelChange;
import com.uxplima.levels.domain.LevelsRules;
import com.uxplima.levels.domain.Multipliers;
import com.uxplima.levels.domain.Progress;
import com.uxplima.levels.domain.Reward;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;

public final class GrantExperience {

    public enum Scaling {
        SCALED,

        EXACT
    }

    public sealed interface Outcome {

        record Granted(
                LevelChange change, long requested, long granted, Multipliers multipliers, List<Reward> automatic)
                implements Outcome {

            public Granted {
                Objects.requireNonNull(change, "change");
                Objects.requireNonNull(multipliers, "multipliers");
                automatic = List.copyOf(automatic);
            }
        }

        record CappedOut(TrackId track, long requested) implements Outcome {

            public CappedOut {
                Objects.requireNonNull(track, "track");
            }
        }

        record UnknownTrack(TrackId track) implements Outcome {

            public UnknownTrack {
                Objects.requireNonNull(track, "track");
            }
        }
    }

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final RewardLedger ledger;
    private final BoostStore boosts;
    private final PermissionMultipliers permissions;
    private final RewardActions actions;
    private final EarningWindow window;
    private final Clock clock;
    private final ExperienceBoards boards;

    public GrantExperience(
            RulesSource rules,
            ProgressRepository repository,
            RewardLedger ledger,
            BoostStore boosts,
            PermissionMultipliers permissions,
            RewardActions actions,
            EarningWindow window,
            Clock clock,
            ExperienceBoards boards) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.boosts = Objects.requireNonNull(boosts, "boosts");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.window = Objects.requireNonNull(window, "window");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    public Outcome run(UUID player, TrackId track, long amount, Scaling scaling) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(scaling, "scaling");
        if (amount < 0L) {
            throw new IllegalArgumentException("a granted amount must not be negative, got: " + amount);
        }

        LevelsRules current = rules.current();
        Optional<Track> found = current.track(track);
        if (found.isEmpty()) {
            return new Outcome.UnknownTrack(track);
        }
        Track subject = found.get();

        Progress held = repository.find(player, track);
        Multipliers multipliers = multipliersFor(player, held, current);
        long scaled = scaling == Scaling.SCALED ? multipliers.apply(amount) : amount;
        long granted = scaling == Scaling.SCALED
                ? window.allow(player, track, scaled, clock.millis(), current.hourlyCap())
                : scaled;
        if (granted <= 0L && scaled > 0L) {
            return new Outcome.CappedOut(track, amount);
        }

        long toAdd = granted;
        ProgressRepository.Applied applied =
                repository.apply(player, track, before -> before.plus(toAdd, subject.curve()));
        LevelChange change = new LevelChange(applied.before(), applied.after(), subject.curve());
        boards.earned(
                player, track, applied.after().experience() - applied.before().experience());

        return new Outcome.Granted(change, amount, granted, multipliers, giveAutomatic(player, current, change));
    }

    public Multipliers multipliersFor(UUID player, Progress held, LevelsRules current) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(current, "current");
        double temporary = boosts.find(player)
                .filter(boost -> boost.isLiveAt(clock.instant()))
                .map(BoostStore.Boost::multiplier)
                .orElse(1.0d);
        return new Multipliers(
                current.globalMultiplier(),
                permissions.bestFor(player),
                temporary,
                current.prestige().multiplierAt(held.prestige()));
    }

    private List<Reward> giveAutomatic(UUID player, LevelsRules current, LevelChange change) {
        if (!change.isLevelUp()) {
            return List.of();
        }
        TrackId track = change.after().track();
        List<Reward> given = new ArrayList<>();
        change.levelsGained().forEach(level -> {
            for (Reward reward : current.rewardsAtLevel(track, level)) {
                if (reward.claim() == ClaimMode.AUTOMATIC && ledger.claim(player, track, reward.claimKey())) {
                    given.add(reward);
                }
            }
        });
        given.forEach(reward -> actions.give(player, reward));
        return List.copyOf(given);
    }
}
