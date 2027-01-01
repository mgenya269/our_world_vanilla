
package org.ourworld.mining;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public final class PlacedBlockStorage {

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, String> placedBlocks = new HashMap<>();

    private BukkitTask pendingSave;
    private boolean dirty;

    public PlacedBlockStorage(JavaPlugin plugin) {
        this.plugin = plugin;

        if (!plugin.getDataFolder().exists()
                && !plugin.getDataFolder().mkdirs()) {
            throw new IllegalStateException(
                    "Could not create plugin data folder"
            );
        }

        file = new File(plugin.getDataFolder(), "placed-blocks.yml");
        load();
    }

    public boolean isPlayerPlaced(Block block) {
        String key = getKey(block);
        String savedMaterial = placedBlocks.get(key);

        if (savedMaterial == null) {
            return false;
        }

        if (!savedMaterial.equals(block.getType().name())) {
            placedBlocks.remove(key);
            scheduleSave();
            return false;
        }

        return true;
    }

    public void markPlayerPlaced(Block block) {
        Material material = block.getType();

        if (material.isAir()) {
            return;
        }

        placedBlocks.put(getKey(block), material.name());
        scheduleSave();
    }

    public void remove(Block block) {
        if (placedBlocks.remove(getKey(block)) != null) {
            scheduleSave();
        }
    }

    public void saveNow() {
        if (!dirty) {
            return;
        }

        if (pendingSave != null) {
            pendingSave.cancel();
            pendingSave = null;
        }

        YamlConfiguration data = new YamlConfiguration();

        for (Map.Entry<String, String> entry : placedBlocks.entrySet()) {
            data.set(entry.getKey(), entry.getValue());
        }

        try {
            data.save(file);
            dirty = false;
        } catch (IOException exception) {
            plugin.getLogger().severe(
                    "Could not save placed blocks: "
                            + exception.getMessage()
            );
        }
    }

    private void load() {
        if (!file.exists()) {
            return;
        }

        YamlConfiguration data =
                YamlConfiguration.loadConfiguration(file);

        // Координаты записаны как вложенные YAML-пути.
        // Поэтому читаем все уровни, а не только корневой.
        for (String key : data.getKeys(true)) {
            if (!data.isString(key)) {
                continue;
            }

            String material = data.getString(key);

            if (material != null) {
                placedBlocks.put(key, material);
            }
        }

        plugin.getLogger().info(
                "Loaded " + placedBlocks.size()
                        + " player-placed block records."
        );
    }

    private void scheduleSave() {
        dirty = true;

        if (pendingSave != null) {
            pendingSave.cancel();
        }

        pendingSave = plugin.getServer().getScheduler().runTaskLater(
                plugin,
                this::saveNow,
                40L
        );
    }

    private String getKey(Block block) {
        World world = block.getWorld();

        return world.getUID()
                + "." + block.getX()
                + "." + block.getY()
                + "." + block.getZ();
    }
}
