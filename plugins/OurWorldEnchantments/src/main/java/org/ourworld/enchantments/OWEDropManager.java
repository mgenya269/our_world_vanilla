package org.ourworld.enchantments;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.SmokingRecipe;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class OWEDropManager implements Listener {

    private static final double DEFAULT_MAGNET_RADIUS = 5.0;
    private static final double MAX_MAGNET_RADIUS = 64.0;

    private final OurWorldEnchantments plugin;

    public OWEDropManager(OurWorldEnchantments plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockDrop(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();

        boolean autoSmelt = tool.containsEnchantment(OWEEnchantments.getAutoSmelt());
        boolean magnet = tool.containsEnchantment(OWEEnchantments.getMagnet());

        if (!autoSmelt && !magnet) {
            return;
        }

        double radius = getMagnetRadius();
        double radiusSquared = radius * radius;

        for (Item entity : new ArrayList<>(event.getItems())) {
            if (entity == null || !entity.isValid()) {
                continue;
            }

            ItemStack original = entity.getItemStack();
            if (original == null || original.getType().isAir()) {
                entity.remove();
                continue;
            }

            Location dropLocation = entity.getLocation().clone();
            ItemStack transformed = autoSmelt ? smelt(original) : original.clone();

            if (transformed == null || transformed.getType().isAir()) {
                entity.remove();
                continue;
            }

            boolean inMagnetRange = magnet
                    && player.getWorld().equals(dropLocation.getWorld())
                    && player.getLocation().distanceSquared(dropLocation) <= radiusSquared;

            if (inMagnetRange) {
                entity.remove();
                giveOrDropAt(player, transformed, dropLocation);
            } else {
                setEntityStack(entity, transformed, dropLocation);
            }
        }
    }

    private ItemStack smelt(ItemStack input) {
        if (input == null || input.getType().isAir()) {
            return new ItemStack(Material.AIR);
        }

        CookingRecipe<?> match = findCookingRecipe(input);
        if (match == null) {
            return input.clone();
        }

        ItemStack recipeResult = match.getResult();
        if (recipeResult == null || recipeResult.getType().isAir()) {
            return input.clone();
        }

        long total = (long) recipeResult.getAmount() * input.getAmount();
        if (total <= 0) {
            return input.clone();
        }

        ItemStack result = recipeResult.clone();
        result.setAmount((int) Math.min(total, Integer.MAX_VALUE));
        return result;
    }

    private CookingRecipe<?> findCookingRecipe(ItemStack input) {
        Iterator<Recipe> iterator = Bukkit.recipeIterator();

        while (iterator.hasNext()) {
            Recipe recipe = iterator.next();

            if (!(recipe instanceof FurnaceRecipe)
                    && !(recipe instanceof BlastingRecipe)
                    && !(recipe instanceof SmokingRecipe)) {
                continue;
            }

            if (recipe instanceof CookingRecipe<?> cooking
                    && cooking.getInputChoice().test(input)) {
                return cooking;
            }
        }

        return null;
    }

    private void setEntityStack(Item entity, ItemStack stack, Location location) {
        List<ItemStack> split = splitStacks(stack);
        if (split.isEmpty()) {
            entity.remove();
            return;
        }

        entity.setItemStack(split.get(0));
        for (int i = 1; i < split.size(); i++) {
            entity.getWorld().dropItemNaturally(location, split.get(i));
        }
    }

    private void giveOrDropAt(Player player, ItemStack stack, Location dropLocation) {
        for (ItemStack part : splitStacks(stack)) {
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(part);
            for (ItemStack leftover : leftovers.values()) {
                if (leftover != null && !leftover.getType().isAir()) {
                    player.getWorld().dropItemNaturally(dropLocation, leftover);
                }
            }
        }
    }

    private List<ItemStack> splitStacks(ItemStack original) {
        List<ItemStack> result = new ArrayList<>();
        if (original == null || original.getType().isAir()) {
            return result;
        }

        int max = original.getMaxStackSize();
        if (max <= 0) {
            return result;
        }

        int remaining = original.getAmount();
        while (remaining > 0) {
            int amount = Math.min(remaining, max);
            ItemStack part = original.clone();
            part.setAmount(amount);
            result.add(part);
            remaining -= amount;
        }
        return result;
    }

    private double getMagnetRadius() {
        double radius = plugin.getConfig().getDouble(
                "magnet.radius",
                DEFAULT_MAGNET_RADIUS
        );

        if (!Double.isFinite(radius) || radius < 0.0) {
            return DEFAULT_MAGNET_RADIUS;
        }
        return Math.min(radius, MAX_MAGNET_RADIUS);
    }
}
