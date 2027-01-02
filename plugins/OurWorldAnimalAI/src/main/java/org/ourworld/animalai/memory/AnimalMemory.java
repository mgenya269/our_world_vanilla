
package org.ourworld.animalai.memory;

import org.bukkit.Location;
import org.bukkit.World;

import java.util.UUID;

public final class AnimalMemory {

    public enum MemoryType {
        DANGER,
        SAFE_LOCATION,
        PLAYER_INTERACTION,
        ANIMAL_INTERACTION,
        RESTING_PLACE
    }

    private final MemoryType type;
    private final UUID worldId;

    private final double x;
    private final double y;
    private final double z;

    private final long timestamp;
    private final String description;

    public AnimalMemory(
            MemoryType type,
            UUID worldId,
            double x,
            double y,
            double z,
            long timestamp,
            String description
    ) {
        if (type == null) {
            throw new IllegalArgumentException(
                    "Тип воспоминания не может быть null."
            );
        }

        if (worldId == null) {
            throw new IllegalArgumentException(
                    "Мир воспоминания не может быть null."
            );
        }

        this.type = type;
        this.worldId = worldId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.timestamp = timestamp;
        this.description = description == null ? "" : description;
    }

    public static AnimalMemory create(
            MemoryType type,
            Location location,
            String description
    ) {
        if (location == null || location.getWorld() == null) {
            throw new IllegalArgumentException(
                    "Для воспоминания необходима корректная локация."
            );
        }

        World world = location.getWorld();

        return new AnimalMemory(
                type,
                world.getUID(),
                location.getX(),
                location.getY(),
                location.getZ(),
                System.currentTimeMillis(),
                description
        );
    }

    public MemoryType getType() {
        return type;
    }

    public UUID getWorldId() {
        return worldId;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public String getDescription() {
        return description;
    }

    public Location toLocation() {
        World world = org.bukkit.Bukkit.getWorld(worldId);

        if (world == null) {
            return null;
        }

        return new Location(world, x, y, z);
    }

    public boolean isExpired(long retentionMillis) {
        if (retentionMillis <= 0) {
            return false;
        }

        long age = System.currentTimeMillis() - timestamp;

        return age > retentionMillis;
    }

    public long getAgeMillis() {
        return Math.max(
                0L,
                System.currentTimeMillis() - timestamp
        );
    }

    @Override
    public String toString() {
        return "AnimalMemory{" +
                "type=" + type +
                ", worldId=" + worldId +
                ", x=" + x +
                ", y=" + y +
                ", z=" + z +
                ", timestamp=" + timestamp +
                ", description='" + description + '\'' +
                '}';
    }
}
