package com.uxplima.levels.adapter.outbound;

import java.util.Objects;

import org.bukkit.OfflinePlayer;

import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.board.BoardAnswers;
import com.uxplima.uxmlib.board.BoardPeriod;
import com.uxplima.uxmlib.board.Leaderboard;
import org.jspecify.annotations.Nullable;

public final class BoardPlaceholders {

    private static final String VALUE_PREFIX = "value_";
    private static final String ALL_TIME_SUFFIX = "_" + BoardPeriod.ALLTIME.word();

    private final BoardAnswers answers;
    private final Leaderboard leaderboard;
    private final ViewProgress views;

    public BoardPlaceholders(BoardAnswers answers, Leaderboard leaderboard, ViewProgress views) {
        this.answers = Objects.requireNonNull(answers, "answers");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard");
        this.views = Objects.requireNonNull(views, "views");
    }

    public boolean isBoardKey(String key) {
        return answers.handles(key);
    }

    public @Nullable String answer(@Nullable OfflinePlayer reader, String key) {
        if (reader != null && key.startsWith(VALUE_PREFIX) && key.endsWith(ALL_TIME_SUFFIX)) {
            String word = key.substring(VALUE_PREFIX.length(), key.length() - ALL_TIME_SUFFIX.length());
            var board = leaderboard.board(word).filter(found -> leaderboard.runs(found, BoardPeriod.ALLTIME));
            if (board.isPresent()) {
                return String.valueOf(views.of(reader.getUniqueId(), new TrackId(word))
                        .map(ViewProgress.View::level)
                        .orElse(0));
            }
        }
        return reader == null
                ? answers.answer(null, null, key)
                : answers.answer(reader.getUniqueId(), reader.getName(), key);
    }
}
