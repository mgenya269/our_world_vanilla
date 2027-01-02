package org.ourworld.enchantments;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class OWEMiningManager implements Listener {

    private static final String MINING_PLUGIN_NAME = "OurWorldMining";
    private static final String MASS_MINING_TAG = "ourworld_mass_mining";

    private final OurWorldEnchantments plugin;
    private final Set<String> processingBlocks = new HashSet<>();

    private Plugin miningPlugin;
    private Method isPlayerPlacedMethod;
    private boolean integrationWarningSent;

    public OWEMiningManager(OurWorldEnchantments plugin) {
        this.plugin = plugin;
        refreshMiningIntegration();
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();

        if (player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR
                || player.getScoreboardTags().contains(MASS_MINING_TAG)) {
            return;
        }

        Block center = event.getBlock();
        String centerKey = blockKey(center);
        if (processingBlocks.contains(centerKey)) {
            return;
        }

        ItemStack tool = player.getInventory().getItemInMainHand();
        boolean bur = tool.containsEnchantment(OWEEnchantments.getBur());
        boolean excavator = tool.containsEnchantment(OWEEnchantments.getExcavator());

        if (!bur && !excavator) {
            return;
        }

        if (bur && !tool.getType().name().endsWith("_PICKAXE")) {
            return;
        }
        if (excavator && !tool.getType().name().endsWith("_SHOVEL")) {
            return;
        }

        if (!refreshMiningIntegration()) {
            warnIntegrationOnce("OurWorldMining is missing or its API is unavailable; 3x3 mining is disabled to protect placed blocks.");
            return;
        }

        if (isPlayerPlaced(center)) {
            return;
        }

        if (bur) {
            if (!Tag.MINEABLE_PICKAXE.isTagged(center.getType())) {
                return;
            }

            // OurWorldMining owns normal ore-vein processing. Copper pickaxes
            // are not handled by its current listener, so OWE handles those.
            if (isOreBlock(center.getType())
                    && tool.getType() != Material.COPPER_PICKAXE) {
                return;
            }
        }

        if (excavator && !isExcavatorBlock(center.getType())) {
            return;
        }

        List<Block> area = getArea(center, player.getEyeLocation().getDirection());
        event.setCancelled(true);

        boolean addedTag = player.addScoreboardTag(MASS_MINING_TAG);
        processingBlocks.add(centerKey);

        try {
            // Break the originally targeted block first. If another plugin
            // cancels this nested break, do not mine the surrounding blocks.
            if (!breakOne(player, center, bur, excavator)) {
                return;
            }

            for (int i = 1; i < area.size(); i++) {
                Block block = area.get(i);
                String key = blockKey(block);

                if (!processingBlocks.add(key)) {
                    continue;
                }

                try {
                    breakOne(player, block, bur, excavator);
                } finally {
                    processingBlocks.remove(key);
                }

                ItemStack currentTool = player.getInventory().getItemInMainHand();
                if (currentTool.getType().isAir()) {
                    break;
                }
            }
        } finally {
            processingBlocks.remove(centerKey);
            if (addedTag) {
                player.removeScoreboardTag(MASS_MINING_TAG);
            }
        }
    }

    private boolean breakOne(Player player, Block block, boolean bur, boolean excavator) {
        if (block.getType().isAir() || !block.getChunk().isLoaded()) {
            return false;
        }
        if (isPlayerPlaced(block)) {
            return false;
        }
        if (bur && !Tag.MINEABLE_PICKAXE.isTagged(block.getType())) {
            return false;
        }
        if (excavator && !isExcavatorBlock(block.getType())) {
            return false;
        }
        return player.breakBlock(block);
    }

    private List<Block> getArea(Block center, Vector direction) {
        LinkedHashSet<Block> blocks = new LinkedHashSet<>();
        blocks.add(center);

        double x = Math.abs(direction.getX());
        double y = Math.abs(direction.getY());
        double z = Math.abs(direction.getZ());

        if (y >= x && y >= z) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    addIfChunkLoaded(blocks, center, dx, 0, dz);
                }
            }
        } else if (x >= z) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    addIfChunkLoaded(blocks, center, 0, dy, dz);
                }
            }
        } else {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    addIfChunkLoaded(blocks, center, dx, dy, 0);
                }
            }
        }

        return new ArrayList<>(blocks);
    }

    private void addIfChunkLoaded(
            Set<Block> blocks,
            Block center,
            int dx,
            int dy,
            int dz
    ) {
        int x = center.getX() + dx;
        int z = center.getZ() + dz;
        if (center.getWorld().isChunkLoaded(x >> 4, z >> 4)) {
            blocks.add(center.getRelative(dx, dy, dz));
        }
    }

    private boolean isExcavatorBlock(Material material) {
        return switch (material) {
            case DIRT, GRASS_BLOCK, COARSE_DIRT, PODZOL, MYCELIUM,
                 ROOTED_DIRT, MUD, MUDDY_MANGROVE_ROOTS, DIRT_PATH,
                 FARMLAND, SAND, RED_SAND, GRAVEL, CLAY, SNOW,
                 SNOW_BLOCK, SOUL_SAND, SOUL_SOIL,
                 SUSPICIOUS_SAND, SUSPICIOUS_GRAVEL -> true;
            default -> material.name().endsWith("_CONCRETE_POWDER");
        };
    }

    private boolean isOreBlock(Material material) {
        return material.name().endsWith("_ORE")
                || material == Material.ANCIENT_DEBRIS;
    }

    private boolean refreshMiningIntegration() {
        miningPlugin = Bukkit.getPluginManager().getPlugin(MINING_PLUGIN_NAME);
        if (miningPlugin == null || !miningPlugin.isEnabled()) {
            isPlayerPlacedMethod = null;
            return false;
        }

        try {
            isPlayerPlacedMethod = miningPlugin.getClass().getMethod(
                    "isPlayerPlaced",
                    Block.class
            );
            return true;
        } catch (ReflectiveOperationException exception) {
            isPlayerPlacedMethod = null;
            return false;
        }
    }

    private boolean isPlayerPlaced(Block block) {
        if (miningPlugin == null || isPlayerPlacedMethod == null) {
            return true; // Fail closed: never mass-break without protection.
        }

        try {
            Object result = isPlayerPlacedMethod.invoke(miningPlugin, block);
            return !(result instanceof Boolean value) || value;
        } catch (ReflectiveOperationException exception) {
            warnIntegrationOnce("Could not query OurWorldMining placed-block storage; affected blocks are protected. " + exception.getMessage());
            return true;
        }
    }

    private void warnIntegrationOnce(String message) {
        if (!integrationWarningSent) {
            plugin.getLogger().warning(message);
            integrationWarningSent = true;
        }
    }

    private String blockKey(Block block) {
        return block.getWorld().getUID()
                + ":" + block.getX()
                + ":" + block.getY()
                + ":" + block.getZ();
    }
}
