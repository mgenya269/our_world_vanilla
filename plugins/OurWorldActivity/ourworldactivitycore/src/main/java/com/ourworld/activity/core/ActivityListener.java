
package com.ourworld.activity.core;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class ActivityListener implements Listener {

    private final OurWorldActivityCore plugin;

    public ActivityListener(OurWorldActivityCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        InventoryView view = event.getView();

        scheduleSnapshot(player, view);
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        InventoryView view = event.getView();

        scheduleSnapshot(player, view);
    }

    private void scheduleSnapshot(Player player, InventoryView originalView) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            InventoryView currentView = player.getOpenInventory();

            if (currentView.getTopInventory() != originalView.getTopInventory()) {
                return;
            }

            ActivitySnapshot snapshot = createSnapshot(player, currentView);

            if (snapshot != null) {
                plugin.getActivityService().publish(snapshot);
            }
        });
    }

    private ActivitySnapshot createSnapshot(Player player, InventoryView view) {
        List<ActivitySlot> slots = new ArrayList<>();

        InventoryType type = view.getType();
        int topSize = view.getTopInventory().getSize();

        for (int rawSlot = 0; rawSlot < view.countSlots(); rawSlot++) {
            ItemStack item = view.getItem(rawSlot);

            if (rawSlot < topSize) {
                String section = getTopSection(type, rawSlot);

                slots.add(new ActivitySlot(
                        section,
                        rawSlot,
                        item
                ));
            } else {
                int localSlot = view.convertSlot(rawSlot);

                String section = localSlot < 9
                        ? "HOTBAR"
                        : "PLAYER_MAIN";

                slots.add(new ActivitySlot(
                        section,
                        localSlot,
                        item
                ));
            }
        }

        if (type == InventoryType.CRAFTING) {
            ItemStack[] armor = player.getInventory().getArmorContents();

            for (int i = 0; i < armor.length; i++) {
                slots.add(new ActivitySlot("ARMOR", i, armor[i]));
            }

            slots.add(new ActivitySlot(
                    "OFFHAND",
                    0,
                    player.getInventory().getItemInOffHand()
            ));
        }

        return new ActivitySnapshot(
                player.getUniqueId(),
                type.name(),
                slots,
                0
        );
    }

    private String getTopSection(InventoryType type, int rawSlot) {
        if (type == InventoryType.CRAFTING) {
            return rawSlot == 0 ? "RESULT" : "CRAFTING";
        }

        return "TOP";
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            plugin.getActivityService().remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getActivityService().remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        plugin.getActivityService().remove(event.getPlayer().getUniqueId());
    }
}
