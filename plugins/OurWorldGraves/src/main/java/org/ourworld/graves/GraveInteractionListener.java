
package org.ourworld.graves;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;

public final class GraveInteractionListener implements Listener {

    private final OurWorldGraves plugin;
    private final GraveInventoryManager inventoryManager;

    public GraveInteractionListener(OurWorldGraves plugin) {
        this.plugin = plugin;
        this.inventoryManager = new GraveInventoryManager(plugin);
    }

    @EventHandler
    public void onGraveInteract(PlayerInteractEvent event) {

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block block = event.getClickedBlock();

        if (block == null
                || block.getType() != Material.MOSSY_STONE_BRICK_WALL) {
            return;
        }

        Location location = block.getLocation();
        Player player = event.getPlayer();

        for (GraveRecord grave :
                plugin.getGraveManager().getAllGraves()) {

            if (!grave.isPlaced()
                    || grave.getWorldId() == null
                    || !grave.getWorldId().equals(
                            location.getWorld().getUID())) {
                continue;
            }

            if (grave.getX() != location.getBlockX()
                    || grave.getY() != location.getBlockY()
                    || grave.getZ() != location.getBlockZ()) {
                continue;
            }

            event.setCancelled(true);

            GraveManager manager = plugin.getGraveManager();

            Inventory current =
                    player.getOpenInventory().getTopInventory();

            if (current.getHolder() instanceof GraveInventoryHolder holder
                    && holder.getGraveId().equals(grave.getGraveId())) {
                return;
            }

            if (!manager.tryLockGrave(
                    grave.getGraveId(),
                    player.getUniqueId()
            )) {
                player.sendMessage(
                        "§cЭто надгробие уже открыто другим игроком."
                );
                return;
            }

            try {
                player.openInventory(
                        inventoryManager.createInventory(grave)
                );
            } catch (Exception exception) {
                manager.unlockGrave(
                        grave.getGraveId(),
                        player.getUniqueId()
                );

                plugin.getLogger().severe(
                        "Не удалось открыть надгробие "
                                + grave.getGraveId()
                );

                exception.printStackTrace();
            }

            return;
        }
    }
}
