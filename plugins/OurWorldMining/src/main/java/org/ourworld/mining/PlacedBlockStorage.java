
package org.ourworld.mining;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;

public final class PlacedBlockStorage {

    private final File file;
    private final YamlConfiguration data;

    public PlacedBlockStorage(File folder) {
        if (!folder.exists() && !folder.mkdirs()) {
            throw new IllegalStateException(
                    "Could not create plugin data folder"
            );
        }

        this.file = new File(folder, "placed-blocks.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public boolean isPlayerPlaced(Block block) {
        String key = getKey(block);

        if (!data.contains(key)) {
            return false;
        }

        String savedMaterial = data.getString(key);

        if (savedMaterial == null
                || !savedMaterial.equals(block.getType().name())) {
            data.set(key, null);
            save();
            return false;
        }

        return true;
    }

    public void markPlayerPlaced(Block block) {
        if (!isTrackable(block.getType())) {
            return;
        }

        data.set(getKey(block), block.getType().name());
        save();
    }

    public void remove(Block block) {
        String key = getKey(block);

        if (data.contains(key)) {
            data.set(key, null);
            save();
        }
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

    private void save() {
        try {
            data.save(file);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not save placed blocks",
                    exception
            );
        }
    }
}
