
package org.ourworld.graves;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;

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

        int slot = event.getRawSlot();

        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR
                || event.getClick().isShiftClick()
                || event.getClick().isKeyboardClick()
                || event.getClick().isCreativeAction()) {
            event.setCancelled(true);
            return;
        }

        if (slot >= 0 && slot < top.getSize()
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

        if (!(inventory.getHolder() instanceof GraveInventoryHolder holder)) {
            return;
        }

        GraveManager manager = plugin.getGraveManager();

        try {
            GraveRecord grave = manager.getGrave(holder.getGraveId());

            if (grave == null) {
                return;
            }

            // Сохраняем броню.
            for (int i = 0; i < 4; i++) {
                grave.setItem(36 + i, inventory.getItem(i));
            }

            // Сохраняем предмет второй руки.
            grave.setItem(40, inventory.getItem(8));

            // Сохраняем основной инвентарь.
            for (int i = 0; i < 27; i++) {
                grave.setItem(i, inventory.getItem(9 + i));
            }

            // Сохраняем хотбар.
            for (int i = 0; i < 9; i++) {
                grave.setItem(27 + i, inventory.getItem(36 + i));
            }

            // Сначала сохраняем содержимое.
            manager.updateGrave(grave);

            // Только после успешного сохранения удаляем пустое надгробие.
            if (grave.isEmpty()) {
                removeEmptyGrave(grave);
            }

        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось сохранить содержимое надгробия "
                            + holder.getGraveId()
            );
            exception.printStackTrace();

        } finally {
            // Освобождаем надгробие после закрытия интерфейса.
            manager.unlockGrave(
                    holder.getGraveId(),
                    event.getPlayer().getUniqueId()
            );
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {

        Player player = event.getPlayer();

        // Закрытие интерфейса вызывает InventoryCloseEvent,
        // в котором сохраняются предметы и снимается блокировка.
        if (player.getOpenInventory().getTopInventory()
                .getHolder() instanceof GraveInventoryHolder) {
            player.closeInventory();
        }

        // Дополнительная очистка блокировок игрока.
        plugin.getGraveManager().unlockAllForPlayer(
                player.getUniqueId()
        );
    }

    private void removeEmptyGrave(GraveRecord grave) {

        World world = Bukkit.getWorld(grave.getWorldId());

        if (world != null && grave.isPlaced()) {

            Location location = new Location(
                    world,
                    grave.getX(),
                    grave.getY(),
                    grave.getZ()
            );

            plugin.getNameDisplay().remove(grave, location);

            Block base = location.getBlock();

            if (base.getType() == Material.MOSSY_STONE_BRICK_WALL) {
                base.setType(Material.AIR, false);
            }

            Block top = base.getRelative(0, 1, 0);

            if (top.getType() == Material.MOSS_CARPET) {
                top.setType(Material.AIR, false);
            }
        }

        plugin.getGraveManager().removeGrave(grave.getGraveId());
    }

    private boolean isDecorativeSlot(int slot) {
        return (slot >= 4 && slot <= 7)
                || (slot >= 45 && slot <= 53);
    }
}
