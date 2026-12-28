package org.ourworld.graves;

import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public final class GraveRecord {

    public static final int INVENTORY_SIZE = 41;

    private final UUID graveId;
    private final UUID ownerId;
    private final String ownerName;
    private final long createdAtMillis;

    private UUID worldId;
    private String worldName;
    private int x;
    private int y;
    private int z;
    private final ItemStack[] items;
    private boolean placed;

    public GraveRecord(
            UUID graveId,
            UUID ownerId,
            String ownerName,
            UUID worldId,
            String worldName,
            int x,
            int y,
            int z,
            ItemStack[] items,
            boolean placed
    ) {
        this(
                graveId, ownerId, ownerName, worldId, worldName,
                x, y, z, items, placed, System.currentTimeMillis()
        );
    }

    public GraveRecord(
            UUID graveId,
            UUID ownerId,
            String ownerName,
            UUID worldId,
            String worldName,
            int x,
            int y,
            int z,
            ItemStack[] items,
            boolean placed,
            long createdAtMillis
    ) {
        this.graveId = graveId;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.worldId = worldId;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.createdAtMillis = Math.max(0L, createdAtMillis);
        this.items = new ItemStack[INVENTORY_SIZE];
        this.placed = placed;

        if (items != null) {
            for (int i = 0; i < Math.min(items.length, INVENTORY_SIZE); i++) {
                this.items[i] = items[i] == null ? null : items[i].clone();
            }
        }
    }

    public UUID getGraveId() { return graveId; }
    public UUID getOwnerId() { return ownerId; }
    public String getOwnerName() { return ownerName; }
    public long getCreatedAtMillis() { return createdAtMillis; }
    public UUID getWorldId() { return worldId; }
    public String getWorldName() { return worldName; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
    public boolean isPlaced() { return placed; }

    public void setLocation(UUID worldId, String worldName, int x, int y, int z) {
        this.worldId = worldId;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.placed = true;
    }

    public void setUnplaced() {
        this.placed = false;
    }

    public ItemStack getItem(int slot) {
        checkSlot(slot);
        ItemStack item = items[slot];
        return item == null ? null : item.clone();
    }

    public void setItem(int slot, ItemStack item) {
        checkSlot(slot);
        items[slot] = item == null || item.getType().isAir()
                ? null : item.clone();
    }

    public ItemStack[] getItems() {
        ItemStack[] copy = new ItemStack[INVENTORY_SIZE];
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            copy[i] = items[i] == null ? null : items[i].clone();
        }
        return copy;
    }

    public boolean isEmpty() {
        for (ItemStack item : items) {
            if (item != null && !item.getType().isAir()) {
                return false;
            }
        }
        return true;
    }

    private void checkSlot(int slot) {
        if (slot < 0 || slot >= INVENTORY_SIZE) {
            throw new IndexOutOfBoundsException(
                    "Недопустимый слот могилы: " + slot
            );
        }
    }
}
