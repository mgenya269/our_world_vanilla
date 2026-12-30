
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
import java.util.Iterator;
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

        UUID playerId = owner.getUniqueId();

        Map<String, SlotDisplay> playerDisplays =
                displays.computeIfAbsent(
                        playerId,
                        ignored -> new HashMap<>()
                );

        synchronizeSlots(owner, playerDisplays, snapshot);

        if (playerDisplays.isEmpty()) {
            displays.remove(playerId);
            lastAnchors.remove(playerId);
        }
    }

    private void synchronizeSlots(
            Player owner,
            Map<String, SlotDisplay> playerDisplays,
            ActivitySnapshot snapshot
    ) {
        String inventoryType = snapshot.getInventoryType();

        Set<String> activeKeys = new HashSet<>();

        for (ActivitySlot slot : snapshot.getSlots()) {
            if (slot.isEmpty()) {
                continue;
            }

            String key = key(slot);
            activeKeys.add(key);

            ItemStack item = slot.getItem();
            SlotDisplay current = playerDisplays.get(key);

            if (current == null
                    || !current.inventoryType.equals(inventoryType)
                    || !isItemDisplayUsable(current, owner)) {

                if (current != null) {
                    current.remove();
                }

                playerDisplays.put(
                        key,
                        createDisplay(
                                owner,
                                slot,
                                item,
                                inventoryType
                        )
                );

                continue;
            }

            current.slot = slot;
            updateItem(current, item);
            updateCount(owner, current, item);
        }

        Iterator<Map.Entry<String, SlotDisplay>> iterator =
                playerDisplays.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<String, SlotDisplay> entry = iterator.next();

            if (!activeKeys.contains(entry.getKey())) {
                entry.getValue().remove();
                iterator.remove();
            }
        }
    }

    private String key(ActivitySlot slot) {
        return slot.getSection() + ":" + slot.getSlotIndex();
    }

    private boolean isItemDisplayUsable(
            SlotDisplay display,
            Player owner
    ) {
        return display.itemDisplay.isValid()
                && display.itemDisplay.getWorld().equals(owner.getWorld());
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

        owner.hideEntity(plugin, itemDisplay);

        SlotDisplay result = new SlotDisplay(
                itemDisplay,
                slot,
                item.clone(),
                inventoryType
        );

        updateCount(owner, result, item);

        return result;
    }

    private TextDisplay createCountDisplay(
            Player owner,
            Location itemLocation,
            int amount
    ) {
        TextDisplay countDisplay = itemLocation.getWorld().spawn(
                getCountLocation(owner, itemLocation),
                TextDisplay.class,
                entity -> {
                    entity.setBillboard(Display.Billboard.CENTER);
                    entity.setPersistent(false);
                    entity.setViewRange(1.0f);
                    entity.setShadowed(false);
                    entity.setSeeThrough(true);
                    entity.setText(Integer.toString(amount));
                }
        );

        owner.hideEntity(plugin, countDisplay);

        return countDisplay;
    }

    private void updateItem(
            SlotDisplay display,
            ItemStack item
    ) {
        if (!display.item.equals(item)) {
            display.itemDisplay.setItemStack(item);
            display.item = item.clone();
        }
    }

    private void updateCount(
            Player owner,
            SlotDisplay display,
            ItemStack item
    ) {
        int amount = item.getAmount();

        if (amount <= 1) {
            if (display.countDisplay != null) {
                display.countDisplay.remove();
                display.countDisplay = null;
            }

            display.displayedAmount = -1;
            return;
        }

        boolean countDisplayInvalid =
                display.countDisplay == null
                        || !display.countDisplay.isValid()
                        || !display.countDisplay.getWorld()
                        .equals(owner.getWorld());

        if (countDisplayInvalid) {
            if (display.countDisplay != null) {
                display.countDisplay.remove();
            }

            Location itemLocation = display.itemDisplay.getLocation();

            display.countDisplay = createCountDisplay(
                    owner,
                    itemLocation,
                    amount
            );

            display.displayedAmount = amount;
            return;
        }

        if (display.displayedAmount != amount) {
            display.countDisplay.setText(Integer.toString(amount));
            display.displayedAmount = amount;
        }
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

            ActivitySnapshot snapshot =
                    plugin.getActivitySnapshot(playerId);

            if (snapshot == null) {
                remove(playerId);
                continue;
            }

            synchronizeSlots(owner, playerDisplays, snapshot);

            if (playerDisplays.isEmpty()) {
                remove(playerId);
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

                if (display.countDisplay != null
                        && display.countDisplay.isValid()) {
                    display.countDisplay.teleport(
                            getCountLocation(owner, location)
                    );
                }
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
        private TextDisplay countDisplay;
        private ActivitySlot slot;
        private ItemStack item;
        private final String inventoryType;
        private int displayedAmount = -1;

        private SlotDisplay(
                ItemDisplay itemDisplay,
                ActivitySlot slot,
                ItemStack item,
                String inventoryType
        ) {
            this.itemDisplay = itemDisplay;
            this.slot = slot;
            this.item = item;
            this.inventoryType = inventoryType;
        }

        private void remove() {
            itemDisplay.remove();

            if (countDisplay != null) {
                countDisplay.remove();
                countDisplay = null;
            }

            displayedAmount = -1;
        }
    }
}
