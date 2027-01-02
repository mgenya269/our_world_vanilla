
package org.ourworld.animalai.behavior;

import org.bukkit.entity.Ageable;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.OurWorldAnimalAI;
import org.ourworld.animalai.family.FamilyManager;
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

    private final FamilyManager familyManager;

    public FamilyBehavior(
            JavaPlugin plugin,
            PersonalityManager personalityManager,
            MemoryManager memoryManager
    ) {
        super(plugin, personalityManager, memoryManager);

        if (plugin instanceof OurWorldAnimalAI animalAI) {
            this.familyManager = animalAI.getFamilyManager();
        } else {
            this.familyManager = null;
        }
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
                || familyManager == null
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

        int nearbyRelatives = 0;
        int nearbyParents = 0;
        int nearbyChildren = 0;

        for (LivingEntity other : nearby) {
            if (!familyManager.areRelated(animal, other)) {
                continue;
            }

            nearbyRelatives++;

            if (isYoung(animal) && !isYoung(other)) {
                nearbyParents++;
            }

            if (!isYoung(animal) && isYoung(other)) {
                nearbyChildren++;
            }
        }

        if (nearbyParents > 0) {
            remember(
                    animal,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Рядом находятся взрослые родственники."
            );
        }

        if (nearbyChildren > 0) {
            remember(
                    animal,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Рядом находятся детёныши из семьи."
            );
        }

        if (nearbyRelatives > 0) {
            Personality personality = getPersonality(animal);

            if (personality != null
                    && personality.getSociability() >= 70) {
                remember(
                        animal,
                        AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                        "Животное взаимодействует с членами своей семьи."
                );
            }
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

    /**
     * Возвращает количество обнаруженных родственников
     * в радиусе наблюдения вместе с самим животным.
     */
    public int getNearbyFamilySize(LivingEntity animal) {
        if (!canProcess(animal)
                || !supports(animal)
                || familyManager == null) {
            return 0;
        }

        double radius = getConfiguredRadius();

        if (radius <= 0) {
            return 1;
        }

        List<LivingEntity> nearby = findNearbyAnimals(
                animal,
                radius,
                Set.of(animal.getType())
        );

        int relatives = 0;

        for (LivingEntity other : nearby) {
            if (familyManager.areRelated(animal, other)) {
                relatives++;
            }
        }

        return relatives + 1;
    }

    /**
     * Проверяет, есть ли рядом именно родственный детёныш.
     */
    public boolean hasNearbyYoung(LivingEntity animal) {
        if (!canProcess(animal)
                || !supports(animal)
                || familyManager == null) {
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
        ).stream().anyMatch(other ->
                isYoung(other)
                        && familyManager.areRelated(animal, other)
        );
    }

    public boolean hasNearbyParents(LivingEntity animal) {
        if (!canProcess(animal)
                || !supports(animal)
                || familyManager == null) {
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
        ).stream().anyMatch(other ->
                !isYoung(other)
                        && familyManager.areRelated(animal, other)
        );
    }

    public int getKnownFamilySize(LivingEntity animal) {
        if (!canProcess(animal)
                || !supports(animal)
                || familyManager == null) {
            return 0;
        }

        return familyManager.getFamilySize(animal);
    }
}
