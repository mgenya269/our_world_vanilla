
package org.ourworld.animalai.herd;

import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class HerdManager {

    private final JavaPlugin plugin;

    private final Map<UUID, Herd> herds = new LinkedHashMap<>();
    private final Map<UUID, HerdMember> members = new HashMap<>();

    private final Set<EntityType> supportedAnimals = Set.of(
            EntityType.COW,
            EntityType.SHEEP,
            EntityType.PIG,
            EntityType.HORSE
    );

    private int minimumSize;
    private int maximumSize;
    private double herdRadius;

    public HerdManager(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        minimumSize = Math.max(
                1,
                plugin.getConfig().getInt(
                        "herds.min-size",
                        2
                )
        );

        maximumSize = Math.max(
                minimumSize,
                plugin.getConfig().getInt(
                        "herds.max-size",
                        12
                )
        );

        herdRadius = Math.max(
                1.0,
                plugin.getConfig().getDouble(
                        "herds.radius",
                        16.0
                )
        );
    }

    public boolean isSupported(LivingEntity animal) {
        return animal != null
                && supportedAnimals.contains(animal.getType());
    }

    public Herd createHerd(LivingEntity firstAnimal) {
        if (!isSupported(firstAnimal)) {
            return null;
        }

        UUID animalId = firstAnimal.getUniqueId();

        if (members.containsKey(animalId)) {
            return getHerd(firstAnimal);
        }

        Herd herd = new Herd(
                firstAnimal.getWorld().getUID()
        );

        herd.addMember(animalId);

        herds.put(herd.getId(), herd);

        HerdMember member = new HerdMember(
                animalId,
                herd.getId(),
                HerdMember.Role.LEADER
        );

        members.put(animalId, member);

        return herd;
    }

    public boolean addMember(
            Herd herd,
            LivingEntity animal
    ) {
        if (herd == null || !isSupported(animal)) {
            return false;
        }

        if (!herds.containsKey(herd.getId())) {
            return false;
        }

        if (!herd.isInSameWorld(
                animal.getWorld().getUID()
        )) {
            return false;
        }

        UUID animalId = animal.getUniqueId();

        if (members.containsKey(animalId)) {
            return false;
        }

        if (herd.getSize() >= maximumSize) {
            return false;
        }

        if (!herd.addMember(animalId)) {
            return false;
        }

        HerdMember.Role role = herd.isLeader(animalId)
                ? HerdMember.Role.LEADER
                : HerdMember.Role.MEMBER;

        members.put(
                animalId,
                new HerdMember(animalId, herd.getId(), role)
        );

        return true;
    }

    public boolean addMember(
            LivingEntity existingMember,
            LivingEntity newAnimal
    ) {
        Herd herd = getHerd(existingMember);

        if (herd == null) {
            herd = createHerd(existingMember);
        }

        return addMember(herd, newAnimal);
    }

    public boolean removeMember(LivingEntity animal) {
        if (animal == null) {
            return false;
        }

        UUID animalId = animal.getUniqueId();

        HerdMember member = members.remove(animalId);

        if (member == null) {
            return false;
        }

        Herd herd = herds.get(member.getHerdId());

        if (herd == null) {
            return true;
        }

        boolean wasLeader = herd.isLeader(animalId);

        herd.removeMember(animalId);

        if (herd.isEmpty()) {
            herds.remove(herd.getId());
            return true;
        }

        if (wasLeader) {
            electNewLeader(herd);
        }

        if (herd.getSize() < minimumSize) {
            // Небольшие группы пока сохраняются.
            // Объединение с другими стадами выполняется отдельно.
            herd.updateActivity();
        }

        return true;
    }

    public boolean removeMember(UUID animalId) {
        if (animalId == null) {
            return false;
        }

        HerdMember member = members.get(animalId);

        if (member == null) {
            return false;
        }

        Herd herd = herds.get(member.getHerdId());

        members.remove(animalId);

        if (herd == null) {
            return true;
        }

        boolean wasLeader = herd.isLeader(animalId);

        herd.removeMember(animalId);

        if (herd.isEmpty()) {
            herds.remove(herd.getId());
        } else if (wasLeader) {
            electNewLeader(herd);
        }

        return true;
    }

    private void electNewLeader(Herd herd) {
        if (herd == null || herd.isEmpty()) {
            return;
        }

        UUID newLeader = null;

        long oldestJoinTime = Long.MAX_VALUE;

        for (UUID animalId : herd.getMembers()) {
            HerdMember member = members.get(animalId);

            if (member == null) {
                continue;
            }

            if (member.getJoinedAt() < oldestJoinTime) {
                oldestJoinTime = member.getJoinedAt();
                newLeader = animalId;
            }
        }

        if (newLeader == null) {
            return;
        }

        herd.setLeader(newLeader);

        for (UUID animalId : herd.getMembers()) {
            HerdMember member = members.get(animalId);

            if (member == null) {
                continue;
            }

            if (animalId.equals(newLeader)) {
                member.promoteToLeader();
            } else {
                member.demoteToMember();
            }
        }
    }

    public Herd getHerd(LivingEntity animal) {
        if (animal == null) {
            return null;
        }

        return getHerd(animal.getUniqueId());
    }

    public Herd getHerd(UUID animalId) {
        if (animalId == null) {
            return null;
        }

        HerdMember member = members.get(animalId);

        if (member == null) {
            return null;
        }

        return herds.get(member.getHerdId());
    }

    public HerdMember getMember(LivingEntity animal) {
        if (animal == null) {
            return null;
        }

        return members.get(animal.getUniqueId());
    }

    public HerdMember getMember(UUID animalId) {
        return animalId == null ? null : members.get(animalId);
    }

    public List<UUID> getMembers(Herd herd) {
        if (herd == null) {
            return Collections.emptyList();
        }

        return Collections.unmodifiableList(
                new ArrayList<>(herd.getMembers())
        );
    }

    public boolean isLeader(LivingEntity animal) {
        Herd herd = getHerd(animal);

        return herd != null
                && herd.isLeader(animal.getUniqueId());
    }

    public boolean isInHerd(LivingEntity animal) {
        return animal != null
                && members.containsKey(animal.getUniqueId());
    }

    public boolean setLeader(
            Herd herd,
            LivingEntity animal
    ) {
        if (herd == null
                || !isSupported(animal)
                || !herd.contains(animal.getUniqueId())
                || !herd.isInSameWorld(
                        animal.getWorld().getUID()
                )) {
            return false;
        }

        if (!herd.setLeader(animal.getUniqueId())) {
            return false;
        }

        for (UUID animalId : herd.getMembers()) {
            HerdMember member = members.get(animalId);

            if (member == null) {
                continue;
            }

            if (animalId.equals(animal.getUniqueId())) {
                member.promoteToLeader();
            } else {
                member.demoteToMember();
            }
        }

        return true;
    }

    public Collection<Herd> getAllHerds() {
        return Collections.unmodifiableCollection(
                new ArrayList<>(herds.values())
        );
    }

    public int getHerdCount() {
        return herds.size();
    }

    public int getTotalMemberCount() {
        return members.size();
    }

    public double getHerdRadius() {
        return herdRadius;
    }

    public int getMinimumSize() {
        return minimumSize;
    }

    public int getMaximumSize() {
        return maximumSize;
    }

    public void clear() {
        herds.clear();
        members.clear();
    }
}
