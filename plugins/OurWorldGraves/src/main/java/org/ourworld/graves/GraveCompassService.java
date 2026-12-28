package org.ourworld.graves;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.Material;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.UUID;

public final class GraveCompassService extends BukkitRunnable {

    private final OurWorldGraves plugin;
    private final NamespacedKey graveIdKey;

    public GraveCompassService(OurWorldGraves plugin) {
        this.plugin = plugin;
        this.graveIdKey = new NamespacedKey(plugin, "grave_compass_id");
    }

    public ItemStack createCompass(GraveRecord grave, Location target) {
        ItemStack compass = new ItemStack(Material.COMPASS);
        ItemMeta rawMeta = compass.getItemMeta();
        if (!(rawMeta instanceof CompassMeta meta)) {
            throw new IllegalStateException(
                    "Paper не предоставил CompassMeta для компаса"
            );
        }

        meta.setDisplayName("§aКомпас к могиле");
        meta.setLore(java.util.List.of(
                "§7Игрок: §f" + grave.getOwnerName(),
                "§7Координаты: §f"
                        + grave.getX() + " "
                        + grave.getY() + " "
                        + grave.getZ()
        ));
        meta.setLodestone(target);
        meta.setLodestoneTracked(false);
        meta.getPersistentDataContainer().set(
                graveIdKey,
                PersistentDataType.STRING,
                grave.getGraveId().toString()
        );
        compass.setItemMeta(meta);
        return compass;
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerInventory inventory = player.getInventory();
            ItemStack[] storage = inventory.getStorageContents();

            for (int i = 0; i < storage.length; i++) {
                storage[i] = refreshCompass(storage[i]);
            }
            inventory.setStorageContents(storage);

            inventory.setItemInOffHand(
                    refreshCompass(inventory.getItemInOffHand())
            );
        }
    }

    private ItemStack refreshCompass(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS) {
            return item;
        }

        ItemMeta rawMeta = item.getItemMeta();
        if (!(rawMeta instanceof CompassMeta meta)) {
            return item;
        }

        String idText = meta.getPersistentDataContainer().get(
                graveIdKey,
                PersistentDataType.STRING
        );
        if (idText == null) {
            return item;
        }

        UUID graveId;
        try {
            graveId = UUID.fromString(idText);
        } catch (IllegalArgumentException exception) {
            meta.getPersistentDataContainer().remove(graveIdKey);
            meta.setLodestone(null);
            meta.setLodestoneTracked(false);
            item.setItemMeta(meta);
            return item;
        }

        GraveRecord grave = plugin.getGraveManager().getGrave(graveId);
        if (grave == null) {
            // Могила окончательно исчезла: отвязываем компас.
            meta.getPersistentDataContainer().remove(graveIdKey);
            meta.setLodestone(null);
            meta.setLodestoneTracked(false);
            item.setItemMeta(meta);
            return item;
        }

        if (!grave.isPlaced() || grave.getWorldId() == null) {
            meta.setLodestone(null);
            meta.setLodestoneTracked(false);
            item.setItemMeta(meta);
            return item;
        }

        org.bukkit.World world = Bukkit.getWorld(grave.getWorldId());
        if (world == null) {
            meta.setLodestone(null);
            meta.setLodestoneTracked(false);
            item.setItemMeta(meta);
            return item;
        }

        Location target = new Location(
                world, grave.getX(), grave.getY(), grave.getZ()
        );
        meta.setLodestone(target);
        meta.setLodestoneTracked(false);
        item.setItemMeta(meta);
        return item;
    }
}
