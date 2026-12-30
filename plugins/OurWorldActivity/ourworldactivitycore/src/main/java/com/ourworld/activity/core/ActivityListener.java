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

/** Tracks server-visible inventory views after the player interacts with them. */
public final class ActivityListener implements Listener {
    private final OurWorldActivityCore plugin;
    private final Map<UUID, TrackedInventory> trackedInventories = new HashMap<>();

    public ActivityListener(OurWorldActivityCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !plugin.isActivityEnabled()) return;
        // rawSlot < 0 means the click happened outside the inventory window.
        if (event.getRawSlot() < 0) return;
        // Any click inside the open window activates the panel, including an empty slot.
        activateTracking(player, event.getView());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !plugin.isActivityEnabled()) return;
        if (event.getRawSlots().isEmpty()) return;
        activateTracking(player, event.getView());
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
            if (!plugin.isActivityEnabled() || !player.isOnline()) return;
            UUID playerId = player.getUniqueId();
            TrackedInventory tracked = trackedInventories.get(playerId);
            if (tracked == null || tracked.topInventory != expectedTop || tracked.type != expectedType) return;
            InventoryView currentView = player.getOpenInventory();
            if (currentView.getTopInventory() != expectedTop || currentView.getType() != expectedType) {
                stopTracking(playerId);
                return;
            }
            plugin.getActivityService().publish(createSnapshot(player, currentView));
        });
    }

    /** Called synchronously by the Core's repeating safety refresh. */
    public void refreshActiveInventories() {
        if (!plugin.isActivityEnabled()) return;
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
            if (currentView.getTopInventory() != tracked.topInventory || currentView.getType() != tracked.type) {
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

        if (type == InventoryType.CRAFTING) addPlayerCrafting(top, slots);
        else if (type == InventoryType.WORKBENCH) addWorkbench(top, slots);
        else addTopInventory(type, top, slots);

        addPlayerStorage(playerInventory, slots);
        addArmor(playerInventory, slots);
        addExtra(playerInventory, slots);

        // The mouse-held stack is represented visually as its own slot; it is never modified.
        addSlot(slots, "CURSOR", 0, view.getCursor());

        String layoutType = type.name() + ":" + top.getSize();
        return new ActivitySnapshot(player.getUniqueId(), layoutType, slots, 0);
    }

    private void addPlayerCrafting(Inventory top, List<ActivitySlot> slots) {
        if (top.getSize() > 0) addSlot(slots, "RESULT", 0, top.getItem(0));
        for (int slot = 1; slot <= 4 && slot < top.getSize(); slot++)
            addSlot(slots, "CRAFTING", slot - 1, top.getItem(slot));
    }

    private void addWorkbench(Inventory top, List<ActivitySlot> slots) {
        for (int slot = 0; slot < top.getSize(); slot++) {
            if (slot == 0) addSlot(slots, "RESULT", 0, top.getItem(slot));
            else if (slot <= 9) addSlot(slots, "CRAFTING", slot - 1, top.getItem(slot));
            else addSlot(slots, "TOP", slot, top.getItem(slot));
        }
    }

    private void addTopInventory(InventoryType type, Inventory top, List<ActivitySlot> slots) {
        for (int slot = 0; slot < top.getSize(); slot++) {
            ItemStack item = top.getItem(slot);
            switch (type) {
                case ANVIL, CARTOGRAPHY, GRINDSTONE -> {
                    if (slot == 2) addSlot(slots, "RESULT", 0, item);
                    else addSlot(slots, "INPUT", slot, item);
                }
                case SMITHING, SMITHING_NEW -> {
                    if (slot == 3) addSlot(slots, "RESULT", 0, item);
                    else addSlot(slots, "INPUT", slot, item);
                }
                case MERCHANT -> {
                    if (slot == 2) addSlot(slots, "RESULT", 0, item);
                    else addSlot(slots, "INPUT", slot, item);
                }
                case STONECUTTER -> {
                    if (slot == 1) addSlot(slots, "RESULT", 0, item);
                    else addSlot(slots, "INPUT", slot, item);
                }
                case LOOM -> {
                    if (slot == 3) addSlot(slots, "RESULT", 0, item);
                    else addSlot(slots, "INPUT", slot, item);
                }
                case ENCHANTING -> {
                    if (slot == 0) addSlot(slots, "INPUT", 0, item);
                    else if (slot == 1) addSlot(slots, "LAPIS", 0, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case FURNACE, BLAST_FURNACE, SMOKER -> {
                    if (slot == 0) addSlot(slots, "INPUT", 0, item);
                    else if (slot == 1) addSlot(slots, "FUEL", 0, item);
                    else if (slot == 2) addSlot(slots, "RESULT", 0, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case BREWING -> {
                    if (slot <= 2) addSlot(slots, "BOTTLE", slot, item);
                    else if (slot == 3) addSlot(slots, "INGREDIENT", 0, item);
                    else if (slot == 4) addSlot(slots, "FUEL", 0, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case BEACON -> addSlot(slots, "OFFERING", slot, item);
                case LECTERN -> addSlot(slots, "BOOK", slot, item);
                case PLAYER -> {
                    if (slot < 9) addSlot(slots, "TARGET_HOTBAR", slot, item);
                    else if (slot < 36) addSlot(slots, "TARGET_MAIN", slot - 9, item);
                    else if (slot < 40) addSlot(slots, "TARGET_ARMOR", slot - 36, item);
                    else if (slot == 40) addSlot(slots, "TARGET_OFFHAND", 0, item);
                    else if (slot == 41) addSlot(slots, "TARGET_BODY", 0, item);
                    else if (slot == 42) addSlot(slots, "TARGET_SADDLE", 0, item);
                    else addSlot(slots, "TOP", slot, item);
                }
                case CRAFTER -> addSlot(slots, "CRAFTING", slot, item);
                case CHEST, BARREL, ENDER_CHEST, SHULKER_BOX,
                     DISPENSER, DROPPER, HOPPER,
                     CHISELED_BOOKSHELF, SHELF, JUKEBOX, COMPOSTER,
                     DECORATED_POT, CREATIVE -> addSlot(slots, "TOP", slot, item);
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
            if (slot < 9) addSlot(slots, "HOTBAR", slot, contents[slot]);
            else addSlot(slots, "PLAYER_MAIN", slot - 9, contents[slot]);
        }
    }

    private void addArmor(PlayerInventory inventory, List<ActivitySlot> slots) {
        ItemStack[] armor = inventory.getArmorContents();
        for (int slot = 0; slot < armor.length; slot++) addSlot(slots, "ARMOR", slot, armor[slot]);
    }

    private void addExtra(PlayerInventory inventory, List<ActivitySlot> slots) {
        // Paper's extra contents include the offhand, body and saddle slots.
        // Read this array once so the offhand is not rendered twice.
        ItemStack[] extra = inventory.getExtraContents();
        for (int slot = 0; slot < extra.length; slot++) {
            String section = switch (slot) {
                case 0 -> "OFFHAND";
                case 1 -> "BODY";
                case 2 -> "SADDLE";
                default -> "EXTRA";
            };
            addSlot(slots, section, 0, extra[slot]);
        }
        // Defensive fallback for non-standard PlayerInventory implementations.
        if (extra.length == 0) addSlot(slots, "OFFHAND", 0, inventory.getItemInOffHand());
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        UUID playerId = player.getUniqueId();
        TrackedInventory tracked = trackedInventories.get(playerId);
        if (tracked != null && tracked.topInventory == event.getView().getTopInventory()) stopTracking(playerId);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) { stopTracking(event.getPlayer().getUniqueId()); }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) { stopTracking(event.getPlayer().getUniqueId()); }

    public void clearTracking() {
        for (UUID playerId : List.copyOf(trackedInventories.keySet())) stopTracking(playerId);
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
