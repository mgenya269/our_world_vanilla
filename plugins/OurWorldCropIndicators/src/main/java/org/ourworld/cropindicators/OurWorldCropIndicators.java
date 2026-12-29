
package org.ourworld.cropindicators;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class OurWorldCropIndicators extends JavaPlugin {

    private static final int HORIZONTAL_RADIUS = 16;
    private static final int VERTICAL_RADIUS = 8;
    private static final long INTERVAL_TICKS = 100L;

    private BukkitTask particleTask;

    @Override
    public void onEnable() {
        particleTask = Bukkit.getScheduler().runTaskTimer(
                this,
                this::showMatureCropParticles,
                INTERVAL_TICKS,
                INTERVAL_TICKS
        );

        getLogger().info("OurWorldCropIndicators enabled.");
    }

    @Override
    public void onDisable() {
        if (particleTask != null) {
            particleTask.cancel();
            particleTask = null;
        }

        getLogger().info("OurWorldCropIndicators disabled.");
    }

    private void showMatureCropParticles() {
        Set<BlockPosition> checkedBlocks = new HashSet<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            World world = player.getWorld();
            Location playerLocation = player.getLocation();

            int centerX = playerLocation.getBlockX();
            int centerY = playerLocation.getBlockY();
            int centerZ = playerLocation.getBlockZ();

            int minY = Math.max(
                    world.getMinHeight(),
                    centerY - VERTICAL_RADIUS
            );

            int maxY = Math.min(
                    world.getMaxHeight() - 1,
                    centerY + VERTICAL_RADIUS
            );

            for (int x = centerX - HORIZONTAL_RADIUS;
                 x <= centerX + HORIZONTAL_RADIUS; x++) {

                for (int z = centerZ - HORIZONTAL_RADIUS;
                     z <= centerZ + HORIZONTAL_RADIUS; z++) {

                    if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }

                    for (int y = minY; y <= maxY; y++) {
                        Block block = world.getBlockAt(x, y, z);

                        if (!isSupportedCrop(block)) {
                            continue;
                        }

                        BlockPosition position = new BlockPosition(
                                world.getUID(), x, y, z
                        );

                        if (!checkedBlocks.add(position)) {
                            continue;
                        }

                        if (isFullyGrown(block)) {
                            spawnParticles(block);
                        }
                    }
                }
            }
        }
    }

    private boolean isSupportedCrop(Block block) {
        return switch (block.getType()) {
            case WHEAT, CARROTS, POTATOES, BEETROOTS, NETHER_WART -> true;
            default -> false;
        };
    }

    private boolean isFullyGrown(Block block) {
        if (!(block.getBlockData() instanceof Ageable ageable)) {
            return false;
        }

        return ageable.getAge() >= ageable.getMaximumAge();
    }

    private void spawnParticles(Block block) {
        Location particleLocation = new Location(
                block.getWorld(),
                block.getX() + 0.5,
                block.getY() + 1.05,
                block.getZ() + 0.5
        );

        block.getWorld().spawnParticle(
                Particle.HAPPY_VILLAGER,
                particleLocation,
                2,
                0.12,
                0.08,
                0.12,
                0.01
        );
    }

    private record BlockPosition(UUID worldId, int x, int y, int z) {
    }
}
