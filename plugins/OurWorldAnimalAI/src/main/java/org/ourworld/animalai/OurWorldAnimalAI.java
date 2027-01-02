
package org.ourworld.animalai;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.personality.PersonalityManager;
import org.ourworld.animalai.memory.MemoryManager;
import org.ourworld.animalai.storage.AnimalDataStorage;
import org.ourworld.animalai.listener.AnimalListener;
import org.ourworld.animalai.command.AnimalAICommand;
import org.ourworld.animalai.command.AnimalAITabCompleter;

public final class OurWorldAnimalAI extends JavaPlugin {

    private static OurWorldAnimalAI instance;

    private AnimalDataStorage dataStorage;
    private PersonalityManager personalityManager;
    private MemoryManager memoryManager;

    private boolean paused;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();

        dataStorage = new AnimalDataStorage(this);
        personalityManager = new PersonalityManager(this);
        memoryManager = new MemoryManager(this);

        registerCommands();
        registerListeners();

        getLogger().info("==================================");
        getLogger().info(" OurWorldAnimalAI запущен!");
        getLogger().info(" Индивидуальные характеры: включены");
        getLogger().info(" Память животных: включена");
        getLogger().info("==================================");
    }

    @Override
    public void onDisable() {
        if (dataStorage != null) {
            dataStorage.saveAll();
        }

        getLogger().info("OurWorldAnimalAI остановлен.");
        instance = null;
    }

    private void registerCommands() {
        if (getCommand("owai") == null) {
            getLogger().severe("Команда owai не найдена в plugin.yml!");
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

    public void reloadPlugin() {
        reloadConfig();

        if (personalityManager != null) {
            personalityManager.reload();
        }

        if (memoryManager != null) {
            memoryManager.reload();
        }

        getLogger().info("Конфигурация OurWorldAnimalAI перезагружена.");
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

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }
}
