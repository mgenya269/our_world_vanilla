
package org.ourworld.enchantments;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class OWEAnvilManager implements Listener {

    private final OurWorldEnchantments plugin;
    private final NamespacedKey enchantKey;

    private enum CustomEnchant {
        BUR("bur", "Бур"),
        EXCAVATOR("excavator", "Экскаватор"),
        AUTOSMELT("autosmelt", "Автоплавка"),
        MAGNET("magnet", "Магнит");

        private final String id;
        private final String display;

        CustomEnchant(String id, String display) {
            this.id = id;
            this.display = display;
        }

        static CustomEnchant byId(String id) {
            for (CustomEnchant enchant : values()) {
                if (enchant.id.equalsIgnoreCase(id)) {
                    return enchant;
                }
            }
            return null;
        }
    }

    public OWEAnvilManager(OurWorldEnchantments plugin) {
        this.plugin = plugin;
        this.enchantKey = new NamespacedKey(plugin, "custom_enchantments");

        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    private EnumSet<CustomEnchant> read(ItemStack item) {
        EnumSet<CustomEnchant> result =
                EnumSet.noneOf(CustomEnchant.class);

        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return result;
        }

        ItemMeta meta = item.getItemMeta();

        if (item.getType() == Material.ENCHANTED_BOOK
                && meta instanceof EnchantmentStorageMeta bookMeta) {

            String raw = bookMeta.getPersistentDataContainer()
                    .get(enchantKey, PersistentDataType.STRING);

            if (raw != null) {
                for (String id : raw.split(",")) {
                    CustomEnchant enchant = CustomEnchant.byId(id.trim());
                    if (enchant != null) {
                        result.add(enchant);
                    }
                }
            }

            return result;
        }

        String raw = meta.getPersistentDataContainer()
                .get(enchantKey, PersistentDataType.STRING);

        if (raw != null) {
            for (String id : raw.split(",")) {
                CustomEnchant enchant = CustomEnchant.byId(id.trim());
                if (enchant != null) {
                    result.add(enchant);
                }
            }
        }

        return result;
    }

    private void write(ItemStack item, Set<CustomEnchant> enchants) {
        if (item == null || item.getType().isAir()) {
            return;
        }

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return;
        }

        if (enchants.isEmpty()) {
            meta.getPersistentDataContainer().remove(enchantKey);
        } else {
            List<String> ids = new ArrayList<>();

            for (CustomEnchant enchant : CustomEnchant.values()) {
                if (enchants.contains(enchant)) {
                    ids.add(enchant.id);
                }
            }

            meta.getPersistentDataContainer().set(
                    enchantKey,
                    PersistentDataType.STRING,
                    String.join(",", ids)
            );
        }

        List<String> lore = meta.hasLore() && meta.getLore() != null
                ? new ArrayList<>(meta.getLore())
                : new ArrayList<>();

        lore.removeIf(line -> {
            String clean = ChatColor.stripColor(line);

            for (CustomEnchant enchant : CustomEnchant.values()) {
                if (enchant.display.equals(clean)) {
                    return true;
                }
            }

            return false;
        });

        for (CustomEnchant enchant : CustomEnchant.values()) {
            if (enchants.contains(enchant)) {
                lore.add(
                        ChatColor.GOLD.toString()
                                + ChatColor.BOLD
                                + enchant.display
                );
            }
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    private boolean isTool(Material material) {
        String name = material.name();

        return name.endsWith("_PICKAXE")
                || name.endsWith("_AXE")
                || name.endsWith("_SHOVEL")
                || name.endsWith("_HOE");
    }

    private boolean compatible(
            Material material,
            CustomEnchant enchant
    ) {
        String name = material.name();

        return switch (enchant) {
            case BUR -> name.endsWith("_PICKAXE");
            case EXCAVATOR -> name.endsWith("_SHOVEL");
            case AUTOSMELT, MAGNET -> isTool(material);
        };
    }

    private ItemStack createBook(Set<CustomEnchant> enchants) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);

        ItemMeta meta = book.getItemMeta();
        meta.setDisplayName(
                ChatColor.GOLD.toString()
                        + ChatColor.BOLD
                        + "Книга улучшений"
        );
        book.setItemMeta(meta);

        write(book, enchants);
        return book;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {

        AnvilInventory inventory = event.getInventory();

        ItemStack first = inventory.getItem(0);
        ItemStack second = inventory.getItem(1);

        if (first == null || second == null
                || first.getType().isAir()
                || second.getType().isAir()) {
            return;
        }

        EnumSet<CustomEnchant> firstCustom = read(first);
        EnumSet<CustomEnchant> secondCustom = read(second);

        boolean firstBook = first.getType() == Material.ENCHANTED_BOOK
                && !firstCustom.isEmpty();

        boolean secondBook = second.getType() == Material.ENCHANTED_BOOK
                && !secondCustom.isEmpty();

        // Объединение двух книг.
        if (firstBook && secondBook) {
            EnumSet<CustomEnchant> merged =
                    EnumSet.noneOf(CustomEnchant.class);

            merged.addAll(firstCustom);

            for (CustomEnchant enchant : secondCustom) {
                if (!merged.add(enchant)) {
                    event.setResult(null);
                    return;
                }
            }

            ItemStack result = createBook(merged);

            inventory.setRepairCost(Math.max(1, merged.size()));
            event.setResult(result);
            return;
        }

        ItemStack tool;
        ItemStack book;

        if (isTool(first.getType()) && secondBook) {
            tool = first;
            book = second;
        } else if (isTool(second.getType()) && firstBook) {
            tool = second;
            book = first;
        } else {
            return;
        }

        EnumSet<CustomEnchant> toolCustom = read(tool);
        EnumSet<CustomEnchant> bookCustom = read(book);

        EnumSet<CustomEnchant> merged =
                EnumSet.noneOf(CustomEnchant.class);

        merged.addAll(toolCustom);

        for (CustomEnchant enchant : bookCustom) {
            if (merged.contains(enchant)
                    || !compatible(tool.getType(), enchant)) {
                event.setResult(null);
                return;
            }

            merged.add(enchant);
        }

        ItemStack result = tool.clone();
        write(result, merged);

        // Перенос обычных зачарований из книги.
        if (book.getItemMeta() instanceof EnchantmentStorageMeta bookMeta) {

            ItemMeta resultMeta = result.getItemMeta();

            for (Map.Entry<Enchantment, Integer> entry
                    : bookMeta.getStoredEnchants().entrySet()) {

                Enchantment enchantment = entry.getKey();
                int level = entry.getValue();

                if (enchantment == null) {
                    continue;
                }

                // Не вмешиваемся в уже существующие уровни.
                if (resultMeta.hasEnchant(enchantment)) {
                    continue;
                }

                if (resultMeta.hasConflictingEnchant(enchantment)) {
                    continue;
                }

                resultMeta.addEnchant(enchantment, level, true);
            }

            result.setItemMeta(resultMeta);
        }

        inventory.setRepairCost(Math.max(1, bookCustom.size() * 2));
        event.setResult(result);
    }
}
