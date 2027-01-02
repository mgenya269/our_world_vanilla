
package org.ourworld.enchantments;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldEnchantments extends JavaPlugin {

    private OWEAnvilManager anvilManager;
    private OWEMiningManager miningManager;
    private OWEDropManager dropManager;
    private OWECommandManager commandManager;

    @Override
    public void onEnable() {

        PluginCommand command = getCommand("owe");

        if (command == null) {
            getLogger().severe(
                    "Команда owe не зарегистрирована в plugin.yml!"
            );

            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            anvilManager = new OWEAnvilManager(this);
            miningManager = new OWEMiningManager(this);
            dropManager = new OWEDropManager(this);
            commandManager = new OWECommandManager(this);

            getLogger().info("--------------------------------");
            getLogger().info("OurWorldEnchantments включён!");
            getLogger().info("Зарегистрированы менеджеры:");
            getLogger().info("- Anvil Manager");
            getLogger().info("- Mining Manager");
            getLogger().info("- Drop Manager");
            getLogger().info("- Command Manager");
            getLogger().info("--------------------------------");

        } catch (Exception exception) {

            getLogger().severe(
                    "Ошибка запуска OurWorldEnchantments!"
            );

            exception.printStackTrace();

            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {

        getLogger().info(
                "OurWorldEnchantments выключен."
        );
    }
}
