
package org.ourworld.animalai.command;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

import org.ourworld.animalai.OurWorldAnimalAI;
import org.ourworld.animalai.personality.Personality;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class AnimalAICommand implements CommandExecutor {

    private static final String USE_PERMISSION =
            "ourworld.animalai.use";

    private static final String ADMIN_PERMISSION =
            "ourworld.animalai.admin";

    private static final long RESET_CONFIRMATION_TIME = 30_000L;

    private final OurWorldAnimalAI plugin;

    private final Map<UUID, ResetRequest> resetRequests =
            new HashMap<>();

    public AnimalAICommand(OurWorldAnimalAI plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!sender.hasPermission(USE_PERMISSION)) {
            sender.sendMessage(ChatColor.RED
                    + "У вас нет разрешения на использование этой команды.");
            return true;
        }

        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "help" -> sendHelp(sender);

            case "info" -> sendInfo(sender);

            case "inspect" -> inspect(sender);

            case "traits" -> showTraits(sender);

            case "personality" -> handlePersonality(sender, args);

            case "memory" -> showMemory(sender);

            case "herd" -> showHerd(sender);

            case "stats" -> showStats(sender);

            case "reload" -> {
                if (!requireAdmin(sender)) return true;

                plugin.reloadPlugin();
                sender.sendMessage(ChatColor.GREEN
                        + "Настройки OurWorldAnimalAI перезагружены.");
            }

            case "debug" -> toggleDebug(sender);

            case "pause" -> handlePause(sender, args);

            case "reset" -> handleReset(sender, args);

            default -> {
                sender.sendMessage(ChatColor.RED
                        + "Неизвестная команда. Используйте /owai help.");
            }
        }

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD
                + "===== OurWorldAnimalAI =====");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai info "
                + ChatColor.GRAY + "- информация о плагине");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai inspect "
                + ChatColor.GRAY + "- осмотреть ближайшее животное");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai traits "
                + ChatColor.GRAY + "- список характеристик");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai personality "
                + ChatColor.GRAY + "- личность животного");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai personality set <trait> <value>");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai personality random");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai memory "
                + ChatColor.GRAY + "- информация о памяти");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai herd "
                + ChatColor.GRAY + "- информация о стаде");

        sender.sendMessage(ChatColor.YELLOW
                + "/owai stats "
                + ChatColor.GRAY + "- статистика");

        if (sender.hasPermission(ADMIN_PERMISSION)) {
            sender.sendMessage(ChatColor.RED
                    + "/owai reload");

            sender.sendMessage(ChatColor.RED
                    + "/owai debug");

            sender.sendMessage(ChatColor.RED
                    + "/owai pause <on|off>");

            sender.sendMessage(ChatColor.RED
                    + "/owai reset <радиус>");
        }
    }

    private void sendInfo(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD
                + "OurWorldAnimalAI");

        sender.sendMessage(ChatColor.GRAY
                + "Система улучшенного поведения животных.");

        sender.sendMessage(ChatColor.GRAY
                + "Поддерживаемые виды: "
                + plugin.getPersonalityManager()
                .getSupportedAnimals().size());

        sender.sendMessage(ChatColor.GRAY
                + "Состояние: "
                + (plugin.isPaused()
                ? ChatColor.RED + "приостановлен"
                : ChatColor.GREEN + "активен"));

        sender.sendMessage(ChatColor.GRAY
                + "Индивидуальные личности: "
                + (plugin.getPersonalityManager().isEnabled()
                ? ChatColor.GREEN + "включены"
                : ChatColor.RED + "выключены"));
    }

    private void inspect(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED
                    + "Эта команда доступна только игроку.");
            return;
        }

        LivingEntity animal = findNearestAnimal(player, 6.0);

        if (animal == null) {
            sender.sendMessage(ChatColor.RED
                    + "Рядом не найдено поддерживаемых животных.");
            return;
        }

        Personality personality =
                plugin.getPersonalityManager().getOrCreate(animal);

        sender.sendMessage(ChatColor.GOLD
                + "===== Информация о животном =====");

        sender.sendMessage(ChatColor.YELLOW
                + "Вид: " + animal.getType());

        sender.sendMessage(ChatColor.GRAY
                + "UUID: " + animal.getUniqueId());

        sendPersonality(sender, personality);
    }

    private void showTraits(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD
                + "===== Характеристики личности =====");

        sender.sendMessage(ChatColor.YELLOW
                + "fear " + ChatColor.GRAY + "- Пугливость");

        sender.sendMessage(ChatColor.YELLOW
                + "curiosity " + ChatColor.GRAY + "- Любопытство");

        sender.sendMessage(ChatColor.YELLOW
                + "courage " + ChatColor.GRAY + "- Смелость");

        sender.sendMessage(ChatColor.YELLOW
                + "sociability " + ChatColor.GRAY + "- Общительность");

        sender.sendMessage(ChatColor.GRAY
                + "Допустимые значения: от 0 до 100.");
    }

    private void handlePersonality(
            CommandSender sender,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED
                    + "Эта команда доступна только игроку.");
            return;
        }

        if (args.length == 1) {
            LivingEntity animal = findNearestAnimal(player, 6.0);

            if (animal == null) {
                sender.sendMessage(ChatColor.RED
                        + "Рядом не найдено поддерживаемых животных.");
                return;
            }

            Personality personality =
                    plugin.getPersonalityManager().getOrCreate(animal);

            sender.sendMessage(ChatColor.GOLD
                    + "Личность: " + animal.getType());

            sendPersonality(sender, personality);
            return;
        }

        if (!requireAdmin(sender)) {
            return;
        }

        LivingEntity animal = findNearestAnimal(player, 6.0);

        if (animal == null) {
            sender.sendMessage(ChatColor.RED
                    + "Рядом не найдено поддерживаемых животных.");
            return;
        }

        if (args[1].equalsIgnoreCase("random")) {
            plugin.getPersonalityManager().randomize(animal);

            sender.sendMessage(ChatColor.GREEN
                    + "Личность животного случайным образом изменена.");
            return;
        }

        if (args[1].equalsIgnoreCase("set")) {
            if (args.length != 4) {
                sender.sendMessage(ChatColor.RED
                        + "Использование: /owai personality set <trait> <value>");
                return;
            }

            String trait = args[2].toLowerCase();

            if (!isValidTrait(trait)) {
                sender.sendMessage(ChatColor.RED
                        + "Неизвестная характеристика.");
                return;
            }

            int value;

            try {
                value = Integer.parseInt(args[3]);
            } catch (NumberFormatException exception) {
                sender.sendMessage(ChatColor.RED
                        + "Значение должно быть целым числом.");
                return;
            }

            if (value < 0 || value > 100) {
                sender.sendMessage(ChatColor.RED
                        + "Значение должно находиться в диапазоне 0–100.");
                return;
            }

            plugin.getPersonalityManager().setTrait(
                    animal,
                    trait,
                    value
            );

            sender.sendMessage(ChatColor.GREEN
                    + "Характеристика "
                    + getTraitName(trait)
                    + " установлена: " + value + ".");
            return;
        }

        sender.sendMessage(ChatColor.RED
                + "Используйте /owai personality или /owai personality random.");
    }

    private void sendPersonality(
            CommandSender sender,
            Personality personality
    ) {
        sender.sendMessage(ChatColor.YELLOW
                + "Пугливость: " + personality.getFear());

        sender.sendMessage(ChatColor.YELLOW
                + "Любопытство: " + personality.getCuriosity());

        sender.sendMessage(ChatColor.YELLOW
                + "Смелость: " + personality.getCourage());

        sender.sendMessage(ChatColor.YELLOW
                + "Общительность: " + personality.getSociability());
    }

    private void showMemory(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD
                + "===== Память животных =====");

        sender.sendMessage(ChatColor.GRAY
                + "Система памяти подключена.");

        sender.sendMessage(ChatColor.GRAY
                + "Данные сохраняются в memory.yml.");

        sender.sendMessage(ChatColor.GRAY
                + "Подробный просмотр воспоминаний будет подключён "
                + "после завершения интерфейса памяти.");
    }

    private void showHerd(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD
                + "===== Стадное поведение =====");

        sender.sendMessage(ChatColor.GRAY
                + "Поддерживаемые виды: коровы, овцы, свиньи, лошади.");

        sender.sendMessage(ChatColor.GRAY
                + "Радиус поиска: "
                + plugin.getConfig().getDouble(
                        "herds.radius",
                        16.0
                ));
    }

    private void showStats(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD
                + "===== Статистика =====");

        sender.sendMessage(ChatColor.YELLOW
                + "Учтено животных: "
                + plugin.getDataStorage().getTrackedCount());

        sender.sendMessage(ChatColor.YELLOW
                + "Поддерживаемых видов: "
                + plugin.getPersonalityManager()
                .getSupportedAnimals().size());

        sender.sendMessage(ChatColor.YELLOW
                + "Состояние: "
                + (plugin.isPaused() ? "Пауза" : "Активен"));
    }

    private void toggleDebug(CommandSender sender) {
        if (!requireAdmin(sender)) {
            return;
        }

        boolean current = plugin.getConfig().getBoolean(
                "debug.enabled",
                false
        );

        plugin.getConfig().set("debug.enabled", !current);
        plugin.saveConfig();

        sender.sendMessage(ChatColor.GREEN
                + "Режим отладки: "
                + (!current ? "включён" : "выключен"));
    }

    private void handlePause(
            CommandSender sender,
            String[] args
    ) {
        if (!requireAdmin(sender)) {
            return;
        }

        if (args.length != 2) {
            sender.sendMessage(ChatColor.RED
                    + "Использование: /owai pause <on|off>");
            return;
        }

        if (args[1].equalsIgnoreCase("on")) {
            plugin.setPaused(true);

            sender.sendMessage(ChatColor.YELLOW
                    + "Поведение животных приостановлено.");
            return;
        }

        if (args[1].equalsIgnoreCase("off")) {
            plugin.setPaused(false);

            sender.sendMessage(ChatColor.GREEN
                    + "Поведение животных возобновлено.");
            return;
        }

        sender.sendMessage(ChatColor.RED
                + "Укажите on или off.");
    }

    private void handleReset(
            CommandSender sender,
            String[] args
    ) {
        if (!requireAdmin(sender)) {
            return;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED
                    + "Сброс доступен только игроку.");
            return;
        }

        if (args.length != 2) {
            sender.sendMessage(ChatColor.RED
                    + "Использование: /owai reset <радиус>");
            return;
        }

        double radius;

        try {
            radius = Double.parseDouble(args[1]);
        } catch (NumberFormatException exception) {
            sender.sendMessage(ChatColor.RED
                    + "Укажите корректный радиус.");
            return;
        }

        if (!Double.isFinite(radius)
                || radius <= 0
                || radius > 100) {
            sender.sendMessage(ChatColor.RED
                    + "Радиус должен быть больше 0 и не больше 100.");
            return;
        }

        UUID playerId = player.getUniqueId();
        ResetRequest previous = resetRequests.get(playerId);

        if (previous == null
                || System.currentTimeMillis() > previous.expiresAt
                || Double.compare(previous.radius, radius) != 0) {

            resetRequests.put(
                    playerId,
                    new ResetRequest(
                            radius,
                            System.currentTimeMillis()
                                    + RESET_CONFIRMATION_TIME
                    )
            );

            sender.sendMessage(ChatColor.YELLOW
                    + "Внимание! Будут изменены личности животных "
                    + "в радиусе " + radius + " блоков.");

            sender.sendMessage(ChatColor.YELLOW
                    + "Для подтверждения повторите: /owai reset "
                    + radius);

            sender.sendMessage(ChatColor.GRAY
                    + "Подтверждение действует 30 секунд.");

            return;
        }

        resetRequests.remove(playerId);

        int changed = 0;

        for (Entity entity : player.getNearbyEntities(
                radius,
                radius,
                radius
        )) {
            if (!(entity instanceof LivingEntity animal)) {
                continue;
            }

            if (!plugin.getPersonalityManager().isSupported(animal)) {
                continue;
            }

            plugin.getPersonalityManager().randomize(animal);
            changed++;
        }

        sender.sendMessage(ChatColor.GREEN
                + "Случайные личности обновлены у животных: "
                + changed + ".");
    }

    private LivingEntity findNearestAnimal(
            Player player,
            double radius
    ) {
        LivingEntity nearest = null;
        double nearestDistance = radius * radius;

        for (Entity entity : player.getNearbyEntities(
                radius,
                radius,
                radius
        )) {
            if (!(entity instanceof LivingEntity animal)) {
                continue;
            }

            if (!plugin.getPersonalityManager().isSupported(animal)) {
                continue;
            }

            double distance = player.getLocation()
                    .distanceSquared(animal.getLocation());

            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = animal;
            }
        }

        return nearest;
    }

    private boolean isValidTrait(String trait) {
        return switch (trait) {
            case "fear", "curiosity", "courage", "sociability" -> true;
            default -> false;
        };
    }

    private String getTraitName(String trait) {
        return switch (trait) {
            case "fear" -> "Пугливость";
            case "curiosity" -> "Любопытство";
            case "courage" -> "Смелость";
            case "sociability" -> "Общительность";
            default -> trait;
        };
    }

    private boolean requireAdmin(CommandSender sender) {
        if (sender.hasPermission(ADMIN_PERMISSION)) {
            return true;
        }

        sender.sendMessage(ChatColor.RED
                + "Недостаточно прав. Требуется "
                + ADMIN_PERMISSION + ".");
        return false;
    }

    private static final class ResetRequest {

        private final double radius;
        private final long expiresAt;

        private ResetRequest(double radius, long expiresAt) {
            this.radius = radius;
            this.expiresAt = expiresAt;
        }
    }
}
