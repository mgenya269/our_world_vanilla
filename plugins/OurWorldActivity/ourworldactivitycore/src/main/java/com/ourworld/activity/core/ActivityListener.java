package com.ourworld.activity.core;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tracks a player's open inventory only after an interaction involving an
 * inventory that contains items. All Bukkit inventory access stays on the
 * server thread.
 */
public final class ActivityListener implements Listener {

    private final OurWorldActivityCore plugin;
    private final Map<UUID, TrackedInventory> trackedInventories = new HashMap<>();

    public ActivityListener(OurWorldActivityCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        // A click in an empty slot can still be the first meaningful interaction
        // (for example, placing an item from another player-inventory slot).
        boolean interactionHasItems = hasItem(event.getCurrentItem())
                || hasItem(event.getCursor())
                || hasAnyPlayerItem(player)
                || hasAnyInventoryItem(event.getView().getTopInventory());

        int hotbarButton = event.getHotbarButton();
        if (!interactionHasItems && hotbarButton >= 0) {
            interactionHasItems = hasItem(player.getInventory().getItem(hotbarButton));
        }

        // getHotbarButton() is -1 for offhand swaps, so inspect the offhand too.
        if (!interactionHasItems) {
            interactionHasItems = hasItem(player.getInventory().getItemInOffHand());
        }

        if (interactionHasItems && event.getView().getType() != InventoryType.CREATIVE) {
            activateTracking(player, event.getView());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getView().getType() != InventoryType.CREATIVE
                && (hasItem(event.getOldCursor()) || hasAnyPlayerItem(player))) {
            activateTracking(player, event.getView());
        }
    }

    private boolean hasItem(ItemStack item) {
        return item != null && !item.getType().isAir();
    }

    private boolean hasAnyInventoryItem(Inventory inventory) {
        for (ItemStack item : inventory.getContents()) {
            if (hasItem(item)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAnyPlayerItem(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (ItemStack item : inventory.getStorageContents()) {
            if (hasItem(item)) {
                return true;
            }
        }
        for (ItemStack item : inventory.getArmorContents()) {
            if (hasItem(item)) {
                return true;
            }
        }
        return hasItem(inventory.getItemInOffHand());
    }

    private void activateTracking(Player player, InventoryView view) {
        UUID playerId = player.getUniqueId();
        Inventory top = view.getTopInventory();
        InventoryType type = view.getType();

        trackedInventories.put(playerId, new TrackedInventory(top, type));
        scheduleSnapshot(player, top, type);
    }

    private void scheduleSnapshot(Player player, Inventory expectedTop, InventoryType expectedType) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            UUID playerId = player.getUniqueId();
            TrackedInventory tracked = trackedInventories.get(playerId);
            if (tracked == null || tracked.topInventory != expectedTop || tracked.type != expectedType) {
                return;
            }

            InventoryView currentView = player.getOpenInventory();
            if (currentView.getTopInventory() != expectedTop || currentView.getType() != expectedType) {
                stopTracking(playerId);
                return;
            }

            plugin.getActivityService().publish(createSnapshot(player, currentView));
        });
    }

