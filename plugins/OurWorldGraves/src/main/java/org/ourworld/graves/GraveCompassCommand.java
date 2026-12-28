package org.ourworld.graves;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

public final class GraveCompassCommand implements CommandExecutor {

    private final OurWorldGraves plugin;
    private final GraveCompassService compassService;

    public GraveCompassCommand(
            OurWorldGraves plugin,
            GraveCompassService compassService
    ) {
        this.plugin = plugin;
        this.compassService = compassService;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Эту команду может использовать только игрок.");
            return true;
        }

        if (!player.hasPermission("ourworldgraves.use")) {
            player.sendMessage("§cУ тебя нет прав на эту команду.");
            return true;
        }

        GraveRecord grave =
                plugin.getGraveManager().getLatestGrave(player.getUniqueId());

        if (grave == null) {
            player.sendMessage("§cУ тебя пока нет сохранённых могил.");
            return true;
        }

        if (!grave.isPlaced() || grave.getWorldId() == null) {
            player.sendMessage(
                    "§eТвоя последняя могила ещё не размещена. "
                            + "Компас пока получить нельзя."
            );
            return true;
        }

        World world = Bukkit.getWorld(grave.getWorldId());
        if (world == null) {
            player.sendMessage(
                    "§cМир с твоей могилой сейчас недоступен."
            );
            return true;
        }

        Location target = new Location(
                world, grave.getX(), grave.getY(), grave.getZ()
        );
        ItemStack compass = compassService.createCompass(grave, target);
        Map<Integer, ItemStack> leftovers =
                player.getInventory().addItem(compass);

        for (ItemStack leftover : leftovers.values()) {
            player.getWorld().dropItemNaturally(
                    player.getLocation(), leftover
            );
        }

        player.sendMessage(
                "§aКомпас к последней могиле выдан."
        );
        player.sendMessage(
                "§7Координаты: §f"
                        + grave.getX() + " "
                        + grave.getY() + " "
                        + grave.getZ()
                        + " §7(измерение: §f" + grave.getWorldName() + "§7)"
        );

        if (!player.getWorld().getUID().equals(grave.getWorldId())) {
            player.sendMessage(
                    "§eКомпас начнёт указывать направление, "
                            + "когда ты войдёшь в измерение могилы."
            );
        }
        return true;
    }
}
