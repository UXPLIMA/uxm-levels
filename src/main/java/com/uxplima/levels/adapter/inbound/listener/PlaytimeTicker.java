package com.uxplima.levels.adapter.inbound.listener;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.levels.adapter.outbound.PluginSettings;
import com.uxplima.levels.application.AwardForEvent;
import com.uxplima.levels.domain.Occurrence;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import org.jspecify.annotations.Nullable;

public final class PlaytimeTicker implements AutoCloseable {

    private final Server server;
    private final Scheduler scheduler;
    private final PluginSettings settings;
    private final AwardForEvent awards;
    private final EarningReports reports;
    private final ActivityLog activity;

    private @Nullable TaskHandle running;

    public PlaytimeTicker(
            Server server,
            Scheduler scheduler,
            PluginSettings settings,
            AwardForEvent awards,
            EarningReports reports,
            ActivityLog activity) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.awards = Objects.requireNonNull(awards, "awards");
        this.reports = Objects.requireNonNull(reports, "reports");
        this.activity = Objects.requireNonNull(activity, "activity");
    }

    public void start() {
        close();
        Duration interval = settings.snapshot().experience().playtimeInterval();
        running = scheduler.globalTimer(interval, interval, handle -> tick());
    }

    public void reconfigure() {
        start();
    }

    @Override
    public void close() {
        if (running != null) {
            running.cancel();
            running = null;
        }
    }

    private void tick() {
        List<UUID> online =
                server.getOnlinePlayers().stream().map(Player::getUniqueId).toList();
        if (online.isEmpty()) {
            return;
        }
        scheduler.async(() -> pay(online));
    }

    private void pay(List<UUID> online) {
        Duration idleTimeout = settings.snapshot().experience().idleTimeout();
        for (UUID id : online) {
            if (activity.isIdle(id, idleTimeout)) {
                continue;
            }
            AwardForEvent.Result result = awards.run(id, new Occurrence.Played());
            reports.report(id, result);
        }
    }
}
