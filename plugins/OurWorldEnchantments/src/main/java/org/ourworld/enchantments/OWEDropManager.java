
package org.ourworld.enchantments;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class OWEDropManager implements Listener {

    private final OurWorldEnchantments plugin;

    public OWEDropManager(OurWorldEnchantments plugin) {
        this.plugin = plugin;

        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onBlockDrop(BlockDropItemEvent event) {

        Player player = event.getPlayer();

        ItemStack tool = player.getInventory().getItemInMainHand();

        boolean autoSmelt = tool.containsEnchantment(
                OWEEnchantments.getAutoSmelt()
        );

        boolean magnet = tool.containsEnchantment(
                OWEEnchantments.getMagnet()
        );

        if (!autoSmelt && !magnet) {
            return;
        }

        Collection<Item> drops =
                new ArrayList<>(event.getItems());

        for (Item entity : drops) {

            if (entity == null || !entity.isValid()) {
                continue;
            }

            ItemStack original = entity.getItemStack();

            if (original == null || original.getType().isAir()) {
                entity.remove();
                continue;
            }

            ItemStack transformed = original.clone();

            if (autoSmelt) {
                transformed = smelt(transformed);
            }

            if (transformed == null || transformed.getType().isAir()) {
                entity.remove();
                continue;
            }

            if (magnet) {

                entity.remove();

                giveOrDrop(
                        player,
                        transformed
                );

            } else {

                List<ItemStack> stacks = splitStacks(transformed);

                if (stacks.isEmpty()) {
                    entity.remove();
                    continue;
                }

                entity.setItemStack(stacks.get(0));

                for (int i = 1; i < stacks.size(); i++) {

                    player.getWorld().dropItemNaturally(
                            entity.getLocation(),
                            stacks.get(i)
                    );
                }
            }
        }
    }

    private ItemStack smelt(ItemStack input) {

        if (input == null || input.getType().isAir()) {
            return new ItemStack(Material.AIR);
        }

        List<Recipe> recipes = Bukkit.getRecipesFor(input);

        for (Recipe recipe : recipes) {

            if (!(recipe instanceof CookingRecipe<?> cooking)) {
                continue;
            }

            // Не используем рецепты костра.
            String recipeName = recipe.getClass().getSimpleName();

            if (!recipeName.equals("FurnaceRecipe")
                    && !recipeName.equals("BlastingRecipe")
                    && !recipeName.equals("SmokingRecipe")) {
                continue;
            }

            if (!cooking.getInputChoice().test(input)) {
                continue;
            }

            ItemStack recipeResult = cooking.getResult();

            if (recipeResult == null || recipeResult.getType().isAir()) {
                continue;
            }

            long amount =
                    (long) recipeResult.getAmount() * input.getAmount();

            if (amount <= 0) {
                continue;
            }

            ItemStack result = recipeResult.clone();

            result.setAmount(
                    (int) Math.min(amount, Integer.MAX_VALUE)
            );

            return result;
        }

        // Если рецепта нет, оставляем исходный предмет.
        return input.clone();
    }

    private void giveOrDrop(
            Player player,
            ItemStack stack
    ) {

        if (stack == null || stack.getType().isAir()) {
            return;
        }

        List<ItemStack> stacks = splitStacks(stack);

        for (ItemStack part : stacks) {

            Map<Integer, ItemStack> leftovers =
                    player.getInventory().addItem(part);

            for (ItemStack leftover : leftovers.values()) {

                if (leftover == null || leftover.getType().isAir()) {
                    continue;
                }

                player.getWorld().dropItemNaturally(
                        player.getLocation(),
                        leftover
                );
            }
        }
    }

    private List<ItemStack> splitStacks(ItemStack original) {

        List<ItemStack> result = new ArrayList<>();

        if (original == null || original.getType().isAir()) {
            return result;
        }

        int maxStackSize = original.getMaxStackSize();

        if (maxStackSize <= 0) {
            return result;
        }

        int remaining = original.getAmount();

        while (remaining > 0) {

            int amount = Math.min(remaining, maxStackSize);

            ItemStack stack = original.clone();
            stack.setAmount(amount);

            result.add(stack);

            remaining -= amount;
        }

        return result;
    }
}
