
package org.tiller;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.EquipmentSlot;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Tiller extends JavaPlugin implements Listener {

    private static final Map<Material, Material> PLANTING_ITEMS = Map.of(
        Material.WHEAT, Material.WHEAT_SEEDS,
        Material.CARROTS, Material.CARROT,
        Material.POTATOES, Material.POTATO,
        Material.BEETROOTS, Material.BEETROOT_SEEDS
    );

    private static final Set<Material> HOES = Set.of(
        Material.WOODEN_HOE,
        Material.STONE_HOE,
        Material.IRON_HOE,
        Material.GOLDEN_HOE,
        Material.DIAMOND_HOE,
        Material.NETHERITE_HOE
    );

    private final Set<Block> pendingBlocks = new HashSet<>();

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("OurWorldHarvest enabled");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.isCancelled()) return;

        Player player = event.getPlayer();

        if (player.getGameMode() == GameMode.CREATIVE ||
            player.getGameMode() == GameMode.SPECTATOR) return;

        ItemStack tool = player.getInventory().getItemInMainHand();

        if (!HOES.contains(tool.getType())) return;

        Block block = event.getBlock();

        if (pendingBlocks.contains(block)) return;

        if (!(block.getBlockData() instanceof Ageable crop)) return;
        if (crop.getAge() != crop.getMaximumAge()) return;

        Material cropType = block.getType();
        Material plantingItem = PLANTING_ITEMS.get(cropType);

        if (plantingItem == null) return;

        List<ItemStack> drops = new ArrayList<>(
            block.getDrops(tool, player)
        );

        boolean hasPlantingItem = false;

        for (int i = 0; i < drops.size(); i++) {
            ItemStack drop = drops.get(i);

            if (drop.getType() == plantingItem && drop.getAmount() > 0) {
                drop.setAmount(drop.getAmount() - 1);
                hasPlantingItem = true;

                if (drop.getAmount() == 0) {
                    drops.remove(i);
                }
                break;
            }
        }

        if (!hasPlantingItem) return;

        event.setDropItems(false);
        pendingBlocks.add(block);

        ItemStack originalTool = tool.clone();
        Material originalType = cropType;

        Bukkit.getScheduler().runTask(this, () -> {
            pendingBlocks.remove(block);

            // Если блок не разрушен, ничего не выдаём.
            if (!block.getType().isAir()) return;

            // Выдаём урожай только после подтверждения разрушения.
            for (ItemStack drop : drops) {
                Map<Integer, ItemStack> leftovers =
                    player.getInventory().addItem(drop.clone());

                for (ItemStack leftover : leftovers.values()) {
                    block.getWorld().dropItemNaturally(
                        block.getLocation(), leftover
                    );
                }
            }

            // Эффект сбора урожая.
            block.getWorld().spawnParticle(
                Particle.HAPPY_VILLAGER,
                block.getLocation().add(0.5, 0.4, 0.5),
                8, 0.25, 0.2, 0.25, 0.02
            );

            // Износ, только если в руке остался тот же предмет.
            if (player.isOnline()) {
                ItemStack currentTool =
                    player.getInventory().getItemInMainHand();

                if (currentTool.isSimilar(originalTool)) {
                    player.damageItemStack(EquipmentSlot.HAND, 1);
                }
            }

            // Автоматическая пересадка.
            block.setType(originalType);

            Ageable newCrop = (Ageable) block.getBlockData();
            newCrop.setAge(0);
            block.setBlockData(newCrop);

            // Эффект посадки.
            block.getWorld().spawnParticle(
                Particle.COMPOSTER,
                block.getLocation().add(0.5, 0.4, 0.5),
                6, 0.2, 0.15, 0.2, 0.02
            );
        });
    }
}
