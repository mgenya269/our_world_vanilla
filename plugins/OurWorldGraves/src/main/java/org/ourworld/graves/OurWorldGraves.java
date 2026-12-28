package org.ourworld.graves;

import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldGraves extends JavaPlugin {

    private static OurWorldGraves instance;

    private GraveManager graveManager;
    private GraveBuildTracker buildTracker;
    private GravePlacementManager placementManager;

    @Override
    public void onEnable() {
        instance = this;

        try {
            saveDefaultConfig();

            graveManager = new GraveManager(this);

            buildTracker = new GraveBuildTracker(this);

            placementManager = new GravePlacementManager(
                    this,
                    buildTracker
            );

            getServer().getPluginManager().registerEvents(
                    buildTracker,
                    this
            );

            getServer().getPluginManager().registerEvents(
                    new GraveListener(this),
                    this
            );

            // Первая попытка через минуту,
            // последующие — каждые пять минут.
            new GraveRetryTask(this).runTaskTimer(
                    this,
                    20L * 60,
                    20L * 300
            );

        } catch (Exception exception) {
            getLogger().severe(
                    "Не удалось запустить OurWorldGraves!"
            );

            exception.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getLogger().info(
                "OurWorldGraves включён! Загружено могил: "
                        + graveManager.getGraveCount()
        );
    }

    @Override
    public void onDisable() {
        if (buildTracker != null) {
            buildTracker.save();
        }

        getLogger().info("OurWorldGraves выключен.");
        instance = null;
    }

    public static OurWorldGraves getInstance() {
        return instance;
    }

    public GraveManager getGraveManager() {
        return graveManager;
    }

    public GraveBuildTracker getBuildTracker() {
        return buildTracker;
    }

    public GravePlacementManager getPlacementManager() {
        return placementManager;
    }
}
