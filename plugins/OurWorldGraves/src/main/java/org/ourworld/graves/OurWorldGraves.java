package org.ourworld.graves;

import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldGraves extends JavaPlugin {

    private static OurWorldGraves instance;

    private GraveManager graveManager;
    private GraveBuildTracker buildTracker;
    private GravePlacementManager placementManager;
    private GraveNameDisplay nameDisplay;
    private GraveRecoveryStorage recoveryStorage;
    private GraveInventoryListener inventoryListener;
    private GraveCompassService compassService;

    @Override
    public void onEnable() {
        instance = this;

        try {
            saveDefaultConfig();

            graveManager = new GraveManager(this);
            recoveryStorage = new GraveRecoveryStorage(this);
            buildTracker = new GraveBuildTracker(this);
            nameDisplay = new GraveNameDisplay(this);

            placementManager = new GravePlacementManager(
                    this, buildTracker, nameDisplay
            );

            getServer().getPluginManager().registerEvents(
                    buildTracker, this
            );
            getServer().getPluginManager().registerEvents(
                    new GraveListener(this), this
            );
            getServer().getPluginManager().registerEvents(
                    new GraveInteractionListener(this), this
            );

            inventoryListener = new GraveInventoryListener(this);
            getServer().getPluginManager().registerEvents(
                    inventoryListener, this
            );

            compassService = new GraveCompassService(this);
            if (getCommand("gravecompass") == null) {
                throw new IllegalStateException(
                        "Команда gravecompass отсутствует в plugin.yml"
                );
            }
            getCommand("gravecompass").setExecutor(
                    new GraveCompassCommand(this, compassService)
            );
            compassService.runTaskTimer(this, 20L, 20L);

            new GraveDisplayRestorer(this).runTaskLater(this, 20L);
            new GraveRetryTask(this).runTaskTimer(
                    this, 20L * 60, 20L * 300
            );
            new GraveRecoveryTask(this).runTaskTimer(
                    this, 20L, 100L
            );

        } catch (Exception exception) {
            getLogger().severe("Не удалось запустить OurWorldGraves!");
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
        if (inventoryListener != null) {
            try {
                inventoryListener.flushForShutdown();
            } catch (Exception exception) {
                getLogger().severe(
                        "Ошибка финального сохранения могил."
                );
                exception.printStackTrace();
            }
        }

        if (buildTracker != null) {
            buildTracker.save();
        }

        getLogger().info("OurWorldGraves выключен.");
        instance = null;
    }

    public static OurWorldGraves getInstance() { return instance; }
    public GraveManager getGraveManager() { return graveManager; }
    public GraveBuildTracker getBuildTracker() { return buildTracker; }
    public GravePlacementManager getPlacementManager() { return placementManager; }
    public GraveNameDisplay getNameDisplay() { return nameDisplay; }
    public GraveRecoveryStorage getRecoveryStorage() { return recoveryStorage; }
}
