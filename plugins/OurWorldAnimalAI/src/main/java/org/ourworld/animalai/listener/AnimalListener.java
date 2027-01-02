
package org.ourworld.animalai.listener;

import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.OurWorldAnimalAI;

public final class AnimalListener implements Listener {

    private final OurWorldAnimalAI plugin;

    public AnimalListener(OurWorldAnimalAI plugin) {
        this.plugin = plugin;
    }

    /**
     * Обрабатывает появление животных:
     * естественный спавн, размножение и другие причины.
     */
    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        registerAnimal(event.getEntity());
    }

    /**
     * Обрабатывает загрузку сущностей вместе с чанком.
     * Это необходимо для животных, которые появились до запуска плагина.
     */
    @EventHandler(
            priority = EventPriority.MONITOR
    )
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (org.bukkit.entity.Entity entity : event.getEntities()) {
            if (entity instanceof LivingEntity animal) {
                registerAnimal(animal);
            }
        }
    }

    /**
     * Удаляет запись животного после его смерти.
     */
    @EventHandler(
            priority = EventPriority.MONITOR
    )
    public void onAnimalDeath(EntityDeathEvent event) {
        LivingEntity animal = event.getEntity();

        if (!plugin.getPersonalityManager().isSupported(animal)) {
            return;
        }

        plugin.getDataStorage().remove(animal.getUniqueId());
    }

    /**
     * Регистрирует поддерживаемое животное
     * и создаёт ему личность, если её ещё нет.
     */
    private void registerAnimal(LivingEntity animal) {
        if (animal == null || !animal.isValid() || animal.isDead()) {
            return;
        }

        if (!plugin.getPersonalityManager().isSupported(animal)) {
            return;
        }

        plugin.getPersonalityManager().getOrCreate(animal);
        plugin.getDataStorage().track(animal);
    }
}
