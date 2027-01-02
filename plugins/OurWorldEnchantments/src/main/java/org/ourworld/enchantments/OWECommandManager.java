
package org.ourworld.enchantments;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class OWECommandManager
        implements CommandExecutor, TabCompleter {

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

    public OWECommandManager(OurWorldEnchantments plugin) {
        this.plugin = plugin;
        this.enchantKey = new NamespacedKey(plugin, "custom_enchantments");

        if (plugin.getCommand("owe") != null) {
            plugin.getCommand("owe").setExecutor(this);
            plugin.getCommand("owe").setTabCompleter(this);
        } else {
            plugin.getLogger().severe(
                    "Команда owe не зарегистрирована в plugin.yml"
            );
        }
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {

        if (!sender.hasPermission("ourworld.enchantments.admin")) {
            sender.sendMessage(
                    ChatColor.RED + "У тебя нет прав на эту команду."
            );
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {

            case "list" -> sendList(sender);

            case "reload" -> {
                plugin.reloadConfig();
                sender.sendMessage(
                        ChatColor.GREEN
                                + "Конфигурация перезагружена. "
                                + "Для перезагрузки Java-кода нужен перезапуск сервера."
                );
            }

            case "give" -> handleGive(sender, args);

            default -> sendHelp(sender);
        }

        return true;
    }

    private void handleGive(CommandSender sender, String[] args) {

        if (args.length < 3) {
            sendHelp(sender);
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);

        if (target == null) {
            sender.sendMessage(
                    ChatColor.RED + "Игрок не найден или не в сети."
            );
            return;
        }

        // /owe give <ник> <название зачарования>
        if (args.length == 3) {

            CustomEnchant enchant = CustomEnchant.byId(args[2]);

            if (enchant == null) {
                sender.sendMessage(
                        ChatColor.RED + "Неизвестное зачарование."
                );
                return;
            }

            giveBook(target, enchant);

            sender.sendMessage(
                    ChatColor.GREEN
                            + "Книга «"
                            + enchant.display
                            + "» выдана игроку "
                            + target.getName()
                            + "."
            );

            return;
        }

        // /owe give <ник> <инструмент> <зачарования...>
        Material material = getToolMaterial(args[2]);

        if (material == null) {
            sender.sendMessage(
                    ChatColor.RED
                            + "Инструмент должен быть pickaxe, axe, shovel или hoe."
            );
            return;
        }

        List<CustomEnchant> enchants = new ArrayList<>();

        for (int i = 3; i < args.length; i++) {

            CustomEnchant enchant = CustomEnchant.byId(args[i]);

            if (enchant == null) {
                sender.sendMessage(
                        ChatColor.RED
                                + "Неизвестное зачарование: "
                                + args[i]
                );
                return;
            }

            if (enchants.contains(enchant)) {
                sender.sendMessage(
                        ChatColor.RED
                                + "Зачарование указано дважды: "
                                + enchant.id
                );
                return;
            }

            if (!isCompatible(material, enchant)) {
                sender.sendMessage(
                        ChatColor.RED
                                + enchant.display
                                + " нельзя нанести на этот инструмент."
                );
                return;
            }

            enchants.add(enchant);
        }

        if (enchants.isEmpty()) {
            sender.sendMessage(
                    ChatColor.RED + "Укажи хотя бы одно зачарование."
            );
            return;
        }

        ItemStack tool = new ItemStack(material);

        writeEnchantments(tool, enchants);

        giveItem(target, tool);

        sender.sendMessage(
                ChatColor.GREEN
                        + "Инструмент выдан игроку "
                        + target.getName()
                        + "."
        );
    }

    private void giveBook(Player target, CustomEnchant enchant) {

        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);

        ItemMeta baseMeta = book.getItemMeta();

        if (!(baseMeta instanceof EnchantmentStorageMeta meta)) {
            return;
        }

        meta.setDisplayName(
                ChatColor.GOLD
                        + "" + ChatColor.BOLD
                        + "Книга: " + enchant.display
        );

        book.setItemMeta(meta);

        writeEnchantments(book, List.of(enchant));

        giveItem(target, book);
    }

    private void writeEnchantments(
            ItemStack item,
            List<CustomEnchant> enchants
    ) {

        ItemMeta meta = item.getItemMeta();

        if (meta == null) {
            return;
        }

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

        List<String> lore = meta.hasLore() && meta.getLore() != null
                ? new ArrayList<>(meta.getLore())
                : new ArrayList<>();

        for (CustomEnchant enchant : CustomEnchant.values()) {
            if (enchants.contains(enchant)) {
                lore.add(
                        ChatColor.GOLD
                                + "" + ChatColor.BOLD
                                + enchant.display
                );
            }
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    private void giveItem(Player player, ItemStack item) {

        var leftovers = player.getInventory().addItem(item);

        leftovers.values().forEach(leftover ->
                player.getWorld().dropItemNaturally(
                        player.getLocation(),
                        leftover
                )
        );
    }

    private Material getToolMaterial(String input) {

        return switch (input.toLowerCase(Locale.ROOT)) {
            case "pickaxe" -> Material.DIAMOND_PICKAXE;
            case "axe" -> Material.DIAMOND_AXE;
            case "shovel" -> Material.DIAMOND_SHOVEL;
            case "hoe" -> Material.DIAMOND_HOE;
            default -> null;
        };
    }

    private boolean isCompatible(
            Material material,
            CustomEnchant enchant
    ) {

        String name = material.name();

        return switch (enchant) {
            case BUR -> name.endsWith("_PICKAXE");
            case EXCAVATOR -> name.endsWith("_SHOVEL");
            case AUTOSMELT, MAGNET ->
                    name.endsWith("_PICKAXE")
                            || name.endsWith("_AXE")
                            || name.endsWith("_SHOVEL")
                            || name.endsWith("_HOE");
        };
    }

    private void sendList(CommandSender sender) {

        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD
                + "OUR WORLD — Особые зачарования");

        for (CustomEnchant enchant : CustomEnchant.values()) {
            sender.sendMessage(
                    ChatColor.YELLOW + enchant.display
                            + ChatColor.GRAY + " — "
                            + ChatColor.WHITE + enchant.id
            );
        }
    }

    private void sendHelp(CommandSender sender) {

        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD
                + "Команды OurWorldEnchantments:");

        sender.sendMessage(
                ChatColor.YELLOW + "/owe list"
                        + ChatColor.GRAY + " — список зачарований"
        );

        sender.sendMessage(
                ChatColor.YELLOW + "/owe give <ник> <bur|excavator|autosmelt|magnet>"
                        + ChatColor.GRAY + " — выдать книгу"
        );

        sender.sendMessage(
                ChatColor.YELLOW + "/owe give <ник> <pickaxe|axe|shovel|hoe> <зачарования...>"
                        + ChatColor.GRAY + " — выдать инструмент"
        );

        sender.sendMessage(
                ChatColor.YELLOW + "/owe reload"
                        + ChatColor.GRAY + " — перезагрузить конфигурацию"
        );
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {

        if (!sender.hasPermission("ourworld.enchantments.admin")) {
            return List.of();
        }

        if (args.length == 1) {
            return filter(
                    List.of("list", "give", "reload"),
                    args[0]
            );
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {

            List<String> names = new ArrayList<>();

            for (Player player : Bukkit.getOnlinePlayers()) {
                names.add(player.getName());
            }

            return filter(names, args[1]);
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {

            return filter(
                    List.of(
                            "bur",
                            "excavator",
                            "autosmelt",
                            "magnet",
                            "pickaxe",
                            "axe",
                            "shovel",
                            "hoe"
                    ),
                    args[2]
            );
        }

        if (args.length >= 4 && args[0].equalsIgnoreCase("give")) {

            List<String> suggestions = new ArrayList<>();

            for (CustomEnchant enchant : CustomEnchant.values()) {
                suggestions.add(enchant.id);
            }

            return filter(suggestions, args[args.length - 1]);
        }

        return List.of();
    }

    private List<String> filter(
            List<String> values,
            String input
    ) {

        String lower = input.toLowerCase(Locale.ROOT);

        return values.stream()
                .filter(value -> value.toLowerCase(Locale.ROOT)
                        .startsWith(lower))
                .toList();
    }
}
