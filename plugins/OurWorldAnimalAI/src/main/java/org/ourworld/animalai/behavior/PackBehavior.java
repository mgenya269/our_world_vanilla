
package org.ourworld.animalai.behavior;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.memory.AnimalMemory;
import org.ourworld.animalai.memory.MemoryManager;
import org.ourworld.animalai.personality.Personality;
import org.ourworld.animalai.personality.PersonalityManager;

import java.util.List;
import java.util.Set;

public final class PackBehavior extends AnimalBehavior {

    private static final Set<EntityType> PACK_ANIMALS = Set.of(
            EntityType.WOLF,
            EntityType.CHICKEN,
            EntityType.COD,
            EntityType.SALMON,
            EntityType.TROPICAL_FISH,
            EntityType.PUFFERFISH
    );

    public PackBehavior(
            JavaPlugin plugin,
            PersonalityManager personalityManager,
            MemoryManager memoryManager
    ) {
        super(plugin, personalityManager, memoryManager);
    }

    @Override
    public boolean supports(LivingEntity animal) {
        return animal != null
                && PACK_ANIMALS.contains(animal.getType());
    }

    @Override
    public void update(LivingEntity animal) {
        if (!canProcess(animal)
                || !supports(animal)
                || !plugin.getConfig().getBoolean(
                        "packs.enabled",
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

        Personality personality = getPersonality(animal);

        double sociability = personality == null
                ? 0.5
                : personality.getSociability() / 100.0;

        double curiosity = personality == null
                ? 0.5
                : personality.getCuriosity() / 100.0;

        updateSocialBehavior(
                animal,
                nearby,
                sociability,
                curiosity
        );
    }

    /**
     * Получает безопасный радиус поиска из конфигурации.
     */
    private double getConfiguredRadius() {
        double radius = plugin.getConfig().getDouble(
                "packs.radius",
                14.0
        );

        if (!Double.isFinite(radius)) {
            return 14.0;
        }

        return Math.max(0.0, Math.min(radius, 64.0));
    }

    /**
     * Обрабатывает социальное взаимодействие животных.
     */
    private void updateSocialBehavior(
            LivingEntity animal,
            List<LivingEntity> nearby,
            double sociability,
            double curiosity
    ) {
        int preferredGroupSize = Math.max(
                2,
                Math.min(
                        nearby.size() + 1,
                        2 + (int) Math.round(sociability * 6)
                )
        );

        int groupSize = 1;

        for (LivingEntity other : nearby) {
            if (groupSize >= preferredGroupSize) {
                break;
            }

            if (other.getType() != animal.getType()
                    || !isClose(
                            animal,
                            other,
                            getConfiguredRadius()
                    )) {
                continue;
            }

            groupSize++;
        }

        if (groupSize >= 3 && sociability >= 0.65) {
            remember(
                    animal,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Животное находится рядом с группой сородичей."
            );
        }

        if (curiosity >= 0.85 && groupSize >= 2) {
            // Реакция на любопытство будет добавлена
            // отдельной системой поведения.
        }
    }

    /**
     * Возвращает количество животных того же вида
     * в пределах настроенного радиуса, включая самого себя.
     */
    public int getNearbyPackSize(LivingEntity animal) {
        if (!canProcess(animal) || !supports(animal)) {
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

        return nearby.size() + 1;
    }
}
