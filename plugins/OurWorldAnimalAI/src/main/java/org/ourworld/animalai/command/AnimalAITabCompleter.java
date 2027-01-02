
package org.ourworld.animalai.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AnimalAITabCompleter implements TabCompleter {

    private static final String ADMIN_PERMISSION =
            "ourworld.animalai.admin";

    private static final List<String> PUBLIC_COMMANDS = List.of(
            "help",
            "info",
            "inspect",
            "traits",
            "personality",
            "memory",
            "herd",
            "stats"
    );

    private static final List<String> ADMIN_COMMANDS = List.of(
            "reload",
            "debug",
            "pause",
            "reset"
    );

    private static final List<String> TRAITS = List.of(
            "fear",
            "curiosity",
            "courage",
            "sociability"
    );

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        if (args.length == 1) {
            List<String> commands = new ArrayList<>(PUBLIC_COMMANDS);

            if (sender.hasPermission(ADMIN_PERMISSION)) {
                commands.addAll(ADMIN_COMMANDS);
            }

            return filter(commands, args[0]);
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase("personality")) {

            List<String> options = new ArrayList<>();
            options.add("set");

            if (sender.hasPermission(ADMIN_PERMISSION)) {
                options.add("random");
            }

            return filter(options, args[1]);
        }

        if (args.length == 3
                && args[0].equalsIgnoreCase("personality")
                && args[1].equalsIgnoreCase("set")) {

            if (!sender.hasPermission(ADMIN_PERMISSION)) {
                return List.of();
            }

            return filter(TRAITS, args[2]);
        }

        if (args.length == 4
                && args[0].equalsIgnoreCase("personality")
                && args[1].equalsIgnoreCase("set")) {

            if (!sender.hasPermission(ADMIN_PERMISSION)) {
                return List.of();
            }

            return filter(
                    List.of("0", "25", "50", "75", "100"),
                    args[3]
            );
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase("pause")) {

            if (!sender.hasPermission(ADMIN_PERMISSION)) {
                return List.of();
            }

            return filter(
                    List.of("on", "off"),
                    args[1]
            );
        }

        if (args.length == 2
                && args[0].equalsIgnoreCase("reset")) {

            if (!sender.hasPermission(ADMIN_PERMISSION)) {
                return List.of();
            }

            return filter(
                    List.of("5", "10", "15", "20", "30", "50", "100"),
                    args[1]
            );
        }

        return List.of();
    }

    private List<String> filter(
            List<String> options,
            String input
    ) {
        String prefix = input.toLowerCase(Locale.ROOT);

        return options.stream()
                .filter(option -> option.toLowerCase(Locale.ROOT)
                        .startsWith(prefix))
                .toList();
    }
}
