
package org.ourworld.animalai.listener;

import com.destroystokyo.paper.event.entity.TurtleLayEggEvent;
import io.papermc.paper.event.entity.EntityFertilizeEggEvent;

import org.bukkit.entity.Ageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Turtle;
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
     * Регистрирует появившихся животных.
     * Для черепашьих детёнышей дополнительно ищет
     * сохранённую кладку и устанавливает родственные связи.
     */
    @EventHandler(
            priority = EventPriority.NORMAL,
            ignoreCancelled = true
    )
    public void onCreatureSpawn(CreatureSpawnEvent event) {
        LivingEntity animal = event.getEntity();

        registerAnimal(animal);

        if (animal.getType().name().equals("TURTLE")
                && animal instanceof Ageable ageable
                && !ageable.isAdult()) {

            FamilyManager familyManager =
                    plugin.getFamilyManager();

            if (familyManager != null) {
                familyManager.registerTurtleHatch(animal);
            }
        }
    }

    /**
     * Обычное размножение: детёныш создаётся сразу.
     * Передаёт ему характеристики родителей и сохраняет родословную.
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
     * Черепахи сначала проходят стадию оплодотворения.
     * В этот момент детёныш ещё не создан.
     */
    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onTurtleFertilize(EntityFertilizeEggEvent event) {
        if (!(event.getMother() instanceof Turtle)
                || !(event.getFather() instanceof Turtle)) {
            return;
        }

        FamilyManager familyManager =
                plugin.getFamilyManager();

        if (familyManager == null) {
            return;
        }

        familyManager.recordTurtleFertilization(
                event.getMother(),
                event.getFather()
        );
    }

    /**
     * Когда черепаха откладывает яйца, связывает место кладки
     * с UUID обоих родителей и количеством яиц.
     */
    @EventHandler(
            priority = EventPriority.MONITOR,
            ignoreCancelled = true
    )
    public void onTurtleLayEggs(TurtleLayEggEvent event) {
        FamilyManager familyManager =
                plugin.getFamilyManager();

        if (familyManager == null) {
            return;
        }

        familyManager.recordTurtleEggs(
                event.getEntity(),
                event.getLocation(),
                event.getEggCount()
        );
    }

    /**
     * Сохраняет родственные связи для лис и панд,
     * а также для любых поддерживаемых видов,
     * которые используют обычное событие размножения.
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
     * Удаляет запись животного из активного хранилища.
     * Семейная история сохраняется даже после смерти.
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
     * Регистрирует только разрешённые виды животных.
     * Уже сохранённая личность не перезаписывается.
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
