
package com.ourworld.activity.visuals;

import com.ourworld.activity.core.ActivityService;
import com.ourworld.activity.core.ActivitySnapshot;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;
import java.util.function.Consumer;

public final class OurWorldActivityVisuals extends JavaPlugin {

    private static OurWorldActivityVisuals instance;

    private ActivityVisualManager visualManager;
    private ActivityService activityService;

    private Consumer<ActivitySnapshot> snapshotListener;
    private Consumer<UUID> closeListener;

    @Override
    public void onEnable() {
        instance = this;

        OurWorldActivityCoreBridge.connect(this);

        getLogger().info("OurWorldActivityVisuals enabled.");
    }

    @Override
    public void onDisable() {
        if (activityService != null) {
            if (snapshotListener != null) {
                activityService.removeSnapshotListener(snapshotListener);
            }

            if (closeListener != null) {
                activityService.removeCloseListener(closeListener);
            }
        }

        if (visualManager != null) {
            visualManager.clear();
        }

        visualManager = null;
        activityService = null;
        snapshotListener = null;
        closeListener = null;

        instance = null;

        getLogger().info("OurWorldActivityVisuals disabled.");
    }

    public static OurWorldActivityVisuals getInstance() {
        return instance;
    }

    void initialize(ActivityService service) {
        activityService = service;
        visualManager = new ActivityVisualManager(this);

        snapshotListener = snapshot -> {
            if (visualManager != null) {
                visualManager.update(snapshot);
            }
        };

        closeListener = playerId -> {
            if (visualManager != null) {
                visualManager.remove(playerId);
            }
        };

        activityService.addSnapshotListener(snapshotListener);
        activityService.addCloseListener(closeListener);
    }

    public ActivityVisualManager getVisualManager() {
        return visualManager;
    }
}
