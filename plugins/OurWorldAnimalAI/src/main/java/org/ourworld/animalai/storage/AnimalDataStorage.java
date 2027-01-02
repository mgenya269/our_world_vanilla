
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

    private final Map<UUID, AnimalRecord> records = new HashMap<>();

    public AnimalDataStorage(JavaPlugin plugin) {
        this.plugin = plugin;

        if (!plugin.getDataFolder().exists()
                && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().severe(
                    "Не удалось создать папку данных плагина."
            );
        }

        this.file = new File(
                plugin.getDataFolder(),
                "animals.yml"
        );

        loadAll();
    }

    public void track(LivingEntity animal) {
        if (animal == null || !animal.isValid() || animal.isDead()) {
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

    public void remove(UUID animalId) {
        if (animalId == null) {
            return;
        }

        records.remove(animalId);
    }

    public AnimalRecord getRecord(UUID animalId) {
        if (animalId == null) {
            return null;
        }

        return records.get(animalId);
    }

    public boolean contains(UUID animalId) {
        return animalId != null && records.containsKey(animalId);
    }

    public int getTrackedCount() {
        return records.size();
    }

    public void saveAll() {
        YamlConfiguration config = new YamlConfiguration();

        for (AnimalRecord record : records.values()) {
            String path = "animals." + record.getAnimalId();

            config.set(path + ".type", record.getType());
            config.set(
                    path + ".world",
                    record.getWorldId().toString()
            );
            config.set(path + ".last-seen", record.getLastSeen());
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
                        key + ".last-seen"
                );

                if (type == null || worldString == null) {
                    continue;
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
                );
            }
        }
    }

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

        public World getWorld() {
            return Bukkit.getWorld(worldId);
        }
    }
}
