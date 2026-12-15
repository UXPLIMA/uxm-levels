package com.uxplima.levels.domain;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public record LevelsRules(
        Map<TrackId, Track> tracks,
        List<ExperienceEvent> events,
        Map<TrackId, List<Reward>> rewards,
        PrestigeRule prestige,
        double globalMultiplier,
        List<PermissionMultiplier> permissionMultipliers,
        long hourlyCap) {

    public LevelsRules {
        Objects.requireNonNull(tracks, "tracks");
        Objects.requireNonNull(events, "events");
        Objects.requireNonNull(rewards, "rewards");
        Objects.requireNonNull(prestige, "prestige");
        Objects.requireNonNull(permissionMultipliers, "permissionMultipliers");
        if (!Double.isFinite(globalMultiplier) || globalMultiplier <= 0.0d) {
            throw new IllegalArgumentException(
                    "the global multiplier must be a finite number above zero, got: " + globalMultiplier);
        }
        if (hourlyCap < 0L) {
            throw new IllegalArgumentException("the hourly cap must not be negative, got: " + hourlyCap);
        }
        tracks = Map.copyOf(tracks);
        events = List.copyOf(events);
        permissionMultipliers = List.copyOf(permissionMultipliers);

        Map<TrackId, List<Reward>> sorted = new LinkedHashMap<>();
        for (Map.Entry<TrackId, List<Reward>> entry : rewards.entrySet()) {
            sorted.put(
                    entry.getKey(),
                    entry.getValue().stream()
                            .sorted(Comparator.comparingInt(Reward::level).thenComparing(Reward::id))
                            .toList());
        }
        rewards = Map.copyOf(sorted);
    }

    public Optional<Track> track(TrackId id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(tracks.get(id));
    }

    public List<Track> orderedTracks() {
        return tracks.values().stream().sorted(Comparator.comparing(Track::id)).toList();
    }

    public List<Reward> rewardsOf(TrackId track) {
        Objects.requireNonNull(track, "track");
        return rewards.getOrDefault(track, List.of());
    }

    public Optional<Reward> reward(TrackId track, String rewardId) {
        Objects.requireNonNull(rewardId, "rewardId");
        return rewardsOf(track).stream()
                .filter(reward -> reward.id().equals(rewardId))
                .findFirst();
    }

    public List<Reward> rewardsAtLevel(TrackId track, int level) {
        return rewardsOf(track).stream()
                .filter(reward -> reward.level() == level)
                .toList();
    }

    public List<ExperienceEvent> eventsFor(Occurrence occurrence) {
        Objects.requireNonNull(occurrence, "occurrence");
        return events.stream()
                .filter(event -> tracks.containsKey(event.track()))
                .filter(event -> event.trigger().matches(occurrence))
                .toList();
    }

    public Set<TrackId> earnableTracks(Collection<String> held) {
        Objects.requireNonNull(held, "held");
        return tracks.values().stream()
                .filter(track -> held.contains(track.earnPermission()))
                .map(Track::id)
                .collect(Collectors.toUnmodifiableSet());
    }

    public double bestPermissionMultiplier(Collection<String> held) {
        Objects.requireNonNull(held, "held");
        double best = 1.0d;
        for (PermissionMultiplier candidate : permissionMultipliers) {
            if (held.contains(candidate.node()) && candidate.value() > best) {
                best = candidate.value();
            }
        }
        return best;
    }
}
