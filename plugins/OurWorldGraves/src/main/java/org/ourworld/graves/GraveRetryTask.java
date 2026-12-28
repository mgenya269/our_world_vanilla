package org.ourworld.graves;

import org.bukkit.scheduler.BukkitRunnable;

public final class GraveRetryTask extends BukkitRunnable {

    private final OurWorldGraves plugin;

    public GraveRetryTask(OurWorldGraves plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        for (GraveRecord grave :
                plugin.getGraveManager().getUnplacedGraves()) {

            try {
                boolean placed = plugin.getPlacementManager()
                        .placeGrave(grave);

                if (placed) {
                    plugin.getLogger().info(
                            "Могила игрока "
                                    + grave.getOwnerName()
                                    + " успешно размещена."
                    );
                }

            } catch (Exception exception) {
                plugin.getLogger().warning(
                        "Не удалось разместить могилу "
                                + grave.getGraveId()
                );

                exception.printStackTrace();
            }
        }
    }
}
