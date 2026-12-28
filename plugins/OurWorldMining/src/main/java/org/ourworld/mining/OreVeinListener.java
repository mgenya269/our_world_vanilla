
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

public final class OreVeinListener implements Listener {

    private final PlacedBlockStorage storage;
    private final Set<UUID> processing = new HashSet<>();

    public OreVeinListener(PlacedBlockStorage storage) {
        this.storage = storage;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOreBreak(BlockBreakEvent event) {

        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        if (processing.contains(playerId)) {
            return;
        }

        ItemStack tool = player.getInventory().getItemInMainHand();

        if (!isPickaxe(tool.getType())) {
            return;
        }

        Block start = event.getBlock();

        if (!isOre(start.getType()) || storage.isPlayerPlaced(start)) {
            return;
        }

        // Не запускаем массовую добычу, если инструмент
        // не способен добыть стартовую руду по ванильным правилам.
        if (start.getBlockData().requiresCorrectToolForDrops()
                && start.getDrops(tool, player).isEmpty()) {
            return;
        }

        List<Block> vein = findConnectedOres(start);

        if (vein.size() <= 1) {
            return;
        }

        event.setCancelled(true);
        processing.add(playerId);

        try {
            for (Block block : vein) {

                if (block.getType().isAir()
                        || storage.isPlayerPlaced(block)) {
                    continue;
                }

                // Player.breakBlock вызывает обычное событие
                // и учитывает дроп, зачарования и прочность.
                player.breakBlock(block);
            }
        } finally {
            processing.remove(playerId);
        }
    }

    private List<Block> findConnectedOres(Block start) {

        List<Block> result = new ArrayList<>();
        Queue<Block> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();

        String targetType = getOreFamily(start.getType());

        queue.add(start);

        while (!queue.isEmpty()) {

            Block current = queue.poll();

            if (!visited.add(getKey(current))) {
                continue;
            }

            if (!isOre(current.getType())) {
                continue;
            }

            if (!targetType.equals(getOreFamily(current.getType()))) {
                continue;
            }

            // Искусственные блоки не участвуют в жиле
            // и не соединяют её части.
            if (storage.isPlayerPlaced(current)) {
                continue;
            }

            result.add(current);

            World world = current.getWorld();

            // Только шесть соседних сторон, без диагоналей.
            addIfChunkLoaded(queue, world,
                    current.getX() + 1,
                    current.getY(),
                    current.getZ());

            addIfChunkLoaded(queue, world,
                    current.getX() - 1,
                    current.getY(),
                    current.getZ());

            addIfChunkLoaded(queue, world,
                    current.getX(),
                    current.getY() + 1,
                    current.getZ());

            addIfChunkLoaded(queue, world,
                    current.getX(),
                    current.getY() - 1,
                    current.getZ());

            addIfChunkLoaded(queue, world,
                    current.getX(),
                    current.getY(),
                    current.getZ() + 1);

            addIfChunkLoaded(queue, world,
                    current.getX(),
                    current.getY(),
                    current.getZ() - 1);
        }

        return result;
    }

    private void addIfChunkLoaded(
            Queue<Block> queue,
            World world,
            int x,
            int y,
            int z
    ) {
        if (world.isChunkLoaded(x >> 4, z >> 4)) {
            queue.add(world.getBlockAt(x, y, z));
        }
    }

    private boolean isOre(Material material) {
        return material.name().endsWith("_ORE")
                || material == Material.ANCIENT_DEBRIS;
    }

    private String getOreFamily(Material material) {
        String name = material.name();

        if (name.startsWith("DEEPSLATE_")) {
            name = name.substring("DEEPSLATE_".length());
        }

        return name;
    }

    private boolean isPickaxe(Material material) {
        return switch (material) {
            case WOODEN_PICKAXE,
                 STONE_PICKAXE,
                 IRON_PICKAXE,
                 GOLDEN_PICKAXE,
                 DIAMOND_PICKAXE,
                 NETHERITE_PICKAXE -> true;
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
