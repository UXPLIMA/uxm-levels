package com.uxplima.levels.adapter.inbound.listener;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public final class ActivityLog implements Listener {

    private final Map<UUID, Long> lastSeenAt = new ConcurrentHashMap<>();

    public void seen(UUID player) {
        Objects.requireNonNull(player, "player");
        lastSeenAt.put(player, now());
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        lastSeenAt.remove(player);
    }

    public boolean isIdle(UUID player, Duration timeout) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(timeout, "timeout");
        if (timeout.isZero() || timeout.isNegative()) {
            return false;
        }
        Long last = lastSeenAt.get(player);
        return last != null && now() - last >= timeout.toMillis();
    }

    public int tracked() {
        return lastSeenAt.size();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) {
            return;
        }
        seen(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        seen(event.getPlayer().getUniqueId());
    }

    private static long now() {
        return System.nanoTime() / 1_000_000L;
    }
}
