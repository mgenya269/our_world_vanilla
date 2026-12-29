
package org.ourworld.durability;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class OurWorldDurability extends JavaPlugin implements Listener {

    private static final int BREAK_PROTECTION = 2;
    private static final int ELYTRA_WARNING = 30;

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("OurWorldDurability enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldDurability disabled.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemDamage(PlayerItemDamageEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || item.getType().isAir()) {
            return;
        }

        ItemMeta meta = item.getItemMeta();

        if (!(meta instanceof Damageable damageable)) {
            return;
        }

        int maxDurability = item.getType().getMaxDurability();

        if (maxDurability <= 0) {
            return;
        }

        int currentDamage = damageable.getDamage();
        int remainingBefore = maxDurability - currentDamage;
        int remainingAfter = remainingBefore - event.getDamage();

        if (item.getType() == Material.ELYTRA
                && remainingBefore > ELYTRA_WARNING
                && remainingAfter <= ELYTRA_WARNING) {

            player.playSound(
                    player.getLocation(),
                    Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                    0.8f,
                    0.7f
            );
        }

        if (remainingAfter > BREAK_PROTECTION) {
            return;
        }

        event.setCancelled(true);

        Slot damagedSlot = findDamagedSlot(player, item);

        if (damagedSlot == null) {
            getLogger().warning(
                    "Could not locate damaged item for player "
                            + player.getName()
            );
            return;
        }

        Slot replacementSlot = findReplacement(
                player,
                item,
                damagedSlot
        );

        if (replacementSlot != null) {
            ItemStack replacement = replacementSlot.get();
            ItemStack damagedItem = damagedSlot.get();

            replacementSlot.set(damagedItem);
            damagedSlot.set(replacement);

            player.updateInventory();

            return;
        }

        damagedSlot.set(null);

        Inventory inventory = player.getInventory();

        var leftovers = inventory.addItem(item.clone());

        if (!leftovers.isEmpty()) {
            leftovers.values().forEach(leftover ->
                    player.getWorld().dropItemNaturally(
                            player.getLocation(),
                            leftover
                    )
            );
        }

        player.updateInventory();
    }

    private Slot findDamagedSlot(Player player, ItemStack target) {
        PlayerInventory inventory = player.getInventory();

        List<Slot> equipmentSlots = getEquipmentSlots(inventory);

        for (Slot slot : equipmentSlots) {
            ItemStack current = slot.get();

            if (sameStack(current, target)) {
                return slot;
            }
        }

        for (int i = 0; i < 36; i++) {
            ItemStack current = inventory.getItem(i);

            if (sameStack(current, target)) {
                return new Slot(inventory, i);
            }
        }

        return null;
    }

    private Slot findReplacement(
            Player player,
            ItemStack damagedItem,
            Slot damagedSlot
    ) {
        PlayerInventory inventory = player.getInventory();

        String category = getCategory(damagedItem.getType());

        if (category.equals("OTHER")) {
            return null;
        }

        for (int i = 0; i < 36; i++) {
            Slot candidateSlot = new Slot(inventory, i);

            if (candidateSlot.equals(damagedSlot)) {
                continue;
            }

            ItemStack candidate = candidateSlot.get();

            if (candidate == null || candidate.getType().isAir()) {
                continue;
            }

            if (candidate.getAmount() != 1) {
                continue;
            }

            if (!getCategory(candidate.getType()).equals(category)) {
                continue;
            }

            if (candidate.getType().getMaxDurability() <= 0) {
                continue;
            }

            return candidateSlot;
        }

        return null;
    }

    private List<Slot> getEquipmentSlots(PlayerInventory inventory) {
        List<Slot> slots = new ArrayList<>();

        slots.add(new Slot(inventory, 40));
        slots.add(new Slot(inventory, 39));
        slots.add(new Slot(inventory, 38));
        slots.add(new Slot(inventory, 37));
        slots.add(new Slot(inventory, 36));

        return slots;
    }

    private boolean sameStack(ItemStack first, ItemStack second) {
        if (first == null || second == null) {
            return false;
        }

        return first.getAmount() == second.getAmount()
                && first.isSimilar(second);
    }

    private String getCategory(Material material) {
        String name = material.name();

        if (name.endsWith("_PICKAXE")) return "PICKAXE";
        if (name.endsWith("_AXE")) return "AXE";
        if (name.endsWith("_SHOVEL")) return "SHOVEL";
        if (name.endsWith("_HOE")) return "HOE";
        if (name.endsWith("_SWORD")) return "SWORD";

        if (name.endsWith("_HELMET")
                || name.equals("TURTLE_HELMET")) return "HELMET";

        if (name.endsWith("_CHESTPLATE")) return "CHESTPLATE";
        if (name.endsWith("_LEGGINGS")) return "LEGGINGS";
        if (name.endsWith("_BOOTS")) return "BOOTS";

        if (name.equals("ELYTRA")) return "ELYTRA";
        if (name.equals("SHIELD")) return "SHIELD";
        if (name.equals("BOW")) return "BOW";
        if (name.equals("CROSSBOW")) return "CROSSBOW";
        if (name.equals("TRIDENT")) return "TRIDENT";
        if (name.equals("FISHING_ROD")) return "FISHING_ROD";
        if (name.equals("SHEARS")) return "SHEARS";
        if (name.equals("FLINT_AND_STEEL")) return "FLINT_AND_STEEL";
        if (name.equals("BRUSH")) return "BRUSH";
        if (name.equals("MACE")) return "MACE";

        return "OTHER";
    }

    private static final class Slot {

        private final PlayerInventory inventory;
        private final int index;

        private Slot(PlayerInventory inventory, int index) {
            this.inventory = inventory;
            this.index = index;
        }

        private ItemStack get() {
            return inventory.getItem(index);
        }

        private void set(ItemStack item) {
            inventory.setItem(index, item);
        }

        @Override
        public boolean equals(Object object) {
            if (!(object instanceof Slot other)) {
                return false;
            }

            return inventory == other.inventory
                    && index == other.index;
        }

        @Override
        public int hashCode() {
            return 31 * System.identityHashCode(inventory) + index;
        }
    }
}
