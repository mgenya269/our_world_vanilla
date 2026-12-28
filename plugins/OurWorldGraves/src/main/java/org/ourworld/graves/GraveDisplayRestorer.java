package org.ourworld.graves;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public final class GraveDisplayRestorer implements Runnable {

    private final OurWorldGraves plugin;

    public GraveDisplayRestorer(OurWorldGraves plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        int restored = 0;

        for (GraveRecord grave :
                plugin.getGraveManager().getAllGraves()) {

            if (!grave.isPlaced()) {
                continue;
            }

            World world = Bukkit.getWorld(grave.getWorldId());

            if (world == null) {
                continue;
            }

            Location location = new Location(
                    world,
                    grave.getX(),
                    grave.getY(),
                    grave.getZ()
            );

            try {
                plugin.getNameDisplay().create(grave, location);
                restored++;

            } catch (Exception exception) {
                plugin.getLogger().warning(
                        "Не удалось восстановить надпись могилы "
                                + grave.getGraveId()
                );
            }
        }

        plugin.getLogger().info(
                "Проверено надписей могил: " + restored
        );
    }
}
