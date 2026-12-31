package com.ourworld.activity.visuals;

import com.ourworld.activity.core.ActivityService;
import com.ourworld.activity.core.ActivitySnapshot;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;
import java.util.function.Consumer;

public final class OurWorldActivityVisuals extends JavaPlugin {
    private static OurWorldActivityVisuals instance;
    private ActivityVisualManager visualManager;
    private ActivityService activityService;
    private BukkitTask movementTask;
    private Consumer<ActivitySnapshot> snapshotListener;
    private Consumer<UUID> closeListener;

    @Override public void onEnable() {
        instance = this;
        try { OurWorldActivityCoreBridge.connect(this); }
        catch (Exception exception) {
            getLogger().severe("Could not connect to OurWorldActivityCore: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        movementTask = getServer().getScheduler().runTaskTimer(this, () -> {
            if (visualManager != null) visualManager.tick();
        }, 1L, 2L);
        getLogger().info("OurWorldActivityVisuals enabled.");
    }

    @Override public void onDisable() {
        if (movementTask != null) { movementTask.cancel(); movementTask = null; }
        if (activityService != null) {
            if (snapshotListener != null) activityService.removeSnapshotListener(snapshotListener);
            if (closeListener != null) activityService.removeCloseListener(closeListener);
        }
        if (visualManager != null) visualManager.clear();
        visualManager = null; activityService = null; snapshotListener = null; closeListener = null; instance = null;
    }

    public static OurWorldActivityVisuals getInstance() { return instance; }
    void initialize(ActivityService service) {
        activityService = service;
        visualManager = new ActivityVisualManager(this);
        snapshotListener = snapshot -> { if (visualManager != null) visualManager.update(snapshot); };
        closeListener = id -> { if (visualManager != null) visualManager.remove(id); };
        activityService.addSnapshotListener(snapshotListener);
        activityService.addCloseListener(closeListener);
        // Recreate any active panels if visuals are enabled after the core already has snapshots.
        for (ActivitySnapshot snapshot : activityService.getActiveSnapshots().values()) visualManager.update(snapshot);
    }
    ActivitySnapshot getActivitySnapshot(UUID id) { return activityService == null ? null : activityService.getSnapshot(id); }
    public ActivityVisualManager getVisualManager() { return visualManager; }
}
