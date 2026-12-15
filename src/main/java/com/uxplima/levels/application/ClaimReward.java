package com.uxplima.levels.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.levels.application.port.ProgressRepository;
import com.uxplima.levels.application.port.RewardActions;
import com.uxplima.levels.application.port.RewardLedger;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.ClaimMode;
import com.uxplima.levels.domain.Progress;
import com.uxplima.levels.domain.Reward;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;

public final class ClaimReward {

    public sealed interface Outcome {

        record Claimed(Reward reward) implements Outcome {

            public Claimed {
                Objects.requireNonNull(reward, "reward");
            }
        }

        record AlreadyClaimed(Reward reward) implements Outcome {

            public AlreadyClaimed {
                Objects.requireNonNull(reward, "reward");
            }
        }

        record NotReached(Reward reward, int held) implements Outcome {

            public NotReached {
                Objects.requireNonNull(reward, "reward");
            }
        }

        record NotClaimable(Reward reward) implements Outcome {

            public NotClaimable {
                Objects.requireNonNull(reward, "reward");
            }
        }

        record UnknownReward(TrackId track, String rewardId) implements Outcome {

            public UnknownReward {
                Objects.requireNonNull(track, "track");
                Objects.requireNonNull(rewardId, "rewardId");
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
    private final RewardActions actions;

    public ClaimReward(RulesSource rules, ProgressRepository repository, RewardLedger ledger, RewardActions actions) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.actions = Objects.requireNonNull(actions, "actions");
    }

    public Outcome run(UUID player, TrackId track, String rewardId) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(rewardId, "rewardId");

        Optional<Track> foundTrack = rules.current().track(track);
        if (foundTrack.isEmpty()) {
            return new Outcome.UnknownTrack(track);
        }
        Optional<Reward> foundReward = rules.current().reward(track, rewardId);
        if (foundReward.isEmpty()) {
            return new Outcome.UnknownReward(track, rewardId);
        }
        Reward reward = foundReward.get();
        if (reward.claim() != ClaimMode.MANUAL) {
            return new Outcome.NotClaimable(reward);
        }

        Progress held = repository.find(player, track);
        int level = held.levelOn(foundTrack.get().curve());
        if (!reward.isReachedAt(level)) {
            return new Outcome.NotReached(reward, level);
        }
        if (!ledger.claim(player, track, reward.claimKey())) {
            return new Outcome.AlreadyClaimed(reward);
        }
        actions.give(player, reward);
        return new Outcome.Claimed(reward);
    }
}
