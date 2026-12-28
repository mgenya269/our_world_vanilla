
package org.ourworld.graves;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

public final class GraveInventoryManager {

    private final OurWorldGraves plugin;

    public GraveInventoryManager(OurWorldGraves plugin) {
        this.plugin = plugin;
    }

    public Inventory createInventory(GraveRecord grave) {

        GraveInventoryHolder holder =
                new GraveInventoryHolder(grave.getGraveId());

        Inventory inventory = plugin.getServer().createInventory(
                holder,
                54,
                "Надгробие: " + grave.getOwnerName()
        );

        holder.setInventory(inventory);

        ItemStack[] items = grave.getItems();

        // Броня.
        for (int i = 0; i < 4; i++) {
            inventory.setItem(i, items[36 + i]);
        }

        // Центральная декоративная область.
        inventory.setItem(4, createGraveIcon(grave));

        // Заполняем остальные декоративные слоты.
        ItemStack filler = createFiller();

        for (int i = 5; i <= 7; i++) {
            inventory.setItem(i, filler);
        }

        // Вторая рука.
        inventory.setItem(8, items[40]);

        // Основной инвентарь.
        for (int i = 0; i < 27; i++) {
            inventory.setItem(9 + i, items[i]);
        }

        // Быстрая панель.
        for (int i = 0; i < 9; i++) {
            inventory.setItem(36 + i, items[27 + i]);
        }

        // Нижняя декоративная полоса.
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, filler);
        }

        return inventory;
    }

    private ItemStack createGraveIcon(GraveRecord grave) {

        ItemStack icon = new ItemStack(
                Material.MOSSY_STONE_BRICK_WALL
        );

        ItemMeta meta = icon.getItemMeta();

        if (meta != null) {
            meta.setDisplayName("§7Надгробие");

            meta.setLore(Arrays.asList(
                    "§f" + grave.getOwnerName(),
                    "§8Смерть"
            ));

            icon.setItemMeta(meta);
        }

        return icon;
    }

    private ItemStack createFiller() {

        ItemStack item = new ItemStack(
                Material.GRAY_STAINED_GLASS_PANE
        );

        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(" ");
            item.setItemMeta(meta);
        }

        return item;
    }
}
