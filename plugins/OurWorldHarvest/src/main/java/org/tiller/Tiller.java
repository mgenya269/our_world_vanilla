package org.tiller;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Tiller extends JavaPlugin implements Listener {
    private static final Map<Material, Material> PLANTING_ITEMS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.BEETROOTS, Material.BEETROOT_SEEDS
    );
    private static final Set<Material> HOES = Set.of(
            Material.WOODEN_HOE, Material.STONE_HOE, Material.IRON_HOE,
            Material.GOLDEN_HOE, Material.DIAMOND_HOE, Material.NETHERITE_HOE
    );

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("OurWorldHarvest 1.1.0 enabled");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) return;
        if (!HOES.contains(player.getInventory().getItemInMainHand().getType())) return;

        Block block = event.getBlock();
        if (!(block.getBlockData() instanceof Ageable crop) || crop.getAge() != crop.getMaximumAge()) return;
        Material cropType = block.getType();
        Material plantingItem = PLANTING_ITEMS.get(cropType);
        if (plantingItem == null) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        List<ItemStack> drops = new ArrayList<>();
        for (ItemStack drop : block.getDrops(tool, player)) {
            if (drop != null && !drop.getType().isAir() && drop.getAmount() > 0) drops.add(drop.clone());
        }

        // The planting item is not guaranteed to appear in wheat/beetroot drops.
        // Consume it from the drops first, then from the player's inventory.
        boolean consumedFromDrops = consumeOneFromDrops(drops, plantingItem);
        boolean consumeFromInventoryAfterBreak = !consumedFromDrops
                && hasItemInInventory(player, plantingItem);
        if (!consumedFromDrops && !consumeFromInventoryAfterBreak) return;

        event.setDropItems(false);
        Material originalType = cropType;
        org.bukkit.Location location = block.getLocation().clone();

        Bukkit.getScheduler().runTask(this, () -> {
            // Another plugin or event handler may have prevented the break.
            if (!block.getType().isAir()) return;
            if (consumeFromInventoryAfterBreak && !consumeOneFromInventory(player, plantingItem)) {
                // Inventory changed between the event and this tick: do not create a free crop.
                for (ItemStack drop : drops) block.getWorld().dropItemNaturally(location, drop);
                return;
            }

            for (ItemStack drop : drops) {
                Map<Integer, ItemStack> leftovers = player.getInventory().addItem(drop.clone());
                for (ItemStack leftover : leftovers.values()) {
                    block.getWorld().dropItemNaturally(location, leftover);
                }
            }

            block.setType(originalType, false);
            if (block.getBlockData() instanceof Ageable replanted) {
                replanted.setAge(0);
                block.setBlockData(replanted, false);
            }
            block.getWorld().spawnParticle(Particle.HAPPY_VILLAGER,
                    location.clone().add(0.5, 0.4, 0.5), 6, 0.22, 0.18, 0.22, 0.01);
            block.getWorld().spawnParticle(Particle.COMPOSTER,
                    location.clone().add(0.5, 0.4, 0.5), 4, 0.18, 0.12, 0.18, 0.01);
        });
    }

    private boolean consumeOneFromDrops(List<ItemStack> drops, Material material) {
        for (int i = 0; i < drops.size(); i++) {
            ItemStack stack = drops.get(i);
            if (stack.getType() != material || stack.getAmount() <= 0) continue;
            if (stack.getAmount() == 1) drops.remove(i);
            else stack.setAmount(stack.getAmount() - 1);
            return true;
        }
        return false;
    }

    private boolean hasItemInInventory(Player player, Material material) {
        for (int slot = 0; slot < player.getInventory().getStorageContents().length; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack != null && stack.getType() == material && stack.getAmount() > 0) return true;
        }
        return false;
    }

    private boolean consumeOneFromInventory(Player player, Material material) {
        for (int slot = 0; slot < player.getInventory().getStorageContents().length; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack == null || stack.getType() != material || stack.getAmount() <= 0) continue;
            if (stack.getAmount() == 1) player.getInventory().setItem(slot, null);
            else stack.setAmount(stack.getAmount() - 1);
            return true;
        }
        return false;
    }
}
