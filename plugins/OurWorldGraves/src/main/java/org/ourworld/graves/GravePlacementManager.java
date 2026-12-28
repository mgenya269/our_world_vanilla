package org.ourworld.graves;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

public final class GravePlacementManager {

    private final OurWorldGraves plugin;
    private final GraveBuildTracker tracker;
    private final GraveNameDisplay nameDisplay;

    public GravePlacementManager(
            OurWorldGraves plugin,
            GraveBuildTracker tracker,
            GraveNameDisplay nameDisplay
    ) {
        this.plugin = plugin;
        this.tracker = tracker;
        this.nameDisplay = nameDisplay;
    }

    public boolean placeGrave(GraveRecord grave) {
        if (grave == null || grave.isPlaced()) {
            return false;
        }

        World world = plugin.getServer().getWorld(grave.getWorldId());
        if (world == null) {
            return false;
        }

        Location origin = new Location(
                world, grave.getX(), grave.getY(), grave.getZ()
        );
        Location location =
                GraveLocationFinder.findSafeLocation(origin, tracker);

        if (location == null) {
            return false;
        }

        // Не ставим второе надгробие поверх координат существующей могилы.
        for (GraveRecord other : plugin.getGraveManager().getAllGraves()) {
            if (other.getGraveId().equals(grave.getGraveId())
                    || !other.isPlaced()
                    || !world.getUID().equals(other.getWorldId())) {
                continue;
            }
            if (other.getX() == location.getBlockX()
                    && other.getY() == location.getBlockY()
                    && other.getZ() == location.getBlockZ()) {
                return false;
            }
        }

        Block base = location.getBlock();
        Block top = base.getRelative(0, 1, 0);

        // Повторная проверка непосредственно перед изменением мира.
        if (base.getType() != Material.AIR
                || top.getType() != Material.AIR) {
            return false;
        }

        base.setType(Material.MOSSY_STONE_BRICK_WALL, false);
        top.setType(Material.MOSS_CARPET, false);

        grave.setLocation(
                world.getUID(), world.getName(),
                location.getBlockX(), location.getBlockY(),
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

            // Оба исходных блока были AIR, поэтому откат безопасен.
            top.setType(Material.AIR, false);
            base.setType(Material.AIR, false);
            grave.setUnplaced();
            return false;
        }

        try {
            nameDisplay.create(grave, location);
        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Не удалось создать надпись могилы "
                            + grave.getGraveId()
            );
            exception.printStackTrace();
        }

        return true;
    }
}
