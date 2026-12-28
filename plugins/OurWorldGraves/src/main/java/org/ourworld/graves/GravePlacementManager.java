package org.ourworld.graves;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

public final class GravePlacementManager {

    private final OurWorldGraves plugin;
    private final GraveBuildTracker tracker;

    public GravePlacementManager(
            OurWorldGraves plugin,
            GraveBuildTracker tracker
    ) {
        this.plugin = plugin;
        this.tracker = tracker;
    }

    public boolean placeGrave(GraveRecord grave) {
        if (grave == null || grave.isPlaced()) {
            return false;
        }

        World world = plugin.getServer().getWorld(
                grave.getWorldId()
        );

        if (world == null) {
            return false;
        }

        Location origin = new Location(
                world,
                grave.getX(),
                grave.getY(),
                grave.getZ()
        );

        Location location =
                GraveLocationFinder.findSafeLocation(origin, tracker);

        if (location == null) {
            return false;
        }

        Block base = location.getBlock();
        Block top = base.getRelative(0, 1, 0);

        if (!base.isPassable() || !top.isPassable()) {
            return false;
        }

        // Каменное основание надгробия.
        base.setType(Material.MOSSY_STONE_BRICK_WALL, false);

        // Небольшая мшистая верхушка.
        top.setType(Material.MOSS_CARPET, false);

        grave.setLocation(
                world.getUID(),
                world.getName(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ()
        );

        try {
            plugin.getGraveManager().updateGrave(grave);
        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось сохранить размещение могилы "
                            + grave.getGraveId()
            );
            exception.printStackTrace();

            base.setType(Material.AIR, false);
            top.setType(Material.AIR, false);

            grave.setUnplaced();
            return false;
        }

        return true;
    }
}
