package org.ourworld.durability;

import io.papermc.paper.event.entity.EntityDamageItemEvent;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class OurWorldDurability extends JavaPlugin implements Listener {
    private static final int SAFE_REMAINING = 2;
    private static final int ELYTRA_WARNING = 30;
    private static final int STORAGE_SLOTS = 36;

    @Override public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("OurWorldDurability 1.1.0 enabled; durability protection active.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamageItem(EntityDamageItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        ItemStack eventItem = event.getItem();
        if (eventItem == null || eventItem.getType().isAir() || event.getDamage() <= 0) return;

        int max = eventItem.getType().getMaxDurability();
        if (max <= 0) return;

        Slot damagedSlot = findDamagedSlot(player.getInventory(), eventItem);
        if (damagedSlot == null) {
            getLogger().fine("Could not identify damaged item slot for " + player.getName()
                    + " (" + eventItem.getType() + "). Item damage left vanilla.");
            return;
        }

        ItemStack current = damagedSlot.get();
        if (current == null || current.getType().isAir()) return;
        int currentDamage = getDamage(current);
        int remainingBefore = max - currentDamage;
        int remainingAfter = remainingBefore - event.getDamage();

        if (current.getType() == Material.ELYTRA
                && remainingBefore > ELYTRA_WARNING && remainingAfter <= ELYTRA_WARNING) {
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 0.7f);
        }

        if (remainingAfter > SAFE_REMAINING) return;

        // Cancel the durability hit and preserve the item with exactly two durability points.
        event.setCancelled(true);
        setDamage(current, max - SAFE_REMAINING);

        // Armor is protected too, but is deliberately not auto-equipped/replaced.
        boolean armor = isArmor(current.getType());
        Slot replacementSlot = armor ? null : findReplacement(player.getInventory(), current, damagedSlot);
        if (replacementSlot != null) {
            ItemStack replacement = replacementSlot.get();
            replacementSlot.set(current);
            damagedSlot.set(replacement);
        } else {
            damagedSlot.set(null);
            int free = findFreeStorageSlot(player.getInventory(), damagedSlot);
            if (free >= 0) {
                player.getInventory().setItem(free, current);
            } else {
                player.getWorld().dropItemNaturally(player.getLocation(), current);
            }
        }
        player.updateInventory();
    }

    private Slot findDamagedSlot(PlayerInventory inventory, ItemStack target) {
        // First use object identity when Paper supplies the live inventory stack.
        for (int i = 0; i <= 40; i++) if (inventory.getItem(i) == target) return new Slot(inventory, i);

        // Then exact stack comparison.
        List<Slot> exact = new ArrayList<>();
        for (int i = 0; i <= 40; i++) {
            ItemStack candidate = inventory.getItem(i);
            if (candidate != null && candidate.isSimilar(target) && candidate.getAmount() == target.getAmount())
                exact.add(new Slot(inventory, i));
        }
        if (exact.size() == 1) return exact.get(0);
        if (!exact.isEmpty()) return preferEquipmentOrHand(inventory, target, exact);

        // EntityDamageItemEvent can expose a stack whose damage value differs from the inventory copy.
        List<Slot> normalized = new ArrayList<>();
        for (int i = 0; i <= 40; i++) {
            ItemStack candidate = inventory.getItem(i);
            if (sameIgnoringDamage(candidate, target)) normalized.add(new Slot(inventory, i));
        }
        if (normalized.isEmpty()) return null;
        if (normalized.size() == 1) return normalized.get(0);
        return preferEquipmentOrHand(inventory, target, normalized);
    }

    private Slot preferEquipmentOrHand(PlayerInventory inventory, ItemStack target, List<Slot> matches) {
        if (isArmor(target.getType())) {
            // Bukkit PlayerInventory raw slots: 36 boots, 37 leggings, 38 chestplate, 39 helmet.
            for (int i = 36; i <= 39; i++) for (Slot slot : matches) if (slot.index == i) return slot;
        }
        int held = inventory.getHeldItemSlot();
        for (Slot slot : matches) if (slot.index == held) return slot;
        for (Slot slot : matches) if (slot.index == 40) return slot;
        return matches.get(0);
    }

    private boolean sameIgnoringDamage(ItemStack a, ItemStack b) {
        if (a == null || b == null || a.getType() != b.getType() || a.getAmount() != b.getAmount()) return false;
        ItemStack ac = a.clone();
        ItemStack bc = b.clone();
        resetDamage(ac);
        resetDamage(bc);
        return ac.isSimilar(bc);
    }

    private void resetDamage(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof Damageable damageable) {
            damageable.setDamage(0);
            stack.setItemMeta(meta);
        }
    }

    private int getDamage(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        return meta instanceof Damageable damageable ? damageable.getDamage() : 0;
    }

    private void setDamage(ItemStack stack, int damage) {
        ItemMeta meta = stack.getItemMeta();
        if (meta instanceof Damageable damageable) {
            damageable.setDamage(Math.max(0, damage));
            stack.setItemMeta(meta);
        }
    }

    private Slot findReplacement(PlayerInventory inventory, ItemStack damaged, Slot damagedSlot) {
        String category = category(damaged.getType());
        for (int i = 0; i < STORAGE_SLOTS; i++) {
            if (i == damagedSlot.index) continue;
            ItemStack candidate = inventory.getItem(i);
            if (candidate == null || candidate.getType().isAir() || candidate.getAmount() != 1) continue;
            if (!category(candidate.getType()).equals(category)) continue;
            int max = candidate.getType().getMaxDurability();
            if (max <= 0 || max - getDamage(candidate) <= SAFE_REMAINING) continue;
            return new Slot(inventory, i);
        }
        return null;
    }

    private int findFreeStorageSlot(PlayerInventory inventory, Slot exclude) {
        for (int i = 0; i < STORAGE_SLOTS; i++) {
            if (i == exclude.index) continue;
            ItemStack item = inventory.getItem(i);
            if (item == null || item.getType().isAir()) return i;
        }
        return -1;
    }

    private boolean isArmor(Material material) {
        String name = material.name();
        return name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")
                || name.equals("TURTLE_HELMET");
    }

    private String category(Material material) {
        String name = material.name();
        if (name.endsWith("_PICKAXE")) return "PICKAXE";
        if (name.endsWith("_AXE")) return "AXE";
        if (name.endsWith("_SHOVEL")) return "SHOVEL";
        if (name.endsWith("_HOE")) return "HOE";
        if (name.endsWith("_SWORD")) return "SWORD";
        if (name.endsWith("_HELMET")) return "HELMET";
        if (name.endsWith("_CHESTPLATE")) return "CHESTPLATE";
        if (name.endsWith("_LEGGINGS")) return "LEGGINGS";
        if (name.endsWith("_BOOTS")) return "BOOTS";
        return name;
    }

    private static final class Slot {
        private final PlayerInventory inventory;
        private final int index;
        private Slot(PlayerInventory inventory, int index) { this.inventory = inventory; this.index = index; }
        private ItemStack get() { return inventory.getItem(index); }
        private void set(ItemStack item) { inventory.setItem(index, item); }
    }
}
