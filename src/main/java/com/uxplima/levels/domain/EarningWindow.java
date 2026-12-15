package com.uxplima.levels.domain;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class EarningWindow {

    private record Paid(long atMillis, long amount) {}

    private static final class Bucket {
        private final Deque<Paid> entries = new ArrayDeque<>();
        private long total;
    }

    private final long periodMillis;
    private final Map<UUID, Map<TrackId, Bucket>> history = new HashMap<>();

    public EarningWindow(long periodMillis) {
        if (periodMillis <= 0L) {
            throw new IllegalArgumentException("a window period must be positive, got: " + periodMillis);
        }
        this.periodMillis = periodMillis;
    }

    public synchronized long allow(UUID player, TrackId track, long wanted, long nowMillis, long ceiling) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        if (wanted < 0L) {
            throw new IllegalArgumentException("a wanted amount must not be negative, got: " + wanted);
        }
        if (ceiling <= 0L) {
            return wanted;
        }
        Bucket bucket = bucketOf(player, track);
        prune(bucket, nowMillis);
        long granted = Math.min(wanted, Math.max(0L, ceiling - bucket.total));
        if (granted > 0L) {
            bucket.entries.addLast(new Paid(nowMillis, granted));
            bucket.total += granted;
        }
        return granted;
    }

    public synchronized long spent(UUID player, TrackId track, long nowMillis) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(track, "track");
        Map<TrackId, Bucket> byTrack = history.get(player);
        if (byTrack == null) {
            return 0L;
        }
        Bucket bucket = byTrack.get(track);
        if (bucket == null) {
            return 0L;
        }
        prune(bucket, nowMillis);
        return bucket.total;
    }

    public synchronized void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        history.remove(player);
    }

    public synchronized int tracked() {
        return history.size();
    }

    private Bucket bucketOf(UUID player, TrackId track) {
        return history.computeIfAbsent(player, ignored -> new HashMap<>())
                .computeIfAbsent(track, ignored -> new Bucket());
    }

    private void prune(Bucket bucket, long nowMillis) {
        long oldest = nowMillis - periodMillis;
        while (!bucket.entries.isEmpty() && bucket.entries.peekFirst().atMillis() <= oldest) {
            bucket.total -= bucket.entries.removeFirst().amount();
        }
    }
}
