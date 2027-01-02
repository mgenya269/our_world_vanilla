
package org.ourworld.animalai.listener;

import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.EntitiesLoadEvent;

import org.ourworld.animalai.OurWorldAnimalAI;
import org.ourworld.animalai.family.FamilyManager;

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
     * Регистрирует настоящих родителей детёныша.
     * Используется ванильное событие размножения.
     * Само размножение плагин не изменяет.
     */
    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onAnimalBreed(EntityBreedEvent event) {
        FamilyManager familyManager =
                plugin.getFamilyManager();

        if (familyManager == null) {
            return;
        }

        LivingEntity child = event.getEntity();
        LivingEntity mother = event.getMother();
        LivingEntity father = event.getFather();

        if (!familyManager.isSupported(child)
                || !familyManager.isSupported(mother)
                || !familyManager.isSupported(father)) {
            return;
        }

        familyManager.registerFamily(
                mother,
                father,
                child
        );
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
     * Удаляет данные умершего животного.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onAnimalDeath(EntityDeathEvent event) {
        LivingEntity animal = event.getEntity();

        if (plugin.getPersonalityManager() == null
                || !plugin.getPersonalityManager().isSupported(animal)) {
            return;
        }

        plugin.getDataStorage().remove(
                animal.getUniqueId()
        );

        FamilyManager familyManager =
                plugin.getFamilyManager();

        if (familyManager != null) {
            familyManager.removeAnimal(
                    animal.getUniqueId()
            );
        }
    }

    /**
     * Регистрирует только поддерживаемые виды.
     * Создаёт индивидуальность, если она ещё отсутствует,
     * и обновляет учётную запись животного.
     */
    private void registerAnimal(LivingEntity animal) {
        if (animal == null
                || !animal.isValid()
                || animal.isDead()) {
            return;
        }

        if (plugin.getPersonalityManager() == null
                || !plugin.getPersonalityManager().isSupported(animal)) {
            return;
        }

        plugin.getPersonalityManager().getOrCreate(animal);
        plugin.getDataStorage().track(animal);
    }
}
