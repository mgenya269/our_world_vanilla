
package org.ourworld.animalai.family;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public final class FamilyManager {

    private static final Set<EntityType> SUPPORTED_ANIMALS = Set.of(
            EntityType.FOX,
            EntityType.PANDA,
            EntityType.TURTLE
    );

    private final JavaPlugin plugin;
    private final File familyFile;

    // Родитель -> детёныши.
    private final Map<UUID, Set<UUID>> children = new HashMap<>();

    // Детёныш -> родители.
    private final Map<UUID, Set<UUID>> parents = new HashMap<>();

    public FamilyManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.familyFile = new File(
                plugin.getDataFolder(),
                "families.yml"
        );

        load();
    }

    public boolean isSupported(LivingEntity animal) {
        return animal != null
                && SUPPORTED_ANIMALS.contains(animal.getType());
    }

    public boolean registerParentChild(
            LivingEntity parent,
            LivingEntity child
    ) {
        if (!isValidParentChild(parent, child)) {
            return false;
        }

        UUID parentId = parent.getUniqueId();
        UUID childId = child.getUniqueId();

        Set<UUID> childParents = parents.computeIfAbsent(
                childId,
                ignored -> new HashSet<>()
        );

        if (childParents.contains(parentId)
                || childParents.size() >= 2) {
            return false;
        }

        childParents.add(parentId);

        children.computeIfAbsent(
                parentId,
                ignored -> new HashSet<>()
        ).add(childId);

        save();
        return true;
    }

    public boolean registerFamily(
            LivingEntity firstParent,
            LivingEntity secondParent,
            LivingEntity child
    ) {
        if (!isValidParentChild(firstParent, child)
                || !isValidParentChild(secondParent, child)) {
            return false;
        }

        if (firstParent.getUniqueId().equals(
                secondParent.getUniqueId()
        )) {
            return false;
        }

        UUID childId = child.getUniqueId();

        Set<UUID> existingParents = parents.get(childId);

        if (existingParents != null && !existingParents.isEmpty()) {
            return false;
        }

        boolean firstAdded = addParentChild(
                firstParent.getUniqueId(),
                childId
        );

        if (!firstAdded) {
            return false;
        }

        boolean secondAdded = addParentChild(
                secondParent.getUniqueId(),
                childId
        );

        if (!secondAdded) {
            removeParentChild(
                    firstParent.getUniqueId(),
                    childId
            );
            return false;
        }

        save();
        return true;
    }

    private boolean addParentChild(
            UUID parentId,
            UUID childId
    ) {
        Set<UUID> childParents = parents.computeIfAbsent(
                childId,
                ignored -> new HashSet<>()
        );

        if (childParents.contains(parentId)
                || childParents.size() >= 2) {
            return false;
        }

        childParents.add(parentId);

        children.computeIfAbsent(
                parentId,
                ignored -> new HashSet<>()
        ).add(childId);

        return true;
    }

    private boolean isValidParentChild(
            LivingEntity parent,
            LivingEntity child
    ) {
        if (!isSupported(parent)
                || !isSupported(child)) {
            return false;
        }

        if (parent.getType() != child.getType()) {
            return false;
        }

        if (parent.getUniqueId().equals(child.getUniqueId())) {
            return false;
        }

        if (!parent.getWorld().equals(child.getWorld())) {
            return false;
        }

        if (!(parent instanceof Ageable parentAgeable)
                || !(child instanceof Ageable childAgeable)) {
            return false;
        }

        return parentAgeable.isAdult()
                && !childAgeable.isAdult();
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
        return child == null
                ? Collections.emptyList()
                : getParents(child.getUniqueId());
    }

    public List<UUID> getParents(UUID childId) {
        if (childId == null) {
            return Collections.emptyList();
        }

        Set<UUID> result = parents.get(childId);

        if (result == null) {
            return Collections.emptyList();
        }

        return Collections.unmodifiableList(
                new ArrayList<>(result)
        );
    }

    public List<UUID> getChildren(LivingEntity parent) {
        return parent == null
                ? Collections.emptyList()
                : getChildren(parent.getUniqueId());
    }

    public List<UUID> getChildren(UUID parentId) {
        if (parentId == null) {
            return Collections.emptyList();
        }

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

        boolean changed = false;

        Set<UUID> animalParents = parents.remove(animalId);

        if (animalParents != null) {
            for (UUID parentId : animalParents) {
                removeChildReference(parentId, animalId);
            }
            changed = true;
        }

        Set<UUID> animalChildren = children.remove(animalId);

        if (animalChildren != null) {
            for (UUID childId : animalChildren) {
                removeParentReference(childId, animalId);
            }
            changed = true;
        }

        if (changed) {
            save();
        }
    }

    private void removeChildReference(
            UUID parentId,
            UUID childId
    ) {
        Set<UUID> parentChildren = children.get(parentId);

        if (parentChildren == null) {
            return;
        }

        parentChildren.remove(childId);

        if (parentChildren.isEmpty()) {
            children.remove(parentId);
        }
    }

    private void removeParentReference(
            UUID childId,
            UUID parentId
    ) {
        Set<UUID> childParents = parents.get(childId);

        if (childParents == null) {
            return;
        }

        childParents.remove(parentId);

        if (childParents.isEmpty()) {
            parents.remove(childId);
        }
    }

    /**
     * Загружает родственные связи из families.yml.
     */
    private void load() {
        parents.clear();
        children.clear();

        if (!familyFile.exists()) {
            return;
        }

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(familyFile);

        if (!config.isConfigurationSection("families")) {
            return;
        }

        for (String childText :
                config.getConfigurationSection("families").getKeys(false)) {

            UUID childId;

            try {
                childId = UUID.fromString(childText);
            } catch (IllegalArgumentException exception) {
                plugin.getLogger().warning(
                        "Некорректный UUID детёныша в families.yml: "
                                + childText
                );
                continue;
            }

            List<String> parentList = config.getStringList(
                    "families." + childText
            );

            Set<UUID> loadedParents = new HashSet<>();

            for (String parentText : parentList) {
                try {
                    UUID parentId = UUID.fromString(parentText);

                    if (!parentId.equals(childId)
                            && loadedParents.size() < 2) {
                        loadedParents.add(parentId);
                    }
                } catch (IllegalArgumentException exception) {
                    plugin.getLogger().warning(
                            "Некорректный UUID родителя в families.yml: "
                                    + parentText
                    );
                }
            }

            if (loadedParents.isEmpty()) {
                continue;
            }

            parents.put(childId, loadedParents);

            for (UUID parentId : loadedParents) {
                children.computeIfAbsent(
                        parentId,
                        ignored -> new HashSet<>()
                ).add(childId);
            }
        }

        plugin.getLogger().info(
                "Загружены семейные связи: "
                        + getTrackedAnimalCount()
        );
    }

    /**
     * Сохраняет родословную в families.yml.
     */
    public void save() {
        YamlConfiguration config = new YamlConfiguration();

        for (Map.Entry<UUID, Set<UUID>> entry :
                parents.entrySet()) {

            List<String> parentIds = entry.getValue()
                    .stream()
                    .map(UUID::toString)
                    .sorted()
                    .toList();

            config.set(
                    "families." + entry.getKey(),
                    parentIds
            );
        }

        try {
            if (!plugin.getDataFolder().exists()
                    && !plugin.getDataFolder().mkdirs()) {
                throw new IOException(
                        "Не удалось создать папку плагина."
                );
            }

            config.save(familyFile);

        } catch (IOException exception) {
            plugin.getLogger().log(
                    Level.SEVERE,
                    "Не удалось сохранить семейные связи.",
                    exception
            );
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

    public JavaPlugin getPlugin() {
        return plugin;
    }
}
