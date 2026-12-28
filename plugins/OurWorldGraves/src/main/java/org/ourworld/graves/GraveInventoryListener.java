package org.ourworld.graves;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public final class GraveInventoryListener implements Listener {

    private final OurWorldGraves plugin;

    public GraveInventoryListener(OurWorldGraves plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {

        Inventory top = event.getView().getTopInventory();

        if (!(top.getHolder() instanceof GraveInventoryHolder)) {
            return;
        }

        // Запрещаем быстрое перемещение и двойной сбор предметов.
        if (event.isShiftClick()
                || event.getClick() == ClickType.DOUBLE_CLICK) {
            event.setCancelled(true);
            return;
        }

        int slot = event.getRawSlot();

        // Клики по нижнему инвентарю игрока разрешены.
        if (slot >= top.getSize() || slot < 0) {
            return;
        }

        // Защищённые декоративные ячейки.
        if (isDecorativeSlot(slot)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {

        Inventory top = event.getView().getTopInventory();

        if (!(top.getHolder() instanceof GraveInventoryHolder)) {
            return;
        }

        for (int slot : event.getRawSlots()) {
            if (slot < top.getSize() && isDecorativeSlot(slot)) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {

        Inventory inventory = event.getView().getTopInventory();

        if (!(inventory.getHolder()
                instanceof GraveInventoryHolder holder)) {
            return;
        }

        GraveRecord grave = plugin.getGraveManager()
                .getGrave(holder.getGraveId());

        if (grave == null) {
            return;
        }

        // Сохраняем броню.
        for (int i = 0; i < 4; i++) {
            grave.setItem(36 + i, inventory.getItem(i));
        }

        // Сохраняем вторую руку.
        grave.setItem(40, inventory.getItem(8));

        // Сохраняем основной инвентарь.
        for (int i = 0; i < 27; i++) {
            grave.setItem(i, inventory.getItem(9 + i));
        }

        // Сохраняем быструю панель.
        for (int i = 0; i < 9; i++) {
            grave.setItem(27 + i, inventory.getItem(36 + i));
        }

        try {
            plugin.getGraveManager().updateGrave(grave);
        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось сохранить содержимое могилы "
                            + grave.getGraveId()
            );

            exception.printStackTrace();
        }
    }

    private boolean isDecorativeSlot(int slot) {
        return slot >= 4 && slot <= 7
                || slot >= 45 && slot <= 53;
    }
}
