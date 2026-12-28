
package org.ourworld.mining;

import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class PistonBlockListener implements Listener {

    private final JavaPlugin plugin;
    private final PlacedBlockStorage storage;

    public PistonBlockListener(
            JavaPlugin plugin,
            PlacedBlockStorage storage
    ) {
        this.plugin = plugin;
        this.storage = storage;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        trackMovement(event.getBlocks(), event.getDirection());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        trackMovement(
                event.getBlocks(),
                event.getDirection().getOppositeFace()
        );
    }

    private void trackMovement(
            List<Block> blocks,
            BlockFace direction
    ) {
        List<MoveRecord> records = new ArrayList<>();

        for (Block source : blocks) {
            if (!storage.isPlayerPlaced(source)) {
                continue;
            }

            records.add(new MoveRecord(
                    source,
                    source.getRelative(direction),
                    source.getType()
            ));
        }

        if (records.isEmpty()) {
            return;
        }

        plugin.getServer().getScheduler().runTask(plugin, () -> {

            // Сначала удаляем старые отметки.
            for (MoveRecord record : records) {
                storage.remove(record.source());
            }

            // Затем переносим отметки на новые координаты.
            for (MoveRecord record : records) {
                Block destination = record.destination();

                if (destination.getType() == record.material()) {
                    storage.markPlayerPlaced(destination);
                }
            }
        });
    }

    private record MoveRecord(
            Block source,
            Block destination,
            org.bukkit.Material material
    ) {}
}
