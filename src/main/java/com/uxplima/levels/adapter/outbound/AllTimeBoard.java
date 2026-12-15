package com.uxplima.levels.adapter.outbound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.UUID;

import com.uxplima.levels.application.port.Leaderboard;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.board.Ranked;
import com.uxplima.uxmlib.board.Snapshot;

public final class AllTimeBoard implements Snapshot {

    private final CachedLeaderboard cached;
    private final TrackId track;

    public AllTimeBoard(CachedLeaderboard cached, TrackId track) {
        this.cached = Objects.requireNonNull(cached, "cached");
        this.track = Objects.requireNonNull(track, "track");
    }

    @Override
    public List<Ranked> top(int limit) {
        return cached.top(track, limit).stream()
                .map(standing -> new Ranked(
                        standing.player(), standing.name().isEmpty() ? null : standing.name(), standing.experience()))
                .toList();
    }

    @Override
    public Map<Long, Integer> countByScore() {
        Map<Long, Integer> counted = new HashMap<>();
        for (Leaderboard.Standing standing : cached.top(track, cached.size())) {
            counted.merge(standing.experience(), 1, Integer::sum);
        }
        return counted;
    }

    @Override
    public OptionalLong scoreOf(UUID player) {
        OptionalInt position = cached.positionOf(player, track);
        if (position.isEmpty()) {
            return OptionalLong.empty();
        }
        List<Leaderboard.Standing> top = cached.top(track, position.getAsInt());
        return top.size() < position.getAsInt()
                ? OptionalLong.empty()
                : OptionalLong.of(top.get(position.getAsInt() - 1).experience());
    }
}
