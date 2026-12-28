
package org.ourworld.fertilizer;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public final class FertilizerListener implements Listener {

    private static final int RADIUS = 1;

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBoneMealUse(PlayerInteractEvent event) {

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        if (event.getHand() == null) {
            return;
        }

        ItemStack mainHand = event.getPlayer()
                .getInventory()
                .getItemInMainHand();

        ItemStack offHand = event.getPlayer()
                .getInventory()
                .getItemInOffHand();

        EquipmentSlot hand = event.getHand();

        // Не обрабатываем вторую руку, если костная мука уже есть в основной.
        if (hand == EquipmentSlot.OFF_HAND
                && mainHand.getType() == Material.BONE_MEAL) {
            return;
        }

        ItemStack boneMeal = hand == EquipmentSlot.HAND
                ? mainHand
                : offHand;

        if (boneMeal.getType() != Material.BONE_MEAL) {
            return;
        }

        Block target = event.getClickedBlock();

        if (target == null || !isSupportedCrop(target.getType())) {
            return;
        }

        Material cropType = target.getType();
        boolean creative = event.getPlayer().getGameMode() == GameMode.CREATIVE;

        int availableBoneMeal = creative ? Integer.MAX_VALUE : boneMeal.getAmount();
        int grownCount = 0;

        // Проверяем квадрат 3×3 на уровне выбранного блока.
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {

                if (grownCount >= availableBoneMeal) {
                    break;
                }

                Block block = target.getWorld().getBlockAt(
                        target.getX() + x,
                        target.getY(),
                        target.getZ() + z
                );

                // Обрабатываем только тот же вид культуры.
                if (block.getType() != cropType) {
                    continue;
                }

                if (!(block.getBlockData() instanceof Ageable ageable)) {
                    continue;
                }

                // Не трогаем уже созревшие растения.
                if (ageable.getAge() >= ageable.getMaximumAge()) {
                    continue;
                }

                // Увеличиваем возраст растения на одну стадию.
                ageable.setAge(ageable.getAge() + 1);
                block.setBlockData(ageable);

                grownCount++;
            }

            if (grownCount >= availableBoneMeal) {
                break;
            }
        }

        // Если ничего не выросло, оставляем ванильное поведение.
        if (grownCount == 0) {
            return;
        }

        // Отменяем обычное действие костной муки.
        event.setCancelled(true);

        // В творческом режиме костная мука не расходуется.
        if (!creative) {
            boneMeal.setAmount(boneMeal.getAmount() - grownCount);

            if (hand == EquipmentSlot.HAND) {
                event.getPlayer().getInventory()
                        .setItemInMainHand(boneMeal);
            } else {
                event.getPlayer().getInventory()
                        .setItemInOffHand(boneMeal);
            }
        }
    }

    private boolean isSupportedCrop(Material material) {
        return material == Material.WHEAT
                || material == Material.CARROTS
                || material == Material.POTATOES
                || material == Material.BEETROOTS;
    }
}
