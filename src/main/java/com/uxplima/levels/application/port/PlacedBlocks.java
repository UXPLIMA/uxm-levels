package com.uxplima.levels.application.port;

import com.uxplima.levels.domain.BlockRef;

public interface PlacedBlocks {

    boolean isPlayerPlaced(BlockRef block);

    void remember(BlockRef block);

    void forget(BlockRef block);
}
