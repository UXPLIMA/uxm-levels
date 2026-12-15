package com.uxplima.levels.adapter.outbound;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import net.kyori.adventure.text.Component;

import com.uxplima.levels.adapter.TrackText;
import com.uxplima.levels.application.ViewProgress;
import com.uxplima.levels.application.message.Keys;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.HudSurfaces;
import com.uxplima.levels.domain.Track;
import com.uxplima.uxmlib.hud.ActionBarManager;
import com.uxplima.uxmlib.hud.BossBarManager;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.scheduler.TaskHandle;
import com.uxplima.uxmlib.text.message.Messages;

public final class ProgressHud implements AutoCloseable {

    private final Server server;
    private final Scheduler scheduler;
    private final RulesSource rules;
    private final ViewProgress views;
    private final Messages messages;
    private final BossBarManager bossBars;
    private final ActionBarManager actionBars;

    private final Map<UUID, TaskHandle> tasks = new ConcurrentHashMap<>();
    private final Map<UUID, Long> quietUntil = new ConcurrentHashMap<>();

    private volatile Duration refresh;
    private volatile Duration gainNotice;

    public ProgressHud(
            Server server,
            Scheduler scheduler,
            RulesSource rules,
            ViewProgress views,
            Messages messages,
            BossBarManager bossBars,
            ActionBarManager actionBars,
            Duration refresh,
            Duration gainNotice) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.views = Objects.requireNonNull(views, "views");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.bossBars = Objects.requireNonNull(bossBars, "bossBars");
        this.actionBars = Objects.requireNonNull(actionBars, "actionBars");
        this.refresh = Objects.requireNonNull(refresh, "refresh");
        this.gainNotice = Objects.requireNonNull(gainNotice, "gainNotice");
    }

    public void reconfigure(Duration newRefresh, Duration newGainNotice) {
        this.refresh = Objects.requireNonNull(newRefresh, "newRefresh");
        this.gainNotice = Objects.requireNonNull(newGainNotice, "newGainNotice");
    }

    public void start(Player player) {
        Objects.requireNonNull(player, "player");
        stop(player.getUniqueId());
        bossBarFor(player);
        tasks.put(player.getUniqueId(), scheduler.entityTimer(player, refresh, refresh, handle -> paint(player)));
    }

    public void stop(UUID player) {
        Objects.requireNonNull(player, "player");
        TaskHandle running = tasks.remove(player);
        if (running != null) {
            running.cancel();
        }
        quietUntil.remove(player);
        bossBars.hide(player);
        actionBars.clear(player);
    }

    public void notifyGain(UUID player, Component notice) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(notice, "notice");
        Player online = server.getPlayer(player);
        if (online == null) {
            return;
        }
        Duration hold = gainNotice;
        quietUntil.put(player, System.nanoTime() / 1_000_000L + hold.toMillis());
        scheduler.entity(online, () -> actionBars.show(online, notice, hold));
    }

    @Override
    public void close() {
        tasks.values().forEach(TaskHandle::cancel);
        tasks.clear();
        quietUntil.clear();
        bossBars.close();
        actionBars.close();
    }

    private void paint(Player player) {
        UUID id = player.getUniqueId();
        for (Track track : rules.current().orderedTracks()) {
            HudSurfaces surfaces = track.hud();
            if (!surfaces.any()) {
                continue;
            }
            Optional<ViewProgress.View> view = views.of(id, track.id());
            if (view.isEmpty()) {
                continue;
            }
            if (surfaces.experienceBar()) {
                paintExperienceBar(player, view.get());
            }
            if (surfaces.actionBar() && isQuiet(id)) {
                actionBars.show(
                        player,
                        messages.render(player, Keys.HUD_ACTION_BAR, TrackText.tagsOf(view.get(), player)),
                        refresh.plusMillis(500L));
            }
        }
    }

    private static void paintExperienceBar(Player player, ViewProgress.View view) {
        player.setLevel(view.level());
        player.setExp((float) Math.min(0.999d, Math.max(0.0d, view.fraction())));
    }

    private void bossBarFor(Player player) {
        Optional<Track> claiming = rules.current().orderedTracks().stream()
                .filter(track -> track.hud().bossBar())
                .findFirst();
        if (claiming.isEmpty()) {
            return;
        }
        Track track = claiming.get();
        bossBars.dynamic(player, viewer -> bossBarTitle(viewer, track), viewer -> bossBarProgress(viewer, track));
    }

    private Component bossBarTitle(Player viewer, Track track) {
        return views.of(viewer.getUniqueId(), track.id())
                .map(view -> messages.render(viewer, Keys.HUD_BOSS_BAR, TrackText.tagsOf(view, viewer)))
                .orElseGet(Component::empty);
    }

    private Float bossBarProgress(Player viewer, Track track) {
        return views.of(viewer.getUniqueId(), track.id())
                .map(view -> (float) Math.min(1.0d, Math.max(0.0d, view.fraction())))
                .orElse(0.0f);
    }

    private boolean isQuiet(UUID player) {
        Long until = quietUntil.get(player);
        return until == null || System.nanoTime() / 1_000_000L >= until;
    }
}
