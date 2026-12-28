
package org.ourworld.mining;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.PluginManager;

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

        if (processing.contains(player.getUniqueId())) {
            return;
        }

        ItemStack tool = player.getInventory().getItemInMainHand();

        if (!isAxe(tool.getType())) {
            return;
        }

        Block start = event.getBlock();

        if (!isLog(start.getType()) || storage.isPlayerPlaced(start)) {
            return;
        }

        List<Block> treeBlocks = findConnectedLogs(start);

        if (treeBlocks.size() <= 1) {
            return;
        }

        event.setCancelled(true);

        UUID playerId = player.getUniqueId();
        processing.add(playerId);

        try {
            for (Block block : treeBlocks) {
                if (block.getType().isAir()) {
                    continue;
                }

                if (storage.isPlayerPlaced(block)) {
                    continue;
                }

                if (!block.equals(start)) {
                    BlockBreakEvent extraEvent =
                            new BlockBreakEvent(block, player);

                    PluginManager manager =
                            player.getServer().getPluginManager();

                    manager.callEvent(extraEvent);

                    if (extraEvent.isCancelled()) {
                        continue;
                    }
                }

                List<ItemStack> drops = new ArrayList<>(
                        block.getDrops(tool, player)
                );

                block.setType(Material.AIR, false);

                for (ItemStack drop : drops) {
                    block.getWorld().dropItemNaturally(
                            block.getLocation(),
                            drop
                    );
                }

                player.damageItemStack(EquipmentSlot.HAND, 1);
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

            String key = getKey(current);

            if (!visited.add(key)) {
                continue;
            }

            if (!isLog(current.getType())) {
                continue;
            }

            if (storage.isPlayerPlaced(current)) {
                continue;
            }

            result.add(current);

            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {

                        if (x == 0 && y == 0 && z == 0) {
                            continue;
                        }

                        queue.add(current.getRelative(x, y, z));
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
