
package org.ourworld.graves;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class GraveStorage {

    private final File file;
    private YamlConfiguration config;

    public GraveStorage(OurWorldGraves plugin) {
        this.file = new File(plugin.getDataFolder(), "graves.yml");
        load();
    }

    private void load() {
        File folder = file.getParentFile();

        if (!folder.exists() && !folder.mkdirs()) {
            throw new IllegalStateException(
                    "Не удалось создать папку OurWorldGraves"
            );
        }

        config = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized void saveGrave(GraveRecord grave) {
        String path = "graves." + grave.getGraveId();

        config.set(path + ".owner-id", grave.getOwnerId().toString());
        config.set(path + ".owner-name", grave.getOwnerName());

        config.set(path + ".world-id",
                grave.getWorldId() == null
                        ? null
                        : grave.getWorldId().toString());

        config.set(path + ".world-name", grave.getWorldName());

        config.set(path + ".x", grave.getX());
        config.set(path + ".y", grave.getY());
        config.set(path + ".z", grave.getZ());

        config.set(path + ".placed", grave.isPlaced());
        config.set(path + ".items", null);

        ItemStack[] items = grave.getItems();

        for (int i = 0; i < items.length; i++) {
            if (items[i] != null) {
                config.set(path + ".items." + i, items[i]);
            }
        }

        try {
            saveFile();
        } catch (RuntimeException exception) {
            reloadFromDisk();
            throw exception;
        }
    }

    public synchronized void deleteGrave(UUID graveId) {
        config.set("graves." + graveId, null);

        try {
            saveFile();
        } catch (RuntimeException exception) {
            reloadFromDisk();
            throw exception;
        }
    }

    public synchronized List<GraveRecord> loadGraves() {
        List<GraveRecord> result = new ArrayList<>();

        ConfigurationSection section =
                config.getConfigurationSection("graves");

        if (section == null) {
            return result;
        }

        for (String id : section.getKeys(false)) {
            String path = "graves." + id;

            try {
                UUID graveId = UUID.fromString(id);
                UUID ownerId = UUID.fromString(
                        config.getString(path + ".owner-id")
                );

                String ownerName =
                        config.getString(path + ".owner-name", "Unknown");

                String worldIdText =
                        config.getString(path + ".world-id");

                UUID worldId = worldIdText == null
                        ? null
                        : UUID.fromString(worldIdText);

                String worldName =
                        config.getString(path + ".world-name");

                int x = config.getInt(path + ".x");
                int y = config.getInt(path + ".y");
                int z = config.getInt(path + ".z");

                boolean placed =
                        config.getBoolean(path + ".placed", false);

                ItemStack[] items =
                        new ItemStack[GraveRecord.INVENTORY_SIZE];

                ConfigurationSection itemSection =
                        config.getConfigurationSection(path + ".items");

                if (itemSection != null) {
                    for (String slotText : itemSection.getKeys(false)) {
                        int slot = Integer.parseInt(slotText);

                        if (slot >= 0
                                && slot < GraveRecord.INVENTORY_SIZE) {
                            items[slot] =
                                    config.getItemStack(
                                            path + ".items." + slot
                                    );
                        }
                    }
                }

                result.add(new GraveRecord(
                        graveId,
                        ownerId,
                        ownerName,
                        worldId,
                        worldName,
                        x,
                        y,
                        z,
                        items,
                        placed
                ));

            } catch (Exception exception) {
                // Повреждённую запись не удаляем.
                // Остальные могилы продолжают загружаться.
            }
        }

        return result;
    }

    private void reloadFromDisk() {
        config = YamlConfiguration.loadConfiguration(file);
    }

    private void saveFile() {
        File temporaryFile = new File(
                file.getParentFile(),
                file.getName() + ".tmp"
        );

        try {
            config.save(temporaryFile);

            try {
                Files.move(
                        temporaryFile.toPath(),
                        file.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(
                        temporaryFile.toPath(),
                        file.toPath(),
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Не удалось безопасно сохранить graves.yml",
                    exception
            );
        } finally {
            try {
                Files.deleteIfExists(temporaryFile.toPath());
            } catch (IOException ignored) {
                // Временный файл не влияет на основной файл могил.
            }
        }
    }
}
