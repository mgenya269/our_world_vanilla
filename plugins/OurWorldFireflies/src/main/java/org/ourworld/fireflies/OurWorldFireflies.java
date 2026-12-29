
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

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class OurWorldFireflies extends JavaPlugin {

    private static final long INTERVAL_TICKS = 40L;
    private static final int SEARCH_RADIUS = 12;
    private static final int GROUP_MIN_SIZE = 2;
    private static final int GROUP_MAX_SIZE = 4;

    private BukkitTask fireflyTask;

    @Override
    public void onEnable() {
        fireflyTask = Bukkit.getScheduler().runTaskTimer(
                this,
                this::spawnFireflies,
                INTERVAL_TICKS,
                INTERVAL_TICKS
        );

        getLogger().info("OurWorldFireflies enabled.");
    }

    @Override
    public void onDisable() {
        if (fireflyTask != null) {
            fireflyTask.cancel();
            fireflyTask = null;
        }

        getLogger().info("OurWorldFireflies disabled.");
    }

    private void spawnFireflies() {
        Set<SpawnPosition> spawnedPositions = new HashSet<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            World world = player.getWorld();

            if (world.getEnvironment() != World.Environment.NORMAL) {
                continue;
            }

            long time = world.getTime();

            if (time < 13000L || time >= 23000L) {
                continue;
            }

            if (ThreadLocalRandom.current().nextDouble() > 0.8) {
                continue;
            }

            spawnGroupNearPlayer(player, world, spawnedPositions);
        }
    }

    private void spawnGroupNearPlayer(
            Player player,
            World world,
            Set<SpawnPosition> spawnedPositions
    ) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        int centerX = player.getLocation().getBlockX();
        int centerZ = player.getLocation().getBlockZ();

        for (int attempt = 0; attempt < 8; attempt++) {
            int x = centerX + random.nextInt(
                    -SEARCH_RADIUS,
                    SEARCH_RADIUS + 1
            );

            int z = centerZ + random.nextInt(
                    -SEARCH_RADIUS,
                    SEARCH_RADIUS + 1
            );

            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }

            Block surface = world.getHighestBlockAt(x, z);

            if (surface.getType().isAir()) {
                continue;
            }

            Block ground = surface;

            if (!isSuitableSurface(ground)) {
                Block below = surface.getRelative(0, -1, 0);

                if (!isSuitableSurface(below)) {
                    continue;
                }

                ground = below;
            }

            if (!isSuitableSurface(ground)) {
                continue;
            }

            SpawnPosition position = new SpawnPosition(
                    world.getUID(),
                    x,
                    z
            );

            if (!spawnedPositions.add(position)) {
                continue;
            }

            spawnFireflyParticles(ground);
            return;
        }
    }

    private boolean isSuitableSurface(Block block) {
        Material material = block.getType();

        return material == Material.GRASS_BLOCK
                || material == Material.MOSS_BLOCK
                || material == Material.WATER;
    }

    private void spawnFireflyParticles(Block ground) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        double height = ground.getType() == Material.WATER
                ? 0.25
                : 1.0;

        Location location = new Location(
                ground.getWorld(),
                ground.getX() + 0.5,
                ground.getY() + height,
                ground.getZ() + 0.5
        );

        int particleCount = random.nextInt(
                GROUP_MIN_SIZE,
                GROUP_MAX_SIZE + 1
        );

        ground.getWorld().spawnParticle(
                Particle.FIREFLY,
                location,
                particleCount,
                0.45,
                0.25,
                0.45,
                0.0
        );
    }

    private record SpawnPosition(UUID worldId, int x, int z) {
    }
}
