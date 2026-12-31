package com.ourworld.activity.visuals;

import com.ourworld.activity.core.ActivitySlot;
import com.ourworld.activity.core.ActivitySnapshot;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Renders the server-visible inventory state in world space.
 * Empty slots are represented explicitly instead of disappearing. This is a
 * server-side reconstruction; it is not the client's original GUI texture.
 */
public final class ActivityVisualManager {
    private static final double DEFAULT_DISTANCE = 1.35;
    private static final double MIN_DISTANCE = 0.02;
    private static final double OBSTACLE_CLEARANCE = 0.08;
    private static final double MOVE_THRESHOLD_SQUARED = 0.0004;
    private static final float ROTATION_THRESHOLD = 0.5f;
    private static final long REPAIR_INTERVAL_TICKS = 20L;
    private static final String EMPTY_SLOT_GLYPH = "§8▢";

    private final OurWorldActivityVisuals plugin;
    private final Map<UUID, Map<String, SlotDisplay>> displays = new HashMap<>();
    private final Map<UUID, Anchor> lastAnchors = new HashMap<>();
    private final Map<UUID, Long> renderedRevisions = new HashMap<>();
    private long tickCounter;

    public ActivityVisualManager(OurWorldActivityVisuals plugin) {
        this.plugin = plugin;
    }

    public void update(ActivitySnapshot snapshot) {
        if (snapshot == null) return;
        Player owner = plugin.getServer().getPlayer(snapshot.getPlayerId());
        if (owner == null || !owner.isOnline()) {
            remove(snapshot.getPlayerId());
            return;
        }

        UUID playerId = owner.getUniqueId();
        Map<String, SlotDisplay> playerDisplays = displays.computeIfAbsent(playerId, ignored -> new HashMap<>());
        PanelFrame frame = createFrame(owner);
        synchronizeSlots(owner, playerDisplays, snapshot, frame);
        renderedRevisions.put(playerId, snapshot.getRevision());
        lastAnchors.put(playerId, new Anchor(owner.getEyeLocation()));

        if (playerDisplays.isEmpty()) {
            displays.remove(playerId);
            lastAnchors.remove(playerId);
            renderedRevisions.remove(playerId);
        }
    }

    private void synchronizeSlots(Player owner, Map<String, SlotDisplay> playerDisplays,
                                   ActivitySnapshot snapshot, PanelFrame frame) {
        String inventoryType = snapshot.getInventoryType();
        Set<String> activeKeys = new HashSet<>();

        // Deliberately do not skip empty slots: they are part of the GUI layout.
        for (ActivitySlot slot : snapshot.getSlots()) {
            String key = key(slot);
            activeKeys.add(key);
            ItemStack item = slot.getItem();
            SlotDisplay current = playerDisplays.get(key);

            if (current == null || !current.inventoryType.equals(inventoryType)
                    || !isUsable(current, owner) || current.isEmptyVisual() != isEmpty(item)) {
                if (current != null) current.remove();
                playerDisplays.put(key, createDisplay(owner, slot, item, inventoryType, frame));
                continue;
            }

            current.slot = slot;
            if (isEmpty(item)) {
                updateEmptySlot(current);
            } else {
                updateItem(current, item);
                updateCount(owner, current, item, frame);
            }
        }

        Iterator<Map.Entry<String, SlotDisplay>> iterator = playerDisplays.entrySet().iterator();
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

    private boolean isUsable(SlotDisplay display, Player owner) {
        Entity visual = display.visualEntity();
        return visual != null && visual.isValid() && visual.getWorld().equals(owner.getWorld());
    }

    private SlotDisplay createDisplay(Player owner, ActivitySlot slot, ItemStack item,
                                       String inventoryType, PanelFrame frame) {
        Location location = getSlotLocation(frame, slot, inventoryType);
        SlotDisplay result;
        if (isEmpty(item)) {
            TextDisplay placeholder = createEmptySlotDisplay(owner, location);
            result = new SlotDisplay(null, placeholder, slot, null, inventoryType);
        } else {
            ItemDisplay itemDisplay = createItemDisplay(owner, location, item);
            result = new SlotDisplay(itemDisplay, null, slot, item.clone(), inventoryType);
            updateCount(owner, result, item, frame);
        }
        return result;
    }

    private ItemDisplay createItemDisplay(Player owner, Location location, ItemStack item) {
        ItemDisplay display = location.getWorld().spawn(location, ItemDisplay.class, entity -> {
            entity.setItemStack(item);
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI);
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setPersistent(false);
            entity.setViewRange(1.0f);
        });
        owner.hideEntity(plugin, display);
        return display;
    }

    private TextDisplay createEmptySlotDisplay(Player owner, Location location) {
        TextDisplay display = location.getWorld().spawn(location, TextDisplay.class, entity -> {
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setPersistent(false);
            entity.setViewRange(1.0f);
            entity.setShadowed(false);
            entity.setSeeThrough(true);
            entity.setDefaultBackground(false);
            entity.setText(EMPTY_SLOT_GLYPH);
            entity.setLineWidth(80);
        });
        owner.hideEntity(plugin, display);
        return display;
    }

