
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
import org.ourworld.animalai.personality.PersonalityManager;

public final class AnimalListener implements Listener {

    private final OurWorldAnimalAI plugin;

    public AnimalListener(OurWorldAnimalAI plugin) {
        this.plugin = plugin;
    }

    /**
     * Регистрирует животных при появлении.
     * Ванильный спавн не изменяется.
     */
    @EventHandler(
            priority = EventPriority.NORMAL,
            ignoreCancelled = true
    )
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        registerAnimal(event.getEntity());
    }

    /**
     * Обрабатывает ванильное размножение.
     *
     * Сначала пробуем передать детёнышу характеристики родителей.
     * Если наследование недоступно или выключено, сохраняется
     * обычная случайная генерация личности.
     *
     * Само событие размножения не изменяется.
     */
    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onAnimalBreed(EntityBreedEvent event) {
        LivingEntity child = event.getEntity();
        LivingEntity mother = event.getMother();
        LivingEntity father = event.getFather();

        PersonalityManager personalityManager =
                plugin.getPersonalityManager();

        if (personalityManager == null
                || !personalityManager.isSupported(child)) {
            return;
        }

        boolean inherited = personalityManager.inheritFromParents(
                child,
                mother,
                father
        );

        if (!inherited) {
            personalityManager.getOrCreate(child);
        }

        if (plugin.getDataStorage() != null) {
            plugin.getDataStorage().track(child);
        }

        registerFamily(mother, father, child);
    }

    /**
     * Сохраняет родственные связи для видов,
     * поддерживаемых FamilyManager.
     */
    private void registerFamily(
            LivingEntity mother,
            LivingEntity father,
            LivingEntity child
    ) {
        FamilyManager familyManager =
                plugin.getFamilyManager();

        if (familyManager == null
                || !familyManager.isSupported(mother)
                || !familyManager.isSupported(father)
                || !familyManager.isSupported(child)) {
            return;
        }

        familyManager.registerFamily(
                mother,
                father,
                child
        );
    }

    /**
     * Регистрирует животных, загруженных вместе с чанком.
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
     * Удаляет временную запись и семейные связи умершего животного.
     */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onAnimalDeath(EntityDeathEvent event) {
        LivingEntity animal = event.getEntity();

        PersonalityManager personalityManager =
                plugin.getPersonalityManager();

        if (personalityManager == null
                || !personalityManager.isSupported(animal)) {
            return;
        }

        if (plugin.getDataStorage() != null) {
            plugin.getDataStorage().remove(
                    animal.getUniqueId()
            );
        }

        FamilyManager familyManager =
                plugin.getFamilyManager();

        if (familyManager != null) {
            familyManager.removeAnimal(
                    animal.getUniqueId()
            );
        }
    }

    /**
     * Регистрирует только виды из списка плагина.
     * Существующая личность не перезаписывается.
     */
    private void registerAnimal(LivingEntity animal) {
        if (animal == null
                || !animal.isValid()
                || animal.isDead()) {
            return;
        }

        PersonalityManager personalityManager =
                plugin.getPersonalityManager();

        if (personalityManager == null
                || !personalityManager.isSupported(animal)) {
            return;
        }

        personalityManager.getOrCreate(animal);

        if (plugin.getDataStorage() != null) {
            plugin.getDataStorage().track(animal);
        }
    }
}
