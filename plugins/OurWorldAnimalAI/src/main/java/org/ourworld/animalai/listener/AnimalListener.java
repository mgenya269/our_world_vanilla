
package org.ourworld.animalai.listener;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.EntitiesLoadEvent;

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
            priority = EventPriority.NORMAL,
            ignoreCancelled = true
    )
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        registerAnimal(event.getEntity());
    }

    /**
     * Обрабатывает загрузку сущностей вместе с чанком.
     * Позволяет зарегистрировать животных,
     * существовавших до запуска плагина.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (entity instanceof LivingEntity animal) {
                registerAnimal(animal);
            }
        }
    }

    /**
     * Удаляет запись животного после смерти.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onAnimalDeath(EntityDeathEvent event) {
        LivingEntity animal = event.getEntity();

        if (!plugin.getPersonalityManager().isSupported(animal)) {
            return;
        }

        plugin.getDataStorage().remove(animal.getUniqueId());
    }

    /**
     * Регистрирует только поддерживаемые виды.
     * Создаёт индивидуальность, если она ещё отсутствует,
     * и обновляет учётную запись животного.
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
