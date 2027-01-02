
package org.ourworld.animalai.herd;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public final class Herd {

    private final UUID id;
    private final UUID worldId;
    private final long createdAt;

    private final Set<UUID> members = new LinkedHashSet<>();

    private UUID leaderId;
    private long lastActivity;

    public Herd(UUID worldId) {
        this(UUID.randomUUID(), worldId, System.currentTimeMillis());
    }

    public Herd(
            UUID id,
            UUID worldId,
            long createdAt
    ) {
        if (id == null || worldId == null) {
            throw new IllegalArgumentException(
                    "Идентификатор стада и мира не могут быть null."
            );
        }

        this.id = id;
        this.worldId = worldId;
        this.createdAt = createdAt;
        this.lastActivity = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getWorldId() {
        return worldId;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getLastActivity() {
        return lastActivity;
    }

    public UUID getLeaderId() {
        return leaderId;
    }

    public boolean hasLeader() {
        return leaderId != null;
    }

    public boolean isLeader(UUID animalId) {
        return animalId != null
                && animalId.equals(leaderId);
    }

    public boolean contains(UUID animalId) {
        return animalId != null
                && members.contains(animalId);
    }

    public boolean addMember(UUID animalId) {
        if (animalId == null) {
            return false;
        }

        boolean added = members.add(animalId);

        if (added) {
            if (leaderId == null) {
                leaderId = animalId;
            }

            updateActivity();
        }

        return added;
    }

    public boolean removeMember(UUID animalId) {
        if (animalId == null) {
            return false;
        }

        boolean removed = members.remove(animalId);

        if (removed) {
            if (animalId.equals(leaderId)) {
                leaderId = null;
            }

            updateActivity();
        }

        return removed;
    }

    public boolean setLeader(UUID animalId) {
        if (animalId == null || !members.contains(animalId)) {
            return false;
        }

        leaderId = animalId;
        updateActivity();

        return true;
    }

    public void clearLeader() {
        leaderId = null;
        updateActivity();
    }

    public Set<UUID> getMembers() {
        return Collections.unmodifiableSet(
                new LinkedHashSet<>(members)
        );
    }

    public int getSize() {
        return members.size();
    }

    public boolean isEmpty() {
        return members.isEmpty();
    }

    public void updateActivity() {
        lastActivity = System.currentTimeMillis();
    }

    public boolean isInSameWorld(UUID otherWorldId) {
        return worldId.equals(otherWorldId);
    }
}
