package org.ourworld.enchantments;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class OWECommandManager implements BasicCommand {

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

        private static CustomEnchant byId(String id) {
            for (CustomEnchant enchant : values()) {
                if (enchant.id.equalsIgnoreCase(id)) {
                    return enchant;
                }
            }
            return null;
        }

        private Enchantment enchantment() {
            return switch (this) {
                case BUR -> OWEEnchantments.getBur();
                case EXCAVATOR -> OWEEnchantments.getExcavator();
                case AUTOSMELT -> OWEEnchantments.getAutoSmelt();
                case MAGNET -> OWEEnchantments.getMagnet();
            };
        }
    }

    private final OurWorldEnchantments plugin;

    public OWECommandManager(OurWorldEnchantments plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();

        if (args.length == 0) {
            sendHelp(sender);
            return;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "list" -> sendList(sender);
            case "reload" -> {
                plugin.reloadConfig();
                sender.sendMessage(ChatColor.GREEN
                        + "Конфигурация OurWorldEnchantments перезагружена. "
                        + "Изменения Java-кода требуют перезапуска сервера.");
            }
            case "give" -> handleGive(sender, args);
            default -> sendHelp(sender);
        }
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sendHelp(sender);
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Игрок не найден или не в сети.");
            return;
        }

        if (args.length == 3) {
            CustomEnchant enchant = CustomEnchant.byId(args[2]);
            if (enchant == null) {
                sender.sendMessage(ChatColor.RED + "Неизвестное зачарование: " + args[2]);
                return;
            }

            ItemStack book = createBook(enchant);
            if (book == null) {
                sender.sendMessage(ChatColor.RED + "Не удалось создать книгу.");
                return;
            }

            giveItem(target, book);
            sender.sendMessage(ChatColor.GREEN + "Книга «" + enchant.display
                    + "» выдана игроку " + target.getName() + ".");
            return;
        }

        Material material = parseToolMaterial(args[2]);
        if (material == null) {
            sender.sendMessage(ChatColor.RED
                    + "Укажи инструмент: pickaxe, axe, shovel, hoe "
                    + "или полное имя предмета, например copper_pickaxe.");
            return;
        }

        EnumSet<CustomEnchant> enchants = EnumSet.noneOf(CustomEnchant.class);
        for (int i = 3; i < args.length; i++) {
            CustomEnchant enchant = CustomEnchant.byId(args[i]);
            if (enchant == null) {
                sender.sendMessage(ChatColor.RED + "Неизвестное зачарование: " + args[i]);
                return;
            }
            if (!enchants.add(enchant)) {
                sender.sendMessage(ChatColor.RED + "Зачарование указано дважды: " + enchant.id);
                return;
            }
            if (!isCompatible(material, enchant)) {
                sender.sendMessage(ChatColor.RED + enchant.display
                        + " нельзя нанести на " + material.name().toLowerCase(Locale.ROOT) + ".");
                return;
            }
        }

        if (enchants.isEmpty()) {
            sender.sendMessage(ChatColor.RED + "Укажи хотя бы одно зачарование.");
            return;
        }
        if (enchants.contains(CustomEnchant.BUR)
                && enchants.contains(CustomEnchant.EXCAVATOR)) {
            sender.sendMessage(ChatColor.RED + "Бур и Экскаватор несовместимы.");
            return;
        }

        ItemStack tool = new ItemStack(material);
        ItemMeta meta = tool.getItemMeta();
        if (meta == null) {
            sender.sendMessage(ChatColor.RED + "Не удалось создать инструмент.");
            return;
        }

        for (CustomEnchant enchant : enchants) {
            if (!meta.addEnchant(enchant.enchantment(), 1, false)) {
                sender.sendMessage(ChatColor.RED + "Не удалось добавить зачарование "
                        + enchant.id + " на предмет.");
                return;
            }
        }

        tool.setItemMeta(meta);
        giveItem(target, tool);
        sender.sendMessage(ChatColor.GREEN + "Инструмент выдан игроку "
                + target.getName() + ".");
    }

    private ItemStack createBook(CustomEnchant enchant) {
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        if (!(book.getItemMeta() instanceof EnchantmentStorageMeta meta)) {
            return null;
        }

        if (!meta.addStoredEnchant(enchant.enchantment(), 1, false)) {
            return null;
        }

        book.setItemMeta(meta);
        return book;
    }

    private void giveItem(Player player, ItemStack item) {
        var leftovers = player.getInventory().addItem(item);
        leftovers.values().forEach(leftover ->
                player.getWorld().dropItemNaturally(player.getLocation(), leftover));
    }

    private Material parseToolMaterial(String input) {
        String normalized = input.toUpperCase(Locale.ROOT);

        if (normalized.equals("PICKAXE")) return Material.DIAMOND_PICKAXE;
        if (normalized.equals("AXE")) return Material.DIAMOND_AXE;
        if (normalized.equals("SHOVEL")) return Material.DIAMOND_SHOVEL;
        if (normalized.equals("HOE")) return Material.DIAMOND_HOE;

        normalized = switch (normalized) {
            case "WOOD_PICKAXE" -> "WOODEN_PICKAXE";
            case "WOOD_AXE" -> "WOODEN_AXE";
            case "WOOD_SHOVEL" -> "WOODEN_SHOVEL";
            case "WOOD_HOE" -> "WOODEN_HOE";
            case "GOLD_PICKAXE" -> "GOLDEN_PICKAXE";
            case "GOLD_AXE" -> "GOLDEN_AXE";
            case "GOLD_SHOVEL" -> "GOLDEN_SHOVEL";
            case "GOLD_HOE" -> "GOLDEN_HOE";
            default -> normalized;
        };

        Material material = Material.matchMaterial(normalized);
        return material != null && isTool(material) ? material : null;
    }

    private boolean isTool(Material material) {
        String name = material.name();
        return name.endsWith("_PICKAXE")
                || name.endsWith("_AXE")
                || name.endsWith("_SHOVEL")
                || name.endsWith("_HOE");
    }

    private boolean isCompatible(Material material, CustomEnchant enchant) {
        String name = material.name();
        return switch (enchant) {
            case BUR -> name.endsWith("_PICKAXE");
            case EXCAVATOR -> name.endsWith("_SHOVEL");
            case AUTOSMELT, MAGNET -> isTool(material);
        };
    }

    private void sendList(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD
                + "OUR WORLD — Особые зачарования");
        for (CustomEnchant enchant : CustomEnchant.values()) {
            sender.sendMessage(ChatColor.YELLOW + enchant.display
                    + ChatColor.GRAY + " — " + ChatColor.WHITE + enchant.id);
        }
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD
                + "Команды OurWorldEnchantments:");
        sender.sendMessage(ChatColor.YELLOW + "/owe list"
                + ChatColor.GRAY + " — список зачарований");
        sender.sendMessage(ChatColor.YELLOW
                + "/owe give <ник> <bur|excavator|autosmelt|magnet>"
                + ChatColor.GRAY + " — выдать книгу");
        sender.sendMessage(ChatColor.YELLOW
                + "/owe give <ник> <pickaxe|axe|shovel|hoe> <зачарования...>"
                + ChatColor.GRAY + " — выдать алмазный инструмент");
        sender.sendMessage(ChatColor.YELLOW
                + "/owe give <ник> <material_tool> <зачарования...>"
                + ChatColor.GRAY + " — выдать инструмент выбранного материала");
        sender.sendMessage(ChatColor.YELLOW + "/owe reload"
                + ChatColor.GRAY + " — перечитать config.yml");
    }

    @Override
    public String permission() {
        return OurWorldEnchantments.ADMIN_PERMISSION;
    }

    @Override
    public List<String> suggest(CommandSourceStack source, String[] args) {
        if (args.length == 0) {
            return List.of("list", "give", "reload");
        }

        String prefix = args[args.length - 1].toLowerCase(Locale.ROOT);

        if (args.length == 1) {
            return filter(List.of("list", "give", "reload"), prefix);
        }

        if (args[0].equalsIgnoreCase("give") && args.length == 2) {
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> startsWith(name, prefix))
                    .sorted()
                    .toList();
        }

        if (args[0].equalsIgnoreCase("give") && args.length == 3) {
            List<String> suggestions = new ArrayList<>();
            for (CustomEnchant enchant : CustomEnchant.values()) {
                suggestions.add(enchant.id);
            }
            suggestions.addAll(List.of("pickaxe", "axe", "shovel", "hoe"));
            for (Material material : Material.values()) {
                if (isTool(material)) {
                    suggestions.add(material.name().toLowerCase(Locale.ROOT));
                }
            }
            return filter(suggestions.stream().distinct().toList(), prefix);
        }

        if (args[0].equalsIgnoreCase("give") && args.length >= 4) {
            Material material = parseToolMaterial(args[2]);
            if (material == null) {
                return List.of();
            }

            Set<String> alreadyUsed = new HashSet<>();
            for (int i = 3; i < args.length - 1; i++) {
                alreadyUsed.add(args[i].toLowerCase(Locale.ROOT));
            }

            List<String> allowed = Arrays.stream(CustomEnchant.values())
                    .filter(enchant -> isCompatible(material, enchant))
                    .filter(enchant -> !alreadyUsed.contains(enchant.id))
                    .map(enchant -> enchant.id)
                    .toList();

            return filter(allowed, prefix);
        }

        return List.of();
    }

    private List<String> filter(List<String> values, String prefix) {
        return values.stream()
                .filter(value -> startsWith(value, prefix))
                .distinct()
                .toList();
    }

    private boolean startsWith(String value, String prefix) {
        return value.toLowerCase(Locale.ROOT).startsWith(prefix);
    }
}
