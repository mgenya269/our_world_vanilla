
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

        getServer().getPluginManager().registerEvents(
                new PistonBlockListener(this, placedBlockStorage),
                this
        );

        getServer().getPluginManager().registerEvents(
                new TreeChopperListener(placedBlockStorage),
                this
        );

        getServer().getPluginManager().registerEvents(
                new OreVeinListener(placedBlockStorage),
                this
        );

        getLogger().info("OurWorldMining enabled!");
        getLogger().info("Placed block tracking enabled!");
        getLogger().info("Piston tracking enabled!");
        getLogger().info("Tree Chopper enabled!");
        getLogger().info("Ore Vein Miner enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldMining disabled!");
    }

    public PlacedBlockStorage getPlacedBlockStorage() {
        return placedBlockStorage;
    }
}
