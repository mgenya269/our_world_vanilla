
package org.ourworld.animalai.memory;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public final class MemoryManager {

    private static final long SAVE_INTERVAL_TICKS = 6000L;
    private static final long DUPLICATE_INTERVAL_MILLIS = 5000L;
    private static final double DUPLICATE_DISTANCE_SQUARED = 4.0;

    private final JavaPlugin plugin;
    private final File memoryFile;

    private YamlConfiguration memoryConfig;

    private final Map<UUID, List<AnimalMemory>> memories =
            new HashMap<>();

    private BukkitTask saveTask;

    private boolean enabled;
    private long retentionMillis;
    private int maximumMemoriesPerAnimal;

    public MemoryManager(JavaPlugin plugin) {
        this.plugin = plugin;

        this.memoryFile = new File(
                plugin.getDataFolder(),
                "memory.yml"
        );

        reload();
        startAutoSave();
    }

    /**
     * Перечитывает настройки и загружает сохранённую память.
     */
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

        /*
         * AnimalMemory использует System.currentTimeMillis().
         * Поэтому срок хранения рассчитывается в реальных сутках,
         * а не в игровых днях Minecraft.
         *
         * Значение 0 означает хранение без ограничения срока.
         */
        retentionMillis = retentionDays == 0
                ? 0L
                : retentionDays * 86_400_000L;

        maximumMemoriesPerAnimal = Math.max(
                1,
                plugin.getConfig().getInt(
                        "memory.max-per-animal",
                        64
                )
        );

        loadAll();
        removeExpiredMemories();
    }

    /**
     * Периодическое сохранение памяти.
     * 6000 тиков = 5 минут при стандартной скорости сервера.
     */
    private void startAutoSave() {
        stopAutoSave();

        saveTask = plugin.getServer()
                .getScheduler()
                .runTaskTimer(
                        plugin,
                        this::saveAll,
                        SAVE_INTERVAL_TICKS,
                        SAVE_INTERVAL_TICKS
                );
    }

    private void stopAutoSave() {
        if (saveTask != null) {
            saveTask.cancel();
            saveTask = null;
        }
    }

    /**
     * Загружает все воспоминания из memory.yml.
     */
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
                        "Некорректный UUID в memory.yml: "
                                + uuidText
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

            removeExpiredFromList(animalMemories);

            // Ограничиваем объём загружаемых данных.
            trimMemories(animalMemories);

            if (!animalMemories.isEmpty()) {
                memories.put(animalId, animalMemories);
            }
        }
    }

    /**
     * Преобразует сохранённую запись в объект воспоминания.
     */
    private AnimalMemory deserialize(Map<?, ?> data) {
        try {
            Object typeValue = data.get("type");
            Object worldValue = data.get("world");
            Object xValue = data.get("x");
            Object yValue = data.get("y");
            Object zValue = data.get("z");
            Object timestampValue = data.get("timestamp");
            Object descriptionValue = data.get("description");

            if (typeValue == null
                    || worldValue == null
                    || !(xValue instanceof Number x)
                    || !(yValue instanceof Number y)
                    || !(zValue instanceof Number z)
                    || !(timestampValue instanceof Number timestamp)) {
                return null;
            }

            AnimalMemory.MemoryType type =
                    AnimalMemory.MemoryType.valueOf(
                            String.valueOf(typeValue)
                    );

            UUID worldId = UUID.fromString(
                    String.valueOf(worldValue)
            );

            String description = descriptionValue == null
                    ? ""
                    : String.valueOf(descriptionValue);

            return new AnimalMemory(
                    type,
                    worldId,
                    x.doubleValue(),
                    y.doubleValue(),
                    z.doubleValue(),
                    timestamp.longValue(),
                    description
            );

        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Не удалось загрузить воспоминание: "
                            + exception.getMessage()
            );

            return null;
        }
    }

    /**
     * Добавляет новое воспоминание животному.
     */
    public void remember(
            LivingEntity animal,
            AnimalMemory.MemoryType type,
            Location location,
            String description
    ) {
        if (!enabled
                || animal == null
                || type == null
                || location == null
                || location.getWorld() == null) {
            return;
        }

        if (!isMemoryTypeEnabled(type)) {
            return;
        }

        UUID animalId = animal.getUniqueId();

        List<AnimalMemory> animalMemories =
                memories.computeIfAbsent(
                        animalId,
                        ignored -> new ArrayList<>()
                );

        /*
         * Защита от постоянного добавления одинаковых
         * воспоминаний при каждом цикле поведения.
         */
        if (isDuplicate(animalMemories, type, location)) {
            return;
        }

        AnimalMemory memory = AnimalMemory.create(
                type,
                location,
                description
        );

        animalMemories.add(memory);

        trimMemories(animalMemories);
    }

    /**
     * Проверяет настройки отдельных типов памяти.
     */
    private boolean isMemoryTypeEnabled(
            AnimalMemory.MemoryType type
    ) {
        String path = switch (type) {
            case DANGER -> "memory.remember.dangers";
            case SAFE_LOCATION -> "memory.remember.safe-locations";
            case PLAYER_INTERACTION ->
                    "memory.remember.player-interactions";
            case ANIMAL_INTERACTION ->
                    "memory.remember.animal-interactions";
            case RESTING_PLACE ->
                    "memory.remember.preferred-resting-places";
        };

        return plugin.getConfig().getBoolean(path, true);
    }

    /**
     * Не позволяет записывать одно и то же событие
     * слишком часто в одной и той же точке.
     */
    private boolean isDuplicate(
            List<AnimalMemory> animalMemories,
            AnimalMemory.MemoryType type,
            Location location
    ) {
        long now = System.currentTimeMillis();

        UUID worldId = location.getWorld().getUID();

        for (int i = animalMemories.size() - 1; i >= 0; i--) {
            AnimalMemory previous = animalMemories.get(i);

            if (previous.getType() != type) {
                continue;
            }

            if (!previous.getWorldId().equals(worldId)) {
                continue;
            }

            if (now - previous.getTimestamp()
                    > DUPLICATE_INTERVAL_MILLIS) {
                continue;
            }

            double dx = previous.getX() - location.getX();
            double dy = previous.getY() - location.getY();
            double dz = previous.getZ() - location.getZ();

            double distanceSquared =
                    dx * dx + dy * dy + dz * dz;

            if (distanceSquared <= DUPLICATE_DISTANCE_SQUARED) {
                return true;
            }
        }

        return false;
    }

    /**
     * Удаляет самые старые записи при превышении лимита.
     */
    private void trimMemories(
            List<AnimalMemory> animalMemories
    ) {
        if (animalMemories == null) {
            return;
        }

        animalMemories.sort(
                (first, second) -> Long.compare(
                        first.getTimestamp(),
                        second.getTimestamp()
                )
        );

        while (animalMemories.size()
                > maximumMemoriesPerAnimal) {
            animalMemories.remove(0);
        }
    }

    public List<AnimalMemory> getMemories(
            LivingEntity animal
    ) {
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

    /**
     * Удаляет всю память конкретного животного.
     */
    public void forget(LivingEntity animal) {
        if (animal == null) {
            return;
        }

        memories.remove(animal.getUniqueId());
    }

    /**
     * Удаляет память определённого типа.
     */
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

    /**
     * Удаляет воспоминания с истёкшим сроком хранения.
     */
    public void removeExpiredMemories() {
        if (retentionMillis <= 0) {
            return;
        }

        for (List<AnimalMemory> animalMemories :
                memories.values()) {
            removeExpiredFromList(animalMemories);
        }

        memories.entrySet().removeIf(
                entry -> entry.getValue().isEmpty()
        );
    }

    private void removeExpiredFromList(
            List<AnimalMemory> animalMemories
    ) {
        if (retentionMillis <= 0) {
            return;
        }

        animalMemories.removeIf(
                memory -> memory.isExpired(retentionMillis)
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

    /**
     * Сохраняет все воспоминания в memory.yml.
     */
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
                Map<String, Object> data = new HashMap<>();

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
