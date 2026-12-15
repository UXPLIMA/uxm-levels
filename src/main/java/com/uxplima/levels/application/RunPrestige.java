package com.uxplima.levels.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.levels.application.port.Economy;
import com.uxplima.levels.application.port.ProgressRepository;
import com.uxplima.levels.application.port.RewardLedger;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.PrestigeRule;
import com.uxplima.levels.domain.Progress;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;

public final class RunPrestige {

    public sealed interface Outcome {

        record Prestiged(TrackId track, int prestige, double multiplier, String badge) implements Outcome {

            public Prestiged {
                Objects.requireNonNull(track, "track");
                Objects.requireNonNull(badge, "badge");
            }
        }

        record LevelTooLow(TrackId track, int required, int held) implements Outcome {

            public LevelTooLow {
                Objects.requireNonNull(track, "track");
            }
        }

        record MaximumReached(TrackId track, int maximum) implements Outcome {

            public MaximumReached {
                Objects.requireNonNull(track, "track");
            }
        }

        record NotEnoughExperience(TrackId track, long required, long held) implements Outcome {

            public NotEnoughExperience {
                Objects.requireNonNull(track, "track");
            }
        }

        record NoEconomy(TrackId track, double cost) implements Outcome {

            public NoEconomy {
                Objects.requireNonNull(track, "track");
            }
        }

        record CannotAfford(TrackId track, double cost) implements Outcome {

            public CannotAfford {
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
    private final Economy economy;

    public RunPrestige(RulesSource rules, ProgressRepository repository, RewardLedger ledger, Economy economy) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.economy = Objects.requireNonNull(economy, "economy");
    }

    public Outcome run(UUID player, TrackId track) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");

        Optional<Track> found = rules.current().track(track);
        if (found.isEmpty()) {
            return new Outcome.UnknownTrack(track);
        }
        Track subject = found.get();
        PrestigeRule rule = rules.current().prestige();
        Progress held = repository.find(player, track);

        if (!rule.hasRoom(held)) {
            return new Outcome.MaximumReached(track, rule.maximumPrestige());
        }
        int level = held.levelOn(subject.curve());
        int required = Math.min(rule.requiredLevel(), subject.curve().maximumLevel());
        if (level < required) {
            return new Outcome.LevelTooLow(track, required, level);
        }
        if (held.experience() < rule.experienceCost()) {
            return new Outcome.NotEnoughExperience(track, rule.experienceCost(), held.experience());
        }
        if (rule.moneyCost() > 0.0d) {
            if (!economy.isPresent()) {
                return new Outcome.NoEconomy(track, rule.moneyCost());
            }
            if (!economy.withdraw(player, rule.moneyCost())) {
                return new Outcome.CannotAfford(track, rule.moneyCost());
            }
        }

        ProgressRepository.Applied applied = repository.apply(player, track, Progress::prestiged);
        ledger.clear(player, track);

        int prestige = applied.after().prestige();
        return new Outcome.Prestiged(track, prestige, rule.multiplierAt(prestige), rule.badgeAt(prestige));
    }
}
