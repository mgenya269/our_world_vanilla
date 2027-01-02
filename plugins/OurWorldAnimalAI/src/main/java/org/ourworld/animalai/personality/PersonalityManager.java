
package org.ourworld.animalai.personality;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumSet;
import java.util.Set;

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

        fearMin = getMin(config, "fear");
        fearMax = getMax(config, "fear");

        curiosityMin = getMin(config, "curiosity");
        curiosityMax = getMax(config, "curiosity");

        courageMin = getMin(config, "courage");
        courageMax = getMax(config, "courage");

        sociabilityMin = getMin(config, "sociability");
        sociabilityMax = getMax(config, "sociability");
    }

    private int getMin(
            FileConfiguration config,
            String trait
    ) {
        return clamp(config.getInt(
                "personality.traits." + trait + ".min",
                15
        ));
    }

    private int getMax(
            FileConfiguration config,
            String trait
    ) {
        return clamp(config.getInt(
                "personality.traits." + trait + ".max",
                85
        ));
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

    public Personality getOrCreate(LivingEntity animal) {
        if (!isSupported(animal)) {
            return null;
        }

        if (!enabled) {
            return null;
        }

        Personality existing = get(animal);

        if (existing != null) {
            return existing;
        }

        Personality personality = createRandomPersonality();

        save(animal, personality);

        return personality;
    }

    public Personality get(LivingEntity animal) {
        if (!isSupported(animal)) {
            return null;
        }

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
    }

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
            int temp = safeMin;
            safeMin = safeMax;
            safeMax = temp;
        }

        return java.util.concurrent.ThreadLocalRandom
                .current()
                .nextInt(safeMin, safeMax + 1);
    }

    public void setPersonality(
            LivingEntity animal,
            Personality personality
    ) {
        save(animal, personality);
    }

    public void randomize(LivingEntity animal) {
        if (!isSupported(animal)) {
            return;
        }

        save(animal, createRandomPersonality());
    }

    public void setTrait(
            LivingEntity animal,
            String trait,
            int value
    ) {
        Personality personality = getOrCreate(animal);

        if (personality == null) {
            return;
        }

        personality.setTrait(trait, value);

        save(animal, personality);
    }

    public Set<EntityType> getSupportedAnimals() {
        return Set.copyOf(supportedAnimals);
    }
}
