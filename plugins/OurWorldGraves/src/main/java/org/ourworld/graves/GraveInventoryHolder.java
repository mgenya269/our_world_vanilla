package org.ourworld.graves;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class GraveInventoryHolder implements InventoryHolder {

    private final UUID graveId;
    private Inventory inventory;

    public GraveInventoryHolder(UUID graveId) {
        this.graveId = graveId;
    }

    public UUID getGraveId() {
        return graveId;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
