
package org.ourworld.animalai.behavior;

import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Bee;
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
        return animal != null
                && COLONY_ANIMALS.contains(animal.getType());
    }

    @Override
    public void update(LivingEntity animal) {
        if (!canProcess(animal)) {
            return;
        }

        if (!plugin.getConfig().getBoolean(
                "colonies.enabled",
                true
        )) {
            return;
        }

        if (!(animal instanceof Bee bee)) {
            return;
        }

        Personality personality = getPersonality(animal);

        if (personality == null) {
            return;
        }

        double radius = plugin.getConfig().getDouble(
                "colonies.radius",
                12.0
        );

        List<LivingEntity> nearby = findNearbyAnimals(
                bee,
                radius,
                COLONY_ANIMALS
        );

        if (!nearby.isEmpty()
                && personality.getSociability() >= 65) {
            remember(
                    bee,
                    AnimalMemory.MemoryType.ANIMAL_INTERACTION,
                    "Пчела находится рядом с другими пчёлами своей колонии."
            );
        }

        rememberHiveLocation(bee);
    }

    private void rememberHiveLocation(Bee bee) {
        Location hiveLocation = bee.getHive();

        if (hiveLocation == null || hiveLocation.getWorld() == null) {
            return;
        }

        remember(
                bee,
                AnimalMemory.MemoryType.SAFE_LOCATION,
                "Известное место улья."
        );
    }

    public int getNearbyColonySize(LivingEntity animal) {
        if (!canProcess(animal)) {
            return 0;
        }

        List<LivingEntity> nearby = findNearbyAnimals(
                animal,
                plugin.getConfig().getDouble(
                        "colonies.radius",
                        12.0
                ),
                COLONY_ANIMALS
        );

        return nearby.size() + 1;
    }
}
