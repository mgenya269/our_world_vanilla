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

        ItemStack[] items =
                new ItemStack[GraveRecord.INVENTORY_SIZE];

        ItemStack[] storage = inventory.getStorageContents();

        // Основной инвентарь: 27 слотов.
        // В Bukkit storageContents слоты 9-35 — основной инвентарь.
        for (int i = 0; i < 27; i++) {
            items[i] = cloneItem(storage[i + 9]);
        }

        // Хотбар: 9 слотов.
        // В Bukkit storageContents слоты 0-8 — хотбар.
        for (int i = 0; i < 9; i++) {
            items[27 + i] = cloneItem(storage[i]);
        }

        // Броня: фиксируем явно, не полагаясь на порядок массива.
        items[36] = cloneItem(inventory.getHelmet());
        items[37] = cloneItem(inventory.getChestplate());
        items[38] = cloneItem(inventory.getLeggings());
        items[39] = cloneItem(inventory.getBoots());

        // Вторая рука.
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
            // Сначала записываем все предметы на диск.
            plugin.getGraveManager().addGrave(grave);

        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось сохранить вещи игрока "
                            + player.getName()
                            + ". Используется обычная смерть Minecraft."
            );

            exception.printStackTrace();

            player.sendMessage("§cНе удалось создать надгробие!");
            player.sendMessage(
                    "§eТвои вещи выпадут обычным способом."
            );

            return;
        }

        // Только после успешного сохранения отключаем выпадение.
        event.setKeepInventory(true);
        event.getDrops().clear();

        inventory.clear();
        inventory.setArmorContents(new ItemStack[4]);
        inventory.setItemInOffHand(null);

        boolean placed = false;

        try {
            placed = plugin.getPlacementManager().placeGrave(grave);
        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Вещи сохранены, но произошла ошибка размещения могилы "
                            + grave.getGraveId()
            );
            exception.printStackTrace();
        }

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
