package com.uxplima.levels.adapter.outbound;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.UUID;

import com.uxplima.levels.application.port.Leaderboard;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.storage.sql.Database;
import org.slf4j.Logger;

public final class CachedLeaderboard implements Leaderboard, AutoCloseable {

    private final String querySql;

    private record Snapshot(List<Standing> standings, Map<UUID, Integer> positions) {}

    private final Database database;
    private final RulesSource rules;
    private final Logger logger;
    private final int size;
    private final TaskHandle task;

    private volatile Map<TrackId, Snapshot> snapshots = Map.of();

    public CachedLeaderboard(
            Database database,
            String nameTable,
            String progressTable,
            RulesSource rules,
            Scheduler scheduler,
            Logger logger,
            int size,
            Duration refresh) {
        Objects.requireNonNull(nameTable, "nameTable");
        Objects.requireNonNull(progressTable, "progressTable");
        this.querySql = "SELECT p.player_id AS player_id, p.experience AS experience, "
                + "p.prestige AS prestige, n.name AS name "
                + "FROM " + progressTable + " p LEFT JOIN " + nameTable + " n ON n.player_id = p.player_id "
                + "WHERE p.track_id = ? AND p.experience > 0 "
                + "ORDER BY p.experience DESC, p.player_id ASC LIMIT ?";
        this.database = Objects.requireNonNull(database, "database");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.logger = Objects.requireNonNull(logger, "logger");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(refresh, "refresh");
        if (size < 1) {
            throw new IllegalArgumentException("a leaderboard size must be at least 1, got: " + size);
        }
        this.size = size;
        this.task = scheduler.asyncTimer(Duration.ZERO, refresh, handle -> refresh());
    }

    @Override
    public List<Standing> top(TrackId track, int limit) {
        Objects.requireNonNull(track, "track");
        if (limit < 1) {
            throw new IllegalArgumentException("a limit must be at least 1, got: " + limit);
        }
        Snapshot snapshot = snapshots.get(track);
        if (snapshot == null) {
            return List.of();
        }
        List<Standing> standings = snapshot.standings();
        return standings.size() <= limit ? standings : List.copyOf(standings.subList(0, limit));
    }

    @Override
    public OptionalInt positionOf(UUID player, TrackId track) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        Snapshot snapshot = snapshots.get(track);
        if (snapshot == null) {
            return OptionalInt.empty();
        }
        Integer position = snapshot.positions().get(player);
        return position == null ? OptionalInt.empty() : OptionalInt.of(position);
    }

    public int size() {
        return size;
    }

    public void refresh() {
        Map<TrackId, Snapshot> built = new HashMap<>();
        for (Track track : rules.current().orderedTracks()) {
            try {
                built.put(track.id(), query(track.id()));
            } catch (RuntimeException queryFailed) {
                logger.warn("Cannot refresh the leaderboard of {}", track.id(), queryFailed);
                Snapshot previous = snapshots.get(track.id());
                if (previous != null) {
                    built.put(track.id(), previous);
                }
            }
        }
        this.snapshots = Map.copyOf(built);
    }

    @Override
    public void close() {
        task.cancel();
    }

    private Snapshot query(TrackId track) {
        List<Row> rows = database.transaction(sql -> sql.query(
                querySql,
                statement -> {
                    statement.setString(1, track.value());
                    statement.setInt(2, size);
                },
                row -> new Row(
                        UUID.fromString(row.getString("player_id")),
                        nameOf(UUID.fromString(row.getString("player_id")), row.getString("name")),
                        row.getLong("experience"),
                        row.getInt("prestige"))));

        List<Standing> standings = new ArrayList<>(rows.size());
        Map<UUID, Integer> positions = new HashMap<>(rows.size());
        for (int index = 0; index < rows.size(); index++) {
            Row row = rows.get(index);
            int position = index + 1;
            standings.add(new Standing(position, row.player(), row.name(), row.experience(), row.prestige()));
            positions.put(row.player(), position);
        }
        return new Snapshot(List.copyOf(standings), Map.copyOf(positions));
    }

    private static String nameOf(UUID player, java.lang.@org.jspecify.annotations.Nullable String stored) {
        String name = nameOrEmpty(stored);
        if (!name.isEmpty()) {
            return name;
        }
        String known = org.bukkit.Bukkit.getOfflinePlayer(player).getName();
        return known == null ? "" : known;
    }

    private static String nameOrEmpty(java.lang.@org.jspecify.annotations.Nullable String name) {
        return name == null ? "" : name;
    }

    private record Row(UUID player, String name, long experience, int prestige) {}
}
