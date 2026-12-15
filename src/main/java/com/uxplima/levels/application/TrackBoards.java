package com.uxplima.levels.application;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.LevelsRules;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.Snapshot;

public final class TrackBoards {

    private record Made(LevelsRules rules, List<Board> boards) {}

    private final RulesSource rules;
    private final Function<TrackId, Snapshot> allTime;
    private volatile Made made;

    public TrackBoards(RulesSource rules, Function<TrackId, Snapshot> allTime) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.allTime = Objects.requireNonNull(allTime, "allTime");
        this.made = new Made(rules.current(), make(rules.current()));
    }

    public List<Board> boards() {
        LevelsRules now = rules.current();
        Made last = made;
        if (last.rules() != now) {
            last = new Made(now, make(now));
            made = last;
        }
        return last.boards();
    }

    public Board board(TrackId track) {
        return Board.counter(Objects.requireNonNull(track, "track").value()).withAllTime(allTime.apply(track));
    }

    public Optional<Track> trackOf(Board board) {
        return rules.current().track(new TrackId(board.word()));
    }

    private List<Board> make(LevelsRules now) {
        return now.orderedTracks().stream().map(track -> board(track.id())).toList();
    }
}
