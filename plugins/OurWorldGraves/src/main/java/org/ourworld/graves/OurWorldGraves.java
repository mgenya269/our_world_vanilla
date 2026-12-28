package org.ourworld.graves;

import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldGraves extends JavaPlugin {

    private static OurWorldGraves instance;

    @Override
    public void onEnable() {
        instance = this;

        getLogger().info("OurWorldGraves включён!");
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldGraves выключен.");

        instance = null;
    }

    public static OurWorldGraves getInstance() {
        return instance;
    }
}
