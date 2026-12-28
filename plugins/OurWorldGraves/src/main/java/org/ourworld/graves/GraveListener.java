
package org.ourworld.graves;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.UUID;

public final class GraveListener implements Listener {

    private final OurWorldGraves plugin;

    public GraveListener(OurWorldGraves plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        PlayerInventory inventory = player.getInventory();

        ItemStack[] items = new ItemStack[GraveRecord.INVENTORY_SIZE];

        ItemStack[] storage = inventory.getStorageContents();

        for (int i = 0; i < Math.min(storage.length, 36); i++) {
            items[i] = cloneItem(storage[i]);
        }

        ItemStack[] armor = inventory.getArmorContents();

        for (int i = 0; i < Math.min(armor.length, 4); i++) {
            items[36 + i] = cloneItem(armor[i]);
        }

        items[40] = cloneItem(inventory.getItemInOffHand());

        Location deathLocation = player.getLocation();

        GraveRecord grave = new GraveRecord(
                UUID.randomUUID(),
                player.getUniqueId(),
                player.getName(),
                deathLocation.getWorld().getUID(),
                deathLocation.getWorld().getName(),
                deathLocation.getBlockX(),
                deathLocation.getBlockY(),
                deathLocation.getBlockZ(),
                items,
                false
        );

        try {
            // Сначала сохраняем вещи.
            plugin.getGraveManager().addGrave(grave);

        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось сохранить вещи игрока "
                            + player.getName()
                            + ". Включается обычная смерть Minecraft."
            );

            exception.printStackTrace();

            player.sendMessage(
                    "§cНе удалось создать надгробие!"
            );

            player.sendMessage(
                    "§eТвои вещи выпадут обычным способом."
            );

            // Важно: не очищаем инвентарь,
            // не отключаем выпадение вещей
            // и не включаем сохранение инвентаря.
            return;
        }

        // Только после успешного сохранения
        // отменяем обычное выпадение вещей.
        event.setKeepInventory(true);
        event.getDrops().clear();

        inventory.clear();
        inventory.setArmorContents(new ItemStack[4]);
        inventory.setItemInOffHand(null);

        boolean placed = plugin.getPlacementManager()
                .placeGrave(grave);

        if (placed) {
            player.sendMessage(
                    "§aТвои вещи сохранены в надгробии!"
            );

            player.sendMessage(
                    "§7Координаты могилы: §f"
                            + grave.getX() + " "
                            + grave.getY() + " "
                            + grave.getZ()
            );
        } else {
            player.sendMessage(
                    "§eВещи сохранены, но безопасное место "
                            + "для надгробия пока не найдено."
            );

            player.sendMessage(
                    "§7Координаты смерти: §f"
                            + grave.getX() + " "
                            + grave.getY() + " "
                            + grave.getZ()
            );
        }
    }

    private ItemStack cloneItem(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return null;
        }

        return item.clone();
    }
}
