
package org.ourworld.animalai.family;

import org.bukkit.entity.Animals;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class FamilyManager {

    private final JavaPlugin plugin;

    // Родитель -> список детёнышей
    private final Map<UUID, Set<UUID>> children = new HashMap<>();

    // Детёныш -> список родителей
    private final Map<UUID, Set<UUID>> parents = new HashMap<>();

    private final Set<EntityType> supportedAnimals = Set.of(
            EntityType.FOX,
            EntityType.PANDA,
            EntityType.TURTLE
    );

    public FamilyManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isSupported(LivingEntity animal) {
        return animal != null
                && supportedAnimals.contains(animal.getType());
    }

    public boolean registerParentChild(
            LivingEntity parent,
            LivingEntity child
    ) {
        if (!isSupported(parent) || !isSupported(child)) {
            return false;
        }

        if (parent.getType() != child.getType()) {
            return false;
        }

        if (parent.getUniqueId().equals(child.getUniqueId())) {
            return false;
        }

        if (child instanceof Animals animals && !animals.isAdult()) {
            // Связь создаётся только для детёнышей.
        } else {
            return false;
        }

        UUID parentId = parent.getUniqueId();
        UUID childId = child.getUniqueId();

        Set<UUID> childParents = parents.computeIfAbsent(
                childId,
                ignored -> new HashSet<>()
        );

        if (childParents.contains(parentId)) {
            return false;
        }

        // Не допускаем более двух зарегистрированных родителей.
        if (childParents.size() >= 2) {
            return false;
        }

        childParents.add(parentId);

        children.computeIfAbsent(
                parentId,
                ignored -> new HashSet<>()
        ).add(childId);

        return true;
    }

    public boolean registerFamily(
            LivingEntity firstParent,
            LivingEntity secondParent,
            LivingEntity child
    ) {
        if (!isSupported(firstParent)
                || !isSupported(secondParent)
                || !isSupported(child)) {
            return false;
        }

        if (firstParent.getType() != secondParent.getType()
                || firstParent.getType() != child.getType()) {
            return false;
        }

        if (firstParent.getUniqueId().equals(
                secondParent.getUniqueId()
        )) {
            return false;
        }

        if (child instanceof Animals animals && !animals.isAdult()) {
            // Продолжаем регистрацию.
        } else {
            return false;
        }

        UUID childId = child.getUniqueId();

        Set<UUID> childParents = parents.get(childId);

        if (childParents != null && !childParents.isEmpty()) {
            return false;
        }

        boolean firstAdded = registerParentChild(
                firstParent,
                child
        );

        boolean secondAdded = registerParentChild(
                secondParent,
                child
        );

        if (!firstAdded || !secondAdded) {
            if (firstAdded) {
                removeParentChild(
                        firstParent.getUniqueId(),
                        childId
                );
            }

            if (secondAdded) {
                removeParentChild(
                        secondParent.getUniqueId(),
                        childId
                );
            }

            return false;
        }

        return true;
    }

    private void removeParentChild(
            UUID parentId,
            UUID childId
    ) {
        Set<UUID> parentChildren = children.get(parentId);

        if (parentChildren != null) {
            parentChildren.remove(childId);

            if (parentChildren.isEmpty()) {
                children.remove(parentId);
            }
        }

        Set<UUID> childParents = parents.get(childId);

        if (childParents != null) {
            childParents.remove(parentId);

            if (childParents.isEmpty()) {
                parents.remove(childId);
            }
        }
    }

    public List<UUID> getParents(LivingEntity child) {
        if (child == null) {
            return Collections.emptyList();
        }

        return getParents(child.getUniqueId());
    }

    public List<UUID> getParents(UUID childId) {
        Set<UUID> result = parents.get(childId);

        if (result == null) {
            return Collections.emptyList();
        }

        return Collections.unmodifiableList(
                new ArrayList<>(result)
        );
    }

    public List<UUID> getChildren(LivingEntity parent) {
        if (parent == null) {
            return Collections.emptyList();
        }

        return getChildren(parent.getUniqueId());
    }

    public List<UUID> getChildren(UUID parentId) {
        Set<UUID> result = children.get(parentId);

        if (result == null) {
            return Collections.emptyList();
        }

        return Collections.unmodifiableList(
                new ArrayList<>(result)
        );
    }

    public boolean hasParents(LivingEntity animal) {
        return animal != null
                && parents.containsKey(animal.getUniqueId());
    }

    public boolean hasChildren(LivingEntity animal) {
        return animal != null
                && children.containsKey(animal.getUniqueId());
    }

    public boolean areRelated(
            LivingEntity first,
            LivingEntity second
    ) {
        if (first == null || second == null) {
            return false;
        }

        UUID firstId = first.getUniqueId();
        UUID secondId = second.getUniqueId();

        if (firstId.equals(secondId)) {
            return true;
        }

        Set<UUID> firstParents = parents.get(firstId);

        if (firstParents != null
                && firstParents.contains(secondId)) {
            return true;
        }

        Set<UUID> secondParents = parents.get(secondId);

        if (secondParents != null
                && secondParents.contains(firstId)) {
            return true;
        }

        Set<UUID> firstChildren = children.get(firstId);

        if (firstChildren != null
                && firstChildren.contains(secondId)) {
            return true;
        }

        Set<UUID> secondChildren = children.get(secondId);

        return secondChildren != null
                && secondChildren.contains(firstId);
    }

    public int getFamilySize(LivingEntity animal) {
        if (animal == null) {
            return 0;
        }

        UUID id = animal.getUniqueId();

        Set<UUID> family = new HashSet<>();

        Set<UUID> animalParents = parents.get(id);

        if (animalParents != null) {
            family.addAll(animalParents);
        }

        Set<UUID> animalChildren = children.get(id);

        if (animalChildren != null) {
            family.addAll(animalChildren);
        }

        return family.size() + 1;
    }

    public void removeAnimal(UUID animalId) {
        if (animalId == null) {
            return;
        }

        Set<UUID> animalParents = parents.remove(animalId);

        if (animalParents != null) {
            for (UUID parentId : animalParents) {
                Set<UUID> parentChildren = children.get(parentId);

                if (parentChildren != null) {
                    parentChildren.remove(animalId);

                    if (parentChildren.isEmpty()) {
                        children.remove(parentId);
                    }
                }
            }
        }

        Set<UUID> animalChildren = children.remove(animalId);

        if (animalChildren != null) {
            for (UUID childId : animalChildren) {
                Set<UUID> childParents = parents.get(childId);

                if (childParents != null) {
                    childParents.remove(animalId);

                    if (childParents.isEmpty()) {
                        parents.remove(childId);
                    }
                }
            }
        }
    }

    public void clear() {
        parents.clear();
        children.clear();
    }

    public int getTrackedAnimalCount() {
        Set<UUID> tracked = new HashSet<>();

        tracked.addAll(parents.keySet());
        tracked.addAll(children.keySet());

        for (Set<UUID> ids : parents.values()) {
            tracked.addAll(ids);
        }

        for (Set<UUID> ids : children.values()) {
            tracked.addAll(ids);
        }

        return tracked.size();
    }
}
