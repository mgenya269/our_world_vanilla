
package com.ourworld.activity.core;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldActivityCore extends JavaPlugin {

    private static OurWorldActivityCore instance;

    @Override
    public void onEnable() {
        instance = this;

        if (getCommand("owactivity") != null) {
            getCommand("owactivity").setExecutor(this::handleCommand);
        }

        getLogger().info("OurWorldActivityCore enabled.");
    }

    @Override
    public void onDisable() {
        instance = null;
        getLogger().info("OurWorldActivityCore disabled.");
    }

    public static OurWorldActivityCore getInstance() {
        return instance;
    }

    private boolean handleCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        // Команды будут реализованы на следующих этапах.
        // Пока команда ничего не меняет и не отправляет сообщений.
        return true;
    }
}
