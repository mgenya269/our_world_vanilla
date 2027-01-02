
package org.ourworld.animalai.storage;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public final class AnimalDataStorage {

    private static final Set<EntityType> SUPPORTED_ANIMALS = Set.of(
            EntityType.COW,
            EntityType.SHEEP,
            EntityType.PIG,
            EntityType.HORSE,
            EntityType.WOLF,
            EntityType.CHICKEN,
            EntityType.COD,
            EntityType.SALMON,
            EntityType.TROPICAL_FISH,
            EntityType.PUFFERFISH,
            EntityType.FOX,
            EntityType.PANDA,
            EntityType.TURTLE,
            EntityType.CAT,
            EntityType.OCELOT,
            EntityType.BAT,
            EntityType.BEE
    );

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

        if (ensureDataFolder()) {
            loadAll();
        }
    }

    private boolean ensureDataFolder() {
        File folder = plugin.getDataFolder();

        if (folder.exists()) {
            if (folder.isDirectory()) {
                return true;
            }

            plugin.getLogger().severe(
                    "Путь данных плагина существует, но не является папкой."
            );
            return false;
        }

        if (folder.mkdirs()) {
            return true;
        }

        plugin.getLogger().severe(
                "Не удалось создать папку данных плагина."
        );
        return false;
    }

    public void track(LivingEntity animal) {
        if (animal == null
                || !animal.isValid()
                || animal.isDead()
                || !SUPPORTED_ANIMALS.contains(animal.getType())) {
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
        if (animalId != null) {
            records.remove(animalId);
        }
    }

    public AnimalRecord getRecord(UUID animalId) {
        return animalId == null
                ? null
                : records.get(animalId);
    }

    public boolean contains(UUID animalId) {
        return animalId != null
                && records.containsKey(animalId);
    }

    public int getTrackedCount() {
        return records.size();
    }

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

    public void saveAll() {
        if (!ensureDataFolder()) {
            return;
        }

        YamlConfiguration config =
                new YamlConfiguration();

        for (AnimalRecord record : records.values()) {
            String path = "animals." + record.getAnimalId();

            config.set(path + ".type", record.getType());
            config.set(path + ".world", record.getWorldId().toString());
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

        if (!file.isFile()) {
            plugin.getLogger().severe(
                    "Файл animals.yml существует, но не является файлом."
            );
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

                String typeName = section.getString(
                        key + ".type"
                );

                String worldString = section.getString(
                        key + ".world"
                );

                long lastSeen = section.getLong(
                        key + ".last-seen",
                        0L
                );

                if (typeName == null || typeName.isBlank()) {
                    throw new IllegalArgumentException(
                            "Не указан тип сущности."
                    );
                }

                if (worldString == null || worldString.isBlank()) {
                    throw new IllegalArgumentException(
                            "Не указан UUID мира."
                    );
                }

                EntityType type = EntityType.valueOf(
                        typeName.toUpperCase(Locale.ROOT)
                );

                if (!SUPPORTED_ANIMALS.contains(type)) {
                    throw new IllegalArgumentException(
                            "Этот вид не поддерживается плагином."
                    );
                }

                UUID worldId = UUID.fromString(worldString);

                if (lastSeen < 0L) {
                    throw new IllegalArgumentException(
                            "Некорректная временная метка."
                    );
                }

                records.put(
                        animalId,
                        new AnimalRecord(
                                animalId,
                                type.name(),
                                worldId,
                                lastSeen
                        )
                );

            } catch (IllegalArgumentException
                     | NullPointerException exception) {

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
                    || type.isBlank()
                    || worldId == null
                    || lastSeen < 0L) {
                throw new IllegalArgumentException(
                        "Некорректные данные записи животного."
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

        public World getWorld() {
            return Bukkit.getWorld(worldId);
        }
    }
}
