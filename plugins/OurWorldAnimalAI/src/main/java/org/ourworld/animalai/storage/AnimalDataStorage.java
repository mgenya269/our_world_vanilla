
package org.ourworld.animalai.storage;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class AnimalDataStorage {

    private final JavaPlugin plugin;
    private final File file;

    private final Map<UUID, AnimalRecord> records =
            new HashMap<>();

    public AnimalDataStorage(JavaPlugin plugin) {
        this.plugin = plugin;

        this.file = new File(
                plugin.getDataFolder(),
                "animals.yml"
        );

        ensureDataFolder();
        loadAll();
    }

    /**
     * Проверяет и при необходимости создаёт папку данных.
     */
    private boolean ensureDataFolder() {
        if (plugin.getDataFolder().exists()) {
            return plugin.getDataFolder().isDirectory();
        }

        if (plugin.getDataFolder().mkdirs()) {
            return true;
        }

        plugin.getLogger().severe(
                "Не удалось создать папку данных плагина."
        );

        return false;
    }

    /**
     * Добавляет животное в учёт или обновляет время последнего появления.
     */
    public void track(LivingEntity animal) {
        if (animal == null
                || !animal.isValid()
                || animal.isDead()
                || !animal.getType().isAlive()) {
            return;
        }

        UUID animalId = animal.getUniqueId();

        records.put(
                animalId,
                new AnimalRecord(
                        animalId,
                        animal.getType().name(),
                        animal.getWorld().getUID(),
                        System.currentTimeMillis()
                )
        );
    }

    /**
     * Удаляет животное из учёта.
     */
    public void remove(UUID animalId) {
        if (animalId == null) {
            return;
        }

        records.remove(animalId);
    }

    /**
     * Возвращает запись животного.
     */
    public AnimalRecord getRecord(UUID animalId) {
        if (animalId == null) {
            return null;
        }

        return records.get(animalId);
    }

    public boolean contains(UUID animalId) {
        return animalId != null
                && records.containsKey(animalId);
    }

    /**
     * Количество всех учтённых животных.
     */
    public int getTrackedCount() {
        return records.size();
    }

    /**
     * Количество учтённых животных определённого вида.
     */
    public int getTrackedCount(String entityType) {
        if (entityType == null) {
            return 0;
        }

        int count = 0;

        for (AnimalRecord record : records.values()) {
            if (record.getType().equalsIgnoreCase(entityType)) {
                count++;
            }
        }

        return count;
    }

    /**
     * Сохраняет учёт животных в animals.yml.
     */
    public void saveAll() {
        if (!ensureDataFolder()) {
            return;
        }

        YamlConfiguration config =
                new YamlConfiguration();

        for (AnimalRecord record : records.values()) {
            String path = "animals." + record.getAnimalId();

            config.set(
                    path + ".type",
                    record.getType()
            );

            config.set(
                    path + ".world",
                    record.getWorldId().toString()
            );

            config.set(
                    path + ".last-seen",
                    record.getLastSeen()
            );
        }

        try {
            config.save(file);

        } catch (IOException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Не удалось сохранить данные животных.",
                    exception
            );
        }
    }

    /**
     * Загружает записи из animals.yml.
     */
    public void loadAll() {
        records.clear();

        if (!file.exists()) {
            return;
        }

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(file);

        ConfigurationSection section =
                config.getConfigurationSection("animals");

        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            try {
                UUID animalId = UUID.fromString(key);

                String type = section.getString(
                        key + ".type"
                );

                String worldString = section.getString(
                        key + ".world"
                );

                long lastSeen = section.getLong(
                        key + ".last-seen",
                        0L
                );

                if (type == null || type.isBlank()) {
                    throw new IllegalArgumentException(
                            "Отсутствует тип животного."
                    );
                }

                UUID worldId = UUID.fromString(worldString);

                records.put(
                        animalId,
                        new AnimalRecord(
                                animalId,
                                type,
                                worldId,
                                lastSeen
                        )
                );

            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning(
                        "Пропущена повреждённая запись животного: "
                                + key
                                + ". Причина: "
                                + exception.getMessage()
                );
            }
        }

        plugin.getLogger().info(
                "Загружено записей животных: " + records.size()
        );
    }

    /**
     * Одна сохранённая запись животного.
     */
    public static final class AnimalRecord {

        private final UUID animalId;
        private final String type;
        private final UUID worldId;
        private final long lastSeen;

        public AnimalRecord(
                UUID animalId,
                String type,
                UUID worldId,
                long lastSeen
        ) {
            if (animalId == null
                    || type == null
                    || worldId == null) {
                throw new IllegalArgumentException(
                        "Поля записи животного не могут быть null."
                );
            }

            this.animalId = animalId;
            this.type = type;
            this.worldId = worldId;
            this.lastSeen = lastSeen;
        }

        public UUID getAnimalId() {
            return animalId;
        }

        public String getType() {
            return type;
        }

        public UUID getWorldId() {
            return worldId;
        }

        public long getLastSeen() {
            return lastSeen;
        }

        /**
         * Возвращает мир, если он сейчас загружен.
         */
        public World getWorld() {
            return Bukkit.getWorld(worldId);
        }
    }
}
