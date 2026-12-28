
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

        Player player = (Player) event.getPlayer();
        GraveManager manager = plugin.getGraveManager();

        try {
            GraveRecord original =
                    manager.getGrave(holder.getGraveId());

            if (original == null) {
                manager.unlockGrave(
                        holder.getGraveId(),
                        player.getUniqueId()
                );
                return;
            }

            // Создаём отдельную запись.
            // Исходная могила не меняется до успешного сохранения.
            GraveRecord updated = new GraveRecord(
                    original.getGraveId(),
                    original.getOwnerId(),
                    original.getOwnerName(),
                    original.getWorldId(),
                    original.getWorldName(),
                    original.getX(),
                    original.getY(),
                    original.getZ(),
                    original.getItems(),
                    original.isPlaced()
            );

            // Броня.
            for (int i = 0; i < 4; i++) {
                updated.setItem(36 + i, inventory.getItem(i));
            }

            // Вторая рука.
            updated.setItem(40, inventory.getItem(8));

            // Основной инвентарь.
            for (int i = 0; i < 27; i++) {
                updated.setItem(i, inventory.getItem(9 + i));
            }

            // Быстрая панель.
            for (int i = 0; i < 9; i++) {
                updated.setItem(27 + i, inventory.getItem(36 + i));
            }

            // Сначала сохраняем копию.
            // GraveManager заменит запись только после успешной записи.
            manager.updateGrave(updated);

            // Удаляем пустую могилу только после сохранения.
            if (updated.isEmpty()) {
                removeEmptyGrave(updated);
            } else {
                manager.unlockGrave(
                        holder.getGraveId(),
                        player.getUniqueId()
                );
            }

        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось сохранить содержимое надгробия "
                            + holder.getGraveId()
            );

            exception.printStackTrace();

            // Не освобождаем блокировку.
            // Пока игрок в сети, пробуем снова открыть тот же интерфейс.
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    player.openInventory(inventory);
                    player.sendMessage(
                            "§cНе удалось сохранить могилу. "
                                    + "Интерфейс оставлен открытым. "
                                    + "Попробуй закрыть его позже."
                    );
                } else {
                    manager.unlockGrave(
                            holder.getGraveId(),
                            player.getUniqueId()
                    );
                }
            });
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        if (player.getOpenInventory().getTopInventory()
                .getHolder() instanceof GraveInventoryHolder) {
            player.closeInventory();
        }

        plugin.getGraveManager().unlockAllForPlayer(
                player.getUniqueId()
        );
    }

    private void removeEmptyGrave(GraveRecord grave) {
        // Сначала удаляем запись из постоянного хранилища.
        // Если запись не удалится, физическое надгробие останется.
        plugin.getGraveManager().removeGrave(grave.getGraveId());

        World world = Bukkit.getWorld(grave.getWorldId());

        if (world == null || !grave.isPlaced()) {
            return;
        }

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

    private boolean isDecorativeSlot(int slot) {
        return (slot >= 4 && slot <= 7)
                || (slot >= 45 && slot <= 53);
    }
}
