package com.uxplima.levels.adapter.outbound;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.persistence.PersistentDataType;

import com.uxplima.levels.application.port.PlacedBlocks;
import com.uxplima.levels.domain.BlockRef;
import org.jspecify.annotations.Nullable;

public final class ChunkPlacedBlocks implements PlacedBlocks, Listener {

    private static final int Y_BIAS = 2048;
    private static final int Y_SPAN = 4096;

    private record ChunkKey(String world, int x, int z) {}

    private final Server server;
    private final NamespacedKey key;
    private final int limit;

    private final Map<ChunkKey, Set<Integer>> loaded = new ConcurrentHashMap<>();

    public ChunkPlacedBlocks(Server server, NamespacedKey key, int limit) {
        this.server = Objects.requireNonNull(server, "server");
        this.key = Objects.requireNonNull(key, "key");
        if (limit < 1) {
            throw new IllegalArgumentException("a mark limit must be at least 1, got: " + limit);
        }
        this.limit = limit;
    }

    @Override
    public boolean isPlayerPlaced(BlockRef block) {
        Objects.requireNonNull(block, "block");
        if (!isPackable(block.y())) {
            return false;
        }
        Set<Integer> marks = marksOf(block);
        return marks != null && marks.contains(pack(block));
    }

    @Override
    public void remember(BlockRef block) {
        Objects.requireNonNull(block, "block");
        if (!isPackable(block.y())) {
            return;
        }
        Set<Integer> marks = marksOf(block);
        if (marks == null) {
            return;
        }
        Integer packed = pack(block);
        marks.remove(packed);
        marks.add(packed);
        while (marks.size() > limit) {
            java.util.Iterator<Integer> oldest = marks.iterator();
            oldest.next();
            oldest.remove();
        }
        write(block, marks);
    }

    @Override
    public void forget(BlockRef block) {
        Objects.requireNonNull(block, "block");
        if (!isPackable(block.y())) {
            return;
        }
        Set<Integer> marks = marksOf(block);
        if (marks == null || !marks.remove(pack(block))) {
            return;
        }
        write(block, marks);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();
        loaded.remove(new ChunkKey(chunk.getWorld().getName(), chunk.getX(), chunk.getZ()));
    }

    public int tracked() {
        return loaded.size();
    }

    private @Nullable Set<Integer> marksOf(BlockRef block) {
        Chunk chunk = chunkOf(block);
        if (chunk == null) {
            return null;
        }
        ChunkKey chunkKey = new ChunkKey(block.world(), chunk.getX(), chunk.getZ());
        return loaded.computeIfAbsent(chunkKey, ignored -> read(chunk));
    }

    private @Nullable Chunk chunkOf(BlockRef block) {
        World world = server.getWorld(block.world());
        if (world == null) {
            return null;
        }
        int chunkX = block.x() >> 4;
        int chunkZ = block.z() >> 4;
        if (!world.isChunkLoaded(chunkX, chunkZ)) {
            return null;
        }
        return world.getChunkAt(chunkX, chunkZ);
    }

    private Set<Integer> read(Chunk chunk) {
        int[] stored = chunk.getPersistentDataContainer().get(key, PersistentDataType.INTEGER_ARRAY);
        Set<Integer> marks = new LinkedHashSet<>();
        if (stored != null) {
            for (int packed : stored) {
                marks.add(packed);
            }
        }
        return marks;
    }

    private void write(BlockRef block, Set<Integer> marks) {
        Chunk chunk = chunkOf(block);
        if (chunk == null) {
            return;
        }
        if (marks.isEmpty()) {
            chunk.getPersistentDataContainer().remove(key);
            return;
        }
        int[] packed = new int[marks.size()];
        int index = 0;
        for (int mark : marks) {
            packed[index++] = mark;
        }
        chunk.getPersistentDataContainer().set(key, PersistentDataType.INTEGER_ARRAY, packed);
    }

    private static boolean isPackable(int y) {
        return y >= -Y_BIAS && y < Y_SPAN - Y_BIAS;
    }

    private static int pack(BlockRef block) {
        int localX = block.x() & 15;
        int localZ = block.z() & 15;
        return ((block.y() + Y_BIAS) << 8) | (localX << 4) | localZ;
    }
}
