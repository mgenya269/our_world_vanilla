package org.ourworld.graves;

import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class GraveBuildTracker implements Listener {

    private final Set<String> modifiedChunks =
            Collections.synchronizedSet(new HashSet<>());

    private final OurWorldGraves plugin;

    public GraveBuildTracker(OurWorldGraves plugin) {
        this.plugin = plugin;
        load();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        markChunk(event.getBlockPlaced().getLocation());
        save();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        // Участок остаётся отмеченным как изменённый:
        // разрушение одного блока не означает,
        // что вся постройка исчезла.
        markChunk(event.getBlock().getLocation());
        save();
    }

    public boolean isModified(Location location) {
        if (location.getWorld() == null) {
            return false;
        }

        return modifiedChunks.contains(chunkKey(location));
    }

    private void markChunk(Location location) {
        if (location.getWorld() == null) {
            return;
        }

        modifiedChunks.add(chunkKey(location));
    }

    private String chunkKey(Location location) {
        return location.getWorld().getUID()
                + ":"
                + location.getChunk().getX()
                + ":"
                + location.getChunk().getZ();
    }

    private void load() {
        var config = plugin.getConfig();

        modifiedChunks.addAll(
                config.getStringList("modified-chunks")
        );
    }

    public void save() {
        synchronized (modifiedChunks) {
            plugin.getConfig().set(
                    "modified-chunks",
                    new HashSet<>(modifiedChunks)
            );

            plugin.saveConfig();
        }
    }
}
