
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

        File folder = plugin.getDataFolder();

        if (!folder.exists() && !folder.mkdirs()) {
            throw new IllegalStateException(
                    "Could not create plugin data folder"
            );
        }

        this.file = new File(folder, "placed-blocks.yml");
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
        if (!isTrackable(block.getType())) {
            return;
        }

        placedBlocks.put(
                getKey(block),
                block.getType().name()
        );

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
        YamlConfiguration data =
                YamlConfiguration.loadConfiguration(file);

        for (String key : data.getKeys(true)) {
            String material = data.getString(key);

            if (material != null) {
                placedBlocks.put(key, material);
            }
        }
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

    private boolean isTrackable(Material material) {
        String name = material.name();

        return name.endsWith("_LOG")
                || name.endsWith("_WOOD")
                || name.endsWith("_STEM")
                || name.endsWith("_HYPHAE")
                || name.endsWith("_ORE")
                || name.equals("ANCIENT_DEBRIS");
    }

    private String getKey(Block block) {
        World world = block.getWorld();

        return world.getUID()
                + "." + block.getX()
                + "." + block.getY()
                + "." + block.getZ();
    }
}
