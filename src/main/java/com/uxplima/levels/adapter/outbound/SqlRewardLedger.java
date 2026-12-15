package com.uxplima.levels.adapter.outbound;

import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.levels.application.port.RewardLedger;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.storage.sql.Database;

public final class SqlRewardLedger implements RewardLedger {

    private final String selectSql;
    private final String selectOneSql;
    private final String insertSql;
    private final String deleteSql;

    private final Database database;
    private final Map<UUID, Object> locks = new ConcurrentHashMap<>();

    public SqlRewardLedger(Database database, String table) {
        Objects.requireNonNull(table, "table");
        this.selectSql = "SELECT reward_id FROM " + table + " WHERE player_id = ? AND track_id = ?";
        this.selectOneSql =
                "SELECT reward_id FROM " + table + " WHERE player_id = ? AND track_id = ? AND reward_id = ?";
        this.insertSql = "INSERT INTO " + table + " (player_id, track_id, reward_id) VALUES (?, ?, ?)";
        this.deleteSql = "DELETE FROM " + table + " WHERE player_id = ? AND track_id = ?";
        this.database = Objects.requireNonNull(database, "database");
    }

    @Override
    public Set<String> claimed(UUID owner, TrackId track) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(track, "track");
        return Set.copyOf(database.transaction(sql -> new HashSet<>(sql.query(
                selectSql,
                statement -> {
                    statement.setString(1, owner.toString());
                    statement.setString(2, track.value());
                },
                row -> row.getString("reward_id")))));
    }

    @Override
    public boolean claim(UUID owner, TrackId track, String rewardId) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(rewardId, "rewardId");
        synchronized (locks.computeIfAbsent(owner, ignored -> new Object())) {
            return database.transaction(sql -> {
                boolean already = sql.queryFirst(
                                selectOneSql,
                                statement -> {
                                    statement.setString(1, owner.toString());
                                    statement.setString(2, track.value());
                                    statement.setString(3, rewardId);
                                },
                                row -> row.getString("reward_id"))
                        .isPresent();
                if (already) {
                    return false;
                }
                sql.update(insertSql, statement -> {
                    statement.setString(1, owner.toString());
                    statement.setString(2, track.value());
                    statement.setString(3, rewardId);
                });
                return true;
            });
        }
    }

    @Override
    public void clear(UUID owner, TrackId track) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(track, "track");
        synchronized (locks.computeIfAbsent(owner, ignored -> new Object())) {
            database.inTransaction(sql -> sql.update(deleteSql, statement -> {
                statement.setString(1, owner.toString());
                statement.setString(2, track.value());
            }));
        }
    }

    public void forget(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        locks.remove(owner);
    }
}
