
package org.ourworld.animalai.behavior;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.personality.Personality;
import org.ourworld.animalai.personality.PersonalityManager;
import org.ourworld.animalai.memory.MemoryManager;
import org.ourworld.animalai.memory.AnimalMemory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public abstract class AnimalBehavior {

    protected final JavaPlugin plugin;
    protected final PersonalityManager personalityManager;
    protected final MemoryManager memoryManager;

    protected AnimalBehavior(
            JavaPlugin plugin,
            PersonalityManager personalityManager,
            MemoryManager memoryManager
    ) {
        this.plugin = plugin;
        this.personalityManager = personalityManager;
        this.memoryManager = memoryManager;
    }

    public abstract boolean supports(LivingEntity animal);

    public abstract void update(LivingEntity animal);

    protected Personality getPersonality(LivingEntity animal) {
        return personalityManager.getOrCreate(animal);
    }

    protected List<LivingEntity> findNearbyAnimals(
            LivingEntity animal,
            double radius,
            Set<EntityType> allowedTypes
    ) {
        if (animal == null || !animal.isValid()) {
            return Collections.emptyList();
        }

        if (allowedTypes == null || allowedTypes.isEmpty()) {
            return Collections.emptyList();
        }

        List<LivingEntity> result = new ArrayList<>();

        for (Entity entity : animal.getNearbyEntities(
                radius,
                radius,
                radius
        )) {
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }

            if (!allowedTypes.contains(living.getType())) {
                continue;
            }

            if (living.isDead() || !living.isValid()) {
                continue;
            }

            result.add(living);
        }

        return result;
    }

    protected boolean isSameWorld(
            LivingEntity first,
            LivingEntity second
    ) {
        return first != null
                && second != null
                && first.getWorld().equals(second.getWorld());
    }

    protected double distanceSquared(
            LivingEntity first,
            LivingEntity second
    ) {
        if (!isSameWorld(first, second)) {
            return Double.MAX_VALUE;
        }

        return first.getLocation().distanceSquared(
                second.getLocation()
        );
    }

    protected boolean isClose(
            LivingEntity first,
            LivingEntity second,
            double radius
    ) {
        return distanceSquared(first, second)
                <= radius * radius;
    }

    protected Location getLocation(LivingEntity animal) {
        return animal == null
                ? null
                : animal.getLocation();
    }

    protected void remember(
            LivingEntity animal,
            AnimalMemory.MemoryType type,
            String description
    ) {
        if (memoryManager == null) {
            return;
        }

        memoryManager.remember(
                animal,
                type,
                animal.getLocation(),
                description
        );
    }

    protected boolean hasMemory(
            LivingEntity animal,
            AnimalMemory.MemoryType type
    ) {
        return memoryManager != null
                && !memoryManager.getMemories(animal, type).isEmpty();
    }

    protected double getFearFactor(LivingEntity animal) {
        Personality personality = getPersonality(animal);

        return personality == null
                ? 0.5
                : personality.getFear() / 100.0;
    }

    protected double getCuriosityFactor(LivingEntity animal) {
        Personality personality = getPersonality(animal);

        return personality == null
                ? 0.5
                : personality.getCuriosity() / 100.0;
    }

    protected double getCourageFactor(LivingEntity animal) {
        Personality personality = getPersonality(animal);

        return personality == null
                ? 0.5
                : personality.getCourage() / 100.0;
    }

    protected double getSociabilityFactor(LivingEntity animal) {
        Personality personality = getPersonality(animal);

        return personality == null
                ? 0.5
                : personality.getSociability() / 100.0;
    }

    protected boolean canProcess(LivingEntity animal) {
        return animal != null
                && animal.isValid()
                && !animal.isDead()
                && plugin.isEnabled();
    }
}
