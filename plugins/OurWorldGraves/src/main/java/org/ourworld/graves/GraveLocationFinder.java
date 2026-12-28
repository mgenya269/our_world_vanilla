package org.ourworld.graves;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

public final class GraveLocationFinder {

    private static final int MAX_RADIUS = 100;
    private static final int VERTICAL_RANGE = 8;

    private GraveLocationFinder() {
    }

    public static Location findSafeLocation(
            Location origin,
            GraveBuildTracker tracker
    ) {
        World world = origin.getWorld();
        if (world == null) {
            return null;
        }

        int centerX = origin.getBlockX();
        int centerY = origin.getBlockY();
        int centerZ = origin.getBlockZ();

        Location result = search(
                world, centerX, centerY, centerZ, tracker, true
        );
        if (result != null) {
            return result;
        }

        return search(
                world, centerX, centerY, centerZ, tracker, false
        );
    }

    private static Location search(
            World world,
            int centerX,
            int centerY,
            int centerZ,
            GraveBuildTracker tracker,
            boolean modifiedOnly
    ) {
        int minY = Math.max(
                world.getMinHeight() + 1,
                centerY - VERTICAL_RANGE
        );
        int maxY = Math.min(
                world.getMaxHeight() - 3,
                centerY + VERTICAL_RANGE
        );

        for (int radius = 0; radius <= MAX_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    if (dx * dx + dz * dz > MAX_RADIUS * MAX_RADIUS) {
                        continue;
                    }

                    int x = centerX + dx;
                    int z = centerZ + dz;
                    if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }

                    Location candidate = new Location(world, x, 0, z);
                    if (tracker.isModified(candidate) != modifiedOnly) {
                        continue;
                    }

                    for (int y = maxY; y >= minY; y--) {
                        if (isSafe(world, x, y, z)) {
                            return new Location(world, x, y, z);
                        }
                    }
                }
            }
        }
        return null;
    }

    private static boolean isSafe(World world, int x, int y, int z) {
        Block support = world.getBlockAt(x, y - 1, z);
        Block base = world.getBlockAt(x, y, z);
        Block above = world.getBlockAt(x, y + 1, z);

        if (!support.getType().isSolid()
                || isDangerous(support.getType())) {
            return false;
        }

        // Разрешаем ставить надгробие только в двух настоящих
        // воздушных блоках. Трава, цветы, снег и растения не заменяются.
        if (base.getType() != Material.AIR
                || above.getType() != Material.AIR) {
            return false;
        }

        return !base.isLiquid()
                && !above.isLiquid()
                && !isDangerous(base.getType())
                && !isDangerous(above.getType());
    }

    private static boolean isDangerous(Material material) {
        return switch (material) {
            case LAVA,
                 FIRE,
                 SOUL_FIRE,
                 CACTUS,
                 MAGMA_BLOCK,
                 CAMPFIRE,
                 SOUL_CAMPFIRE,
                 POWDER_SNOW,
                 SWEET_BERRY_BUSH,
                 WITHER_ROSE,
                 POINTED_DRIPSTONE -> true;
            default -> false;
        };
    }
}
