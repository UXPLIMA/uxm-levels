package com.uxplima.levels.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.levels.adapter.outbound.BukkitPermissionMultipliers;
import com.uxplima.levels.adapter.outbound.ProgressHud;
import com.uxplima.uxmlib.common.KeyedCooldowns;

public final class SessionListener implements Listener {

    private final ProgressHud hud;
    private final BukkitPermissionMultipliers permissions;
    private final KeyedCooldowns<String> cooldowns;
    private final ActivityLog activity;
    private final EarningReports reports;

    public SessionListener(
            ProgressHud hud,
            BukkitPermissionMultipliers permissions,
            KeyedCooldowns<String> cooldowns,
            ActivityLog activity,
            EarningReports reports) {
        this.hud = Objects.requireNonNull(hud, "hud");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.cooldowns = Objects.requireNonNull(cooldowns, "cooldowns");
        this.activity = Objects.requireNonNull(activity, "activity");
        this.reports = Objects.requireNonNull(reports, "reports");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        permissions.refresh(player.getUniqueId());
        activity.seen(player.getUniqueId());
        hud.start(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        hud.stop(player);
        permissions.forget(player);
        cooldowns.forget(player);
        activity.forget(player);
        reports.forget(player);
    }
}
