package org.ourworld.enchantments;

import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldEnchantments extends JavaPlugin {

    public static final String ADMIN_PERMISSION = "ourworld.enchantments.admin";

    private OWEAnvilManager anvilManager;
    private OWEMiningManager miningManager;
    private OWEDropManager dropManager;
    private OWECommandManager commandManager;

    @Override
    public void onEnable() {
        try {
            saveDefaultConfig();
            registerPermission();

            // Fail fast if bootstrap did not register every enchantment.
            OWEEnchantments.getBur();
            OWEEnchantments.getExcavator();
            OWEEnchantments.getAutoSmelt();
            OWEEnchantments.getMagnet();

            anvilManager = new OWEAnvilManager(this);
            miningManager = new OWEMiningManager(this);
            dropManager = new OWEDropManager(this);
            commandManager = new OWECommandManager(this);

            // Paper's BasicCommand registration uses the Paper Command API.
            registerCommand("owe", "OUR WORLD custom enchantments", commandManager);

            getLogger().info("OurWorldEnchantments enabled.");
        } catch (Exception exception) {
            getLogger().severe("Could not enable OurWorldEnchantments.");
            exception.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    private void registerPermission() {
        if (getServer().getPluginManager().getPermission(ADMIN_PERMISSION) == null) {
            getServer().getPluginManager().addPermission(
                    new Permission(ADMIN_PERMISSION, PermissionDefault.OP)
            );
        }
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldEnchantments disabled.");
    }
}
