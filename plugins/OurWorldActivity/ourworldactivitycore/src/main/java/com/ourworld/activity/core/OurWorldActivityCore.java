package com.ourworld.activity.core;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Locale;

public final class OurWorldActivityCore extends JavaPlugin implements CommandExecutor {
    private static OurWorldActivityCore instance;
    private ActivityService activityService;
    private ActivityListener activityListener;
    private BukkitTask refreshTask;
    private boolean activityEnabled;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        activityEnabled = getConfig().getBoolean("enabled", true);
        activityService = new ActivityService();
        activityListener = new ActivityListener(this);
        getServer().getPluginManager().registerEvents(activityListener, this);
        PluginCommand command = getCommand("owactivity");
        if (command != null) command.setExecutor(this);
        refreshTask = getServer().getScheduler().runTaskTimer(this, activityListener::refreshActiveInventories, 5L, 5L);
        getLogger().info("OurWorldActivityCore enabled; activity=" + (activityEnabled ? "on" : "off"));
    }

    @Override
    public void onDisable() {
        if (refreshTask != null) { refreshTask.cancel(); refreshTask = null; }
        if (activityListener != null) activityListener.clearTracking();
        if (activityService != null) activityService.clear();
        activityListener = null;
        activityService = null;
        instance = null;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("ourworldactivity.admin")) {
            sender.sendMessage("§cНедостаточно прав.");
            return true;
        }
        if (args.length != 1) {
            sender.sendMessage("§eИспользование: /owactivity <on|off|reload|status>");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "on" -> {
                setActivityEnabled(true, true);
                sender.sendMessage("§aOurWorldActivity включён.");
            }
            case "off" -> {
                setActivityEnabled(false, true);
                sender.sendMessage("§cOurWorldActivity выключен; все панели удалены.");
            }
            case "reload" -> {
                reloadConfig();
                setActivityEnabled(getConfig().getBoolean("enabled", true), false);
                sender.sendMessage("§aКонфигурация OurWorldActivity перезагружена. Состояние: " + (activityEnabled ? "включено" : "выключено"));
            }
            case "status" -> sender.sendMessage("§eOurWorldActivity: " + (activityEnabled ? "§aвключён" : "§cвыключен"));
            default -> sender.sendMessage("§eИспользование: /owactivity <on|off|reload|status>");
        }
        return true;
    }

    private void setActivityEnabled(boolean enabled, boolean persist) {
        boolean changed = activityEnabled != enabled;
        activityEnabled = enabled;
        if (persist) {
            getConfig().set("enabled", enabled);
            saveConfig();
        }
        if (!enabled || changed) {
            if (activityListener != null) activityListener.clearTracking();
            if (activityService != null) activityService.clear();
        }
    }

    public boolean isActivityEnabled() { return activityEnabled; }
    public static OurWorldActivityCore getInstance() { return instance; }
    public ActivityService getActivityService() { return activityService; }
}
