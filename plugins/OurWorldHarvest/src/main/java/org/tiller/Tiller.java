
package org.tiller;

import org.tiller.commands.TillerCommand;
import org.tiller.util.BlockHandler;
import org.tiller.util.ConfigManager;
import org.tiller.util.MessageUtil;
import org.tiller.util.PlayerManager;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPlugin;

public class Tiller extends JavaPlugin implements Listener {
    public final PluginDescriptionFile description = this.getDescription();

    private ConfigManager configManager;
    private PlayerManager playerManager;
    private BlockHandler blockHandler;
    private MessageUtil messageUtil;

    @Override
    public void onEnable() {
        configManager = new ConfigManager(this);
        playerManager = new PlayerManager(this);
        blockHandler = new BlockHandler(this, isFolia());
        messageUtil = new MessageUtil(this);

        TillerCommand commands = new TillerCommand(this);

        getCommand("tiller").setExecutor(commands);
        getCommand("tiller").setTabCompleter(commands);

        getServer().getPluginManager().registerEvents(this, this);

        playerManager.loadPlayerStates();

        getLogger().info("OurWorldHarvest is enabled");
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public PlayerManager getPlayerManager() {
        return playerManager;
    }

    public MessageUtil getMessageUtil() {
        return messageUtil;
    }

    public BlockHandler getBlockHandler() {
        return blockHandler;
    }

    public static boolean isFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    @Override
    public void onDisable() {
        if (playerManager != null) {
            playerManager.writePlayerStates();
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        blockHandler.handleBlockBreak(event);
    }
}
