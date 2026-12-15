package com.uxplima.levels.application;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.levels.application.port.ProgressRepository;
import com.uxplima.levels.application.port.RewardLedger;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.Progress;
import com.uxplima.levels.domain.Track;

public final class ResetPlayer {

    private final RulesSource rules;
    private final ProgressRepository repository;
    private final RewardLedger ledger;
    private final ExperienceBoards boards;

    public ResetPlayer(RulesSource rules, ProgressRepository repository, RewardLedger ledger, ExperienceBoards boards) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.ledger = Objects.requireNonNull(ledger, "ledger");
        this.boards = Objects.requireNonNull(boards, "boards");
    }

    public void reset(UUID player) {
        Objects.requireNonNull(player, "player");
        for (Track track : rules.current().orderedTracks()) {
            repository.apply(player, track.id(), held -> Progress.empty(player, track.id()));
            ledger.clear(player, track.id());
        }
        boards.erase(player);
    }
}