    /** Called by the Core's synchronous repeating task. */
    public void refreshActiveInventories() {
        Iterator<Map.Entry<UUID, TrackedInventory>> iterator = trackedInventories.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, TrackedInventory> entry = iterator.next();
            UUID playerId = entry.getKey();
            TrackedInventory tracked = entry.getValue();
            Player player = Bukkit.getPlayer(playerId);

            if (player == null || !player.isOnline()) {
                iterator.remove();
                plugin.getActivityService().remove(playerId);
                continue;
            }

            InventoryView currentView = player.getOpenInventory();
            if (currentView.getTopInventory() != tracked.topInventory
                    || currentView.getType() != tracked.type) {
                iterator.remove();
                plugin.getActivityService().remove(playerId);
                continue;
            }

            plugin.getActivityService().publish(createSnapshot(player, currentView));
        }
    }

    private ActivitySnapshot createSnapshot(Player player, InventoryView view) {
        List<ActivitySlot> slots = new ArrayList<>();
        InventoryType type = view.getType();
        Inventory top = view.getTopInventory();
        PlayerInventory playerInventory = player.getInventory();

        if (type == InventoryType.CRAFTING) {
            addPlayerCrafting(top, slots);
        } else if (type == InventoryType.WORKBENCH) {
            addWorkbench(top, slots);
        } else {
            addTopInventory(type, top, slots);
        }

        addPlayerStorage(playerInventory, slots);
        addArmor(playerInventory, slots);
        addOffhand(playerInventory, slots);

        // Include the top-inventory size so chest row count is available to the renderer.
        String layoutType = type.name() + ":" + top.getSize();
        return new ActivitySnapshot(player.getUniqueId(), layoutType, slots, 0);
    }

    private void addPlayerCrafting(Inventory top, List<ActivitySlot> slots) {
        // Player crafting view: result at 0, 2x2 matrix at 1..4.
        if (top.getSize() > 0) {
            addSlot(slots, "RESULT", 0, top.getItem(0));
        }
        for (int slot = 1; slot <= 4 && slot < top.getSize(); slot++) {
            addSlot(slots, "CRAFTING", slot - 1, top.getItem(slot));
        }
    }

    private void addWorkbench(Inventory top, List<ActivitySlot> slots) {
        // Workbench view: result at 0, 3x3 matrix at 1..9.
        for (int slot = 0; slot < top.getSize(); slot++) {
            ItemStack item = top.getItem(slot);
            if (slot == 0) {
                addSlot(slots, "RESULT", 0, item);
            } else if (slot <= 9) {
                addSlot(slots, "CRAFTING", slot - 1, item);
            } else {
                addSlot(slots, "TOP", slot, item);
            }
        }
    }

    private void addTopInventory(InventoryType type, Inventory top, List<ActivitySlot> slots) {
        for (int slot = 0; slot < top.getSize(); slot++) {
            ItemStack item = top.getItem(slot);
            switch (type) {
                case ANVIL, GRINDSTONE, CARTOGRAPHY -> {
                    if (slot == 2) addSlot(slots, "RESULT", 0, item);
                    else if (slot <= 1) addSlot(slots, "INPUT", slot, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case SMITHING, SMITHING_NEW -> {
                    if (slot == 3) addSlot(slots, "RESULT", 0, item);
                    else if (slot <= 2) addSlot(slots, "INPUT", slot, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case MERCHANT -> {
                    if (slot == 2) addSlot(slots, "RESULT", 0, item);
                    else if (slot <= 1) addSlot(slots, "INPUT", slot, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case STONECUTTER -> {
                    if (slot == 1) addSlot(slots, "RESULT", 0, item);
                    else if (slot == 0) addSlot(slots, "INPUT", 0, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case LOOM -> {
                    if (slot == 3) addSlot(slots, "RESULT", 0, item);
                    else if (slot <= 2) addSlot(slots, "INPUT", slot, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case ENCHANTING -> {
                    if (slot == 0) addSlot(slots, "INPUT", 0, item);
                    else if (slot == 1) addSlot(slots, "LAPIS", 0, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                // Furnace-family and brewing slots retain their native indexes;
                // InventorySlotLayout gives those types dedicated positions.
                default -> addSlot(slots, "TOP", slot, item);
            }
        }
    }

    private void addSlot(List<ActivitySlot> slots, String section, int index, ItemStack item) {
        slots.add(new ActivitySlot(section, index, item));
    }

    private void addPlayerStorage(PlayerInventory inventory, List<ActivitySlot> slots) {
        ItemStack[] contents = inventory.getStorageContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (slot < 9) {
                addSlot(slots, "HOTBAR", slot, contents[slot]);
            } else {
                addSlot(slots, "PLAYER_MAIN", slot - 9, contents[slot]);
            }
        }
    }

    private void addArmor(PlayerInventory inventory, List<ActivitySlot> slots) {
        ItemStack[] armor = inventory.getArmorContents();
        for (int slot = 0; slot < armor.length; slot++) {
            addSlot(slots, "ARMOR", slot, armor[slot]);
        }
    }

    private void addOffhand(PlayerInventory inventory, List<ActivitySlot> slots) {
        addSlot(slots, "OFFHAND", 0, inventory.getItemInOffHand());
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        UUID playerId = player.getUniqueId();
        TrackedInventory tracked = trackedInventories.get(playerId);
        if (tracked != null && tracked.topInventory == event.getView().getTopInventory()) {
            stopTracking(playerId);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        stopTracking(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        stopTracking(event.getPlayer().getUniqueId());
    }

    private void stopTracking(UUID playerId) {
        trackedInventories.remove(playerId);
        plugin.getActivityService().remove(playerId);
    }

    private static final class TrackedInventory {
        private final Inventory topInventory;
        private final InventoryType type;

        private TrackedInventory(Inventory topInventory, InventoryType type) {
            this.topInventory = topInventory;
            this.type = type;
        }
    }
}
