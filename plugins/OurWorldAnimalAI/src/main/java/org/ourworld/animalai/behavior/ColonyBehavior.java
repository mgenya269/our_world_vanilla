
package org.ourworld.animalai.behavior;

import org.bukkit.Location;
import org.bukkit.entity.Bee;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.memory.AnimalMemory;
import org.ourworld.animalai.memory.MemoryManager;
import org.ourworld.animalai.personality.Personality;
import org.ourworld.animalai.personality.PersonalityManager;

import java.util.List;
import java.util.Set;

public final class ColonyBehavior extends AnimalBehavior {

    private static final Set<EntityType> COLONY_ANIMALS = Set.of(
            EntityType.BEE
    );

    public ColonyBehavior(
            JavaPlugin plugin,
            PersonalityManager personalityManager,
            MemoryManager memoryManager
    ) {
        super(plugin, personalityManager, memoryManager);
    }

    @Override
    public boolean supports(LivingEntity animal) {
        return animal instanceof Bee;
    }

    @Override
    public void update(LivingEntity animal) {
        if (!canProcess(animal)
                || !supports(animal)
                || !plugin.getConfig().getBoolean(
                        "colonies.enabled",
                        true
                )) {
            return;
        }

        Bee bee = (Bee) animal;

        double radius = getConfiguredRadius();

        if (radius <= 0) {
            return;
        }

        List<LivingEntity> nearby = findNearbyAnimals(
                bee,
                radius,
                COLONY_ANIMALS
        );

        Personality personality = getPersonality(bee);

        double sociability = personality == null
                ? 0.5
                : personality.getSociability() / 100.0;

        if (!nearby.isEmpty() && sociability >= 0.65) {
            remember(
                    bee,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Пчела находится рядом с другими пчёлами."
            );
        }

        rememberHiveLocation(bee);
    }

    private double getConfiguredRadius() {
        double radius = plugin.getConfig().getDouble(
                "colonies.radius",
                12.0
        );

        if (!Double.isFinite(radius)) {
            return 12.0;
        }

        return Math.max(0.0, Math.min(radius, 64.0));
    }

    /**
     * Запоминает координаты известного улья.
     * Не объявляет улей безопасным местом:
     * возле него могут находиться угрозы.
     */
    private void rememberHiveLocation(Bee bee) {
        Location hiveLocation = bee.getHive();

        if (hiveLocation == null
                || hiveLocation.getWorld() == null) {
            return;
        }

        remember(
                bee,
                AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                "Пчеле известны координаты её улья."
        );
    }

    /**
     * Возвращает число пчёл поблизости,
     * включая саму проверяемую пчелу.
     */
    public int getNearbyColonySize(LivingEntity animal) {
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
                COLONY_ANIMALS
        );

        return nearby.size() + 1;
    }
}
