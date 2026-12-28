
package org.ourworld.mining;

import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldMining extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("OurWorldMining enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldMining disabled!");
    }
}
