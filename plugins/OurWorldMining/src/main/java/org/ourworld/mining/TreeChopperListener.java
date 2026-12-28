
package org.ourworld.mining;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;

public final class TreeChopperListener implements Listener {

    private final PlacedBlockStorage storage;
    private final Set<UUID> processing = new HashSet<>();

    public TreeChopperListener(PlacedBlockStorage storage) {
        this.storage = storage;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTreeBreak(BlockBreakEvent event) {

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        if (processing.contains(playerId)) {
            return;
        }

        if (!isAxe(
                player.getInventory().getItemInMainHand().getType()
        )) {
            return;
        }

        Block start = event.getBlock();

        if (!isLog(start.getType()) || storage.isPlayerPlaced(start)) {
            return;
        }

        List<Block> tree = findConnectedLogs(start);

        if (tree.size() <= 1) {
            return;
        }

        event.setCancelled(true);
        processing.add(playerId);

        try {
            for (Block block : tree) {

                if (block.getType().isAir()
                        || storage.isPlayerPlaced(block)) {
                    continue;
                }

                if (!isAxe(
                        player.getInventory().getItemInMainHand().getType()
                )) {
                    break;
                }

                if (!player.breakBlock(block)) {
                    break;
                }
            }
        } finally {
            processing.remove(playerId);
        }
    }

    private List<Block> findConnectedLogs(Block start) {

        List<Block> result = new ArrayList<>();
        Queue<Block> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();

        queue.add(start);

        while (!queue.isEmpty()) {

            Block current = queue.poll();

            if (!visited.add(getKey(current))) {
                continue;
            }

            if (!isLog(current.getType())
                    || storage.isPlayerPlaced(current)) {
                continue;
            }

            result.add(current);

            World world = current.getWorld();

            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {

                        if (x == 0 && y == 0 && z == 0) {
                            continue;
                        }

                        int nextX = current.getX() + x;
                        int nextY = current.getY() + y;
                        int nextZ = current.getZ() + z;

                        if (!world.isChunkLoaded(nextX >> 4, nextZ >> 4)) {
                            continue;
                        }

                        queue.add(world.getBlockAt(nextX, nextY, nextZ));
                    }
                }
            }
        }

        return result;
    }

    private boolean isLog(Material material) {
        String name = material.name();

        return name.endsWith("_LOG")
                || name.endsWith("_WOOD")
                || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE");
    }

    private boolean isAxe(Material material) {
        return switch (material) {
            case WOODEN_AXE,
                 STONE_AXE,
                 IRON_AXE,
                 GOLDEN_AXE,
                 DIAMOND_AXE,
                 NETHERITE_AXE -> true;
            default -> false;
        };
    }

    private String getKey(Block block) {
        return block.getWorld().getUID()
                + "." + block.getX()
                + "." + block.getY()
                + "." + block.getZ();
    }
}
