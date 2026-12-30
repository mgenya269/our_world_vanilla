package com.ourworld.activity.core;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.plugin.java.JavaPlugin;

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

        // Обновляем активные интерфейсы каждые 5 тиков.
        refreshTask = getServer().getScheduler().runTaskTimer(
                this,
                activityListener::refreshActiveInventories,
                5L,
                5L
        );

        if (getCommand("owactivity") != null) {
            getCommand("owactivity").setExecutor(this::handleCommand);
        }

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

    private boolean handleCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        return true;
    }
}
