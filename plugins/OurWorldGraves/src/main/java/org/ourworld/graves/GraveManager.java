
package org.ourworld.graves;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GraveManager {

    private final GraveStorage storage;

    private final Map<UUID, GraveRecord> graves =
            new LinkedHashMap<>();

    // Ключ — UUID надгробия, значение — UUID игрока,
    // который сейчас открыл его интерфейс.
    private final Map<UUID, UUID> openGraveLocks =
            new LinkedHashMap<>();

    public GraveManager(OurWorldGraves plugin) {
        this.storage = new GraveStorage(plugin);
        loadAll();
    }

    private void loadAll() {
        for (GraveRecord grave : storage.loadGraves()) {
            graves.put(grave.getGraveId(), grave);
        }
    }

    public synchronized void addGrave(GraveRecord grave) {
        storage.saveGrave(grave);
        graves.put(grave.getGraveId(), grave);
    }

    public synchronized void updateGrave(GraveRecord grave) {
        if (!graves.containsKey(grave.getGraveId())) {
            throw new IllegalArgumentException(
                    "Могила не зарегистрирована"
            );
        }

        storage.saveGrave(grave);
        graves.put(grave.getGraveId(), grave);
    }

    public synchronized void removeGrave(UUID graveId) {
        storage.deleteGrave(graveId);
        graves.remove(graveId);
        openGraveLocks.remove(graveId);
    }

    public synchronized GraveRecord getGrave(UUID graveId) {
        return graves.get(graveId);
    }

    public synchronized GraveRecord getLatestGrave(UUID ownerId) {
        GraveRecord latest = null;

        for (GraveRecord grave : graves.values()) {
            if (grave.getOwnerId().equals(ownerId)) {
                latest = grave;
            }
        }

        return latest;
    }

    public synchronized Collection<GraveRecord> getAllGraves() {
        return Collections.unmodifiableList(
                new ArrayList<>(graves.values())
        );
    }

    public synchronized List<GraveRecord> getUnplacedGraves() {
        List<GraveRecord> result = new ArrayList<>();

        for (GraveRecord grave : graves.values()) {
            if (!grave.isPlaced()) {
                result.add(grave);
            }
        }

        return result;
    }

    // Захватывает надгробие для одного игрока.
    // Второй игрок не сможет открыть его одновременно.
    public synchronized boolean tryLockGrave(
            UUID graveId,
            UUID playerId
    ) {
        if (!graves.containsKey(graveId)) {
            return false;
        }

        UUID currentHolder = openGraveLocks.get(graveId);

        if (currentHolder != null) {
            return currentHolder.equals(playerId);
        }

        openGraveLocks.put(graveId, playerId);
        return true;
    }

    public synchronized boolean isLockedByOther(
            UUID graveId,
            UUID playerId
    ) {
        UUID currentHolder = openGraveLocks.get(graveId);

        return currentHolder != null
                && !currentHolder.equals(playerId);
    }

    // Освобождает надгробие только для того игрока,
    // который действительно захватил его.
    public synchronized void unlockGrave(
            UUID graveId,
            UUID playerId
    ) {
        UUID currentHolder = openGraveLocks.get(graveId);

        if (playerId.equals(currentHolder)) {
            openGraveLocks.remove(graveId);
        }
    }

    // Аварийное освобождение всех надгробий игрока.
    public synchronized void unlockAllForPlayer(UUID playerId) {
        openGraveLocks.entrySet().removeIf(
                entry -> entry.getValue().equals(playerId)
        );
    }

    public synchronized int getGraveCount() {
        return graves.size();
    }
}
