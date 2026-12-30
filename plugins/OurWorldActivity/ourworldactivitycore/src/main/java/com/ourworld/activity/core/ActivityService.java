
package com.ourworld.activity.core;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class ActivityService {

    private final Map<UUID, ActivitySnapshot> activeSnapshots =
            new ConcurrentHashMap<>();

    private final CopyOnWriteArrayList<Consumer<ActivitySnapshot>>
            snapshotListeners = new CopyOnWriteArrayList<>();

    private final CopyOnWriteArrayList<Consumer<UUID>>
            closeListeners = new CopyOnWriteArrayList<>();

    private final AtomicLong revisionCounter = new AtomicLong();

    public void publish(ActivitySnapshot snapshot) {
        if (snapshot == null) {
            return;
        }

        UUID playerId = snapshot.getPlayerId();

        ActivitySnapshot previous = activeSnapshots.get(playerId);

        // Не публикуем снимок, если содержимое не изменилось.
        if (snapshot.hasSameContents(previous)) {
            return;
        }

        ActivitySnapshot updated = snapshot.withRevision(
                revisionCounter.incrementAndGet()
        );

        activeSnapshots.put(playerId, updated);

        for (Consumer<ActivitySnapshot> listener : snapshotListeners) {
            listener.accept(updated);
        }
    }

    public void remove(UUID playerId) {
        if (playerId == null) {
            return;
        }

        ActivitySnapshot removed = activeSnapshots.remove(playerId);

        if (removed == null) {
            return;
        }

        for (Consumer<UUID> listener : closeListeners) {
            listener.accept(playerId);
        }
    }

    public ActivitySnapshot getSnapshot(UUID playerId) {
        return activeSnapshots.get(playerId);
    }

    public Map<UUID, ActivitySnapshot> getActiveSnapshots() {
        return Map.copyOf(activeSnapshots);
    }

    public void addSnapshotListener(
            Consumer<ActivitySnapshot> listener
    ) {
        if (listener != null) {
            snapshotListeners.addIfAbsent(listener);
        }
    }

    public void removeSnapshotListener(
            Consumer<ActivitySnapshot> listener
    ) {
        snapshotListeners.remove(listener);
    }

    public void addCloseListener(Consumer<UUID> listener) {
        if (listener != null) {
            closeListeners.addIfAbsent(listener);
        }
    }

    public void removeCloseListener(Consumer<UUID> listener) {
        closeListeners.remove(listener);
    }

    public void clear() {
        for (UUID playerId : activeSnapshots.keySet()) {
            remove(playerId);
        }

        snapshotListeners.clear();
        closeListeners.clear();
    }
}
