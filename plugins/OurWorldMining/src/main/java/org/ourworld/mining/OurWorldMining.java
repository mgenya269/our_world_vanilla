
package org.ourworld.mining;

import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldMining extends JavaPlugin {

    private PlacedBlockStorage placedBlockStorage;

    @Override
    public void onEnable() {
        placedBlockStorage = new PlacedBlockStorage(getDataFolder());

        getServer().getPluginManager().registerEvents(
                new PlacedBlockListener(placedBlockStorage),
                this
        );

        getLogger().info("OurWorldMining enabled!");
        getLogger().info("Placed block tracking enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldMining disabled!");
    }

    public PlacedBlockStorage getPlacedBlockStorage() {
        return placedBlockStorage;
    }
}
