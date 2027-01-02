
package org.ourworld.animalai.personality;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PersonalityManager {

    private final JavaPlugin plugin;

    private final NamespacedKey fearKey;
    private final NamespacedKey curiosityKey;
    private final NamespacedKey courageKey;
    private final NamespacedKey sociabilityKey;

    private final Set<EntityType> supportedAnimals =
            EnumSet.of(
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

    /*
     * Используется, когда persistent: false.
     * Такие характеристики существуют только до перезапуска сервера.
     */
    private final Map<UUID, Personality> sessionPersonalities =
            new HashMap<>();

    private int fearMin;
    private int fearMax;

    private int curiosityMin;
    private int curiosityMax;

    private int courageMin;
    private int courageMax;

    private int sociabilityMin;
    private int sociabilityMax;

    private boolean enabled;
    private boolean persistent;

    public PersonalityManager(JavaPlugin plugin) {
        this.plugin = plugin;

        fearKey = new NamespacedKey(
                plugin,
                "personality_fear"
        );

        curiosityKey = new NamespacedKey(
                plugin,
                "personality_curiosity"
        );

        courageKey = new NamespacedKey(
                plugin,
                "personality_courage"
        );

        sociabilityKey = new NamespacedKey(
                plugin,
                "personality_sociability"
        );

        reload();
    }

    /**
     * Перечитывает настройки характеристик.
     */
    public void reload() {
        FileConfiguration config = plugin.getConfig();

        enabled = config.getBoolean(
                "personality.enabled",
                true
        );

        persistent = config.getBoolean(
                "personality.persistent",
                true
        );

        int[] fearRange = getRange(config, "fear");
        fearMin = fearRange[0];
        fearMax = fearRange[1];

        int[] curiosityRange = getRange(config, "curiosity");
        curiosityMin = curiosityRange[0];
        curiosityMax = curiosityRange[1];

        int[] courageRange = getRange(config, "courage");
        courageMin = courageRange[0];
        courageMax = courageRange[1];

        int[] sociabilityRange = getRange(config, "sociability");
        sociabilityMin = sociabilityRange[0];
        sociabilityMax = sociabilityRange[1];
    }

    /**
     * Загружает и нормализует диапазон одной характеристики.
     */
    private int[] getRange(
            FileConfiguration config,
            String trait
    ) {
        int min = clamp(config.getInt(
                "personality.traits." + trait + ".min",
                15
        ));

        int max = clamp(config.getInt(
                "personality.traits." + trait + ".max",
                85
        ));

        if (min > max) {
            int temporary = min;
            min = max;
            max = temporary;

            plugin.getLogger().warning(
                    "Некорректный диапазон personality.traits."
                            + trait
                            + ".min/max. Значения поменяны местами."
            );
        }

        return new int[]{min, max};
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    /**
     * Проверяет, входит ли животное в список поддерживаемых видов.
     */
    public boolean isSupported(LivingEntity animal) {
        return animal != null
                && supportedAnimals.contains(animal.getType());
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isPersistent() {
        return persistent;
    }

    /**
     * Возвращает существующую личность или создаёт новую.
     */
    public Personality getOrCreate(LivingEntity animal) {
        if (!isSupported(animal) || !enabled) {
            return null;
        }

        Personality existing = get(animal);

        if (existing != null) {
            /*
             * Если личность была создана в текущей сессии,
             * а сохранение теперь включено, записываем её в PDC.
             */
            if (persistent
                    && sessionPersonalities.containsKey(
                            animal.getUniqueId()
                    )) {
                save(animal, existing);
            }

            return existing;
        }

        Personality personality = createRandomPersonality();

        save(animal, personality);

        if (plugin.getConfig().getBoolean(
                "debug.log-personality-generation",
                false
        )) {
            plugin.getLogger().info(
                    "Создана личность для "
                            + animal.getType()
                            + " (" + animal.getUniqueId() + "): "
                            + personality
            );
        }

        return personality;
    }

    /**
     * Получает личность из PDC или временного хранилища.
     */
    public Personality get(LivingEntity animal) {
        if (!isSupported(animal)) {
            return null;
        }

        UUID animalId = animal.getUniqueId();

        if (persistent) {
            Personality stored = readFromPersistentData(animal);

            if (stored != null) {
                return stored;
            }
        }

        Personality session = sessionPersonalities.get(animalId);

        return session == null ? null : session.copy();
    }

    private Personality readFromPersistentData(
            LivingEntity animal
    ) {
        PersistentDataContainer data =
                animal.getPersistentDataContainer();

        Integer fear = data.get(
                fearKey,
                PersistentDataType.INTEGER
        );

        Integer curiosity = data.get(
                curiosityKey,
                PersistentDataType.INTEGER
        );

        Integer courage = data.get(
                courageKey,
                PersistentDataType.INTEGER
        );

        Integer sociability = data.get(
                sociabilityKey,
                PersistentDataType.INTEGER
        );

        /*
         * Если отсутствует хотя бы одна характеристика,
         * считаем набор неполным и создаём новую личность.
         */
        if (fear == null
                || curiosity == null
                || courage == null
                || sociability == null) {
            return null;
        }

        return new Personality(
                fear,
                curiosity,
                courage,
                sociability
        );
    }

    /**
     * Сохраняет личность в зависимости от настройки persistent.
     */
    public void save(
            LivingEntity animal,
            Personality personality
    ) {
        if (!isSupported(animal) || personality == null) {
            return;
        }

        UUID animalId = animal.getUniqueId();

        if (!persistent) {
            sessionPersonalities.put(
                    animalId,
                    personality.copy()
            );
            return;
        }

        PersistentDataContainer data =
                animal.getPersistentDataContainer();

        data.set(
                fearKey,
                PersistentDataType.INTEGER,
                personality.getFear()
        );

        data.set(
                curiosityKey,
                PersistentDataType.INTEGER,
                personality.getCuriosity()
        );

        data.set(
                courageKey,
                PersistentDataType.INTEGER,
                personality.getCourage()
        );

        data.set(
                sociabilityKey,
                PersistentDataType.INTEGER,
                personality.getSociability()
        );

        sessionPersonalities.remove(animalId);
    }

    /**
     * Создаёт новую случайную личность.
     */
    public Personality createRandomPersonality() {
        return new Personality(
                randomValue(fearMin, fearMax),
                randomValue(curiosityMin, curiosityMax),
                randomValue(courageMin, courageMax),
                randomValue(sociabilityMin, sociabilityMax)
        );
    }

    private int randomValue(int min, int max) {
        int safeMin = clamp(min);
        int safeMax = clamp(max);

        if (safeMin > safeMax) {
            int temporary = safeMin;
            safeMin = safeMax;
            safeMax = temporary;
        }

        return java.util.concurrent.ThreadLocalRandom
                .current()
                .nextInt(safeMin, safeMax + 1);
    }

    /**
     * Устанавливает переданную личность животному.
     */
    public void setPersonality(
            LivingEntity animal,
            Personality personality
    ) {
        save(animal, personality);
    }

    /**
     * Генерирует новую личность для животного.
     */
    public void randomize(LivingEntity animal) {
        if (!isSupported(animal) || !enabled) {
            return;
        }

        save(animal, createRandomPersonality());
    }

    /**
     * Изменяет одну характеристику.
     */
    public void setTrait(
            LivingEntity animal,
            String trait,
            int value
    ) {
        if (!isSupported(animal) || !enabled || trait == null) {
            return;
        }

        Personality personality = getOrCreate(animal);

        if (personality == null) {
            return;
        }

        personality.setTrait(
                trait.toLowerCase(Locale.ROOT),
                value
        );

        save(animal, personality);
    }

    /**
     * Возвращает неизменяемую копию списка поддерживаемых видов.
     */
    public Set<EntityType> getSupportedAnimals() {
        return Set.copyOf(supportedAnimals);
    }

    /**
     * Очищает временные данные.
     */
    public void clearSessionData() {
        sessionPersonalities.clear();
    }
}
