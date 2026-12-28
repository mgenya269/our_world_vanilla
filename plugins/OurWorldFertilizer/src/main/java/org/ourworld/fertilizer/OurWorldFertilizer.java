
package org.ourworld.fertilizer;

import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldFertilizer extends JavaPlugin {

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(
                new FertilizerListener(),
                this
        );

        getLogger().info("OurWorldFertilizer enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldFertilizer disabled!");
    }
}
