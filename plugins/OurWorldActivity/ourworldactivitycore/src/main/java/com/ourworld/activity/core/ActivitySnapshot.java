package com.ourworld.activity.core;

import org.bukkit.inventory.ItemStack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class ActivitySnapshot {
    private final UUID playerId;
    private final String inventoryType;
    private final List<ActivitySlot> slots;
    private final long revision;

    public ActivitySnapshot(UUID playerId, String inventoryType, List<ActivitySlot> slots, long revision) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.inventoryType = Objects.requireNonNull(inventoryType, "inventoryType");
        this.slots = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(slots, "slots")));
        this.revision = revision;
    }
    public UUID getPlayerId() { return playerId; }
    public String getInventoryType() { return inventoryType; }
    public List<ActivitySlot> getSlots() { return slots; }
    public long getRevision() { return revision; }
    public ActivitySnapshot withRevision(long value) { return new ActivitySnapshot(playerId, inventoryType, slots, value); }

    public boolean hasSameContents(ActivitySnapshot other) {
        if (other == null || !playerId.equals(other.playerId) || !inventoryType.equals(other.inventoryType) || slots.size() != other.slots.size()) return false;
        for (int i = 0; i < slots.size(); i++) {
            ActivitySlot a = slots.get(i), b = other.slots.get(i);
            if (!a.getSection().equals(b.getSection()) || a.getSlotIndex() != b.getSlotIndex()) return false;
            ItemStack first = a.getItem(), second = b.getItem();
            if (!Objects.equals(first, second)) return false;
        }
        return true;
    }
}
