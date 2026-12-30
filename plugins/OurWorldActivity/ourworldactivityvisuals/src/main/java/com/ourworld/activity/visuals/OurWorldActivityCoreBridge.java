
package com.ourworld.activity.visuals;

import com.ourworld.activity.core.ActivityService;
import com.ourworld.activity.core.OurWorldActivityCore;
import org.bukkit.plugin.Plugin;

public final class OurWorldActivityCoreBridge {

    private OurWorldActivityCoreBridge() {
    }

    public static void connect(OurWorldActivityVisuals visuals) {
        Plugin corePlugin = visuals.getServer()
                .getPluginManager()
                .getPlugin("OurWorldActivityCore");

        if (!(corePlugin instanceof OurWorldActivityCore core)
                || !core.isEnabled()) {
            throw new IllegalStateException(
                    "OurWorldActivityCore is missing or disabled."
            );
        }

        ActivityService service = core.getActivityService();

        if (service == null) {
            throw new IllegalStateException(
                    "OurWorldActivityCore service is unavailable."
            );
        }

        visuals.initialize(service);
    }
}
