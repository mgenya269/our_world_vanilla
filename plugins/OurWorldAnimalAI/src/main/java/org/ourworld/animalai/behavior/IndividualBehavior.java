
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

public final class IndividualBehavior extends AnimalBehavior {

    private static final Set<EntityType> INDIVIDUAL_ANIMALS = Set.of(
            EntityType.CAT,
            EntityType.OCELOT,
            EntityType.BAT
    );

    public IndividualBehavior(
            JavaPlugin plugin,
            PersonalityManager personalityManager,
            MemoryManager memoryManager
    ) {
        super(plugin, personalityManager, memoryManager);
    }

    @Override
    public boolean supports(LivingEntity animal) {
        return animal != null
                && INDIVIDUAL_ANIMALS.contains(animal.getType());
    }

    @Override
    public void update(LivingEntity animal) {
        if (!canProcess(animal)
                || !supports(animal)
                || !plugin.getConfig().getBoolean(
                        "individuals.enabled",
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
                INDIVIDUAL_ANIMALS
        );

        Personality personality = getPersonality(animal);

        if (personality == null) {
            return;
        }

        updateIndividualPreferences(
                animal,
                personality,
                nearby,
                radius
        );
    }

    private double getConfiguredRadius() {
        double radius = plugin.getConfig().getDouble(
                "individuals.radius",
                10.0
        );

        if (!Double.isFinite(radius)) {
            return 10.0;
        }

        return Math.max(0.0, Math.min(radius, 64.0));
    }

    private void updateIndividualPreferences(
            LivingEntity animal,
            Personality personality,
            List<LivingEntity> nearby,
            double radius
    ) {
        int fear = personality.getFear();
        int curiosity = personality.getCuriosity();

        if (fear >= 75 && !nearby.isEmpty()) {
            remember(
                    animal,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Животное осторожно относится к присутствию сородичей."
            );
        }

        if (curiosity >= 75 && !nearby.isEmpty()) {
            remember(
                    animal,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Животное проявляет интерес к другим животным."
            );
        }

        // Не записываем случайное положение животного
        // как место отдыха. Для этого нужна отдельная
        // проверка реального состояния отдыха.
    }

    public boolean isIndependent(LivingEntity animal) {
        return supports(animal)
                && canProcess(animal);
    }
}
