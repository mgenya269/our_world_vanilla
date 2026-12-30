
package com.ourworld.activity.core;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldActivityCore extends JavaPlugin {

    private static OurWorldActivityCore instance;

    private ActivityService activityService;

    @Override
    public void onEnable() {
        instance = this;

        activityService = new ActivityService();

        if (getCommand("owactivity") != null) {
            getCommand("owactivity").setExecutor(this::handleCommand);
        }

        getLogger().info("OurWorldActivityCore enabled.");
    }

    @Override
    public void onDisable() {
        if (activityService != null) {
            activityService.clear();
            activityService = null;
        }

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
        // Логика административных команд будет добавлена позже.
        return true;
    }
}
