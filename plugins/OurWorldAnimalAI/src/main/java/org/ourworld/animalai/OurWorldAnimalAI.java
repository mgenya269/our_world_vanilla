
package org.ourworld.animalai;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import org.ourworld.animalai.behavior.AnimalBehavior;
import org.ourworld.animalai.behavior.HerdBehavior;
import org.ourworld.animalai.behavior.PackBehavior;
import org.ourworld.animalai.behavior.FamilyBehavior;
import org.ourworld.animalai.behavior.ColonyBehavior;
import org.ourworld.animalai.behavior.IndividualBehavior;

import org.ourworld.animalai.personality.PersonalityManager;
import org.ourworld.animalai.memory.MemoryManager;
import org.ourworld.animalai.herd.HerdManager;
import org.ourworld.animalai.family.FamilyManager;
import org.ourworld.animalai.storage.AnimalDataStorage;

import org.ourworld.animalai.listener.AnimalListener;
import org.ourworld.animalai.command.AnimalAICommand;
import org.ourworld.animalai.command.AnimalAITabCompleter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class OurWorldAnimalAI extends JavaPlugin {

    private static OurWorldAnimalAI instance;

    private AnimalDataStorage dataStorage;
    private PersonalityManager personalityManager;
    private MemoryManager memoryManager;
    private HerdManager herdManager;
    private FamilyManager familyManager;

    private final List<AnimalBehavior> behaviors =
            new ArrayList<>();

    private BukkitTask behaviorTask;

    private boolean paused;
    private long updateCounter;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        initializeManagers();
        initializeBehaviors();

        registerCommands();
        registerListeners();

        if (!isEnabled()) {
            return;
        }

        startBehaviorTask();

        getLogger().info("==================================");
        getLogger().info(" OurWorldAnimalAI запущен.");
        getLogger().info(" Индивидуальные характеры: подключены");
        getLogger().info(" Память животных: подключена");
        getLogger().info(" Система стад и групп: подключена");
        getLogger().info(" Семейные связи: подключены");
        getLogger().info(" Обработка поведения: запущена");
        getLogger().info("==================================");
    }

    @Override
    public void onDisable() {
        stopBehaviorTask();

        if (dataStorage != null) {
            dataStorage.saveAll();
        }

        if (memoryManager != null) {
            memoryManager.saveAll();
        }

        if (familyManager != null) {
            familyManager.clear();
        }

        behaviors.clear();

        getLogger().info("OurWorldAnimalAI остановлен.");

        instance = null;
    }

    private void initializeManagers() {
        dataStorage = new AnimalDataStorage(this);
        personalityManager = new PersonalityManager(this);
        memoryManager = new MemoryManager(this);
        herdManager = new HerdManager(this);
        familyManager = new FamilyManager(this);
    }

    private void initializeBehaviors() {
        behaviors.clear();

        behaviors.add(new HerdBehavior(
                this,
                personalityManager,
                memoryManager,
                herdManager
        ));

        behaviors.add(new PackBehavior(
                this,
                personalityManager,
                memoryManager
        ));

        behaviors.add(new FamilyBehavior(
                this,
                personalityManager,
                memoryManager
        ));

        behaviors.add(new ColonyBehavior(
                this,
                personalityManager,
                memoryManager
        ));

        behaviors.add(new IndividualBehavior(
                this,
                personalityManager,
                memoryManager
        ));
    }

    private void registerCommands() {
        if (getCommand("owai") == null) {
            getLogger().severe(
                    "Команда owai не найдена в plugin.yml!"
            );

            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        AnimalAICommand commandExecutor =
                new AnimalAICommand(this);

        getCommand("owai").setExecutor(commandExecutor);

        getCommand("owai").setTabCompleter(
                new AnimalAITabCompleter()
        );
    }

    private void registerListeners() {
        getServer().getPluginManager().registerEvents(
                new AnimalListener(this),
                this
        );
    }

    private void startBehaviorTask() {
        stopBehaviorTask();

        if (!getConfig().getBoolean(
                "settings.enabled",
                true
        )) {
            getLogger().info(
                    "Обработка поведения отключена в config.yml."
            );
            return;
        }

        long interval = Math.max(
                1L,
                getConfig().getLong(
                        "settings.update-interval",
                        20L
                )
        );

        behaviorTask = Bukkit.getScheduler().runTaskTimer(
                this,
                this::processNearbyAnimals,
                1L,
                interval
        );
    }

    private void stopBehaviorTask() {
        if (behaviorTask != null) {
            behaviorTask.cancel();
            behaviorTask = null;
        }
    }

    private void processNearbyAnimals() {
        if (paused || !isEnabled()) {
            return;
        }

        double radius = Math.max(
                1.0,
                Math.min(
                        64.0,
                        getConfig().getDouble(
                                "settings.detection-radius",
                                16.0
                        )
                )
        );

        int maximumAnimals = Math.max(
                1,
                getConfig().getInt(
                        "settings.max-animals-per-cycle",
                        40
                )
        );

        /*
         * Обрабатываем только животных рядом с игроками.
         * Глобального сканирования миров нет.
         */
        Map<UUID, LivingEntity> nearbyAnimals =
                new LinkedHashMap<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            for (Entity entity : player.getNearbyEntities(
                    radius,
                    radius,
                    radius
            )) {
                if (!(entity instanceof LivingEntity animal)) {
                    continue;
                }

                if (!animal.isValid() || animal.isDead()) {
                    continue;
                }

                if (personalityManager == null
                        || !personalityManager.isSupported(animal)) {
                    continue;
                }

                nearbyAnimals.putIfAbsent(
                        animal.getUniqueId(),
                        animal
                );

                if (nearbyAnimals.size() >= maximumAnimals) {
                    break;
                }
            }

            if (nearbyAnimals.size() >= maximumAnimals) {
                break;
            }
        }

        for (LivingEntity animal : nearbyAnimals.values()) {
            if (!animal.isValid() || animal.isDead()) {
                continue;
            }

            for (AnimalBehavior behavior : behaviors) {
                if (!behavior.supports(animal)) {
                    continue;
                }

                try {
                    behavior.update(animal);
                } catch (Exception exception) {
                    getLogger().warning(
                            "Ошибка обработки животного "
                                    + animal.getUniqueId()
                                    + " (" + animal.getType() + "): "
                                    + exception.getMessage()
                    );

                    if (getConfig().getBoolean(
                            "debug.enabled",
                            false
                    )) {
                        exception.printStackTrace();
                    }
                }

                break;
            }
        }

        updateCounter++;

        if (updateCounter % 60L == 0L
                && memoryManager != null
                && memoryManager.isEnabled()) {
            memoryManager.removeExpiredMemories();
        }
    }

    public void reloadPlugin() {
        reloadConfig();

        if (personalityManager != null) {
            personalityManager.reload();
        }

        if (memoryManager != null) {
            memoryManager.reload();
        }

        if (herdManager != null) {
            herdManager.reload();
        }

        startBehaviorTask();

        getLogger().info(
                "Конфигурация OurWorldAnimalAI перезагружена."
        );
    }

    public static OurWorldAnimalAI getInstance() {
        return instance;
    }

    public AnimalDataStorage getDataStorage() {
        return dataStorage;
    }

    public PersonalityManager getPersonalityManager() {
        return personalityManager;
    }

    public MemoryManager getMemoryManager() {
        return memoryManager;
    }

    public HerdManager getHerdManager() {
        return herdManager;
    }

    public FamilyManager getFamilyManager() {
        return familyManager;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }
}
