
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

    private static final double MOVE_THRESHOLD_SQUARED = 0.0004;
    private static final float ROTATION_THRESHOLD = 0.5f;

    private final OurWorldActivityVisuals plugin;

    private final Map<UUID, Map<String, SlotDisplay>> displays =
            new HashMap<>();

    private final Map<UUID, Anchor> lastAnchors =
            new HashMap<>();

    public ActivityVisualManager(OurWorldActivityVisuals plugin) {
        this.plugin = plugin;
    }

    public void update(ActivitySnapshot snapshot) {
        Player owner = plugin.getServer().getPlayer(
                snapshot.getPlayerId()
        );

        if (owner == null || !owner.isOnline()) {
            remove(snapshot.getPlayerId());
            return;
        }

        String inventoryType = snapshot.getInventoryType();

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

            String key = slot.getSection()
                    + ":"
                    + slot.getSlotIndex();

            activeKeys.add(key);

            ItemStack item = slot.getItem();
            SlotDisplay current = playerDisplays.get(key);

            boolean needsReplacement =
                    current == null
                    || !current.item.isSimilar(item)
                    || current.item.getAmount() != item.getAmount()
                    || !current.inventoryType.equals(inventoryType)
                    || !current.itemDisplay.isValid()
                    || !current.countDisplay.isValid();

            if (needsReplacement) {
                if (current != null) {
                    current.remove();
                }

                SlotDisplay created = createDisplay(
                        owner,
                        slot,
                        item,
                        inventoryType
                );

                playerDisplays.put(key, created);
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
            lastAnchors.remove(owner.getUniqueId());
        }
    }

    private SlotDisplay createDisplay(
            Player owner,
            ActivitySlot slot,
            ItemStack item,
            String inventoryType
    ) {
        World world = owner.getWorld();

        Location location = getSlotLocation(
                owner,
                slot,
                inventoryType
        );

        ItemDisplay itemDisplay = world.spawn(
                location,
                ItemDisplay.class,
                entity -> {
                    entity.setItemStack(item);
                    entity.setItemDisplayTransform(
                            ItemDisplay.ItemDisplayTransform.GUI
                    );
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
                itemDisplay,
                countDisplay,
                slot,
                item.clone(),
                inventoryType
        );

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

            Map<String, SlotDisplay> playerDisplays =
                    displays.get(playerId);

            if (playerDisplays == null || playerDisplays.isEmpty()) {
                remove(playerId);
                continue;
            }

            boolean invalidDisplay = false;

            for (SlotDisplay display : playerDisplays.values()) {
                if (!display.itemDisplay.isValid()
                        || !display.countDisplay.isValid()
                        || !display.itemDisplay.getWorld()
                        .equals(owner.getWorld())
                        || !display.countDisplay.getWorld()
                        .equals(owner.getWorld())) {
                    invalidDisplay = true;
                    break;
                }
            }

            if (invalidDisplay) {
                ActivitySnapshot snapshot =
                        plugin.getActivitySnapshot(playerId);

                remove(playerId);

                if (snapshot != null) {
                    update(snapshot);
                }

                continue;
            }

            Location currentLocation = owner.getLocation();
            Anchor previous = lastAnchors.get(playerId);

            if (!hasMovedOrTurned(previous, currentLocation)) {
                continue;
            }

            for (SlotDisplay display : playerDisplays.values()) {
                Location location = getSlotLocation(
                        owner,
                        display.slot,
                        display.inventoryType
                );

                display.itemDisplay.teleport(location);

                display.countDisplay.teleport(
                        getCountLocation(owner, location)
                );
            }

            lastAnchors.put(
                    playerId,
                    new Anchor(currentLocation)
            );
        }
    }

    private boolean hasMovedOrTurned(
            Anchor previous,
            Location current
    ) {
        if (previous == null) {
            return true;
        }

        if (!previous.worldId.equals(current.getWorld().getUID())) {
            return true;
        }

        double dx = current.getX() - previous.x;
        double dy = current.getY() - previous.y;
        double dz = current.getZ() - previous.z;

        double distanceSquared =
                dx * dx + dy * dy + dz * dz;

        if (distanceSquared > MOVE_THRESHOLD_SQUARED) {
            return true;
        }

        return angleDifference(
                previous.yaw,
                current.getYaw()
        ) >= ROTATION_THRESHOLD;
    }

    private float angleDifference(float first, float second) {
        float difference = Math.abs(first - second) % 360.0f;

        if (difference > 180.0f) {
            difference = 360.0f - difference;
        }

        return difference;
    }

    private void updateCount(
            SlotDisplay display,
            ItemStack item
    ) {
        display.countDisplay.setText(
                item.getAmount() > 1
                        ? Integer.toString(item.getAmount())
                        : ""
        );
    }

    private Location getSlotLocation(
            Player player,
            ActivitySlot slot,
            String inventoryType
    ) {
        Location base = player.getLocation();

        Vector forward = base.getDirection()
                .setY(0)
                .normalize();

        if (forward.lengthSquared() < 0.001) {
            forward = new Vector(0, 0, 1);
        }

        Vector right = new Vector(
                -forward.getZ(),
                0,
                forward.getX()
        ).normalize();

        Vector slotOffset = InventorySlotLayout.getOffset(
                inventoryType,
                slot.getSection(),
                slot.getSlotIndex()
        );

        Vector worldOffset = forward.clone()
                .multiply(1.35)
                .add(right.clone().multiply(slotOffset.getX()))
                .add(new Vector(
                        0,
                        slotOffset.getY() + 1.35,
                        0
                ))
                .add(forward.clone().multiply(slotOffset.getZ()));

        return base.clone().add(worldOffset);
    }

    private Location getCountLocation(
            Player player,
            Location itemLocation
    ) {
        Vector direction = player.getLocation()
                .getDirection()
                .setY(0)
                .normalize();

        if (direction.lengthSquared() < 0.001) {
            direction = new Vector(0, 0, 1);
        }

        Vector right = new Vector(
                -direction.getZ(),
                0,
                direction.getX()
        ).normalize();

        return itemLocation.clone()
                .add(right.multiply(0.10))
                .add(0, -0.10, 0);
    }

    public void remove(UUID playerId) {
        Map<String, SlotDisplay> playerDisplays =
                displays.remove(playerId);

        lastAnchors.remove(playerId);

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

        lastAnchors.clear();
    }

    private static final class Anchor {

        private final UUID worldId;
        private final double x;
        private final double y;
        private final double z;
        private final float yaw;

        private Anchor(Location location) {
            this.worldId = location.getWorld().getUID();
            this.x = location.getX();
            this.y = location.getY();
            this.z = location.getZ();
            this.yaw = location.getYaw();
        }
    }

    private static final class SlotDisplay {

        private final ItemDisplay itemDisplay;
        private final TextDisplay countDisplay;
        private final ActivitySlot slot;
        private final ItemStack item;
        private final String inventoryType;

        private SlotDisplay(
                ItemDisplay itemDisplay,
                TextDisplay countDisplay,
                ActivitySlot slot,
                ItemStack item,
                String inventoryType
        ) {
            this.itemDisplay = itemDisplay;
            this.countDisplay = countDisplay;
            this.slot = slot;
            this.item = item;
            this.inventoryType = inventoryType;
        }

        private void remove() {
            itemDisplay.remove();
            countDisplay.remove();
        }
    }
}
