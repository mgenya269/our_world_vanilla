
package org.ourworld.animalai.memory;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class MemoryManager {

    private final JavaPlugin plugin;
    private final File memoryFile;

    private YamlConfiguration memoryConfig;

    private final Map<UUID, List<AnimalMemory>> memories =
            new java.util.HashMap<>();

    private boolean enabled;
    private long retentionMillis;

    public MemoryManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.memoryFile = new File(
                plugin.getDataFolder(),
                "memory.yml"
        );

        reload();
    }

    public void reload() {
        saveAll();

        enabled = plugin.getConfig().getBoolean(
                "memory.enabled",
                true
        );

        int retentionDays = Math.max(
                0,
                plugin.getConfig().getInt(
                        "memory.retention-days",
                        7
                )
        );

        // Один игровой день Minecraft длится 20 минут.
        retentionMillis = retentionDays * 1_200_000L;

        loadAll();
        removeExpiredMemories();
    }

    private void loadAll() {
        memories.clear();

        if (!memoryFile.exists()) {
            memoryConfig = new YamlConfiguration();
            return;
        }

        memoryConfig = YamlConfiguration.loadConfiguration(
                memoryFile
        );

        ConfigurationSection root =
                memoryConfig.getConfigurationSection("animals");

        if (root == null) {
            return;
        }

        for (String uuidText : root.getKeys(false)) {
            UUID animalId;

            try {
                animalId = UUID.fromString(uuidText);
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning(
                        "Некорректный UUID в memory.yml: " + uuidText
                );
                continue;
            }

            List<Map<?, ?>> savedMemories =
                    memoryConfig.getMapList(
                            "animals." + uuidText
                    );

            List<AnimalMemory> animalMemories =
                    new ArrayList<>();

            for (Map<?, ?> saved : savedMemories) {
                AnimalMemory memory = deserialize(saved);

                if (memory != null) {
                    animalMemories.add(memory);
                }
            }

            if (!animalMemories.isEmpty()) {
                memories.put(animalId, animalMemories);
            }
        }
    }

    private AnimalMemory deserialize(Map<?, ?> data) {
        try {
            AnimalMemory.MemoryType type =
                    AnimalMemory.MemoryType.valueOf(
                            String.valueOf(data.get("type"))
                    );

            UUID worldId = UUID.fromString(
                    String.valueOf(data.get("world"))
            );

            double x = ((Number) data.get("x")).doubleValue();
            double y = ((Number) data.get("y")).doubleValue();
            double z = ((Number) data.get("z")).doubleValue();

            long timestamp =
                    ((Number) data.get("timestamp")).longValue();

            String description =
                    String.valueOf(data.getOrDefault(
                            "description",
                            ""
                    ));

            return new AnimalMemory(
                    type,
                    worldId,
                    x,
                    y,
                    z,
                    timestamp,
                    description
            );

        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Не удалось загрузить воспоминание животного: "
                            + exception.getMessage()
            );

            return null;
        }
    }

    public void remember(
            LivingEntity animal,
            AnimalMemory.MemoryType type,
            Location location,
            String description
    ) {
        if (!enabled || animal == null || type == null) {
            return;
        }

        if (location == null || location.getWorld() == null) {
            return;
        }

        AnimalMemory memory = AnimalMemory.create(
                type,
                location,
                description
        );

        memories.computeIfAbsent(
                animal.getUniqueId(),
                ignored -> new ArrayList<>()
        ).add(memory);
    }

    public List<AnimalMemory> getMemories(LivingEntity animal) {
        if (animal == null) {
            return Collections.emptyList();
        }

        return getMemories(animal.getUniqueId());
    }

    public List<AnimalMemory> getMemories(UUID animalId) {
        if (animalId == null) {
            return Collections.emptyList();
        }

        List<AnimalMemory> result = memories.get(animalId);

        if (result == null) {
            return Collections.emptyList();
        }

        return Collections.unmodifiableList(
                new ArrayList<>(result)
        );
    }

    public List<AnimalMemory> getMemories(
            LivingEntity animal,
            AnimalMemory.MemoryType type
    ) {
        if (animal == null || type == null) {
            return Collections.emptyList();
        }

        List<AnimalMemory> result = new ArrayList<>();

        for (AnimalMemory memory : getMemories(animal)) {
            if (memory.getType() == type) {
                result.add(memory);
            }
        }

        return Collections.unmodifiableList(result);
    }

    public void forget(LivingEntity animal) {
        if (animal == null) {
            return;
        }

        memories.remove(animal.getUniqueId());
    }

    public void forget(
            LivingEntity animal,
            AnimalMemory.MemoryType type
    ) {
        if (animal == null || type == null) {
            return;
        }

        List<AnimalMemory> animalMemories =
                memories.get(animal.getUniqueId());

        if (animalMemories == null) {
            return;
        }

        animalMemories.removeIf(
                memory -> memory.getType() == type
        );

        if (animalMemories.isEmpty()) {
            memories.remove(animal.getUniqueId());
        }
    }

    public void removeExpiredMemories() {
        if (retentionMillis <= 0) {
            return;
        }

        for (List<AnimalMemory> animalMemories :
                memories.values()) {

            animalMemories.removeIf(
                    memory -> memory.isExpired(retentionMillis)
            );
        }

        memories.entrySet().removeIf(
                entry -> entry.getValue().isEmpty()
        );
    }

    public int getMemoryCount(LivingEntity animal) {
        if (animal == null) {
            return 0;
        }

        List<AnimalMemory> result =
                memories.get(animal.getUniqueId());

        return result == null ? 0 : result.size();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void saveAll() {
        if (memoryConfig == null) {
            memoryConfig = new YamlConfiguration();
        }

        memoryConfig.set("animals", null);

        for (Map.Entry<UUID, List<AnimalMemory>> entry :
                memories.entrySet()) {

            List<Map<String, Object>> savedMemories =
                    new ArrayList<>();

            for (AnimalMemory memory : entry.getValue()) {
                Map<String, Object> data =
                        new java.util.HashMap<>();

                data.put("type", memory.getType().name());
                data.put("world", memory.getWorldId().toString());
                data.put("x", memory.getX());
                data.put("y", memory.getY());
                data.put("z", memory.getZ());
                data.put("timestamp", memory.getTimestamp());
                data.put("description", memory.getDescription());

                savedMemories.add(data);
            }

            memoryConfig.set(
                    "animals." + entry.getKey(),
                    savedMemories
            );
        }

        try {
            if (!plugin.getDataFolder().exists()
                    && !plugin.getDataFolder().mkdirs()) {
                throw new IOException(
                        "Не удалось создать папку плагина."
                );
            }

            memoryConfig.save(memoryFile);

        } catch (IOException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Не удалось сохранить память животных.",
                    exception
            );
        }
    }
}
