package org.ourworld.graves;

import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;

public final class GraveNameDisplay {

    private final OurWorldGraves plugin;
    private final NamespacedKey graveKey;

    public GraveNameDisplay(OurWorldGraves plugin) {
        this.plugin = plugin;
        this.graveKey = new NamespacedKey(plugin, "grave_id");
    }

    public TextDisplay create(GraveRecord grave, Location location) {
        if (location.getWorld() == null) {
            return null;
        }

        // Не создаём повторную надпись для той же могилы.
        for (TextDisplay display : location.getWorld()
                .getNearbyEntitiesByType(
                        TextDisplay.class,
                        location,
                        2.0
                )) {

            String existingId = display.getPersistentDataContainer()
                    .get(graveKey, PersistentDataType.STRING);

            if (grave.getGraveId().toString().equals(existingId)) {
                return display;
            }
        }

        // Лицевая сторона направлена на юг.
        Location textLocation = location.clone().add(
                0.5,
                0.65,
                0.53
        );

        TextDisplay display = location.getWorld().spawn(
                textLocation,
                TextDisplay.class
        );

        display.setText("§f" + grave.getOwnerName());
        display.setBillboard(Display.Billboard.FIXED);
        display.setAlignment(TextDisplay.TextAlignment.CENTER);
        display.setSeeThrough(false);
        display.setShadowed(true);
        display.setDefaultBackground(false);
        display.setPersistent(true);
        display.setRotation(0, 0);

        display.getPersistentDataContainer().set(
                graveKey,
                PersistentDataType.STRING,
                grave.getGraveId().toString()
        );

        return display;
    }

    public void remove(GraveRecord grave, Location location) {
        if (location.getWorld() == null) {
            return;
        }

        for (TextDisplay display : location.getWorld()
                .getNearbyEntitiesByType(
                        TextDisplay.class,
                        location,
                        2.0
                )) {

            String existingId = display.getPersistentDataContainer()
                    .get(graveKey, PersistentDataType.STRING);

            if (grave.getGraveId().toString().equals(existingId)) {
                display.remove();
            }
        }
    }
}
