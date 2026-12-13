
package org.tiller.util;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.plugin.Plugin;
import org.tiller.Tiller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class BlockHandler {
    private final Tiller plugin;
    private final boolean isFolia;

    private static final Map<Material, Material> PLANTING_ITEMS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.BEETROOTS, Material.BEETROOT_SEEDS
    );

    public BlockHandler(Tiller plugin, boolean isFolia) {
        this.plugin = plugin;
        this.isFolia = isFolia;
    }

    public void handleBlockBreak(BlockBreakEvent event) {
        if (event.isCancelled()) return;

        Player player = event.getPlayer();
        Block block = event.getBlock();
        ItemStack tool = player.getInventory().getItemInMainHand();

        if (!player.hasPermission("tiller.use")) return;
        if (!(block.getBlockData() instanceof Ageable cropBlock)) return;

        if (player.getGameMode() == GameMode.CREATIVE ||
                player.getGameMode() == GameMode.SPECTATOR) return;

        if (!plugin.getConfigManager().getAllowedItems().contains(tool.getType()) &&
                !player.hasPermission("tiller.ignore_tool_restrictions")) return;

        if (!plugin.getPlayerManager().getPlayerState(
                player.getUniqueId(), "auto-replant")) return;

        Material blockType = block.getType();
        Material plantingItem = PLANTING_ITEMS.get(blockType);

        // Автоматическая пересадка поддерживается для четырёх культур.
        if (plantingItem == null) return;

        boolean cropIsUnripe =
                cropBlock.getAge() < cropBlock.getMaximumAge();

        // Поведение для незрелых растений оставляем настраиваемым.
        if (cropIsUnripe) {
            if (!plugin.getConfigManager().get(
                    "replant-unripe-crops", Boolean.class)) return;

            event.setDropItems(false);
            scheduleReplant(block, blockType, cropBlock);

            handleToolDamage(player, tool, true);
            return;
        }

        // Получаем реальные дропы с учётом Fortune, если он включён.
        boolean useFortune = plugin.getConfigManager().get(
                "use-fortune", Boolean.class);

        ItemStack dropTool = useFortune ? tool : new ItemStack(Material.AIR);

        List<ItemStack> drops = new ArrayList<>(
                block.getDrops(dropTool, player)
        );

        // Ищем один предмет, необходимый для пересадки.
        boolean hasPlantingItem = false;

        for (int i = 0; i < drops.size(); i++) {
            ItemStack drop = drops.get(i);

            if (drop.getType() != plantingItem) continue;
            if (drop.getAmount() <= 0) continue;

            drop.setAmount(drop.getAmount() - 1);
            hasPlantingItem = true;

            if (drop.getAmount() == 0) {
                drops.remove(i);
            }

            break;
        }

        // Нет предмета для посадки — обычный сбор без пересадки.
        if (!hasPlantingItem) return;

        // Отключаем стандартный дроп, чтобы не было дублирования.
        event.setDropItems(false);

        // Оставшийся урожай отправляем в инвентарь.
        for (ItemStack drop : drops) {
            Map<Integer, ItemStack> leftovers =
                    player.getInventory().addItem(drop.clone());

            // Если инвентарь заполнен, остатки выпадают рядом.
            for (ItemStack leftover : leftovers.values()) {
                block.getWorld().dropItemNaturally(
                        block.getLocation(), leftover
                );
            }
        }

        scheduleReplant(block, blockType, cropBlock);
        handleToolDamage(player, tool, false);
    }

    private void scheduleReplant(
            Block block,
            Material blockType,
            Ageable cropBlock
    ) {
        Runnable replantTask = () -> {
            block.setType(blockType);
            cropBlock.setAge(0);
            block.setBlockData(cropBlock);
        };

        if (isFolia) {
            try {
                Object regionScheduler = Bukkit.getServer()
                        .getClass()
                        .getMethod("getRegionScheduler")
                        .invoke(Bukkit.getServer());

                regionScheduler.getClass()
                        .getMethod(
                                "runDelayed",
                                Plugin.class,
                                Location.class,
                                Consumer.class,
                                long.class
                        )
                        .invoke(
                                regionScheduler,
                                plugin,
                                block.getLocation(),
                                (Consumer<Object>) task -> replantTask.run(),
                                1L
                        );

            } catch (Exception ex) {
                plugin.getLogger().severe(
                        "Не удалось пересадить растение: " + ex.getMessage()
                );
            }
        } else {
            plugin.getServer().getScheduler()
                    .runTaskLater(plugin, replantTask, 1L);
        }
    }

    private void handleToolDamage(
            Player player,
            ItemStack tool,
            boolean cropIsUnripe
    ) {
        boolean shouldApplyItemDamage =
                !player.hasPermission("tiller.bypass_item_durability") &&
                plugin.getConfigManager().get("item-damage", Boolean.class) &&
                (!cropIsUnripe ||
                        plugin.getConfigManager().get(
                                "unripe-crop-item-damage", Boolean.class));

        if (!shouldApplyItemDamage) return;

        if (tool.getItemMeta() instanceof Damageable damageable) {
            damageable.setDamage(damageable.getDamage() + 1);
            tool.setItemMeta(damageable);

            if (damageable.getDamage() >= tool.getType().getMaxDurability()) {
                player.playSound(
                        player.getLocation(),
                        Sound.ENTITY_ITEM_BREAK,
                        1.0f,
                        1.0f
                );
                player.getInventory().setItemInMainHand(null);
            }
        }
    }
}
