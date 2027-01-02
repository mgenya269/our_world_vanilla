
package org.ourworld.animalai.behavior;

import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import org.ourworld.animalai.herd.Herd;
import org.ourworld.animalai.herd.HerdManager;
import org.ourworld.animalai.herd.HerdMember;
import org.ourworld.animalai.memory.MemoryManager;
import org.ourworld.animalai.personality.PersonalityManager;

import java.util.List;
import java.util.Set;

public final class HerdBehavior extends AnimalBehavior {

    private static final Set<EntityType> HERD_ANIMALS = Set.of(
            EntityType.COW,
            EntityType.SHEEP,
            EntityType.PIG,
            EntityType.HORSE
    );

    private final HerdManager herdManager;

    public HerdBehavior(
            JavaPlugin plugin,
            PersonalityManager personalityManager,
            MemoryManager memoryManager,
            HerdManager herdManager
    ) {
        super(plugin, personalityManager, memoryManager);
        this.herdManager = herdManager;
    }

    @Override
    public boolean supports(LivingEntity animal) {
        return animal != null
                && HERD_ANIMALS.contains(animal.getType());
    }

    @Override
    public void update(LivingEntity animal) {
        if (!canProcess(animal)
                || !plugin.getConfig().getBoolean(
                        "herds.enabled",
                        true
                )) {
            return;
        }

        if (!personalityManager.isEnabled()) {
            return;
        }

        Herd herd = herdManager.getHerd(animal);

        if (herd == null) {
            tryToJoinOrCreateHerd(animal);
            return;
        }

        HerdMember member = herdManager.getMember(animal);

        if (member == null) {
            herdManager.removeMember(animal);
            return;
        }

        member.updateLastSeen();

        if (member.isLeader()) {
            updateLeader(animal, herd);
        } else {
            updateMember(animal, herd);
        }
    }

    private void tryToJoinOrCreateHerd(LivingEntity animal) {
        double radius = herdManager.getHerdRadius();

        List<LivingEntity> nearby = findNearbyAnimals(
                animal,
                radius,
                Set.of(animal.getType())
        );

        LivingEntity bestCandidate = null;
        double bestDistance = Double.MAX_VALUE;

        for (LivingEntity other : nearby) {
            Herd otherHerd = herdManager.getHerd(other);

            if (otherHerd == null) {
                continue;
            }

            if (otherHerd.getSize() >= herdManager.getMaximumSize()) {
                continue;
            }

            double distance = distanceSquared(animal, other);

            if (distance < bestDistance) {
                bestDistance = distance;
                bestCandidate = other;
            }
        }

        if (bestCandidate != null) {
            herdManager.addMember(bestCandidate, animal);
            return;
        }

        // Не создаём одиночное стадо без необходимости.
        // Создание произойдёт при обнаружении подходящего соседа.
        if (nearby.isEmpty()) {
            return;
        }

        LivingEntity ungrouped = nearby.stream()
                .filter(other -> !herdManager.isInHerd(other))
                .findFirst()
                .orElse(null);

        if (ungrouped != null) {
            Herd newHerd = herdManager.createHerd(ungrouped);

            if (newHerd != null) {
                herdManager.addMember(newHerd, animal);
            }
        }
    }

    private void updateLeader(
            LivingEntity leader,
            Herd herd
    ) {
        double radius = herdManager.getHerdRadius();

        List<LivingEntity> nearby = findNearbyAnimals(
                leader,
                radius,
                Set.of(leader.getType())
        );

        for (LivingEntity animal : nearby) {
            if (herd.getSize() >= herdManager.getMaximumSize()) {
                break;
            }

            if (!herdManager.isInHerd(animal)) {
                herdManager.addMember(herd, animal);
            }
        }

        // Вожак пока не получает принудительный маршрут.
        // Ванильное движение остаётся нетронутым.
    }

    private void updateMember(
            LivingEntity animal,
            Herd herd
    ) {
        Entity leaderEntity = animal.getWorld().getEntity(
                herd.getLeaderId()
        );

        if (!(leaderEntity instanceof LivingEntity leader)
                || !leader.isValid()
                || leader.isDead()) {
            herdManager.removeMember(animal);
            return;
        }

        if (!isSameWorld(animal, leader)) {
            herdManager.removeMember(animal);
            return;
        }

        double distance = distanceSquared(animal, leader);

        double separationLimit =
                herdManager.getHerdRadius()
                        * herdManager.getHerdRadius();

        HerdMember member = herdManager.getMember(animal);

        if (member != null) {
            member.setSeparated(distance > separationLimit);
        }

        // Движение за вожаком добавим отдельным безопасным
        // механизмом, чтобы не конфликтовать с ванильным ИИ.
    }
}