    private TextDisplay createCountDisplay(Player owner, Location itemLocation, int amount, PanelFrame frame) {
        TextDisplay count = itemLocation.getWorld().spawn(getCountLocation(frame, itemLocation), TextDisplay.class, entity -> {
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setPersistent(false);
            entity.setViewRange(1.0f);
            entity.setShadowed(true);
            entity.setSeeThrough(true);
            entity.setDefaultBackground(false);
            entity.setText("§f" + amount);
            entity.setLineWidth(80);
        });
        owner.hideEntity(plugin, count);
        return count;
    }

    private void updateEmptySlot(SlotDisplay display) {
        if (display.emptyDisplay != null && display.emptyDisplay.isValid()) return;
        // A missing placeholder is repaired by the normal repair pass.
    }

    private void updateItem(SlotDisplay display, ItemStack item) {
        if (display.itemDisplay != null && !display.item.equals(item)) {
            display.itemDisplay.setItemStack(item);
            display.item = item.clone();
        }
    }

    private void updateCount(Player owner, SlotDisplay display, ItemStack item, PanelFrame frame) {
        if (display.itemDisplay == null) return;
        int amount = item.getAmount();
        if (amount <= 1) {
            if (display.countDisplay != null) {
                display.countDisplay.remove();
                display.countDisplay = null;
            }
            display.displayedAmount = -1;
            return;
        }

        boolean invalid = display.countDisplay == null || !display.countDisplay.isValid()
                || !display.countDisplay.getWorld().equals(owner.getWorld());
        if (invalid) {
            if (display.countDisplay != null) display.countDisplay.remove();
            display.countDisplay = createCountDisplay(owner, display.itemDisplay.getLocation(), amount, frame);
            display.displayedAmount = amount;
        } else if (display.displayedAmount != amount) {
            display.countDisplay.setText("§f" + amount);
            display.displayedAmount = amount;
        }
    }

    /** Called by the plugin scheduler; keeps the panel attached to the owner's eyes. */
    public void tick() {
        tickCounter += 2L;
        boolean repairPass = tickCounter % REPAIR_INTERVAL_TICKS == 0L;

        for (UUID playerId : Set.copyOf(displays.keySet())) {
            Player owner = plugin.getServer().getPlayer(playerId);
            if (owner == null || !owner.isOnline()) {
                remove(playerId);
                continue;
            }

            Map<String, SlotDisplay> playerDisplays = displays.get(playerId);
            if (playerDisplays == null || playerDisplays.isEmpty()) {
                remove(playerId);
                continue;
            }

            ActivitySnapshot snapshot = plugin.getActivitySnapshot(playerId);
            if (snapshot == null) {
                remove(playerId);
                continue;
            }

            Long revision = renderedRevisions.get(playerId);
            boolean needsSync = revision == null || revision.longValue() != snapshot.getRevision() || repairPass;
            Location eye = owner.getEyeLocation();
            boolean moved = hasMovedOrTurned(lastAnchors.get(playerId), eye);
            if (!needsSync && !moved) continue;

            PanelFrame frame = createFrame(owner);
            if (needsSync) {
                synchronizeSlots(owner, playerDisplays, snapshot, frame);
                renderedRevisions.put(playerId, snapshot.getRevision());
            }
            if (playerDisplays.isEmpty()) {
                remove(playerId);
                continue;
            }

            if (moved || needsSync) {
                for (SlotDisplay display : playerDisplays.values()) {
                    Location itemLocation = getSlotLocation(frame, display.slot, display.inventoryType);
                    Entity visual = display.visualEntity();
                    if (visual != null && visual.isValid()) visual.teleport(itemLocation);
                    if (display.countDisplay != null && display.countDisplay.isValid()
                            && display.itemDisplay != null) {
                        display.countDisplay.teleport(getCountLocation(frame, itemLocation));
                    }
                }
                lastAnchors.put(playerId, new Anchor(eye));
            }
        }
    }

    private boolean hasMovedOrTurned(Anchor previous, Location current) {
        if (previous == null || !previous.worldId.equals(current.getWorld().getUID())) return true;
        double dx = current.getX() - previous.x;
        double dy = current.getY() - previous.y;
        double dz = current.getZ() - previous.z;
        if (dx * dx + dy * dy + dz * dz > MOVE_THRESHOLD_SQUARED) return true;
        return angleDifference(previous.yaw, current.getYaw()) >= ROTATION_THRESHOLD
                || Math.abs(previous.pitch - current.getPitch()) >= ROTATION_THRESHOLD;
    }

    private float angleDifference(float first, float second) {
        float difference = Math.abs(first - second) % 360.0f;
        return difference > 180.0f ? 360.0f - difference : difference;
    }

