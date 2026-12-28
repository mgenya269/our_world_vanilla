package org.ourworld.graves;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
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

        // Разрешаем только обычное взятие и размещение предметов.
        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR
                || event.getClick().isShiftClick()
                || event.getClick().isKeyboardClick()
                || event.getClick().isCreativeAction()
                || event.getClick().isRightClick()
                        && event.getRawSlot() < top.getSize()
                        && isDecorativeSlot(event.getRawSlot())) {
            event.setCancelled(true);
            return;
        }

        int slot = event.getRawSlot();

        if (slot >= 0
                && slot < top.getSize()
                && isDecorativeSlot(slot)) {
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

            if (grave.isEmpty()) {
                removeEmptyGrave(grave);
            }

        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось сохранить содержимое могилы "
                            + grave.getGraveId()
            );

            exception.printStackTrace();
        }
    }

    private void removeEmptyGrave(GraveRecord grave) {

        // Сначала удаляем запись из постоянного хранилища.
        plugin.getGraveManager().removeGrave(grave.getGraveId());

        World world = Bukkit.getWorld(grave.getWorldId());

        if (world == null || !grave.isPlaced()) {
            return;
        }

        org.bukkit.Location location = new org.bukkit.Location(
                world,
                grave.getX(),
                grave.getY(),
                grave.getZ()
        );

        // Удаляем надпись с ником.
        plugin.getNameDisplay().remove(grave, location);

        // Удаляем блок надгробия.
        Block base = location.getBlock();

        if (base.getType() == Material.MOSSY_STONE_BRICK_WALL) {
            base.setType(Material.AIR, false);
        }

        // Удаляем мох сверху.
        Block top = base.getRelative(0, 1, 0);

        if (top.getType() == Material.MOSS_CARPET) {
            top.setType(Material.AIR, false);
        }
    }

    private boolean isDecorativeSlot(int slot) {
        return slot >= 4 && slot <= 7
                || slot >= 45 && slot <= 53;
    }
}
