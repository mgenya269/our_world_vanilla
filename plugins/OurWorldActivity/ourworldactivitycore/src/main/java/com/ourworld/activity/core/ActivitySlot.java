package com.ourworld.activity.core;

import org.bukkit.inventory.ItemStack;
import java.util.Objects;

public final class ActivitySlot {
    private final String section;
    private final int slotIndex;
    private final ItemStack item;

    public ActivitySlot(String section, int slotIndex, ItemStack item) {
        this.section = Objects.requireNonNull(section, "section");
        if (slotIndex < 0) throw new IllegalArgumentException("slotIndex must be >= 0");
        this.slotIndex = slotIndex;
        this.item = item == null ? null : item.clone();
    }
    public String getSection() { return section; }
    public int getSlotIndex() { return slotIndex; }
    public ItemStack getItem() { return item == null ? null : item.clone(); }
    public boolean isEmpty() { return item == null || item.getType().isAir(); }
}
