
package com.ourworld.activity.visuals;

import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldActivityVisuals extends JavaPlugin {

    private static OurWorldActivityVisuals instance;

    @Override
    public void onEnable() {
        instance = this;

        getLogger().info("OurWorldActivityVisuals enabled.");
    }

    @Override
    public void onDisable() {
        instance = null;

        getLogger().info("OurWorldActivityVisuals disabled.");
    }

    public static OurWorldActivityVisuals getInstance() {
        return instance;
    }
}
