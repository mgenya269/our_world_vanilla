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

/** Tracks server-visible inventory views after any interaction inside the window. */
public final class ActivityListener implements Listener {
    private final OurWorldActivityCore plugin;
    private final Map<UUID, TrackedInventory> trackedInventories = new HashMap<>();

    public ActivityListener(OurWorldActivityCore plugin) { this.plugin = plugin; }

    // Do not ignore cancelled clicks: the requirement is activation on any click in the GUI.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !plugin.isActivityEnabled()) return;
        if (event.getRawSlot() < 0) return;
        activateTracking(player, event.getView());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = false)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !plugin.isActivityEnabled()) return;
        if (event.getRawSlots().isEmpty()) return;
        activateTracking(player, event.getView());
    }

    private void activateTracking(Player player, InventoryView view) {
        UUID id = player.getUniqueId();
        Inventory top = view.getTopInventory();
        InventoryType type = view.getType();
        trackedInventories.put(id, new TrackedInventory(top, type));
        Bukkit.getScheduler().runTask(plugin, () -> publishIfStillOpen(player, top, type));
    }

    private void publishIfStillOpen(Player player, Inventory expectedTop, InventoryType expectedType) {
        if (!plugin.isActivityEnabled() || !player.isOnline()) return;
        UUID id = player.getUniqueId();
        TrackedInventory tracked = trackedInventories.get(id);
        if (tracked == null || tracked.topInventory != expectedTop || tracked.type != expectedType) return;
        InventoryView view = player.getOpenInventory();
        if (view.getTopInventory() != expectedTop || view.getType() != expectedType) {
            stopTracking(id);
            return;
        }
        plugin.getActivityService().publish(createSnapshot(player, view));
    }

    /** Periodic safety refresh also captures server-side changes not accompanied by a click. */
    public void refreshActiveInventories() {
        if (!plugin.isActivityEnabled()) return;
        Iterator<Map.Entry<UUID, TrackedInventory>> iterator = trackedInventories.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, TrackedInventory> entry = iterator.next();
            UUID id = entry.getKey();
            TrackedInventory tracked = entry.getValue();
            Player player = Bukkit.getPlayer(id);
            if (player == null || !player.isOnline()) {
                iterator.remove();
                plugin.getActivityService().remove(id);
                continue;
            }
            InventoryView view = player.getOpenInventory();
            if (view.getTopInventory() != tracked.topInventory || view.getType() != tracked.type) {
                iterator.remove();
                plugin.getActivityService().remove(id);
                continue;
            }
            plugin.getActivityService().publish(createSnapshot(player, view));
        }
    }

    private ActivitySnapshot createSnapshot(Player player, InventoryView view) {
        List<ActivitySlot> slots = new ArrayList<>();
        InventoryType type = view.getType();
        Inventory top = view.getTopInventory();
        PlayerInventory inventory = player.getInventory();

        if (type == InventoryType.CRAFTING) addPlayerCrafting(top, slots);
        else if (type == InventoryType.WORKBENCH) addWorkbench(top, slots);
        else addTopInventory(type, top, slots);

        addPlayerStorage(inventory, slots);
        addArmor(inventory, slots);
        addExtra(inventory, slots);
        addSlot(slots, "CURSOR", 0, view.getCursor());
        return new ActivitySnapshot(player.getUniqueId(), type.name() + ":" + top.getSize(), slots, 0);
    }

    private void addPlayerCrafting(Inventory top, List<ActivitySlot> slots) {
        if (top.getSize() > 0) addSlot(slots, "RESULT", 0, top.getItem(0));
        for (int i = 1; i <= 4 && i < top.getSize(); i++) addSlot(slots, "CRAFTING", i - 1, top.getItem(i));
    }

    private void addWorkbench(Inventory top, List<ActivitySlot> slots) {
        for (int i = 0; i < top.getSize(); i++) {
            if (i == 0) addSlot(slots, "RESULT", 0, top.getItem(i));
            else if (i <= 9) addSlot(slots, "CRAFTING", i - 1, top.getItem(i));
            else addSlot(slots, "TOP", i, top.getItem(i));
        }
    }

    private void addTopInventory(InventoryType type, Inventory top, List<ActivitySlot> slots) {
        for (int i = 0; i < top.getSize(); i++) {
            ItemStack item = top.getItem(i);
            switch (type) {
                case ANVIL, CARTOGRAPHY, GRINDSTONE -> addSlot(slots, i == 2 ? "RESULT" : "INPUT", i == 2 ? 0 : i, item);
                case SMITHING, SMITHING_NEW -> addSlot(slots, i == 3 ? "RESULT" : "INPUT", i == 3 ? 0 : i, item);
                case MERCHANT -> addSlot(slots, i == 2 ? "RESULT" : "INPUT", i == 2 ? 0 : i, item);
                case STONECUTTER -> addSlot(slots, i == 1 ? "RESULT" : "INPUT", i == 1 ? 0 : i, item);
                case LOOM -> addSlot(slots, i == 3 ? "RESULT" : "INPUT", i == 3 ? 0 : i, item);
                case ENCHANTING -> addSlot(slots, i == 0 ? "INPUT" : i == 1 ? "LAPIS" : "TOP", i == 1 ? 0 : i, item);
                case FURNACE, BLAST_FURNACE, SMOKER -> addSlot(slots, i == 0 ? "INPUT" : i == 1 ? "FUEL" : i == 2 ? "RESULT" : "TOP", i == 2 ? 0 : i, item);
                case BREWING -> addSlot(slots, i <= 2 ? "BOTTLE" : i == 3 ? "INGREDIENT" : i == 4 ? "FUEL" : "TOP", i <= 2 ? i : i == 3 || i == 4 ? 0 : i, item);
                case BEACON -> addSlot(slots, "OFFERING", i, item);
                case LECTERN -> addSlot(slots, "BOOK", i, item);
                case PLAYER -> addSlot(slots, i < 9 ? "TARGET_HOTBAR" : i < 36 ? "TARGET_MAIN" : i < 40 ? "TARGET_ARMOR" : i == 40 ? "TARGET_OFFHAND" : i == 41 ? "TARGET_BODY" : i == 42 ? "TARGET_SADDLE" : "TOP", i < 9 ? i : i < 36 ? i - 9 : i < 40 ? i - 36 : 0, item);
                case CRAFTER -> addSlot(slots, "CRAFTING", i, item);
                default -> addSlot(slots, "TOP", i, item);
            }
        }
    }

    private void addSlot(List<ActivitySlot> slots, String section, int index, ItemStack item) { slots.add(new ActivitySlot(section, index, item)); }

    private void addPlayerStorage(PlayerInventory inventory, List<ActivitySlot> slots) {
        ItemStack[] contents = inventory.getStorageContents();
        for (int i = 0; i < contents.length; i++) addSlot(slots, i < 9 ? "HOTBAR" : "PLAYER_MAIN", i < 9 ? i : i - 9, contents[i]);
    }

    private void addArmor(PlayerInventory inventory, List<ActivitySlot> slots) {
        ItemStack[] armor = inventory.getArmorContents();
        for (int i = 0; i < armor.length; i++) addSlot(slots, "ARMOR", i, armor[i]);
    }

    private void addExtra(PlayerInventory inventory, List<ActivitySlot> slots) {
        ItemStack[] extra = inventory.getExtraContents();
        for (int i = 0; i < extra.length; i++) addSlot(slots, switch (i) { case 0 -> "OFFHAND"; case 1 -> "BODY"; case 2 -> "SADDLE"; default -> "EXTRA"; }, 0, extra[i]);
        if (extra.length == 0) addSlot(slots, "OFFHAND", 0, inventory.getItemInOffHand());
    }

    @EventHandler public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        UUID id = player.getUniqueId();
        TrackedInventory tracked = trackedInventories.get(id);
        if (tracked != null && tracked.topInventory == event.getView().getTopInventory()) stopTracking(id);
    }
    @EventHandler public void onPlayerQuit(PlayerQuitEvent event) { stopTracking(event.getPlayer().getUniqueId()); }
    @EventHandler public void onWorldChange(PlayerChangedWorldEvent event) { stopTracking(event.getPlayer().getUniqueId()); }

    public void clearTracking() { for (UUID id : List.copyOf(trackedInventories.keySet())) stopTracking(id); }
    private void stopTracking(UUID id) { trackedInventories.remove(id); plugin.getActivityService().remove(id); }

    private static final class TrackedInventory {
        private final Inventory topInventory;
        private final InventoryType type;
        private TrackedInventory(Inventory topInventory, InventoryType type) { this.topInventory = topInventory; this.type = type; }
    }
}
