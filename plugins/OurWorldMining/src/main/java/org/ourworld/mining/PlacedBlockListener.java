
package org.ourworld.mining;

import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

public final class PlacedBlockListener implements Listener {

    private final PlacedBlockStorage storage;

    public PlacedBlockListener(PlacedBlockStorage storage) {
        this.storage = storage;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        storage.markPlayerPlaced(event.getBlockPlaced());

        if (event instanceof BlockMultiPlaceEvent multiEvent) {
            for (BlockState state : multiEvent.getReplacedBlockStates()) {
                storage.markPlayerPlaced(state.getBlock());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        storage.remove(event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplosion(BlockExplodeEvent event) {
        removeDestroyedBlocks(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplosion(EntityExplodeEvent event) {
        removeDestroyedBlocks(event.blockList());
    }

    private void removeDestroyedBlocks(Iterable<Block> blocks) {
        for (Block block : blocks) {
            storage.remove(block);
        }
    }
}
