
package com.ourworld.activity.visuals;

import com.ourworld.activity.core.ActivitySlot;
import com.ourworld.activity.core.ActivitySnapshot;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ActivityVisualManager {

    private final OurWorldActivityVisuals plugin;

    private final Map<UUID, Map<String, SlotDisplay>> displays =
            new HashMap<>();

    public ActivityVisualManager(OurWorldActivityVisuals plugin) {
        this.plugin = plugin;
    }

    public void update(ActivitySnapshot snapshot) {
        Player owner = plugin.getServer().getPlayer(snapshot.getPlayerId());

        if (owner == null || !owner.isOnline()) {
            remove(snapshot.getPlayerId());
            return;
        }

        Map<String, SlotDisplay> playerDisplays =
                displays.computeIfAbsent(
                        owner.getUniqueId(),
                        ignored -> new HashMap<>()
                );

        Set<String> activeKeys = new HashSet<>();

        for (ActivitySlot slot : snapshot.getSlots()) {
            if (slot.isEmpty()) {
                continue;
            }

            String key = slot.getSection() + ":" + slot.getSlotIndex();
            activeKeys.add(key);

            ItemStack item = slot.getItem();
            Location location = getSlotLocation(owner, slot);

            SlotDisplay current = playerDisplays.get(key);

            if (current == null || current.item.getType() != item.getType()
                    || !current.item.isSimilar(item)
                    || current.item.getAmount() != item.getAmount()) {

                if (current != null) {
                    current.remove();
                }

                current = createDisplay(owner, location, item);
                playerDisplays.put(key, current);

            } else {
                current.item = item.clone();
                current.itemDisplay.setItemStack(item);
                current.itemDisplay.teleport(location);

                updateCount(current, item);
            }
        }

        playerDisplays.entrySet().removeIf(entry -> {
            if (!activeKeys.contains(entry.getKey())) {
                entry.getValue().remove();
                return true;
            }
            return false;
        });

        if (playerDisplays.isEmpty()) {
            displays.remove(owner.getUniqueId());
        }
    }

    private SlotDisplay createDisplay(
            Player owner,
            Location location,
            ItemStack item
    ) {
        World world = owner.getWorld();

        ItemDisplay itemDisplay = world.spawn(
                location,
                ItemDisplay.class,
                entity -> {
                    entity.setItemStack(item);
                    entity.setItemDisplayTransform(
                            ItemDisplay.ItemDisplayTransform.GUI
                    );
                    entity.setBillboard(
                            org.bukkit.entity.Display.Billboard.CENTER
                    );
                    entity.setPersistent(false);
                    entity.setViewRange(1.0f);
                }
        );

        owner.hideEntity(plugin, itemDisplay);

        TextDisplay countDisplay = world.spawn(
                location.clone().add(0.13, -0.13, 0),
                TextDisplay.class,
                entity -> {
                    entity.setBillboard(
                            org.bukkit.entity.Display.Billboard.CENTER
                    );
                    entity.setPersistent(false);
                    entity.setViewRange(1.0f);
                    entity.setShadowed(false);
                    entity.setSeeThrough(true);
                }
        );

        owner.hideEntity(plugin, countDisplay);

        SlotDisplay result = new SlotDisplay(itemDisplay, countDisplay);
        result.item = item.clone();

        updateCount(result, item);

        return result;
    }

    private void updateCount(SlotDisplay display, ItemStack item) {
        if (item.getAmount() > 1) {
            display.countDisplay.setText(
                    Integer.toString(item.getAmount())
            );
        } else {
            display.countDisplay.setText("");
        }
    }

    private Location getSlotLocation(Player player, ActivitySlot slot) {
        Location base = player.getLocation();

        Vector forward = base.getDirection().setY(0).normalize();

        if (forward.lengthSquared() < 0.001) {
            forward = new Vector(0, 0, 1);
        }

        Vector right = new Vector(
                -forward.getZ(),
                0,
                forward.getX()
        ).normalize();

        double column;
        double row;
        double sectionHeight;

        int index = slot.getSlotIndex();

        switch (slot.getSection()) {
            case "TOP" -> {
                column = index % 9;
                row = index / 9;
                sectionHeight = 0.45;
            }
            case "PLAYER_MAIN" -> {
                column = index % 9;
                row = index / 9;
                sectionHeight = -0.15;
            }
            case "HOTBAR" -> {
                column = index;
                row = 0;
                sectionHeight = -0.85;
            }
            case "ARMOR" -> {
                column = 0;
                row = index;
                sectionHeight = 0.1;
            }
            case "OFFHAND" -> {
                column = 8;
                row = 0;
                sectionHeight = 0.1;
            }
            case "CRAFTING" -> {
                column = index % 2;
                row = index / 2;
                sectionHeight = 0.5;
            }
            case "RESULT" -> {
                column = 3;
                row = 0;
                sectionHeight = 0.5;
            }
            default -> {
                column = index % 9;
                row = index / 9;
                sectionHeight = 0;
            }
        }

        double x = (column - 4) * 0.24;
        double y = 1.35 + sectionHeight - row * 0.24;

        Vector offset = forward.clone().multiply(1.35)
                .add(right.clone().multiply(x));

        return base.clone().add(offset).add(0, y, 0);
    }

    public void remove(UUID playerId) {
        Map<String, SlotDisplay> playerDisplays = displays.remove(playerId);

        if (playerDisplays == null) {
            return;
        }

        for (SlotDisplay display : playerDisplays.values()) {
            display.remove();
        }
    }

    public void clear() {
        for (UUID playerId : Set.copyOf(displays.keySet())) {
            remove(playerId);
        }
    }

    private static final class SlotDisplay {

        private final ItemDisplay itemDisplay;
        private final TextDisplay countDisplay;
        private ItemStack item;

        private SlotDisplay(
                ItemDisplay itemDisplay,
                TextDisplay countDisplay
        ) {
            this.itemDisplay = itemDisplay;
            this.countDisplay = countDisplay;
        }

        private void remove() {
            itemDisplay.remove();
            countDisplay.remove();
        }
    }
}
