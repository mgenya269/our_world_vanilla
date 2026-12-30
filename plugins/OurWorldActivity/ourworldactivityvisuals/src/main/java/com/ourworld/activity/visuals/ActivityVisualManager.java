
package com.ourworld.activity.visuals;

import com.ourworld.activity.core.ActivitySlot;
import com.ourworld.activity.core.ActivitySnapshot;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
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
                displays.computeIfAbsent(owner.getUniqueId(),
                        ignored -> new HashMap<>());

        Set<String> activeKeys = new HashSet<>();

        for (ActivitySlot slot : snapshot.getSlots()) {
            if (slot.isEmpty()) continue;

            String key = slot.getSection() + ":" + slot.getSlotIndex();
            activeKeys.add(key);

            ItemStack item = slot.getItem();
            SlotDisplay current = playerDisplays.get(key);

            if (current == null || !current.item.isSimilar(item)
                    || current.item.getAmount() != item.getAmount()) {

                if (current != null) current.remove();

                current = createDisplay(owner, slot, item);
                playerDisplays.put(key, current);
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
            ActivitySlot slot,
            ItemStack item
    ) {
        World world = owner.getWorld();
        Location location = getSlotLocation(owner, slot);

        ItemDisplay itemDisplay = world.spawn(
                location,
                ItemDisplay.class,
                entity -> {
                    entity.setItemStack(item);
                    entity.setItemDisplayTransform(
                            ItemDisplay.ItemDisplayTransform.GUI);
                    entity.setBillboard(Display.Billboard.CENTER);
                    entity.setPersistent(false);
                    entity.setViewRange(1.0f);
                }
        );

        TextDisplay countDisplay = world.spawn(
                location,
                TextDisplay.class,
                entity -> {
                    entity.setBillboard(Display.Billboard.CENTER);
                    entity.setPersistent(false);
                    entity.setViewRange(1.0f);
                    entity.setShadowed(false);
                    entity.setSeeThrough(true);
                }
        );

        owner.hideEntity(plugin, itemDisplay);
        owner.hideEntity(plugin, countDisplay);

        SlotDisplay result = new SlotDisplay(
                itemDisplay, countDisplay, slot, item.clone());

        updateCount(result, item);
        return result;
    }

    public void tick() {
        for (UUID playerId : Set.copyOf(displays.keySet())) {
            Player owner = plugin.getServer().getPlayer(playerId);

            if (owner == null || !owner.isOnline()) {
                remove(playerId);
                continue;
            }

            Map<String, SlotDisplay> playerDisplays = displays.get(playerId);
            if (playerDisplays == null) continue;

            for (SlotDisplay display : playerDisplays.values()) {
                if (!display.itemDisplay.getWorld().equals(owner.getWorld())) {
                    remove(playerId);
                    break;
                }

                Location location = getSlotLocation(owner, display.slot);

                display.itemDisplay.teleport(location);
                display.countDisplay.teleport(
                        getCountLocation(owner, location));
            }
        }
    }

    private void updateCount(SlotDisplay display, ItemStack item) {
        display.countDisplay.setText(
                item.getAmount() > 1
                        ? Integer.toString(item.getAmount())
                        : ""
        );
    }

    private Location getSlotLocation(Player player, ActivitySlot slot) {
        Location base = player.getLocation();

        Vector forward = base.getDirection().setY(0).normalize();

        if (forward.lengthSquared() < 0.001) {
            forward = new Vector(0, 0, 1);
        }

        Vector right = new Vector(-forward.getZ(), 0, forward.getX())
                .normalize();

        int index = slot.getSlotIndex();
        double column;
        double row;
        double height;

        switch (slot.getSection()) {
            case "TOP" -> {
                column = index % 9;
                row = index / 9;
                height = 0.45;
            }
            case "PLAYER_MAIN" -> {
                column = index % 9;
                row = index / 9;
                height = -0.15;
            }
            case "HOTBAR" -> {
                column = index;
                row = 0;
                height = -0.85;
            }
            case "ARMOR" -> {
                column = 0;
                row = index;
                height = 0.1;
            }
            case "OFFHAND" -> {
                column = 8;
                row = 0;
                height = 0.1;
            }
            case "CRAFTING" -> {
                column = index % 2;
                row = index / 2;
                height = 0.5;
            }
            case "RESULT" -> {
                column = 3;
                row = 0;
                height = 0.5;
            }
            default -> {
                column = index % 9;
                row = index / 9;
                height = 0;
            }
        }

        Vector offset = forward.clone().multiply(1.35)
                .add(right.clone().multiply((column - 4) * 0.24));

        return base.clone().add(offset)
                .add(0, 1.35 + height - row * 0.24, 0);
    }

    private Location getCountLocation(Player player, Location itemLocation) {
        Vector direction = player.getLocation()
                .getDirection().setY(0).normalize();

        if (direction.lengthSquared() < 0.001) {
            direction = new Vector(0, 0, 1);
        }

        Vector right = new Vector(-direction.getZ(), 0, direction.getX())
                .normalize();

        return itemLocation.clone()
                .add(right.multiply(0.10))
                .add(0, -0.10, 0);
    }

    public void remove(UUID playerId) {
        Map<String, SlotDisplay> playerDisplays = displays.remove(playerId);

        if (playerDisplays == null) return;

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
        private final ActivitySlot slot;
        private final ItemStack item;

        private SlotDisplay(
                ItemDisplay itemDisplay,
                TextDisplay countDisplay,
                ActivitySlot slot,
                ItemStack item
        ) {
            this.itemDisplay = itemDisplay;
            this.countDisplay = countDisplay;
            this.slot = slot;
            this.item = item;
        }

        private void remove() {
            itemDisplay.remove();
            countDisplay.remove();
        }
    }
}
