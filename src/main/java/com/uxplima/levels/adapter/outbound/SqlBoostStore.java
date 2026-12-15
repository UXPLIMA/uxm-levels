package com.uxplima.levels.adapter.outbound;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.levels.application.port.BoostStore;
import com.uxplima.uxmlib.storage.sql.Database;
import com.uxplima.uxmlib.storage.sync.DataSynchronizer;
import org.slf4j.Logger;

public final class SqlBoostStore implements BoostStore, Listener {

    private static final List<String> COLUMNS = List.of("player_id", "multiplier", "expires_at_ms");
    private final String table;
    private final String selectSql;
    private final String deleteSql;

    private final Database database;
    private final Logger logger;
    private final Map<UUID, Optional<Boost>> online = new ConcurrentHashMap<>();
    private final DataSynchronizer sync;

    static final String CHANNEL = "uxmlevels:boost";

    public SqlBoostStore(Database database, String table, Logger logger, DataSynchronizer sync) {
        this.sync = Objects.requireNonNull(sync, "sync");
        this.table = Objects.requireNonNull(table, "table");
        this.selectSql = "SELECT multiplier, expires_at_ms FROM " + table + " WHERE player_id = ?";
        this.deleteSql = "DELETE FROM " + table + " WHERE player_id = ?";
        this.database = Objects.requireNonNull(database, "database");
        this.logger = Objects.requireNonNull(logger, "logger");
        sync.subscribe(CHANNEL, this::heard);
    }

    @Override
    public Optional<Boost> find(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        Optional<Boost> held = online.get(owner);
        if (held != null) {
            return held;
        }
        return database.transaction(sql -> read(sql, owner));
    }

    @Override
    public void put(UUID owner, Boost boost) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(boost, "boost");
        String upsert = database.dialect().upsert(table, "player_id", COLUMNS);
        database.inTransaction(sql -> sql.update(upsert, statement -> {
            statement.setString(1, owner.toString());
            statement.setDouble(2, boost.multiplier());
            statement.setLong(3, boost.expiresAt().toEpochMilli());
        }));
        online.computeIfPresent(owner, (ignored, previous) -> Optional.of(boost));
        tell(owner);
    }

    @Override
    public void clear(UUID owner) {
        Objects.requireNonNull(owner, "owner");
        database.inTransaction(sql -> sql.update(deleteSql, statement -> statement.setString(1, owner.toString())));
        online.computeIfPresent(owner, (ignored, previous) -> Optional.empty());
        tell(owner);
    }

    private void tell(UUID owner) {
        try {
            sync.publish(CHANNEL, owner.toString());
        } catch (RuntimeException notTold) {
            logger.warn("Cannot tell the network that the boost of {} changed", owner, notTold);
        }
    }

    private void heard(String message) {
        UUID owner = UUID.fromString(message);
        if (!online.containsKey(owner)) {
            return;
        }
        Optional<Boost> fresh = database.transaction(sql -> read(sql, owner));
        online.computeIfPresent(owner, (ignored, previous) -> fresh);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        UUID player = event.getUniqueId();
        try {
            online.put(player, database.transaction(sql -> read(sql, player)));
        } catch (RuntimeException readFailed) {
            logger.warn("Cannot read the boost of {}; they start without one", player, readFailed);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        online.remove(event.getPlayer().getUniqueId());
    }

    private Optional<Boost> read(com.uxplima.uxmlib.storage.sql.TxSql sql, UUID owner) {
        return sql.queryFirst(
                selectSql,
                statement -> statement.setString(1, owner.toString()),
                row -> new Boost(row.getDouble("multiplier"), Instant.ofEpochMilli(row.getLong("expires_at_ms"))));
    }
}
