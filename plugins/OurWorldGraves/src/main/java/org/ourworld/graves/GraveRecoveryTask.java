
package org.ourworld.graves;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;

public final class GraveRecoveryTask extends BukkitRunnable {

    private final OurWorldGraves plugin;

    public GraveRecoveryTask(OurWorldGraves plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        List<GraveRecord> pending;

        try {
            pending = plugin.getRecoveryStorage().loadPending();
        } catch (Exception exception) {
            plugin.getLogger().severe(
                    "Не удалось прочитать журнал восстановления могил."
            );
            exception.printStackTrace();
            return;
        }

        if (pending.isEmpty()) {
            cancel();
            return;
        }

        for (GraveRecord grave : pending) {
            try {
                recover(grave);
            } catch (Exception exception) {
                plugin.getLogger().warning(
                        "Не удалось восстановить могилу "
                                + grave.getGraveId()
                                + ". Повторим позже."
                );
                exception.printStackTrace();
            }
        }
    }

    private void recover(GraveRecord grave) {
        GraveManager manager = plugin.getGraveManager();

        if (grave.isEmpty()) {
            // Сначала убираем физическое надгробие.
            if (!removePhysicalGrave(grave)) {
                // Мир или чанк пока недоступен.
                // Журнал оставляем до следующей попытки.
                return;
            }

            // Удаляем запись из основной базы.
            if (manager.getGrave(grave.getGraveId()) != null) {
                manager.removeGrave(grave.getGraveId());
            }

        } else {
            // Восстанавливаем содержимое основной базы.
            if (manager.getGrave(grave.getGraveId()) == null) {
                manager.addGrave(grave);
            } else {
                manager.updateGrave(grave);
            }
        }

        // Журнал удаляется только после завершения восстановления.
        plugin.getRecoveryStorage().removePending(
                grave.getGraveId()
        );

        plugin.getLogger().info(
                "Могила " + grave.getGraveId()
                        + " восстановлена."
        );
    }

    private boolean removePhysicalGrave(GraveRecord grave) {
        if (!grave.isPlaced() || grave.getWorldId() == null) {
            return true;
        }

        World world = Bukkit.getWorld(grave.getWorldId());

        if (world == null) {
            return false;
        }

        int chunkX = grave.getX() >> 4;
        int chunkZ = grave.getZ() >> 4;

        // Не загружаем чанк принудительно.
        if (!world.isChunkLoaded(chunkX, chunkZ)) {
            return false;
        }

        Location location = new Location(
                world,
                grave.getX(),
                grave.getY(),
                grave.getZ()
        );

        plugin.getNameDisplay().remove(grave, location);

        Block base = location.getBlock();

        if (base.getType() == Material.MOSSY_STONE_BRICK_WALL) {
            base.setType(Material.AIR, false);

            Block top = base.getRelative(0, 1, 0);

            if (top.getType() == Material.MOSS_CARPET) {
                top.setType(Material.AIR, false);
            }
        }

        return true;
    }
}