    private PanelFrame createFrame(Player player) {
        Location eye = player.getEyeLocation();
        Vector forward = eye.getDirection().normalize();
        Vector worldUp = new Vector(0, 1, 0);
        // Camera basis: right must point to the player's screen-right, not screen-left.
        Vector right = forward.clone().crossProduct(worldUp).normalize();
        if (right.lengthSquared() < 1.0E-6) {
            Vector horizontal = new Vector(forward.getX(), 0, forward.getZ()).normalize();
            if (horizontal.lengthSquared() < 1.0E-6) horizontal = new Vector(0, 0, -1);
            right = horizontal.clone().crossProduct(worldUp).normalize();
        }
        Vector up = right.clone().crossProduct(forward).normalize();
        double distance = resolvePanelDistance(eye, forward, right, up);
        return new PanelFrame(eye, forward, right, up, distance);
    }

    /** Samples a 5x5 grid across the reconstructed panel to reduce clipping into blocks. */
    private double resolvePanelDistance(Location eye, Vector forward, Vector right, Vector up) {
        World world = eye.getWorld();
        double nearest = DEFAULT_DISTANCE + OBSTACLE_CLEARANCE;
        // 5x5 grid covers the complete reconstructed panel footprint much more reliably
        // than checking only its centre and corners. All rays are parallel to the view.
        double[] horizontal = {-1.65, -0.825, 0.0, 0.825, 1.65};
        double[] vertical = {-2.45, -1.6125, -0.775, 0.0625, 0.90};
        double[][] samples = new double[horizontal.length * vertical.length][2];
        int sampleIndex = 0;
        for (double y : vertical) {
            for (double x : horizontal) {
                samples[sampleIndex][0] = x;
                samples[sampleIndex][1] = y;
                sampleIndex++;
            }
        }
        for (double[] sample : samples) {
            Location start = eye.clone().add(right.clone().multiply(sample[0])).add(up.clone().multiply(sample[1]));
            RayTraceResult hit = world.rayTraceBlocks(start, forward, 3.0, FluidCollisionMode.NEVER, true);
            if (hit != null && hit.getHitPosition() != null) {
                double distance = hit.getHitPosition().distance(start.toVector());
                nearest = Math.min(nearest, distance);
            }
        }
        return Math.max(MIN_DISTANCE, Math.min(DEFAULT_DISTANCE, nearest - OBSTACLE_CLEARANCE));
    }

    private Location getSlotLocation(PanelFrame frame, ActivitySlot slot, String inventoryType) {
        Vector offset = InventorySlotLayout.getOffset(inventoryType, slot.getSection(), slot.getSlotIndex());
        Location location = frame.eye.clone()
                .add(frame.forward.clone().multiply(frame.distance + offset.getZ()))
                .add(frame.right.clone().multiply(offset.getX()))
                .add(frame.up.clone().multiply(offset.getY()));
        location.setDirection(frame.forward);
        return location;
    }

    private Location getCountLocation(PanelFrame frame, Location itemLocation) {
        Location location = itemLocation.clone()
                .add(frame.right.clone().multiply(0.10))
                .add(frame.up.clone().multiply(-0.10));
        location.setDirection(frame.forward);
        return location;
    }

    private boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    public void remove(UUID playerId) {
        Map<String, SlotDisplay> playerDisplays = displays.remove(playerId);
        lastAnchors.remove(playerId);
        renderedRevisions.remove(playerId);
        if (playerDisplays != null) {
            for (SlotDisplay display : playerDisplays.values()) display.remove();
        }
    }

    public void clear() {
        for (UUID playerId : Set.copyOf(displays.keySet())) remove(playerId);
        lastAnchors.clear();
        renderedRevisions.clear();
    }

    private static final class PanelFrame {
        private final Location eye;
        private final Vector forward;
        private final Vector right;
        private final Vector up;
        private final double distance;

        private PanelFrame(Location eye, Vector forward, Vector right, Vector up, double distance) {
            this.eye = eye.clone();
            this.forward = forward.clone();
            this.right = right.clone();
            this.up = up.clone();
            this.distance = distance;
        }
    }

    private static final class Anchor {
        private final UUID worldId;
        private final double x, y, z;
        private final float yaw, pitch;

        private Anchor(Location location) {
            worldId = location.getWorld().getUID();
            x = location.getX();
            y = location.getY();
            z = location.getZ();
            yaw = location.getYaw();
            pitch = location.getPitch();
        }
    }

    private static final class SlotDisplay {
        private final ItemDisplay itemDisplay;
        private final TextDisplay emptyDisplay;
        private TextDisplay countDisplay;
        private ActivitySlot slot;
        private ItemStack item;
        private final String inventoryType;
        private int displayedAmount = -1;

        private SlotDisplay(ItemDisplay itemDisplay, TextDisplay emptyDisplay, ActivitySlot slot,
                            ItemStack item, String inventoryType) {
            this.itemDisplay = itemDisplay;
            this.emptyDisplay = emptyDisplay;
            this.slot = slot;
            this.item = item;
            this.inventoryType = inventoryType;
        }

        private boolean isEmptyVisual() {
            return itemDisplay == null;
        }

        private Entity visualEntity() {
            return itemDisplay != null ? itemDisplay : emptyDisplay;
        }

        private void remove() {
            if (itemDisplay != null) itemDisplay.remove();
            if (emptyDisplay != null) emptyDisplay.remove();
            if (countDisplay != null) {
                countDisplay.remove();
                countDisplay = null;
            }
            displayedAmount = -1;
        }
    }
}
