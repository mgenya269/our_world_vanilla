
package org.ourworld.animalai.behavior;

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
                || herdManager == null
                || !supports(animal)
                || !plugin.getConfig().getBoolean(
                        "herds.enabled",
                        true
                )) {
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
            updateMember(animal, herd, member);
        }
    }

    /**
     * Ищет ближайшее стадо того же вида.
     * Если рядом есть два неорганизованных животных,
     * создаёт для них новое стадо.
     */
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
            if (other.getType() != animal.getType()) {
                continue;
            }

            if (!isClose(animal, other, radius)) {
                continue;
            }

            Herd otherHerd = herdManager.getHerd(other);

            if (otherHerd == null
                    || otherHerd.getSize()
                    >= herdManager.getMaximumSize()) {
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

        LivingEntity ungrouped = null;

        for (LivingEntity other : nearby) {
            if (other.getType() != animal.getType()
                    || !isClose(animal, other, radius)
                    || herdManager.isInHerd(other)) {
                continue;
            }

            ungrouped = other;
            break;
        }

        if (ungrouped != null) {
            Herd newHerd = herdManager.createHerd(ungrouped);

            if (newHerd != null) {
                herdManager.addMember(newHerd, animal);
            }
        }
    }

    /**
     * Вожак принимает в стадо ближайших животных
     * того же вида, если есть свободные места.
     */
    private void updateLeader(
            LivingEntity leader,
            Herd herd
    ) {
        if (herd == null
                || !herdManager.isSupported(leader)) {
            return;
        }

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

            if (animal.getType() != leader.getType()
                    || herdManager.isInHerd(animal)
                    || !isClose(leader, animal, radius)) {
                continue;
            }

            herdManager.addMember(herd, animal);
        }
    }

    /**
     * Проверяет положение участника относительно вожака.
     */
    private void updateMember(
            LivingEntity animal,
            Herd herd,
            HerdMember member
    ) {
        if (herd == null || member == null) {
            return;
        }

        if (!herd.isInSameWorld(animal.getWorld().getUID())) {
            herdManager.removeMember(animal);
            return;
        }

        LivingEntity leader = animal.getWorld().getEntity(
                herd.getLeaderId()
        ) instanceof LivingEntity entity
                ? entity
                : null;

        if (leader == null
                || !leader.isValid()
                || leader.isDead()
                || leader.getType() != animal.getType()) {
            herdManager.removeMember(animal);
            return;
        }

        double distance = distanceSquared(animal, leader);

        double separationLimit = herdManager.getHerdRadius();

        member.setSeparated(
                distance > separationLimit * separationLimit
        );

        // Пока не вмешиваемся в навигацию животного:
        // ванильное движение и следование за едой сохраняются.
    }
}
