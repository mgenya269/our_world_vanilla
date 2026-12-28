
package org.ourworld.graves;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.UUID;

public final class GraveInventoryHolder implements InventoryHolder {

    private final UUID graveId;

    public GraveInventoryHolder(UUID graveId) {
        this.graveId = graveId;
    }

    public UUID getGraveId() {
        return graveId;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
