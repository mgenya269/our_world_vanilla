
package com.ourworld.activity.visuals;

import org.bukkit.util.Vector;

public final class InventorySlotLayout {

    private static final double SLOT_GAP = 0.25;

    private InventorySlotLayout() {
    }

    public static Vector getOffset(
            String inventoryType,
            String section,
            int slotIndex
    ) {
        if (slotIndex < 0) {
            return new Vector();
        }

        if ("HOTBAR".equals(section)) {
            return grid(slotIndex, 9, 0, -1.65);
        }

        if ("PLAYER_MAIN".equals(section)) {
            return grid(slotIndex, 9, 0, -0.85);
        }

        if ("ARMOR".equals(section)) {
            return new Vector(
                    -1.35,
                    0.75 - slotIndex * SLOT_GAP,
                    0
            );
        }

        if ("OFFHAND".equals(section)) {
            return new Vector(1.35, -0.15, 0);
        }

        if ("RESULT".equals(section)) {
            return switch (inventoryType) {
                case "CRAFTING" ->
                        new Vector(0.65, 0.25, 0);

                case "WORKBENCH" ->
                        new Vector(0.90, 0.25, 0);

                default ->
                        new Vector(0.75, 0, 0);
            };
        }

        if ("CRAFTING".equals(section)) {
            return craftingOffset(inventoryType, slotIndex);
        }

        if ("TOP".equals(section)) {
            return topOffset(inventoryType, slotIndex);
        }

        return new Vector();
    }

    private static Vector topOffset(
            String type,
            int slot
    ) {
        return switch (type) {
            case "CHEST",
                 "BARREL",
                 "ENDER_CHEST",
                 "SHULKER_BOX" ->
                    grid(slot, 9, 0, 0);

            case "DISPENSER",
                 "DROPPER",
                 "CRAFTER" ->
                    grid(slot, 3, 0, 0);

            case "HOPPER" ->
                    grid(slot, 5, 0, 0);

            case "FURNACE",
                 "BLAST_FURNACE",
                 "SMOKER" ->
                    furnaceOffset(slot);

            case "BREWING" ->
                    brewingOffset(slot);

            case "BEACON",
                 "LECTERN",
                 "JUKEBOX",
                 "COMPOSTER",
                 "DECORATED_POT" ->
                    new Vector(0, 0, 0);

            default ->
                    grid(slot, 3, 0, 0);
        };
    }

    private static Vector craftingOffset(
            String type,
            int slot
    ) {
        return switch (type) {
            case "CRAFTING" ->
                    grid(slot, 2, -0.35, 0.25);

            case "WORKBENCH" ->
                    grid(slot, 3, -0.35, 0.25);

            case "ANVIL",
                 "GRINDSTONE",
                 "CARTOGRAPHY",
                 "SMITHING",
                 "MERCHANT" ->
                    grid(slot, 3, -0.35, 0);

            case "ENCHANTING" ->
                    grid(slot, 2, -0.35, 0);

            default ->
                    grid(slot, 3, -0.35, 0);
        };
    }

    private static Vector furnaceOffset(int slot) {
        return switch (slot) {
            case 0 -> new Vector(0.75, 0, 0);
            case 1 -> new Vector(-0.25, 0, 0);
            case 2 -> new Vector(-0.25, -0.55, 0);
            default -> new Vector();
        };
    }

    private static Vector brewingOffset(int slot) {
        return switch (slot) {
            case 0 -> new Vector(0, 0.65, 0);
            case 1 -> new Vector(-0.50, -0.20, 0);
            case 2 -> new Vector(-0.17, -0.20, 0);
            case 3 -> new Vector(0.17, -0.20, 0);
            case 4 -> new Vector(0.50, -0.20, 0);
            default -> new Vector();
        };
    }

    private static Vector grid(
            int slot,
            int columns,
            double centerX,
            double centerY
    ) {
        int column = slot % columns;
        int row = slot / columns;

        double width = (columns - 1) * SLOT_GAP;
        double x = column * SLOT_GAP - width / 2.0 + centerX;
        double y = centerY - row * SLOT_GAP;

        return new Vector(x, y, 0);
    }
}
