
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
import java.util.concurrent.ThreadLocalRandom;

public final class PersonalityManager {

    private final JavaPlugin plugin;

    private final NamespacedKey fearKey;
    private final NamespacedKey curiosityKey;
    private final NamespacedKey courageKey;
    private final NamespacedKey sociabilityKey;

    private final Set<EntityType> supportedAnimals = EnumSet.of(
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

    private boolean inheritanceEnabled;
    private int parentInfluence;
    private int randomVariation;

    public PersonalityManager(JavaPlugin plugin) {
        this.plugin = plugin;

        fearKey = new NamespacedKey(plugin, "personality_fear");
        curiosityKey = new NamespacedKey(plugin, "personality_curiosity");
        courageKey = new NamespacedKey(plugin, "personality_courage");
        sociabilityKey = new NamespacedKey(plugin, "personality_sociability");

        reload();
    }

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

        inheritanceEnabled = config.getBoolean(
                "personality.inheritance.enabled",
                true
        );

        parentInfluence = clamp(config.getInt(
                "personality.inheritance.parent-influence",
                70
        ));

        randomVariation = clamp(config.getInt(
                "personality.inheritance.random-variation",
                15
        ));
    }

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

    public boolean isInheritanceEnabled() {
        return inheritanceEnabled;
    }

    public int getParentInfluence() {
        return parentInfluence;
    }

    public int getRandomVariation() {
        return randomVariation;
    }

    public Personality getOrCreate(LivingEntity animal) {
        if (!isSupported(animal) || !enabled) {
            return null;
        }

        Personality existing = get(animal);

        if (existing != null) {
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

        logGeneration(animal, personality, "случайная генерация");

        return personality;
    }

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

        data.set(fearKey, PersistentDataType.INTEGER,
                personality.getFear());

        data.set(curiosityKey, PersistentDataType.INTEGER,
                personality.getCuriosity());

        data.set(courageKey, PersistentDataType.INTEGER,
                personality.getCourage());

        data.set(sociabilityKey, PersistentDataType.INTEGER,
                personality.getSociability());

        sessionPersonalities.remove(animalId);
    }

    /**
     * Создаёт случайную личность в настроенных диапазонах.
     */
    public Personality createRandomPersonality() {
        return new Personality(
                randomValue(fearMin, fearMax),
                randomValue(curiosityMin, curiosityMax),
                randomValue(courageMin, courageMax),
                randomValue(sociabilityMin, sociabilityMax)
        );
    }

    /**
     * Создаёт личность детёныша на основе характеристик родителей.
     *
     * parent-influence задаёт долю среднего значения родителей.
     * Остальная часть берётся из обычного диапазона генерации.
     * random-variation задаёт максимальное случайное отклонение
     * для каждой характеристики.
     *
     * Возвращает false, если наследование невозможно.
     */
    public boolean inheritFromParents(
            LivingEntity child,
            LivingEntity firstParent,
            LivingEntity secondParent
    ) {
        if (!enabled
                || !inheritanceEnabled
                || !isValidFamily(child, firstParent, secondParent)) {
            return false;
        }

        Personality first = getOrCreate(firstParent);
        Personality second = getOrCreate(secondParent);

        if (first == null || second == null) {
            return false;
        }

        Personality inherited = new Personality(
                inheritTrait(
                        first.getFear(),
                        second.getFear(),
                        fearMin,
                        fearMax
                ),
                inheritTrait(
                        first.getCuriosity(),
                        second.getCuriosity(),
                        curiosityMin,
                        curiosityMax
                ),
                inheritTrait(
                        first.getCourage(),
                        second.getCourage(),
                        courageMin,
                        courageMax
                ),
                inheritTrait(
                        first.getSociability(),
                        second.getSociability(),
                        sociabilityMin,
                        sociabilityMax
                )
        );

        save(child, inherited);

        logGeneration(child, inherited, "наследование от родителей");

        return true;
    }

    private boolean isValidFamily(
            LivingEntity child,
            LivingEntity firstParent,
            LivingEntity secondParent
    ) {
        if (!isSupported(child)
                || !isSupported(firstParent)
                || !isSupported(secondParent)) {
            return false;
        }

        if (child.getType() != firstParent.getType()
                || child.getType() != secondParent.getType()) {
            return false;
        }

        if (child.getUniqueId().equals(firstParent.getUniqueId())
                || child.getUniqueId().equals(secondParent.getUniqueId())
                || firstParent.getUniqueId().equals(secondParent.getUniqueId())) {
            return false;
        }

        if (!child.getWorld().equals(firstParent.getWorld())
                || !child.getWorld().equals(secondParent.getWorld())) {
            return false;
        }

        return firstParent.isValid()
                && secondParent.isValid()
                && !firstParent.isDead()
                && !secondParent.isDead();
    }

    private int inheritTrait(
            int firstParentValue,
            int secondParentValue,
            int min,
            int max
    ) {
        double parentAverage =
                (firstParentValue + secondParentValue) / 2.0;

        int randomBase = randomValue(min, max);

        double inheritedBase =
                parentAverage * (parentInfluence / 100.0)
                        + randomBase * ((100 - parentInfluence) / 100.0);

        int variation = randomVariation == 0
                ? 0
                : ThreadLocalRandom.current().nextInt(
                        -randomVariation,
                        randomVariation + 1
                );

        return clamp((int) Math.round(inheritedBase) + variation);
    }

    private int randomValue(int min, int max) {
        int safeMin = clamp(min);
        int safeMax = clamp(max);

        if (safeMin > safeMax) {
            int temporary = safeMin;
            safeMin = safeMax;
            safeMax = temporary;
        }

        return ThreadLocalRandom.current().nextInt(
                safeMin,
                safeMax + 1
        );
    }

    public void setPersonality(
            LivingEntity animal,
            Personality personality
    ) {
        save(animal, personality);
    }

    public void randomize(LivingEntity animal) {
        if (!isSupported(animal) || !enabled) {
            return;
        }

        save(animal, createRandomPersonality());
    }

    public void setTrait(
            LivingEntity animal,
            String trait,
            int value
    ) {
        if (!isSupported(animal)
                || !enabled
                || trait == null) {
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

    private void logGeneration(
            LivingEntity animal,
            Personality personality,
            String reason
    ) {
        if (!plugin.getConfig().getBoolean(
                "debug.log-personality-generation",
                false
        )) {
            return;
        }

        plugin.getLogger().info(
                "Создана личность для "
                        + animal.getType()
                        + " (" + animal.getUniqueId() + "), причина: "
                        + reason
                        + ". Характеристики: "
                        + personality
        );
    }

    public Set<EntityType> getSupportedAnimals() {
        return Set.copyOf(supportedAnimals);
    }

    public void clearSessionData() {
        sessionPersonalities.clear();
    }
}
