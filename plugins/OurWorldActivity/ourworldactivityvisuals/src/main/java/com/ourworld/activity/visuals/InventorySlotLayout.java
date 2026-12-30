package com.ourworld.activity.visuals;

import org.bukkit.util.Vector;

/** Exact world-panel placement for every server-side InventoryType in Paper 26.1.1. */
public final class InventorySlotLayout {
    private static final double GAP = 0.25;
    private InventorySlotLayout() {}

    public static Vector getOffset(String inventoryType, String section, int slot) {
        if (slot < 0) return new Vector();
        String type = baseType(inventoryType);
        return switch (section) {
            case "HOTBAR" -> grid(slot, 9, 0, hotbarY(inventoryType));
            case "PLAYER_MAIN" -> grid(slot, 9, 0, playerMainY(inventoryType));
            case "ARMOR" -> new Vector(-1.35, -0.10 + slot * GAP, 0);
            case "OFFHAND" -> new Vector(1.35, -0.10, 0);
            case "EXTRA", "TARGET_EXTRA" -> new Vector(1.35, 0.45 - slot * GAP, 0);
            case "TARGET_HOTBAR" -> grid(slot, 9, 0, -1.65);
            case "TARGET_MAIN" -> grid(slot, 9, 0, -0.85);
            case "TARGET_ARMOR" -> new Vector(-1.35, -0.10 + slot * GAP, 0);
            case "TARGET_OFFHAND" -> new Vector(1.35, -0.10, 0);
            case "TARGET_BODY", "BODY" -> new Vector(1.35, -0.48, 0);
            case "TARGET_SADDLE", "SADDLE" -> new Vector(1.35, -0.82, 0);
            case "CURSOR" -> new Vector(1.38, 0.75, 0);
            case "RESULT" -> result(type);
            case "CRAFTING" -> crafting(type, slot);
            case "INPUT" -> input(type, slot);
            case "LAPIS" -> new Vector(0.40, 0.25, 0);
            case "FUEL" -> fuel(type);
            case "BOTTLE" -> new Vector(-0.42 + slot * 0.42, -0.25, 0);
            case "INGREDIENT" -> new Vector(0.55, 0.28, 0);
            case "BOOK" -> new Vector(0, 0, 0);
            case "OFFERING" -> new Vector(0, 0, 0);
            case "TOP" -> top(type, slot, inventoryType);
            default -> grid(slot, 5, 0, 0);
        };
    }

    private static String baseType(String value) {
        if (value == null) return "";
        int separator = value.indexOf(':');
        return separator < 0 ? value : value.substring(0, separator);
    }

    private static int size(String value) {
        if (value == null) return -1;
        int separator = value.indexOf(':');
        if (separator < 0 || separator == value.length() - 1) return -1;
        try { return Integer.parseInt(value.substring(separator + 1)); }
        catch (NumberFormatException ignored) { return -1; }
    }

    private static int rows(String inventoryType) {
        String type = baseType(inventoryType);
        if (!switch (type) { case "CHEST", "BARREL", "ENDER_CHEST", "SHULKER_BOX" -> true; default -> false; }) return 0;
        int inventorySize = size(inventoryType);
        return inventorySize <= 0 ? 0 : Math.max(1, (inventorySize + 8) / 9);
    }

    private static double playerMainY(String type) {
        int rows = rows(type);
        return rows == 0 ? -0.85 : -(rows * GAP + 0.35);
    }
    private static double hotbarY(String type) { return playerMainY(type) - 0.80; }

    private static Vector result(String type) {
        return switch (type) {
            case "CRAFTING" -> new Vector(0.62, 0.25, 0);
            case "WORKBENCH" -> new Vector(0.88, 0.25, 0);
            case "ANVIL", "GRINDSTONE", "CARTOGRAPHY", "MERCHANT" -> new Vector(0.72, 0, 0);
            case "SMITHING", "SMITHING_NEW" -> new Vector(0.90, 0, 0);
            case "STONECUTTER" -> new Vector(0.55, 0, 0);
            case "LOOM" -> new Vector(0.80, 0, 0);
            case "FURNACE", "BLAST_FURNACE", "SMOKER" -> new Vector(0.55, 0, 0);
            default -> new Vector(0.72, 0, 0);
        };
    }

    private static Vector input(String type, int slot) {
        return switch (type) {
            case "ANVIL", "GRINDSTONE", "CARTOGRAPHY", "MERCHANT" -> new Vector(-0.45 + slot * 0.45, 0, 0);
            case "SMITHING", "SMITHING_NEW" -> new Vector(-0.65 + slot * 0.45, 0, 0);
            case "STONECUTTER" -> new Vector(-0.45, 0, 0);
            case "LOOM" -> new Vector(-0.55 + slot * 0.45, 0, 0);
            case "ENCHANTING" -> new Vector(-0.35, 0, 0);
            case "FURNACE", "BLAST_FURNACE", "SMOKER" -> new Vector(-0.45, 0.30, 0);
            default -> grid(slot, 3, -0.35, 0);
        };
    }

    private static Vector fuel(String type) {
        return switch (type) {
            case "FURNACE", "BLAST_FURNACE", "SMOKER" -> new Vector(-0.45, -0.35, 0);
            case "BREWING" -> new Vector(-0.55, 0.35, 0);
            default -> new Vector(-0.45, -0.35, 0);
        };
    }

    private static Vector crafting(String type, int slot) {
        return switch (type) {
            case "CRAFTING" -> grid(slot, 2, -0.35, 0.25);
            case "WORKBENCH", "CRAFTER" -> grid(slot, 3, -0.35, 0.25);
            default -> grid(slot, 3, -0.35, 0);
        };
    }

    private static Vector top(String type, int slot, String inventoryType) {
        return switch (type) {
            case "CHEST", "BARREL", "ENDER_CHEST", "SHULKER_BOX" -> grid(slot, 9, 0, 0);
            case "DISPENSER", "DROPPER", "CRAFTER" -> grid(slot, 3, 0, 0);
            case "HOPPER" -> grid(slot, 5, 0, 0);
            case "CHISELED_BOOKSHELF" -> grid(slot, 3, 0, 0);
            case "SHELF" -> grid(slot, 3, 0, 0);
            case "FURNACE", "BLAST_FURNACE", "SMOKER" -> slot == 2 ? result(type) : compact(slot);
            case "BREWING" -> compact(slot);
            case "ENCHANTING" -> new Vector(0.35, 0.35, 0);
            case "PLAYER", "CREATIVE" -> grid(slot, 9, 0, 0);
            case "BEACON", "LECTERN", "JUKEBOX", "COMPOSTER", "DECORATED_POT" -> new Vector(0, 0, 0);
            default -> compact(slot);
        };
    }

    private static Vector compact(int slot) { return grid(slot, 5, 0, 0); }
    private static Vector grid(int slot, int columns, double centerX, double centerY) {
        int column = slot % columns;
        int row = slot / columns;
        double width = (columns - 1) * GAP;
        return new Vector(column * GAP - width / 2.0 + centerX, centerY - row * GAP, 0);
    }
}
