package com.uxplima.levels.adapter.outbound;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.levels.application.port.ProgressRepository;
import com.uxplima.levels.domain.Progress;
import com.uxplima.levels.domain.TrackId;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sql.TxSql;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import org.slf4j.Logger;

public final class SqlProgressRepository implements ProgressRepository, Listener {

    private static final List<String> NAME_COLUMNS = List.of("player_id", "name");

    private final String nameTable;
    private final String updateOneSql;
    private final String insertOneSql;

    private final String selectOneSql;
    private final String selectAllSql;

    private final Database database;
    private final Logger logger;
    private final Map<UUID, Map<TrackId, Progress>> online = new ConcurrentHashMap<>();
    private final Map<UUID, Object> locks = new ConcurrentHashMap<>();
    private final DataSynchronizer sync;

    static final String CHANNEL = "uxmlevels:progress";

    public SqlProgressRepository(
            Database database, String nameTable, String progressTable, Logger logger, DataSynchronizer sync) {
        this.sync = Objects.requireNonNull(sync, "sync");
        this.nameTable = Objects.requireNonNull(nameTable, "nameTable");
        Objects.requireNonNull(progressTable, "progressTable");
        this.updateOneSql =
                "UPDATE " + progressTable + " SET experience = ?, prestige = ? WHERE player_id = ? AND track_id = ?";
        this.insertOneSql =
                "INSERT INTO " + progressTable + " (player_id, track_id, experience, prestige) VALUES (?, ?, ?, ?)";
        this.selectOneSql =
                "SELECT experience, prestige FROM " + progressTable + " WHERE player_id = ? AND track_id = ?";
        this.selectAllSql = "SELECT track_id, experience, prestige FROM " + progressTable + " WHERE player_id = ?";
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
        sync.subscribe(CHANNEL, this::heard);
    }

    @Override
    public Progress find(UUID owner, TrackId track) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(track, "track");
        Optional<Progress> held = peek(owner, track);
        if (held.isPresent()) {
            return held.get();
        }
        return database.transaction(sql -> readOne(sql, owner, track)).orElseGet(() -> Progress.empty(owner, track));
    }

    @Override
    public Optional<Progress> peek(UUID owner, TrackId track) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(track, "track");
        Map<TrackId, Progress> rows = online.get(owner);
        return rows == null ? Optional.empty() : Optional.ofNullable(rows.get(track));
    }

    @Override
    public Map<TrackId, Progress> findAll(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        Map<TrackId, Progress> rows = online.get(owner);
        if (rows != null) {
            return Map.copyOf(rows);
        }
        return Map.copyOf(database.transaction(sql -> readAll(sql, owner)));
    }

    @Override
    public Applied apply(UUID owner, TrackId track, UnaryOperator<Progress> change) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(track, "track");
        Objects.requireNonNull(change, "change");

        synchronized (lockFor(owner)) {
            Applied applied = database.transaction(sql -> {
                Progress before = readOne(sql, owner, track).orElseGet(() -> Progress.empty(owner, track));
                Progress after = Objects.requireNonNull(change.apply(before), "change returned null");
                if (!after.equals(before)) {
                    write(sql, after);
                }
                return new Applied(before, after);
            });
            Map<TrackId, Progress> rows = online.get(owner);
            if (rows != null) {
                rows.put(track, applied.after());
            }
            if (!applied.after().equals(applied.before())) {
                tell(owner);
            }
            return applied;
        }
    }

    private void tell(UUID owner) {
        try {
            sync.publish(CHANNEL, owner.toString());
        } catch (RuntimeException notTold) {
            logger.warn("Cannot tell the network that the levels of {} changed", owner, notTold);
        }
    }

    private void heard(String message) {
        UUID owner = UUID.fromString(message);
        if (!online.containsKey(owner)) {
            return;
        }
        synchronized (lockFor(owner)) {
            Map<TrackId, Progress> fresh = database.transaction(sql -> readAll(sql, owner));
            online.computeIfPresent(owner, (ignored, held) -> new ConcurrentHashMap<>(fresh));
        }
    }

    @Override
    public void rememberName(UUID owner, String name) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        String upsert = database.dialect().upsert(nameTable, "player_id", NAME_COLUMNS);
        database.inTransaction(sql -> sql.update(upsert, statement -> {
            statement.setString(1, owner.toString());
            statement.setString(2, name);
        }));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID player = event.getUniqueId();
        try {
            Map<TrackId, Progress> rows = database.transaction(sql -> readAll(sql, player));
            online.put(player, new ConcurrentHashMap<>(rows));
            rememberName(player, event.getName());
        } catch (RuntimeException readFailed) {
            logger.warn("Cannot read the levels of {}; they start from memory only", player, readFailed);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        online.remove(player);
        locks.remove(player);
    }

    private Object lockFor(UUID owner) {
        return locks.computeIfAbsent(owner, ignored -> new Object());
    }

    private Optional<Progress> readOne(TxSql sql, UUID owner, TrackId track) {
        return sql.queryFirst(
                selectOneSql,
                statement -> {
                    statement.setString(1, owner.toString());
                    statement.setString(2, track.value());
                },
                row -> new Progress(owner, track, row.getLong("experience"), row.getInt("prestige")));
    }

    private Map<TrackId, Progress> readAll(TxSql sql, UUID owner) {
        Map<TrackId, Progress> rows = new HashMap<>();
        for (Progress row :
                sql.query(selectAllSql, statement -> statement.setString(1, owner.toString()), toProgress(owner))) {
            rows.put(row.track(), row);
        }
        return rows;
    }

    private static com.uxplima.uxmlib.storage.sql.RowMapper<Progress> toProgress(UUID owner) {
        return row -> new Progress(
                owner, TrackId.of(row.getString("track_id")), row.getLong("experience"), row.getInt("prestige"));
    }

    private void write(TxSql sql, Progress progress) {
        int changed = sql.update(updateOneSql, statement -> {
            statement.setLong(1, progress.experience());
            statement.setInt(2, progress.prestige());
            statement.setString(3, progress.owner().toString());
            statement.setString(4, progress.track().value());
        });
        if (changed > 0) {
            return;
        }
        sql.update(insertOneSql, statement -> {
            statement.setString(1, progress.owner().toString());
            statement.setString(2, progress.track().value());
            statement.setLong(3, progress.experience());
            statement.setInt(4, progress.prestige());
        });
    }
}
