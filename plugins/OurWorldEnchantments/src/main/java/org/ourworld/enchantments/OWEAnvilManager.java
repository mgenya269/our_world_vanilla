package org.ourworld.enchantments;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class OWEAnvilManager implements Listener {

    private enum CustomEnchant {
        BUR,
        EXCAVATOR,
        AUTOSMELT,
        MAGNET
    }

    public OWEAnvilManager(OurWorldEnchantments plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getItem(0);
        ItemStack second = event.getInventory().getItem(1);

        if (isEmpty(first) || isEmpty(second)) {
            return;
        }

        Set<CustomEnchant> firstEnchants = readCustomEnchants(first);
        Set<CustomEnchant> secondEnchants = readCustomEnchants(second);

        // A custom enchant cannot be applied twice, even if its max level is 1.
        EnumSet<CustomEnchant> duplicate = EnumSet.noneOf(CustomEnchant.class);
        duplicate.addAll(firstEnchants);
        duplicate.retainAll(secondEnchants);
        if (!duplicate.isEmpty()) {
            event.setResult(null);
            return;
        }

        // Bur and Excavator are mutually exclusive.
        EnumSet<CustomEnchant> combined = EnumSet.noneOf(CustomEnchant.class);
        combined.addAll(firstEnchants);
        combined.addAll(secondEnchants);

        if (combined.contains(CustomEnchant.BUR)
                && combined.contains(CustomEnchant.EXCAVATOR)) {
            event.setResult(null);
        }

        // Deliberately do not construct or replace a valid result.
        // Vanilla handles normal enchantments, repairs, rename cost and XP.
    }

    private Set<CustomEnchant> readCustomEnchants(ItemStack item) {
        EnumSet<CustomEnchant> result = EnumSet.noneOf(CustomEnchant.class);
        if (isEmpty(item) || !item.hasItemMeta()) {
            return result;
        }

        ItemMeta meta = item.getItemMeta();
        Map<Enchantment, Integer> enchantments;

        if (meta instanceof EnchantmentStorageMeta bookMeta) {
            enchantments = bookMeta.getStoredEnchants();
        } else {
            enchantments = meta.getEnchants();
        }

        if (enchantments.containsKey(OWEEnchantments.getBur())) {
            result.add(CustomEnchant.BUR);
        }
        if (enchantments.containsKey(OWEEnchantments.getExcavator())) {
            result.add(CustomEnchant.EXCAVATOR);
        }
        if (enchantments.containsKey(OWEEnchantments.getAutoSmelt())) {
            result.add(CustomEnchant.AUTOSMELT);
        }
        if (enchantments.containsKey(OWEEnchantments.getMagnet())) {
            result.add(CustomEnchant.MAGNET);
        }

        return result;
    }

    private boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }
}
