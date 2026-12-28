package org.ourworld.graves;

import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldGraves extends JavaPlugin {

    private static OurWorldGraves instance;

    private GraveManager graveManager;

    @Override
    public void onEnable() {
        instance = this;

        try {
            graveManager = new GraveManager(this);

            getServer().getPluginManager().registerEvents(
                    new GraveListener(this),
                    this
            );

        } catch (Exception exception) {
            getLogger().severe(
                    "Не удалось запустить OurWorldGraves!"
            );
            exception.printStackTrace();

            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getLogger().info(
                "OurWorldGraves включён! Загружено могил: "
                        + graveManager.getGraveCount()
        );
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldGraves выключен.");
        instance = null;
    }

    public static OurWorldGraves getInstance() {
        return instance;
    }

    public GraveManager getGraveManager() {
        return graveManager;
    }
}
