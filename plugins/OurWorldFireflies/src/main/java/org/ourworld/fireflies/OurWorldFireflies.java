
package org.ourworld.fireflies;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class OurWorldFireflies extends JavaPlugin {

    private static final long CHECK_INTERVAL = 200L;

    private static final long SUCCESS_COOLDOWN = 6000L;

    private static final double SPAWN_CHANCE = 0.05;

    private static final int SEARCH_ATTEMPTS = 16;

    private static final int MIN_RADIUS = 8;
    private static final int MAX_RADIUS = 24;

    private static final int PARTICLE_COUNT = 5;

    private final Map<UUID, Long> playerCooldowns = new HashMap<>();

    private BukkitTask fireflyTask;

    @Override
    public void onEnable() {
        fireflyTask = Bukkit.getScheduler().runTaskTimer(
                this,
                this::checkPlayers,
                CHECK_INTERVAL,
                CHECK_INTERVAL
        );

        getLogger().info("OurWorldFireflies enabled.");
    }

    @Override
    public void onDisable() {
        if (fireflyTask != null) {
            fireflyTask.cancel();
        }

        playerCooldowns.clear();

        getLogger().info("OurWorldFireflies disabled.");
    }

    private void checkPlayers() {
        long currentTick = Bukkit.getCurrentTick();

        for (Player player : Bukkit.getOnlinePlayers()) {

            World world = player.getWorld();

            if (world.getEnvironment() != World.Environment.NORMAL) {
                continue;
            }

            long time = world.getTime();

            if (time < 13000L || time >= 23000L) {
                continue;
            }

            long cooldown = playerCooldowns.getOrDefault(
                    player.getUniqueId(),
                    0L
            );

            if (currentTick < cooldown) {
                continue;
            }

            if (ThreadLocalRandom.current().nextDouble() > SPAWN_CHANCE) {
                continue;
            }

            Location location = findFireflyLocation(player);

            if (location == null) {
                continue;
            }

            spawnFireflyGroup(location);

            playerCooldowns.put(
                    player.getUniqueId(),
                    currentTick + SUCCESS_COOLDOWN
            );
        }
    }

    private Location findFireflyLocation(Player player) {
        World world = player.getWorld();

        ThreadLocalRandom random = ThreadLocalRandom.current();

        Location playerLocation = player.getLocation();

        int centerX = playerLocation.getBlockX();
        int centerZ = playerLocation.getBlockZ();

        for (int attempt = 0; attempt < SEARCH_ATTEMPTS; attempt++) {

            double angle = random.nextDouble() * Math.PI * 2;

            int distance = random.nextInt(
                    MIN_RADIUS,
                    MAX_RADIUS + 1
            );

            int x = centerX + (int) (Math.cos(angle) * distance);
            int z = centerZ + (int) (Math.sin(angle) * distance);

            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }

            Location candidate = findSuitableLocation(
                    world,
                    x,
                    z,
                    playerLocation.getBlockY()
            );

            if (candidate != null) {
                return candidate;
            }
        }

        return null;
    }

    private Location findSuitableLocation(
            World world,
            int x,
            int z,
            int playerY
    ) {
        int surfaceY = world.getHighestBlockYAt(x, z);

        Block surface = world.getBlockAt(x, surfaceY, z);

        String biome = world.getBiome(x, surfaceY, z).name();

        Material material = surface.getType();

        boolean river = biome.contains("RIVER")
                && !biome.contains("FROZEN");

        boolean swamp = biome.contains("SWAMP");

        boolean flowerForest = biome.equals("FLOWER_FOREST");

        boolean forest = biome.contains("FOREST");

        boolean water = material == Material.WATER;

        boolean grass = material == Material.GRASS_BLOCK;

        boolean moss = material.name().contains("MOSS_BLOCK");

        boolean mud = material.name().equals("MUD")
                || material.name().equals("PACKED_MUD");

        boolean nearWater = hasNearbyWater(surface);

        boolean mossNearby = hasNearbyMoss(surface);

        boolean suitableSurface = grass || moss || mud || water;

        if (suitableSurface) {

            boolean suitableLocation =
                    (river && (water || nearWater))
                    || (swamp && (grass || mud || water || nearWater))
                    || (water && nearWater)
                    || mossNearby
                    || flowerForest && grass
                    || forest && grass
                    && surface.getRelative(0, 1, 0).getLightFromSky() >= 14;

            if (suitableLocation) {
                double height = water ? 0.25 : 1.0;

                return new Location(
                        world,
                        x + 0.5,
                        surfaceY + height,
                        z + 0.5
                );
            }
        }

        return findLushCaveLocation(
                world,
                x,
                z,
                playerY,
                biome
        );
    }

    private boolean hasNearbyWater(Block center) {
        World world = center.getWorld();

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -2; dy <= 2; dy++) {

                    Block block = center.getRelative(dx, dy, dz);

                    if (block.getType() == Material.WATER) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean hasNearbyMoss(Block center) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -2; dy <= 2; dy++) {

                    Material material = center
                            .getRelative(dx, dy, dz)
                            .getType();

                    if (material == Material.MOSS_BLOCK) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private Location findLushCaveLocation(
            World world,
            int x,
            int z,
            int playerY,
            String biome
    ) {
        if (!biome.equals("LUSH_CAVES")) {
            return null;
        }

        int minY = Math.max(
                world.getMinHeight(),
                playerY - 8
        );

        int maxY = Math.min(
                world.getMaxHeight() - 2,
                playerY + 4
        );

        for (int y = minY; y <= maxY; y++) {

            Block ground = world.getBlockAt(x, y, z);

            if (ground.getType() != Material.MOSS_BLOCK) {
                continue;
            }

            if (!ground.getRelative(0, 1, 0).isPassable()) {
                continue;
            }

            return new Location(
                    world,
                    x + 0.5,
                    y + 1.0,
                    z + 0.5
            );
        }

        return null;
    }

    private void spawnFireflyGroup(Location location) {
        location.getWorld().spawnParticle(
                Particle.FIREFLY,
                location,
                PARTICLE_COUNT,
                0.5,
                0.35,
                0.5,
                0.0
        );
    }
}
