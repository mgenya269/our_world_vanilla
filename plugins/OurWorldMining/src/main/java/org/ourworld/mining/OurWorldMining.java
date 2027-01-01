
package org.ourworld.mining;

import org.bukkit.block.Block;
import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldMining extends JavaPlugin {

    private PlacedBlockStorage placedBlockStorage;

    @Override
    public void onEnable() {
        placedBlockStorage = new PlacedBlockStorage(this);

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
        getLogger().info("Tracking all player-placed blocks!");
    }

    public boolean isPlayerPlaced(Block block) {
        return placedBlockStorage != null
                && placedBlockStorage.isPlayerPlaced(block);
    }

    @Override
    public void onDisable() {
        if (placedBlockStorage != null) {
            placedBlockStorage.saveNow();
        }

        getLogger().info("OurWorldMining disabled!");
    }
}
