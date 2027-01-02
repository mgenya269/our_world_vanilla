
package org.ourworld.animalai.behavior;

import org.bukkit.entity.Ageable;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.memory.AnimalMemory;
import org.ourworld.animalai.memory.MemoryManager;
import org.ourworld.animalai.personality.Personality;
import org.ourworld.animalai.personality.PersonalityManager;

import java.util.List;
import java.util.Set;

public final class FamilyBehavior extends AnimalBehavior {

    private static final Set<EntityType> FAMILY_ANIMALS = Set.of(
            EntityType.FOX,
            EntityType.PANDA,
            EntityType.TURTLE
    );

    public FamilyBehavior(
            JavaPlugin plugin,
            PersonalityManager personalityManager,
            MemoryManager memoryManager
    ) {
        super(plugin, personalityManager, memoryManager);
    }

    @Override
    public boolean supports(LivingEntity animal) {
        return animal != null
                && FAMILY_ANIMALS.contains(animal.getType());
    }

    @Override
    public void update(LivingEntity animal) {
        if (!canProcess(animal)
                || !supports(animal)
                || !plugin.getConfig().getBoolean(
                        "families.enabled",
                        true
                )) {
            return;
        }

        double radius = getConfiguredRadius();

        if (radius <= 0) {
            return;
        }

        List<LivingEntity> nearby = findNearbyAnimals(
                animal,
                radius,
                Set.of(animal.getType())
        );

        if (nearby.isEmpty()) {
            return;
        }

        boolean youngAnimal = isYoung(animal);

        int adults = 0;
        int young = 0;

        for (LivingEntity other : nearby) {
            if (other.getType() != animal.getType()
                    || !isClose(animal, other, radius)) {
                continue;
            }

            if (isYoung(other)) {
                young++;
            } else {
                adults++;
            }
        }

        if (youngAnimal && adults > 0) {
            remember(
                    animal,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Детёныш находится рядом со взрослыми животными своего вида."
            );
        }

        if (!youngAnimal && young > 0) {
            remember(
                    animal,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Взрослое животное находится рядом с детёнышами своего вида."
            );
        }

        Personality personality = getPersonality(animal);

        if (personality != null
                && personality.getSociability() >= 70
                && adults + young >= 2) {
            remember(
                    animal,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Животное находится рядом с несколькими сородичами."
            );
        }
    }

    private double getConfiguredRadius() {
        double radius = plugin.getConfig().getDouble(
                "families.radius",
                12.0
        );

        if (!Double.isFinite(radius)) {
            return 12.0;
        }

        return Math.max(0.0, Math.min(radius, 64.0));
    }

    private boolean isYoung(LivingEntity animal) {
        return animal instanceof Ageable ageable
                && !ageable.isAdult();
    }

    public int getNearbyFamilySize(LivingEntity animal) {
        if (!canProcess(animal) || !supports(animal)) {
            return 0;
        }

        double radius = getConfiguredRadius();

        if (radius <= 0) {
            return 1;
        }

        return findNearbyAnimals(
                animal,
                radius,
                Set.of(animal.getType())
        ).size() + 1;
    }

    public boolean hasNearbyYoung(LivingEntity animal) {
        if (!canProcess(animal) || !supports(animal)) {
            return false;
        }

        double radius = getConfiguredRadius();

        if (radius <= 0) {
            return false;
        }

        return findNearbyAnimals(
                animal,
                radius,
                Set.of(animal.getType())
        ).stream().anyMatch(this::isYoung);
    }
}
