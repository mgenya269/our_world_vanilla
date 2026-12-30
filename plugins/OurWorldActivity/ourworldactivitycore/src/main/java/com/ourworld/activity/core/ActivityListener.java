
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
        if (event.getWhoClicked() instanceof Player player) {
            scheduleSnapshot(player, event.getView());
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            scheduleSnapshot(player, event.getView());
        }
    }

    private void scheduleSnapshot(Player player, InventoryView originalView) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            InventoryView currentView = player.getOpenInventory();

            if (currentView.getTopInventory()
                    != originalView.getTopInventory()) {
                return;
            }

            ActivitySnapshot snapshot = createSnapshot(player, currentView);

            if (snapshot != null) {
                plugin.getActivityService().publish(snapshot);
            }
        });
    }

    private ActivitySnapshot createSnapshot(
            Player player,
            InventoryView view
    ) {
        List<ActivitySlot> slots = new ArrayList<>();

        InventoryType type = view.getType();
        int topSize = view.getTopInventory().getSize();

        for (int rawSlot = 0; rawSlot < view.countSlots(); rawSlot++) {
            ItemStack item = view.getItem(rawSlot);

            if (rawSlot < topSize) {
                if (type == InventoryType.CRAFTING) {
                    if (rawSlot == 0) {
                        slots.add(new ActivitySlot(
                                "RESULT", 0, item
                        ));
                    } else {
                        slots.add(new ActivitySlot(
                                "CRAFTING", rawSlot - 1, item
                        ));
                    }
                } else {
                    slots.add(new ActivitySlot(
                            "TOP", rawSlot, item
                    ));
                }

                continue;
            }

            int localSlot = view.convertSlot(rawSlot);
            String section;
            int slotIndex;

            if (localSlot >= 0 && localSlot <= 8) {
                section = "HOTBAR";
                slotIndex = localSlot;
            } else if (localSlot >= 9 && localSlot <= 35) {
                section = "PLAYER_MAIN";
                slotIndex = localSlot - 9;
            } else if (localSlot >= 36 && localSlot <= 39) {
                section = "ARMOR";
                slotIndex = localSlot - 36;
            } else if (localSlot == 40) {
                section = "OFFHAND";
                slotIndex = 0;
            } else {
                continue;
            }

            slots.add(new ActivitySlot(section, slotIndex, item));
        }

        return new ActivitySnapshot(
                player.getUniqueId(),
                type.name(),
                slots,
                0
        );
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
