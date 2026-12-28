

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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class GraveInventoryListener implements Listener {

    private static final long AUTOSAVE_INTERVAL = 40L;

    private final OurWorldGraves plugin;

    private final Map<UUID, GraveRecord> pendingSaves = new HashMap<>();
    private final Map<UUID, UUID> pendingPlayers = new HashMap<>();
    private final Map<UUID, Integer> retryTasks = new HashMap<>();
    private final Map<UUID, Integer> autosaveTasks = new HashMap<>();

    public GraveInventoryListener(OurWorldGraves plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();

        if (!(top.getHolder() instanceof GraveInventoryHolder holder)) {
            return;
        }

        int rawSlot = event.getRawSlot();

        if (event.getClick().isCreativeAction()
                || event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }

        if (rawSlot >= 0 && rawSlot < top.getSize()
                && isDecorativeSlot(rawSlot)) {
            event.setCancelled(true);
            return;
        }

        if (!event.isCancelled() && rawSlot != -999) {
            startAutosave(
                    holder.getGraveId(),
                    (Player) event.getWhoClicked()
            );
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();

        if (!(top.getHolder() instanceof GraveInventoryHolder holder)) {
            return;
        }

        for (int slot : event.getRawSlots()) {
            if (slot >= 0 && slot < top.getSize()
                    && isDecorativeSlot(slot)) {
                event.setCancelled(true);
                return;
            }
        }

        if (!event.isCancelled()) {
            startAutosave(
                    holder.getGraveId(),
                    (Player) event.getWhoClicked()
            );
        }
    }

    private void startAutosave(UUID graveId, Player player) {
        if (autosaveTasks.containsKey(graveId)) {
            return;
        }

        int taskId = Bukkit.getScheduler().runTaskTimer(
                plugin,
                () -> {
                    if (!player.isOnline()) {
                        cancelAutosave(graveId);
                        return;
                    }

                    Inventory currentTop =
                            player.getOpenInventory().getTopInventory();

                    if (!(currentTop.getHolder()
                            instanceof GraveInventoryHolder holder)
                            || !holder.getGraveId().equals(graveId)) {
                        cancelAutosave(graveId);
                        return;
                    }

                    saveSnapshot(
                            graveId,
                            player.getUniqueId(),
                            currentTop,
                            false
                    );
                },
                AUTOSAVE_INTERVAL,
                AUTOSAVE_INTERVAL
        ).getTaskId();

        autosaveTasks.put(graveId, taskId);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Inventory inventory = event.getView().getTopInventory();

        if (!(inventory.getHolder()
                instanceof GraveInventoryHolder holder)) {
            return;
        }

        Player player = (Player) event.getPlayer();
        UUID graveId = holder.getGraveId();

        cancelAutosave(graveId);

        saveSnapshot(
                graveId,
                player.getUniqueId(),
                inventory,
                true
        );
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Inventory top = player.getOpenInventory().getTopInventory();

        if (top.getHolder() instanceof GraveInventoryHolder holder) {
            UUID graveId = holder.getGraveId();

            cancelAutosave(graveId);

            saveSnapshot(
                    graveId,
                    player.getUniqueId(),
                    top,
                    true
            );
            return;
        }

        if (!hasPendingSaveFor(player.getUniqueId())) {
            plugin.getGraveManager()
                    .unlockAllForPlayer(player.getUniqueId());
        }
    }

    private void saveSnapshot(
            UUID graveId,
            UUID playerId,
            Inventory inventory,
            boolean unlockWhenSaved
    ) {
        GraveManager manager = plugin.getGraveManager();
        GraveRecord original = manager.getGrave(graveId);

        if (original == null) {
            plugin.getLogger().severe(
                    "Не найдена запись могилы " + graveId
                            + " при сохранении интерфейса."
            );

            manager.unlockGrave(graveId, playerId);
            return;
        }

        try {
            GraveRecord updated =
                    createUpdatedRecord(original, inventory);

            pendingSaves.put(graveId, updated);

            if (unlockWhenSaved) {
                pendingPlayers.put(graveId, playerId);
            }

            saveOrRetry(graveId);

        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось подготовить сохранение могилы "
                            + graveId
            );

            exception.printStackTrace();
        }
    }

    private GraveRecord createUpdatedRecord(
            GraveRecord original,
            Inventory inventory
    ) {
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

        for (int i = 0; i < 4; i++) {
            updated.setItem(36 + i, inventory.getItem(i));
        }

        updated.setItem(40, inventory.getItem(8));

        for (int i = 0; i < 27; i++) {
            updated.setItem(i, inventory.getItem(9 + i));
        }

        for (int i = 0; i < 9; i++) {
            updated.setItem(27 + i, inventory.getItem(36 + i));
        }

        return updated;
    }

    private void saveOrRetry(UUID graveId) {
        GraveRecord grave = pendingSaves.get(graveId);

        if (grave == null) {
            return;
        }

        try {
            plugin.getRecoveryStorage().savePending(grave);

            GraveManager manager = plugin.getGraveManager();

            if (grave.isEmpty()) {
                if (manager.getGrave(graveId) != null) {
                    manager.removeGrave(graveId);
                }

                removePhysicalGrave(grave);

            } else if (manager.getGrave(graveId) != null) {
                manager.updateGrave(grave);

            } else {
                manager.addGrave(grave);
            }

            plugin.getRecoveryStorage().removePending(graveId);

            pendingSaves.remove(graveId);
            UUID playerId = pendingPlayers.remove(graveId);

            cancelRetry(graveId);

            if (playerId != null) {
                manager.unlockGrave(graveId, playerId);
            }

        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось сохранить могилу " + graveId
                            + ". Данные оставлены для повторной попытки."
            );

            exception.printStackTrace();
            scheduleRetry(graveId);
        }
    }

    private void scheduleRetry(UUID graveId) {
        if (retryTasks.containsKey(graveId)) {
            return;
        }

        int taskId = Bukkit.getScheduler().runTaskTimer(
                plugin,
                () -> {
                    if (!pendingSaves.containsKey(graveId)) {
                        cancelRetry(graveId);
                        return;
                    }

                    saveOrRetry(graveId);
                },
                100L,
                100L
        ).getTaskId();

        retryTasks.put(graveId, taskId);
    }

    private void cancelRetry(UUID graveId) {
        Integer taskId = retryTasks.remove(graveId);

        if (taskId != null) {
            Bukkit.getScheduler().cancelTask(taskId);
        }
    }

    private void cancelAutosave(UUID graveId) {
        Integer taskId = autosaveTasks.remove(graveId);

        if (taskId != null) {
            Bukkit.getScheduler().cancelTask(taskId);
        }
    }

    private boolean hasPendingSaveFor(UUID playerId) {
        return pendingPlayers.containsValue(playerId);
    }

    private void removePhysicalGrave(GraveRecord grave) {
        if (!grave.isPlaced() || grave.getWorldId() == null) {
            return;
        }

        World world = Bukkit.getWorld(grave.getWorldId());

        if (world == null) {
            return;
        }

        Location location = new Location(
                world,
                grave.getX(),
                grave.getY(),
                grave.getZ()
        );

        if (!world.isChunkLoaded(
                location.getBlockX() >> 4,
                location.getBlockZ() >> 4
        )) {
            return;
        }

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
