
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
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;

public final class ActivityListener implements Listener {

    private final OurWorldActivityCore plugin;

    public ActivityListener(OurWorldActivityCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        boolean hasItem = hasItem(event.getCurrentItem())
                || hasItem(event.getCursor());

        // Учитываем обмен с клавишами 1–9.
        int hotbarButton = event.getHotbarButton();

        if (!hasItem && hotbarButton >= 0) {
            hasItem = hasItem(
                    player.getInventory().getItem(hotbarButton)
            );
        }

        // Учитываем обмен со второй рукой.
        if (!hasItem) {
            hasItem = hasItem(
                    player.getInventory().getItemInOffHand()
            );
        }

        if (hasItem) {
            scheduleSnapshot(player, event.getView());
        }
    }

    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!hasItem(event.getOldCursor())) {
            return;
        }

        scheduleSnapshot(player, event.getView());
    }

    private boolean hasItem(ItemStack item) {
        return item != null && !item.getType().isAir();
    }

    private void scheduleSnapshot(
            Player player,
            InventoryView originalView
    ) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            InventoryView currentView = player.getOpenInventory();

            if (currentView.getTopInventory()
                    != originalView.getTopInventory()) {
                return;
            }

            if (currentView.getType() != originalView.getType()) {
                return;
            }

            ActivitySnapshot snapshot =
                    createSnapshot(player, currentView);

            plugin.getActivityService().publish(snapshot);
        });
    }

    private ActivitySnapshot createSnapshot(
            Player player,
            InventoryView view
    ) {
        List<ActivitySlot> slots = new ArrayList<>();

        InventoryType type = view.getType();
        PlayerInventory inventory = player.getInventory();

        if (type == InventoryType.CRAFTING) {
            addPlayerCrafting(view, slots);
        } else if (type == InventoryType.WORKBENCH) {
            addWorkbench(view, slots);
        } else {
            addTopInventory(view, slots);
        }

        addPlayerStorage(inventory, slots);
        addArmor(inventory, slots);
        addOffhand(inventory, slots);

        return new ActivitySnapshot(
                player.getUniqueId(),
                type.name(),
                slots,
                0
        );
    }

    private void addPlayerCrafting(
            InventoryView view,
            List<ActivitySlot> slots
    ) {
        addSlot(slots, "RESULT", 0,
                view.getTopInventory().getItem(0));

        for (int slot = 1; slot <= 4; slot++) {
            addSlot(
                    slots,
                    "CRAFTING",
                    slot - 1,
                    view.getTopInventory().getItem(slot)
            );
        }
    }

    private void addWorkbench(
            InventoryView view,
            List<ActivitySlot> slots
    ) {
        int size = view.getTopInventory().getSize();

        for (int slot = 0; slot < size; slot++) {
            ItemStack item = view.getTopInventory().getItem(slot);

            if (slot == 0) {
                addSlot(slots, "RESULT", 0, item);
            } else if (slot <= 9) {
                addSlot(slots, "CRAFTING", slot - 1, item);
            } else {
                addSlot(slots, "TOP", slot, item);
            }
        }
    }

    private void addTopInventory(
            InventoryView view,
            List<ActivitySlot> slots
    ) {
        InventoryType type = view.getType();
        int size = view.getTopInventory().getSize();

        for (int slot = 0; slot < size; slot++) {
            ItemStack item = view.getTopInventory().getItem(slot);

            switch (type) {
                case ANVIL, GRINDSTONE, CARTOGRAPHY -> {
                    if (slot == 2) {
                        addSlot(slots, "RESULT", 0, item);
                    } else if (slot <= 1) {
                        addSlot(slots, "INPUT", slot, item);
                    } else {
                        addSlot(slots, "TOP", slot, item);
                    }
                }

                case SMITHING -> {
                    if (slot == 3) {
                        addSlot(slots, "RESULT", 0, item);
                    } else if (slot <= 2) {
                        addSlot(slots, "INPUT", slot, item);
                    } else {
                        addSlot(slots, "TOP", slot, item);
                    }
                }

                case MERCHANT -> {
                    if (slot == 2) {
                        addSlot(slots, "RESULT", 0, item);
                    } else if (slot <= 1) {
                        addSlot(slots, "INPUT", slot, item);
                    } else {
                        addSlot(slots, "TOP", slot, item);
                    }
                }

                case STONECUTTER -> {
                    if (slot == 1) {
                        addSlot(slots, "RESULT", 0, item);
                    } else if (slot == 0) {
                        addSlot(slots, "INPUT", 0, item);
                    } else {
                        addSlot(slots, "TOP", slot, item);
                    }
                }

                case LOOM -> {
                    if (slot == 3) {
                        addSlot(slots, "RESULT", 0, item);
                    } else if (slot <= 2) {
                        addSlot(slots, "INPUT", slot, item);
                    } else {
                        addSlot(slots, "TOP", slot, item);
                    }
                }

                case ENCHANTING -> {
                    if (slot == 0) {
                        addSlot(slots, "INPUT", 0, item);
                    } else if (slot == 1) {
                        addSlot(slots, "LAPIS", 0, item);
                    } else {
                        addSlot(slots, "TOP", slot, item);
                    }
                }

                default -> addSlot(slots, "TOP", slot, item);
            }
        }
    }

    private void addSlot(
            List<ActivitySlot> slots,
            String section,
            int index,
            ItemStack item
    ) {
        slots.add(new ActivitySlot(section, index, item));
    }

    private void addPlayerStorage(
            PlayerInventory inventory,
            List<ActivitySlot> slots
    ) {
        ItemStack[] contents = inventory.getStorageContents();

        for (int slot = 0; slot < contents.length; slot++) {
            if (slot < 9) {
                addSlot(slots, "HOTBAR", slot, contents[slot]);
            } else {
                addSlot(
                        slots,
                        "PLAYER_MAIN",
                        slot - 9,
                        contents[slot]
                );
            }
        }
    }

    private void addArmor(
            PlayerInventory inventory,
            List<ActivitySlot> slots
    ) {
        ItemStack[] armor = inventory.getArmorContents();

        for (int slot = 0; slot < armor.length; slot++) {
            addSlot(slots, "ARMOR", slot, armor[slot]);
        }
    }

    private void addOffhand(
            PlayerInventory inventory,
            List<ActivitySlot> slots
    ) {
        addSlot(
                slots,
                "OFFHAND",
                0,
                inventory.getItemInOffHand()
        );
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) {
            plugin.getActivityService().remove(
                    player.getUniqueId()
            );
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getActivityService().remove(
                event.getPlayer().getUniqueId()
        );
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        plugin.getActivityService().remove(
                event.getPlayer().getUniqueId()
        );
    }
}
