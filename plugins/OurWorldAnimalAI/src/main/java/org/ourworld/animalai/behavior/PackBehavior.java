
package org.ourworld.animalai.behavior;

import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.memory.MemoryManager;
import org.ourworld.animalai.personality.Personality;
import org.ourworld.animalai.personality.PersonalityManager;

import java.util.ArrayList;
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
        if (!canProcess(animal)) {
            return;
        }

        if (!plugin.getConfig().getBoolean(
                "packs.enabled",
                true
        )) {
            return;
        }

        Personality personality = getPersonality(animal);

        if (personality == null) {
            return;
        }

        double radius = plugin.getConfig().getDouble(
                "packs.radius",
                14.0
        );

        List<LivingEntity> nearby = findNearbyAnimals(
                animal,
                radius,
                Set.of(animal.getType())
        );

        if (nearby.isEmpty()) {
            return;
        }

        updateSocialBehavior(animal, nearby, personality);
    }

    private void updateSocialBehavior(
            LivingEntity animal,
            List<LivingEntity> nearby,
            Personality personality
    ) {
        double sociability = personality.getSociability() / 100.0;
        double curiosity = personality.getCuriosity() / 100.0;

        int preferredGroupSize = Math.max(
                2,
                Math.min(
                        nearby.size() + 1,
                        2 + (int) Math.round(sociability * 6)
                )
        );

        List<LivingEntity> nearbyGroup = new ArrayList<>();

        nearbyGroup.add(animal);

        for (LivingEntity other : nearby) {
            if (nearbyGroup.size() >= preferredGroupSize) {
                break;
            }

            nearbyGroup.add(other);
        }

        // Не заставляем животных двигаться принудительно.
        // Пока фиксируем социальное состояние через память.
        if (nearbyGroup.size() >= 3 && sociability >= 0.65) {
            remember(
                    animal,
                    org.ourworld.animalai.memory.AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Животное находится рядом с группой сородичей."
            );
        }

        // Любопытство учитывается как склонность
        // исследовать присутствие других животных.
        if (curiosity >= 0.85 && nearbyGroup.size() >= 2) {
            // Реакцию движения добавим отдельным этапом.
        }
    }

    public int getNearbyPackSize(LivingEntity animal) {
        if (!canProcess(animal)) {
            return 0;
        }

        List<LivingEntity> nearby = findNearbyAnimals(
                animal,
                plugin.getConfig().getDouble(
                        "packs.radius",
                        14.0
                ),
                Set.of(animal.getType())
        );

        return nearby.size() + 1;
    }
}
