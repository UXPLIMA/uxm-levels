package com.uxplima.levels.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.levels.application.port.PermissionMultipliers;
import com.uxplima.levels.application.port.RulesSource;
import com.uxplima.levels.domain.PermissionMultiplier;
import com.uxplima.levels.domain.Track;
import com.uxplima.levels.domain.TrackId;

public final class BukkitPermissionMultipliers implements PermissionMultipliers {

    private static final String ALL_TRACKS = "uxmlevels.track.*";

    private final Server server;
    private final RulesSource rules;
    private final Map<UUID, Double> cached = new ConcurrentHashMap<>();
    private final Map<UUID, Set<TrackId>> earnable = new ConcurrentHashMap<>();

    public BukkitPermissionMultipliers(Server server, RulesSource rules) {
        this.server = Objects.requireNonNull(server, "server");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    @Override
    public double bestFor(UUID player) {
        Objects.requireNonNull(player, "player");
        return cached.getOrDefault(player, 1.0d);
    }

    @Override
    public boolean mayEarn(UUID player, TrackId track) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        Set<TrackId> held = earnable.get(player);
        return held == null || held.contains(track);
    }

    @Override
    public void refresh(UUID player) {
        Objects.requireNonNull(player, "player");
        Player online = server.getPlayer(player);
        if (online == null) {
            cached.remove(player);
            earnable.remove(player);
            return;
        }
        List<String> held = new ArrayList<>();
        for (PermissionMultiplier candidate : rules.current().permissionMultipliers()) {
            if (online.hasPermission(candidate.node())) {
                held.add(candidate.node());
            }
        }
        cached.put(player, rules.current().bestPermissionMultiplier(held));
        List<String> tracks = new ArrayList<>();
        for (Track track : rules.current().orderedTracks()) {
            if (mayEarn(online, track.earnPermission())) {
                tracks.add(track.earnPermission());
            }
        }
        earnable.put(player, rules.current().earnableTracks(tracks));
    }

    @Override
    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        cached.remove(player);
        earnable.remove(player);
    }

    private static boolean mayEarn(Player online, String node) {
        if (online.isPermissionSet(node)) {
            return online.hasPermission(node);
        }
        if (online.isPermissionSet(ALL_TRACKS)) {
            return online.hasPermission(ALL_TRACKS);
        }
        return true;
    }

    public int tracked() {
        return cached.size();
    }
}
