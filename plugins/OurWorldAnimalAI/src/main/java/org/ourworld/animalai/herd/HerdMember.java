
package org.ourworld.animalai.herd;

import java.util.UUID;

public final class HerdMember {

    public enum Role {
        LEADER,
        MEMBER
    }

    private final UUID animalId;
    private UUID herdId;

    private Role role;

    private final long joinedAt;

    private long lastSeenAt;

    private boolean panicking;
    private boolean separated;

    public HerdMember(
            UUID animalId,
            UUID herdId
    ) {
        this(animalId, herdId, Role.MEMBER);
    }

    public HerdMember(
            UUID animalId,
            UUID herdId,
            Role role
    ) {
        if (animalId == null || herdId == null) {
            throw new IllegalArgumentException(
                    "UUID животного и стада не могут быть null."
            );
        }

        this.animalId = animalId;
        this.herdId = herdId;
        this.role = role == null ? Role.MEMBER : role;

        this.joinedAt = System.currentTimeMillis();
        this.lastSeenAt = joinedAt;
    }

    public UUID getAnimalId() {
        return animalId;
    }

    public UUID getHerdId() {
        return herdId;
    }

    public void setHerdId(UUID herdId) {
        if (herdId == null) {
            throw new IllegalArgumentException(
                    "UUID стада не может быть null."
            );
        }

        this.herdId = herdId;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        if (role == null) {
            throw new IllegalArgumentException(
                    "Роль участника не может быть null."
            );
        }

        this.role = role;
    }

    public boolean isLeader() {
        return role == Role.LEADER;
    }

    public void promoteToLeader() {
        role = Role.LEADER;
    }

    public void demoteToMember() {
        role = Role.MEMBER;
    }

    public long getJoinedAt() {
        return joinedAt;
    }

    public long getLastSeenAt() {
        return lastSeenAt;
    }

    public void updateLastSeen() {
        lastSeenAt = System.currentTimeMillis();
    }

    public boolean isPanicking() {
        return panicking;
    }

    public void setPanicking(boolean panicking) {
        this.panicking = panicking;
    }

    public boolean isSeparated() {
        return separated;
    }

    public void setSeparated(boolean separated) {
        this.separated = separated;
    }

    public long getTimeInHerd() {
        return Math.max(
                0L,
                System.currentTimeMillis() - joinedAt
        );
    }

    public long getTimeSinceLastSeen() {
        return Math.max(
                0L,
                System.currentTimeMillis() - lastSeenAt
        );
    }
}
