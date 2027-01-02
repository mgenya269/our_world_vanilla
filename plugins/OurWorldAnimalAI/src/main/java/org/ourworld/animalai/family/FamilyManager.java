
package org.ourworld.animalai.family;

import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Turtle;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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

    private static final double TURTLE_HATCH_SEARCH_RADIUS = 3.0;

    private final JavaPlugin plugin;
    private final File familyFile;

    // Родитель -> детёныши.
    private final Map<UUID, Set<UUID>> children = new HashMap<>();

    // Детёныш -> родители.
    private final Map<UUID, Set<UUID>> parents = new HashMap<>();

    // Самка черепахи -> отец будущего потомства.
    private final Map<UUID, UUID> pendingTurtleFertilizations =
            new HashMap<>();

    // Место кладки черепашьих яиц -> родители и количество яиц.
    private final Map<String, TurtleEggRecord> pendingTurtleEggs =
            new HashMap<>();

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

    /**
     * Регистрирует одного родителя и детёныша.
     */
    public boolean registerParentChild(
            LivingEntity parent,
            LivingEntity child
    ) {
        if (!isValidParentChild(parent, child)) {
            return false;
        }

        boolean changed = addParentChild(
                parent.getUniqueId(),
                child.getUniqueId()
        );

        if (changed) {
            save();
        }

        return changed;
    }

    /**
     * Регистрирует обоих родителей обычного детёныша.
     */
    public boolean registerFamily(
            LivingEntity firstParent,
            LivingEntity secondParent,
            LivingEntity child
    ) {
        if (!isValidParentChild(firstParent, child)
                || !isValidParentChild(secondParent, child)) {
            return false;
        }

        UUID firstId = firstParent.getUniqueId();
        UUID secondId = secondParent.getUniqueId();
        UUID childId = child.getUniqueId();

        if (firstId.equals(secondId)) {
            return false;
        }

        return registerFamilyIds(firstId, secondId, childId);
    }

    /**
     * Регистрирует родственные связи по UUID.
     * Используется также для черепашьих детёнышей,
     * родители которых могут находиться в другом чанке
     * или уже умереть.
     */
    private boolean registerFamilyIds(
            UUID firstParentId,
            UUID secondParentId,
            UUID childId
    ) {
        if (firstParentId == null
                || secondParentId == null
                || childId == null
                || firstParentId.equals(secondParentId)
                || firstParentId.equals(childId)
                || secondParentId.equals(childId)) {
            return false;
        }

        Set<UUID> existingParents = parents.get(childId);

        if (existingParents != null
                && !existingParents.isEmpty()) {
            return false;
        }

        boolean firstAdded = addParentChild(
                firstParentId,
                childId
        );

        if (!firstAdded) {
            return false;
        }

        boolean secondAdded = addParentChild(
                secondParentId,
                childId
        );

        if (!secondAdded) {
            removeParentChild(firstParentId, childId);
            return false;
        }

        save();
        return true;
    }

    private boolean addParentChild(
            UUID parentId,
            UUID childId
    ) {
        if (parentId == null
                || childId == null
                || parentId.equals(childId)) {
            return false;
        }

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

    /**
     * Запоминает родителей черепахи после успешного оплодотворения.
     * Сам детёныш в этот момент ещё не существует.
     */
    public boolean recordTurtleFertilization(
            LivingEntity mother,
            LivingEntity father
    ) {
        if (!(mother instanceof Turtle)
                || !(father instanceof Turtle)
                || mother.getUniqueId().equals(father.getUniqueId())
                || !mother.getWorld().equals(father.getWorld())) {
            return false;
        }

        if (!(mother instanceof Ageable motherAgeable)
                || !(father instanceof Ageable fatherAgeable)
                || !motherAgeable.isAdult()
                || !fatherAgeable.isAdult()) {
            return false;
        }

        pendingTurtleFertilizations.put(
                mother.getUniqueId(),
                father.getUniqueId()
        );

        save();
        return true;
    }

    /**
     * Связывает будущую кладку с родителями.
     * Вызывается, когда черепаха фактически откладывает яйца.
     */
    public boolean recordTurtleEggs(
            Turtle mother,
            Location eggLocation,
            int eggCount
    ) {
        if (mother == null
                || eggLocation == null
                || eggLocation.getWorld() == null
                || eggCount <= 0
                || !mother.getWorld().equals(eggLocation.getWorld())) {
            return false;
        }

        UUID motherId = mother.getUniqueId();

        UUID fatherId = pendingTurtleFertilizations.remove(motherId);

        if (fatherId == null
                || fatherId.equals(motherId)) {
            save();
            return false;
        }

        String key = createEggKey(
                eggLocation.getWorld().getUID(),
                eggLocation.getBlockX(),
                eggLocation.getBlockY(),
                eggLocation.getBlockZ()
        );

        TurtleEggRecord record = new TurtleEggRecord(
                eggLocation.getWorld().getUID(),
                eggLocation.getBlockX(),
                eggLocation.getBlockY(),
                eggLocation.getBlockZ(),
                motherId,
                fatherId,
                eggCount
        );

        pendingTurtleEggs.put(key, record);

        save();
        return true;
    }

    /**
     * Ищет кладку рядом с появившимся черепашьим детёнышем,
     * регистрирует его родителей и уменьшает число оставшихся яиц.
     */
    public boolean registerTurtleHatch(LivingEntity child) {
        if (child == null
                || child.getType() != EntityType.TURTLE
                || !(child instanceof Ageable ageable)
                || ageable.isAdult()
                || child.getWorld() == null) {
            return false;
        }

        Location childLocation = child.getLocation();
        UUID worldId = child.getWorld().getUID();

        String nearestKey = null;
        TurtleEggRecord nearestRecord = null;
        double nearestDistance = TURTLE_HATCH_SEARCH_RADIUS
                * TURTLE_HATCH_SEARCH_RADIUS;

        for (Map.Entry<String, TurtleEggRecord> entry :
                pendingTurtleEggs.entrySet()) {

            TurtleEggRecord record = entry.getValue();

            if (!record.worldId.equals(worldId)
                    || record.remainingEggs <= 0) {
                continue;
            }

            double centerX = record.x + 0.5;
            double centerY = record.y + 0.5;
            double centerZ = record.z + 0.5;

            double dx = childLocation.getX() - centerX;
            double dy = childLocation.getY() - centerY;
            double dz = childLocation.getZ() - centerZ;

            double distance = dx * dx + dy * dy + dz * dz;

            if (distance <= nearestDistance) {
                nearestDistance = distance;
                nearestKey = entry.getKey();
                nearestRecord = record;
            }
        }

        if (nearestKey == null || nearestRecord == null) {
            return false;
        }

        boolean registered = registerFamilyIds(
                nearestRecord.motherId,
                nearestRecord.fatherId,
                child.getUniqueId()
        );

        if (!registered) {
            return false;
        }

        nearestRecord.remainingEggs--;

        if (nearestRecord.remainingEggs <= 0) {
            pendingTurtleEggs.remove(nearestKey);
        }

        save();
        return true;
    }

    private String createEggKey(
            UUID worldId,
            int x,
            int y,
            int z
    ) {
        return worldId + "_" + x + "_" + y + "_" + z;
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

        List<UUID> sorted = new ArrayList<>(result);
        sorted.sort(Comparator.comparing(UUID::toString));

        return Collections.unmodifiableList(sorted);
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

        List<UUID> sorted = new ArrayList<>(result);
        sorted.sort(Comparator.comparing(UUID::toString));

        return Collections.unmodifiableList(sorted);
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

        return areRelated(
                first.getUniqueId(),
                second.getUniqueId()
        );
    }

    public boolean areRelated(
            UUID firstId,
            UUID secondId
    ) {
        if (firstId == null || secondId == null) {
            return false;
        }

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

    /**
     * Смерть животного не удаляет его из родословной.
     * Родители и дети остаются известными семье.
     */
    public void removeAnimal(UUID animalId) {
        // Родственные связи намеренно сохраняются.
        // Удаление сущности из мира не должно стирать родословную.
    }

    /**
     * Загружает родословные и незавершённые черепашьи кладки.
     */
    private void load() {
        parents.clear();
        children.clear();
        pendingTurtleFertilizations.clear();
        pendingTurtleEggs.clear();

        if (!familyFile.exists()) {
            return;
        }

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(familyFile);

        loadFamilies(config);
        loadPendingFertilizations(config);
        loadPendingTurtleEggs(config);

        plugin.getLogger().info(
                "Загружены семейные связи: "
                        + getTrackedAnimalCount()
        );
    }

    private void loadFamilies(YamlConfiguration config) {
        ConfigurationSection section =
                config.getConfigurationSection("families");

        if (section == null) {
            return;
        }

        for (String childText : section.getKeys(false)) {
            UUID childId = parseUuid(childText);

            if (childId == null) {
                continue;
            }

            List<String> parentList =
                    config.getStringList("families." + childText);

            Set<UUID> loadedParents = new HashSet<>();

            for (String parentText : parentList) {
                UUID parentId = parseUuid(parentText);

                if (parentId != null
                        && !parentId.equals(childId)
                        && loadedParents.size() < 2) {
                    loadedParents.add(parentId);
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
    }

    private void loadPendingFertilizations(
            YamlConfiguration config
    ) {
        ConfigurationSection section =
                config.getConfigurationSection("turtle-fertilizations");

        if (section == null) {
            return;
        }

        for (String motherText : section.getKeys(false)) {
            UUID motherId = parseUuid(motherText);
            UUID fatherId = parseUuid(
                    config.getString(
                            "turtle-fertilizations." + motherText
                    )
            );

            if (motherId != null
                    && fatherId != null
                    && !motherId.equals(fatherId)) {
                pendingTurtleFertilizations.put(
                        motherId,
                        fatherId
                );
            }
        }
    }

    private void loadPendingTurtleEggs(
            YamlConfiguration config
    ) {
        ConfigurationSection section =
                config.getConfigurationSection("turtle-eggs");

        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            String path = "turtle-eggs." + key;

            UUID worldId = parseUuid(
                    config.getString(path + ".world")
            );

            UUID motherId = parseUuid(
                    config.getString(path + ".mother")
            );

            UUID fatherId = parseUuid(
                    config.getString(path + ".father")
            );

            int x = config.getInt(path + ".x");
            int y = config.getInt(path + ".y");
            int z = config.getInt(path + ".z");
            int remaining = config.getInt(path + ".remaining");

            if (worldId == null
                    || motherId == null
                    || fatherId == null
                    || motherId.equals(fatherId)
                    || remaining <= 0) {
                continue;
            }

            pendingTurtleEggs.put(
                    key,
                    new TurtleEggRecord(
                            worldId,
                            x,
                            y,
                            z,
                            motherId,
                            fatherId,
                            remaining
                    )
            );
        }
    }

    private UUID parseUuid(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning(
                    "Некорректный UUID в families.yml: " + value
            );
            return null;
        }
    }

    /**
     * Сохраняет родословную и ожидающие вылупления.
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

        for (Map.Entry<UUID, UUID> entry :
                pendingTurtleFertilizations.entrySet()) {

            config.set(
                    "turtle-fertilizations." + entry.getKey(),
                    entry.getValue().toString()
            );
        }

        for (Map.Entry<String, TurtleEggRecord> entry :
                pendingTurtleEggs.entrySet()) {

            String path = "turtle-eggs." + entry.getKey();
            TurtleEggRecord record = entry.getValue();

            config.set(path + ".world", record.worldId.toString());
            config.set(path + ".x", record.x);
            config.set(path + ".y", record.y);
            config.set(path + ".z", record.z);
            config.set(path + ".mother", record.motherId.toString());
            config.set(path + ".father", record.fatherId.toString());
            config.set(path + ".remaining", record.remainingEggs);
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
        pendingTurtleFertilizations.clear();
        pendingTurtleEggs.clear();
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

    public int getPendingTurtleEggCount() {
        return pendingTurtleEggs.values()
                .stream()
                .mapToInt(record -> record.remainingEggs)
                .sum();
    }

    public JavaPlugin getPlugin() {
        return plugin;
    }

    private static final class TurtleEggRecord {

        private final UUID worldId;
        private final int x;
        private final int y;
        private final int z;

        private final UUID motherId;
        private final UUID fatherId;

        private int remainingEggs;

        private TurtleEggRecord(
                UUID worldId,
                int x,
                int y,
                int z,
                UUID motherId,
                UUID fatherId,
                int remainingEggs
        ) {
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.motherId = motherId;
            this.fatherId = fatherId;
            this.remainingEggs = remainingEggs;
        }
    }
}
