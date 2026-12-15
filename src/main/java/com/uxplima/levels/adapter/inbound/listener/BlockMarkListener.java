package com.uxplima.levels.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;

import com.uxplima.levels.application.port.PlacedBlocks;
import com.uxplima.levels.domain.BlockRef;

public final class BlockMarkListener implements Listener {

    private final PlacedBlocks placedBlocks;

    public BlockMarkListener(PlacedBlocks placedBlocks) {
        this.placedBlocks = Objects.requireNonNull(placedBlocks, "placedBlocks");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        placedBlocks.remember(refOf(event.getBlock()));
    }

    private static BlockRef refOf(Block block) {
        return new BlockRef(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }
}
