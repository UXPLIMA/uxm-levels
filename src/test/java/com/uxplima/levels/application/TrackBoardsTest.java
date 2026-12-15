package com.uxplima.levels.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;

import com.uxplima.levels.adapter.outbound.LevelsBoardText;
import com.uxplima.levels.domain.HudSurfaces;
import com.uxplima.levels.domain.LevelCurve;
import com.uxplima.levels.domain.LevelsRules;
import com.uxplima.levels.domain.PrestigeRule;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.board.Board;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.Ranked;
import com.uxplima.uxmlib.board.Snapshot;
import org.junit.jupiter.api.Test;

class TrackBoardsTest {

    private static final UUID ALEX = UUID.randomUUID();
    private static final TrackId MAIN = TrackId.of("main");
    private static final TrackId MINING = TrackId.of("mining");

    private static Track track(TrackId id) {
        return new Track(id, id.value(), "STONE", LevelCurve.of(5, 100, 2.0), HudSurfaces.none());
    }

    private static LevelsRules rules(Track... tracks) {
        Map<TrackId, Track> byId = new java.util.LinkedHashMap<>();
        for (Track track : tracks) {
            byId.put(track.id(), track);
        }
        return new LevelsRules(
                byId,
                List.of(),
                Map.of(),
                new PrestigeRule(5, 0, 0, 3, 0.1, Map.of(1, "<gold>I"), "<gray>*"),
                1.0,
                List.of(),
                0);
    }

    private static final Snapshot NOBODY = new Snapshot() {
        @Override
        public List<Ranked> top(int limit) {
            return List.of();
        }

        @Override
        public Map<Long, Integer> countByScore() {
            return Map.of();
        }

        @Override
        public OptionalLong scoreOf(UUID player) {
            return OptionalLong.empty();
        }
    };

    @Test
    void aBoardForEveryTrackTheRulesHaveNow() {
        LevelsRules[] now = {rules(track(MAIN))};
        TrackBoards tracks = new TrackBoards(() -> now[0], track -> NOBODY);

        assertThat(tracks.boards()).extracting(Board::word).containsExactly("main");
        now[0] = rules(track(MAIN), track(MINING));
        assertThat(tracks.boards()).extracting(Board::word).containsExactlyInAnyOrder("main", "mining");
        assertThat(tracks.board(MAIN).counts(BoardPeriod.ALLTIME))
                .as("all time is who is ahead now, not a count")
                .isFalse();
    }

    @Test
    void earnedExperienceCountsAndAResetErases() {
        TrackBoards tracks = new TrackBoards(() -> rules(track(MAIN)), track -> NOBODY);
        List<String> added = new ArrayList<>();
        List<UUID> erased = new ArrayList<>();
        ExperienceBoards boards = new ExperienceBoards(
                tracks, (player, board, amount) -> added.add(board.word() + "=" + amount), erased::add);

        boards.earned(ALEX, MAIN, 40);
        boards.earned(ALEX, MAIN, 0);
        boards.erase(ALEX);

        assertThat(added).containsExactly("main=40");
        assertThat(erased).containsExactly(ALEX);
    }

    @Test
    void allTimeIsShownAsTheLevelAndAPeriodAsExperience() {
        Track main = track(MAIN);
        TrackBoards tracks = new TrackBoards(() -> rules(main), track -> NOBODY);
        LevelsBoardText text = new LevelsBoardText((key, reader, values) -> key.name(), tracks);
        Board board = tracks.board(MAIN);

        assertThat(text.score(board, BoardPeriod.WEEKLY, 450, null)).isEqualTo("450");
        assertThat(text.score(board, BoardPeriod.ALLTIME, 450, null))
                .isEqualTo(String.valueOf(main.curve().levelFor(450)));
    }
}
