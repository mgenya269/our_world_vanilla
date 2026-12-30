
package com.ourworld.activity.core;

import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class OurWorldActivityCore extends JavaPlugin {

    private static OurWorldActivityCore instance;

    private ActivityService activityService;
    private ActivityListener activityListener;
    private BukkitTask refreshTask;

    @Override
    public void onEnable() {
        instance = this;

        activityService = new ActivityService();
        activityListener = new ActivityListener(this);

        getServer().getPluginManager().registerEvents(
                activityListener,
                this
        );

        refreshTask = getServer().getScheduler().runTaskTimer(
                this,
                activityListener::refreshActiveInventories,
                5L,
                5L
        );

        getLogger().info("OurWorldActivityCore enabled.");
    }

    @Override
    public void onDisable() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }

        if (activityService != null) {
            activityService.clear();
        }

        activityListener = null;
        activityService = null;
        instance = null;

        getLogger().info("OurWorldActivityCore disabled.");
    }

    public static OurWorldActivityCore getInstance() {
        return instance;
    }

    public ActivityService getActivityService() {
        return activityService;
    }
}
