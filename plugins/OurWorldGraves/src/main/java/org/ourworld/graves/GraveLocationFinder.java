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

        // Сначала ищем на изменённых игроками участках.
        Location result = search(
                world, centerX, centerY, centerZ, tracker, true
        );

        if (result != null) {
            return result;
        }

        // Затем проверяем естественный ландшафт.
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

                    // Проверяем только текущую границу радиуса.
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }

                    if (dx * dx + dz * dz
                            > MAX_RADIUS * MAX_RADIUS) {
                        continue;
                    }

                    int x = centerX + dx;
                    int z = centerZ + dz;

                    int chunkX = x >> 4;
                    int chunkZ = z >> 4;

                    // Не загружаем и не генерируем новые чанки.
                    if (!world.isChunkLoaded(chunkX, chunkZ)) {
                        continue;
                    }

                    Location candidate = new Location(world, x, 0, z);

                    boolean modified = tracker.isModified(candidate);

                    if (modifiedOnly != modified) {
                        continue;
                    }

                    // Проверяем высоту сверху вниз.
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

    private static boolean isSafe(
            World world,
            int x,
            int y,
            int z
    ) {
        Block support = world.getBlockAt(x, y - 1, z);
        Block base = world.getBlockAt(x, y, z);
        Block above = world.getBlockAt(x, y + 1, z);

        if (!support.getType().isSolid()) {
            return false;
        }

        if (isDangerous(support.getType())) {
            return false;
        }

        if (!base.isPassable() || !above.isPassable()) {
            return false;
        }

        if (base.isLiquid() || above.isLiquid()) {
            return false;
        }

        if (isDangerous(base.getType())
                || isDangerous(above.getType())) {
            return false;
        }

        return true;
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
