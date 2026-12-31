package com.ourworld.activity.core;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

public final class ActivityService {
    private final Map<UUID, ActivitySnapshot> activeSnapshots = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<Consumer<ActivitySnapshot>> snapshotListeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Consumer<UUID>> closeListeners = new CopyOnWriteArrayList<>();
    private final AtomicLong revisions = new AtomicLong();

    public void publish(ActivitySnapshot snapshot) {
        if (snapshot == null) return;
        UUID id = snapshot.getPlayerId();
        ActivitySnapshot previous = activeSnapshots.get(id);
        if (snapshot.hasSameContents(previous)) return;
        ActivitySnapshot updated = snapshot.withRevision(revisions.incrementAndGet());
        activeSnapshots.put(id, updated);
        for (Consumer<ActivitySnapshot> listener : snapshotListeners) listener.accept(updated);
    }
    public void remove(UUID id) {
        if (id == null || activeSnapshots.remove(id) == null) return;
        for (Consumer<UUID> listener : closeListeners) listener.accept(id);
    }
    public ActivitySnapshot getSnapshot(UUID id) { return activeSnapshots.get(id); }
    public Map<UUID, ActivitySnapshot> getActiveSnapshots() { return Map.copyOf(activeSnapshots); }
    public void addSnapshotListener(Consumer<ActivitySnapshot> listener) { if (listener != null) snapshotListeners.addIfAbsent(listener); }
    public void removeSnapshotListener(Consumer<ActivitySnapshot> listener) { snapshotListeners.remove(listener); }
    public void addCloseListener(Consumer<UUID> listener) { if (listener != null) closeListeners.addIfAbsent(listener); }
    public void removeCloseListener(Consumer<UUID> listener) { closeListeners.remove(listener); }
    /** Clear active panels but retain listeners so they continue to work after /owactivity on. */
    public void clear() { for (UUID id : activeSnapshots.keySet()) remove(id); }
}
