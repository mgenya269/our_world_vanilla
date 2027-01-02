
package org.ourworld.enchantments;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class OWEMiningManager implements Listener {

    private final OurWorldEnchantments plugin;

    private final Set<String> processing = new HashSet<>();

    public OWEMiningManager(OurWorldEnchantments plugin) {
        this.plugin = plugin;

        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onBlockBreak(BlockBreakEvent event) {

        Player player = event.getPlayer();
        Block center = event.getBlock();

        String centerKey = key(center);

        if (processing.contains(centerKey)) {
            return;
        }

        if (player.getGameMode().name().equals("CREATIVE")
                || player.getGameMode().name().equals("SPECTATOR")) {
            return;
        }

        var tool = player.getInventory().getItemInMainHand();

        boolean bur = OWEEnchantments.getBur() != null
                && tool.containsEnchantment(OWEEnchantments.getBur());

        boolean excavator = OWEEnchantments.getExcavator() != null
                && tool.containsEnchantment(OWEEnchantments.getExcavator());

        if (!bur && !excavator) {
            return;
        }

        if (bur && !tool.getType().name().endsWith("_PICKAXE")) {
            return;
        }

        if (excavator && !tool.getType().name().endsWith("_SHOVEL")) {
            return;
        }

        if (isPlayerPlaced(center)) {
            return;
        }

        List<Block> area = getArea(
                center,
                player.getEyeLocation().getDirection()
        );

        processing.add(centerKey);

        try {
            for (Block block : area) {

                String blockKey = key(block);

                if (block.equals(center)) {
                    continue;
                }

                if (!processing.add(blockKey)) {
                    continue;
                }

                try {
                    if (block.getType().isAir()) {
                        continue;
                    }

                    if (isPlayerPlaced(block)) {
                        continue;
                    }

                    if (bur && !Tag.MINEABLE_PICKAXE.isTagged(block.getType())) {
                        continue;
                    }

                    if (excavator && !isExcavatorBlock(block.getType())) {
                        continue;
                    }

                    if (!player.breakBlock(block)) {
                        continue;
                    }

                } finally {
                    processing.remove(blockKey);
                }
            }

        } finally {
            processing.remove(centerKey);
        }
    }

    private List<Block> getArea(Block center, Vector direction) {

        List<Block> result = new ArrayList<>();

        double x = Math.abs(direction.getX());
        double y = Math.abs(direction.getY());
        double z = Math.abs(direction.getZ());

        if (y >= x && y >= z) {

            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    result.add(center.getRelative(dx, 0, dz));
                }
            }

        } else if (x >= z) {

            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    result.add(center.getRelative(0, dy, dz));
                }
            }

        } else {

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    result.add(center.getRelative(dx, dy, 0));
                }
            }
        }

        return result;
    }

    private boolean isExcavatorBlock(Material material) {

        String name = material.name();

        return name.equals("DIRT")
                || name.equals("GRASS_BLOCK")
                || name.equals("COARSE_DIRT")
                || name.equals("PODZOL")
                || name.equals("MYCELIUM")
                || name.equals("ROOTED_DIRT")
                || name.equals("MUD")
                || name.equals("MUDDY_MANGROVE_ROOTS")
                || name.equals("DIRT_PATH")
                || name.equals("FARMLAND")
                || name.equals("SAND")
                || name.equals("RED_SAND")
                || name.equals("GRAVEL")
                || name.equals("CLAY")
                || name.equals("SNOW_BLOCK")
                || name.equals("SOUL_SAND")
                || name.equals("SOUL_SOIL")
                || name.equals("SUSPICIOUS_SAND")
                || name.equals("SUSPICIOUS_GRAVEL")
                || name.endsWith("_CONCRETE_POWDER");
    }

    private boolean isPlayerPlaced(Block block) {

        Plugin mining =
                Bukkit.getPluginManager().getPlugin("OurWorldMining");

        if (mining == null || !mining.isEnabled()) {
            return false;
        }

        try {

            Method method = mining.getClass().getMethod(
                    "isPlayerPlaced",
                    Block.class
            );

            Object result = method.invoke(mining, block);

            return Boolean.TRUE.equals(result);

        } catch (ReflectiveOperationException exception) {

            plugin.getLogger().warning(
                    "Не удалось проверить блок через OurWorldMining: "
                            + exception.getMessage()
            );

            // При ошибке проверки не ломаем блок.
            return true;
        }
    }

    private String key(Block block) {

        return block.getWorld().getUID()
                + ":" + block.getX()
                + ":" + block.getY()
                + ":" + block.getZ();
    }

    public void clear() {
        processing.clear();
    }
}
