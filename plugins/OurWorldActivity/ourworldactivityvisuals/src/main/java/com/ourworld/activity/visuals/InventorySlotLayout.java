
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

        String type = baseType(inventoryType);

        return switch (section) {
            case "HOTBAR" ->
                    grid(
                            slotIndex,
                            9,
                            0,
                            hotbarY(inventoryType)
                    );

            case "PLAYER_MAIN" ->
                    grid(
                            slotIndex,
                            9,
                            0,
                            playerMainY(inventoryType)
                    );

            case "ARMOR" ->
                    new Vector(
                            -1.35,
                            -0.15 + slotIndex * SLOT_GAP,
                            0
                    );

            case "OFFHAND" ->
                    new Vector(1.35, -0.15, 0);

            case "RESULT" ->
                    resultOffset(type);

            case "CRAFTING" ->
                    craftingOffset(type, slotIndex);

            case "INPUT" ->
                    inputOffset(type, slotIndex);

            case "LAPIS" ->
                    new Vector(0.35, 0.35, 0);

            case "TOP" ->
                    topOffset(type, slotIndex);

            default ->
                    new Vector();
        };
    }

    private static String baseType(String inventoryType) {
        if (inventoryType == null) {
            return "";
        }

        int separator = inventoryType.indexOf(':');

        return separator >= 0
                ? inventoryType.substring(0, separator)
                : inventoryType;
    }

    private static int inventorySize(String inventoryType) {
        if (inventoryType == null) {
            return -1;
        }

        int separator = inventoryType.indexOf(':');

        if (separator < 0 || separator == inventoryType.length() - 1) {
            return -1;
        }

        try {
            return Integer.parseInt(
                    inventoryType.substring(separator + 1)
            );
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private static int containerRows(String inventoryType) {
        String type = baseType(inventoryType);

        boolean container = switch (type) {
            case "CHEST",
                 "BARREL",
                 "ENDER_CHEST",
                 "SHULKER_BOX" -> true;
            default -> false;
        };

        if (!container) {
            return 0;
        }

        int size = inventorySize(inventoryType);

        if (size <= 0) {
            return 0;
        }

        return Math.max(1, (size + 8) / 9);
    }

    private static double playerMainY(String inventoryType) {
        int rows = containerRows(inventoryType);

        if (rows == 0) {
            return -0.85;
        }

        return -(rows * SLOT_GAP + 0.35);
    }

    private static double hotbarY(String inventoryType) {
        return playerMainY(inventoryType) - 0.80;
    }

    private static Vector resultOffset(String type) {
        return switch (type) {
            case "CRAFTING" ->
                    new Vector(0.65, 0.25, 0);

            case "WORKBENCH" ->
                    new Vector(0.90, 0.25, 0);

            case "ANVIL",
                 "GRINDSTONE",
                 "CARTOGRAPHY",
                 "MERCHANT" ->
                    new Vector(0.75, 0, 0);

            case "SMITHING" ->
                    new Vector(0.90, 0, 0);

            case "STONECUTTER" ->
                    new Vector(0.55, 0, 0);

            case "LOOM" ->
                    new Vector(0.80, 0, 0);

            default ->
                    new Vector(0.75, 0, 0);
        };
    }

    private static Vector inputOffset(
            String type,
            int slot
    ) {
        return switch (type) {
            case "ANVIL",
                 "GRINDSTONE",
                 "CARTOGRAPHY",
                 "MERCHANT" ->
                    new Vector(
                            -0.45 + slot * 0.45,
                            0,
                            0
                    );

            case "SMITHING" ->
                    new Vector(
                            -0.65 + slot * 0.45,
                            0,
                            0
                    );

            case "STONECUTTER" ->
                    new Vector(-0.45, 0, 0);

            case "LOOM" ->
                    new Vector(
                            -0.55 + slot * 0.45,
                            0,
                            0
                    );

            case "ENCHANTING" ->
                    new Vector(-0.35, 0, 0);

            default ->
                    grid(slot, 3, -0.35, 0);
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

            default ->
                    grid(slot, 3, -0.35, 0);
        };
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

            case "ENCHANTING" ->
                    new Vector(0.35, 0.35, 0);

            case "BEACON",
                 "LECTERN",
                 "JUKEBOX",
                 "COMPOSTER",
                 "DECORATED_POT" ->
                    new Vector(0, 0, 0);

            case "CHISELED_BOOKSHELF" ->
                    grid(slot, 3, 0, 0);

            case "SHELF" ->
                    grid(slot, 3, 0, 0);

            case "PLAYER",
                 "CREATIVE" ->
                    grid(slot, 9, 0, 0);

            default ->
                    compactRow(slot);
        };
    }

    private static Vector furnaceOffset(int slot) {
        return switch (slot) {
            case 0 ->
                    new Vector(-0.45, 0.30, 0);

            case 1 ->
                    new Vector(-0.45, -0.35, 0);

            case 2 ->
                    new Vector(0.55, 0, 0);

            default ->
                    compactRow(slot);
        };
    }

    private static Vector brewingOffset(int slot) {
        return switch (slot) {
            case 0 ->
                    new Vector(-0.40, -0.35, 0);

            case 1 ->
                    new Vector(0, -0.35, 0);

            case 2 ->
                    new Vector(0.40, -0.35, 0);

            case 3 ->
                    new Vector(0.35, 0.35, 0);

            case 4 ->
                    new Vector(-0.35, 0.35, 0);

            default ->
                    compactRow(slot);
        };
    }

    private static Vector compactRow(int slot) {
        return grid(slot, 5, 0, 0);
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

        double x = column * SLOT_GAP
                - width / 2.0
                + centerX;

        double y = centerY - row * SLOT_GAP;

        return new Vector(x, y, 0);
    }
}
