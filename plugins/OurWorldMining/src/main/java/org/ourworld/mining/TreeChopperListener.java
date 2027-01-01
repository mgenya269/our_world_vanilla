package org.ourworld.mining;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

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

        if (!isAxe(player.getInventory().getItemInMainHand().getType())) {
            return;
        }

        Block start = event.getBlock();

        if (!isLog(start.getType()) || isLeaves(start.getType())
                || isPlayerPlaced(start)) {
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

                Material type = block.getType();

                if (type.isAir()
                        || isLeaves(type)
                        || !isLog(type)
                        || isPlayerPlaced(block)) {
                    continue;
                }

                if (!isAxe(
                        player.getInventory().getItemInMainHand().getType()
                )) {
                    break;
                }

                player.breakBlock(block);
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

            Material type = current.getType();

            if (!isLog(type)
                    || isLeaves(type)
                    || isPlayerPlaced(current)) {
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

        // Только брёвна и блоки древесины, без досок.
        return name.endsWith("_LOG")
                || name.endsWith("_WOOD")
                || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE");
    }

    private boolean isLeaves(Material material) {
        return Tag.LEAVES.isTagged(material);
    }

    private boolean isPlayerPlaced(Block block) {
        return storage.isPlayerPlaced(block);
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
