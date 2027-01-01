package org.ourworld.enchantments;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.lang.reflect.Method;
import java.util.*;

public final class OurWorldEnchantments extends JavaPlugin
        implements Listener, CommandExecutor {

    private NamespacedKey enchantKey;

    // Защита от повторной обработки BlockBreakEvent, вызванных самим плагином.
    private final Set<String> processing = new HashSet<>();
    private final Random random = new Random();

    private enum CustomEnchant {
        BUR("bur", "Бур"),
        EXCAVATOR("excavator", "Экскаватор"),
        AUTOSMELT("autosmelt", "Автоплавка"),
        MAGNET("magnet", "Магнит");

        final String id;
        final String display;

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

    @Override
    public void onEnable() {
        enchantKey = new NamespacedKey(this, "custom_enchantments");
        getServer().getPluginManager().registerEvents(this, this);

        if (getCommand("owe") == null) {
            throw new IllegalStateException("Команда owe отсутствует в plugin.yml");
        }
        getCommand("owe").setExecutor(this);

        getLogger().info("OurWorldEnchantments enabled!");
    }

    // Чтение особых зачарований предмета.

    private EnumSet<CustomEnchant> read(ItemStack item) {
        EnumSet<CustomEnchant> result =
                EnumSet.noneOf(CustomEnchant.class);

        if (item == null || !item.hasItemMeta()) {
            return result;
        }

        String raw = item.getItemMeta()
                .getPersistentDataContainer()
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

    // Запись зачарований и отображение в описании.

    private void write(ItemStack item, Set<CustomEnchant> enchants) {
        if (item == null || !item.hasItemMeta()) {
            return;
        }

        ItemMeta meta = item.getItemMeta();

        if (enchants.isEmpty()) {
            meta.getPersistentDataContainer().remove(enchantKey);
        } else {
            String value = String.join(",",
                    enchants.stream().map(e -> e.id).toList());

            meta.getPersistentDataContainer().set(
                    enchantKey,
                    PersistentDataType.STRING,
                    value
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
                lore.add(ChatColor.GOLD.toString()
                        + ChatColor.BOLD
                        + enchant.display);
            }
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
    }

    // Проверка типов инструментов.

    private boolean isTool(Material material) {
        String name = material.name();

        return name.endsWith("_PICKAXE")
                || name.endsWith("_AXE")
                || name.endsWith("_SHOVEL")
                || name.endsWith("_HOE");
    }

    private boolean compatible(Material material, CustomEnchant enchant) {
        String name = material.name();

        return switch (enchant) {
            case BUR -> name.endsWith("_PICKAXE");
            case EXCAVATOR -> name.endsWith("_SHOVEL");
            case AUTOSMELT, MAGNET -> isTool(material);
        };
    }

    // Создание книги.

    private ItemStack makeBook(Set<CustomEnchant> enchants) {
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

    // Команды администратора.

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!sender.hasPermission("ourworld.enchantments.admin")) {
            sender.sendMessage(ChatColor.RED + "Недостаточно прав.");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            sender.sendMessage(ChatColor.GOLD + "Зачарования OUR WORLD:");

            for (CustomEnchant enchant : CustomEnchant.values()) {
                sender.sendMessage(
                        ChatColor.YELLOW + enchant.id
                                + ChatColor.GRAY + " — "
                                + enchant.display
                );
            }
            return true;
        }

        if (args.length >= 3 && args[0].equalsIgnoreCase("give")) {
            Player target = Bukkit.getPlayerExact(args[1]);

            if (target == null) {
                sender.sendMessage(
                        ChatColor.RED + "Игрок должен быть онлайн."
                );
                return true;
            }

            EnumSet<CustomEnchant> selected =
                    EnumSet.noneOf(CustomEnchant.class);

            for (int i = 2; i < args.length; i++) {
                CustomEnchant enchant = CustomEnchant.byId(args[i]);

                if (enchant == null) {
                    sender.sendMessage(
                            ChatColor.RED
                                    + "Неизвестное зачарование: "
                                    + args[i]
                    );
                    return true;
                }
                selected.add(enchant);
            }

            ItemStack book = makeBook(selected);
            Map<Integer, ItemStack> leftovers =
                    target.getInventory().addItem(book);

            leftovers.values().forEach(item ->
                    target.getWorld().dropItemNaturally(
                            target.getLocation(), item
                    )
            );

            sender.sendMessage(
                    ChatColor.GREEN
                            + "Книга выдана игроку "
                            + target.getName()
            );
            return true;
        }

        sender.sendMessage(ChatColor.YELLOW + "/owe list");
        sender.sendMessage(
                ChatColor.YELLOW
                        + "/owe give <ник> <bur|excavator|autosmelt|magnet> [...]"
        );
        return true;
    }

    // Объединение книг и перенос на инструмент через наковальню.

    @EventHandler(priority = EventPriority.HIGHEST)
    public void prepareAnvil(PrepareAnvilEvent event) {
        ItemStack left = event.getInventory().getItem(0);
        ItemStack right = event.getInventory().getItem(1);

        if (left == null || right == null) {
            return;
        }

        EnumSet<CustomEnchant> leftEnchants = read(left);
        EnumSet<CustomEnchant> rightEnchants = read(right);

        if (rightEnchants.isEmpty()) {
            return;
        }

        // Книга + книга.

        if (left.getType() == Material.ENCHANTED_BOOK
                && right.getType() == Material.ENCHANTED_BOOK) {

            EnumSet<CustomEnchant> merged =
                    EnumSet.copyOf(leftEnchants);

            for (CustomEnchant enchant : rightEnchants) {
                if (merged.contains(enchant)) {
                    event.setResult(null);
                    return;
                }
                merged.add(enchant);
            }

            event.setResult(makeBook(merged));
            event.getInventory().setRepairCost(
                    Math.max(1, merged.size())
            );
            return;
        }

        // Книга + инструмент.

        if (!isTool(left.getType())) {
            return;
        }

        EnumSet<CustomEnchant> merged =
                EnumSet.copyOf(leftEnchants);

        for (CustomEnchant enchant : rightEnchants) {
            if (merged.contains(enchant)
                    || !compatible(left.getType(), enchant)) {
                event.setResult(null);
                return;
            }
            merged.add(enchant);
        }

        ItemStack result = left.clone();
        write(result, merged);

        event.setResult(result);
        event.getInventory().setRepairCost(
                Math.max(1, rightEnchants.size() * 2)
        );
    }

    // Автоплавка и магнит при обычной добыче.

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onOrdinaryDrops(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        EnumSet<CustomEnchant> enchants = read(tool);

        boolean auto = enchants.contains(CustomEnchant.AUTOSMELT);
        boolean magnet = enchants.contains(CustomEnchant.MAGNET);

        if (!auto && !magnet) {
            return;
        }

        // Общий обработчик: сначала автоплавка, затем магнит.
        for (org.bukkit.entity.Item entity :
                new ArrayList<>(event.getItems())) {

            ItemStack transformed = applyDropEffects(
                    entity.getItemStack(), auto
            );

            if (magnet) {
                entity.remove();
                giveOrDrop(player, transformed);
            } else {
                entity.setItemStack(transformed);
            }
        }
    }

    // Бур и экскаватор. Внутренние BlockBreakEvent защищены от рекурсии.

    @EventHandler(
            priority = EventPriority.HIGHEST,
            ignoreCancelled = true
    )
    public void onBlockBreak(BlockBreakEvent event) {
        Block center = event.getBlock();
        String centerKey = key(center);

        // Если событие вызвано нашим же 3x3-обработчиком, выходим.
        if (processing.contains(centerKey)) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        EnumSet<CustomEnchant> enchants = read(tool);

        boolean bur = enchants.contains(CustomEnchant.BUR)
                && tool.getType().name().endsWith("_PICKAXE");
        boolean excavator = enchants.contains(CustomEnchant.EXCAVATOR)
                && tool.getType().name().endsWith("_SHOVEL");

        if (!bur && !excavator) {
            return;
        }

        // Поставленный игроком центральный блок ломается ванильным способом.
        if (isPlayerPlaced(center)) {
            return;
        }

        event.setCancelled(true);
        processing.add(centerKey);

        try {
            List<Block> blocks = getArea(
                    center,
                    player.getEyeLocation().getDirection()
            );

            for (Block block : blocks) {
                boolean isCenter = block.equals(center);
                String blockKey = key(block);

                // Защита для соседнего блока ставится ДО вызова события.
                if (!isCenter && !processing.add(blockKey)) {
                    continue;
                }

                try {
                    if (block.getType().isAir()
                            || isPlayerPlaced(block)) {
                        continue;
                    }

                    if (excavator
                            && !isExcavatorBlock(block.getType())) {
                        continue;
                    }

                    if (bur
                            && !Tag.MINEABLE_PICKAXE.isTagged(block.getType())) {
                        continue;
                    }

                    if (!isCenter) {
                        BlockBreakEvent extra =
                                new BlockBreakEvent(block, player);

                        // Наш обработчик увидит blockKey и не запустит второй 3x3.
                        Bukkit.getPluginManager().callEvent(extra);

                        // Учитываем защиту и запреты других плагинов.
                        if (extra.isCancelled()) {
                            continue;
                        }

                        if (block.getType().isAir()
                                || isPlayerPlaced(block)) {
                            continue;
                        }
                    }

                    Collection<ItemStack> drops =
                            block.getDrops(tool, player);

                    // Для каждого блока дроп обрабатывается ровно один раз.
                    processDrops(player, drops, enchants);
                    block.setType(Material.AIR, false);

                    damageTool(tool, player);
                    if (isToolBroken(tool)) {
                        break;
                    }
                } finally {
                    if (!isCenter) {
                        processing.remove(blockKey);
                    }
                }
            }
        } finally {
            processing.remove(centerKey);
        }
    }

    // Плоскость 3x3: горизонтальная при взгляде вверх/вниз,
    // вертикальная при взгляде в сторону.

    private List<Block> getArea(Block center, Vector direction) {
        List<Block> result = new ArrayList<>();

        double x = Math.abs(direction.getX());
        double y = Math.abs(direction.getY());
        double z = Math.abs(direction.getZ());

        if (y > x && y > z) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    result.add(center.getRelative(dx, 0, dz));
                }
            }
        } else if (x > z) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    result.add(center.getRelative(0, dy, dz));
                }
            }
        } else {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    result.add(center.getRelative(dx, dy, 0));
                }
            }
        }

        return result;
    }

    // Блоки, которые может копать экскаватор.

    private boolean isExcavatorBlock(Material material) {
        String name = material.name();

        return name.equals("DIRT")
                || name.equals("GRASS_BLOCK")
                || name.equals("COARSE_DIRT")
                || name.equals("PODZOL")
                || name.equals("MYCELIUM")
                || name.equals("ROOTED_DIRT")
                || name.equals("MUD")
                || name.equals("MUDDY_MANGROVE_ROOTS")
                || name.equals("DIRT_PATH")
                || name.equals("FARMLAND")
                || name.equals("SAND")
                || name.equals("RED_SAND")
                || name.equals("GRAVEL")
                || name.equals("CLAY")
                || name.equals("SNOW_BLOCK")
                || name.equals("SOUL_SAND")
                || name.equals("SOUL_SOIL")
                || name.equals("SUSPICIOUS_SAND")
                || name.equals("SUSPICIOUS_GRAVEL")
                || name.endsWith("_CONCRETE_POWDER");
    }

    // Единая обработка дропа для бура, экскаватора и обычной добычи.

    private void processDrops(
            Player player,
            Collection<ItemStack> drops,
            Set<CustomEnchant> enchants
    ) {
        boolean auto = enchants.contains(CustomEnchant.AUTOSMELT);
        boolean magnet = enchants.contains(CustomEnchant.MAGNET);

        for (ItemStack original : drops) {
            if (original == null || original.getType().isAir()) {
                continue;
            }

            ItemStack transformed = applyDropEffects(original, auto);
            if (transformed == null || transformed.getType().isAir()) {
                continue;
            }

            if (magnet) {
                giveOrDrop(player, transformed);
            } else {
                player.getWorld().dropItemNaturally(
                        player.getLocation(), transformed
                );
            }
        }
    }

    private ItemStack applyDropEffects(
            ItemStack original,
            boolean autoSmelt
    ) {
        if (original == null || original.getType().isAir()) {
            return new ItemStack(Material.AIR);
        }

        ItemStack result = original.clone();

        if (autoSmelt) {
            ItemStack cooked = smelt(result);
            if (cooked != null) {
                result = cooked;
            }
        }

        return result;
    }

    private void giveOrDrop(Player player, ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return;
        }

        Map<Integer, ItemStack> leftovers =
                player.getInventory().addItem(stack.clone());

        leftovers.values().forEach(item ->
                player.getWorld().dropItemNaturally(
                        player.getLocation(), item
                )
        );
    }

    // Поиск рецепта переплавки.

    private ItemStack smelt(ItemStack input) {
        Iterator<Recipe> iterator = Bukkit.recipeIterator();

        while (iterator.hasNext()) {
            Recipe recipe = iterator.next();

            if (recipe instanceof FurnaceRecipe furnace
                    && furnace.getInputChoice().test(input)) {

                ItemStack result = furnace.getResult().clone();
                result.setAmount(
                        result.getAmount() * input.getAmount()
                );
                return result;
            }
        }

        return null;
    }

    // Прочность инструмента.

    private int getDamage(ItemStack tool) {
        if (tool == null || !tool.hasItemMeta()) {
            return 0;
        }

        ItemMeta meta = tool.getItemMeta();
        if (meta instanceof Damageable damageable) {
            return damageable.getDamage();
        }

        return 0;
    }

    private void damageTool(ItemStack tool, Player player) {
        if (!tool.hasItemMeta()) {
            return;
        }

        if (!(tool.getItemMeta() instanceof Damageable damageable)) {
            return;
        }

        int unbreaking =
                tool.getEnchantmentLevel(Enchantment.UNBREAKING);

        if (unbreaking > 0
                && random.nextInt(unbreaking + 1) != 0) {
            return;
        }

        damageable.setDamage(damageable.getDamage() + 1);
        tool.setItemMeta((ItemMeta) damageable);
        player.getInventory().setItemInMainHand(tool);

        if (damageable.getDamage()
                >= tool.getType().getMaxDurability()) {

            player.getInventory().setItemInMainHand(
                    new ItemStack(Material.AIR)
            );

            player.playSound(
                    player.getLocation(),
                    org.bukkit.Sound.ENTITY_ITEM_BREAK,
                    1f,
                    1f
            );
        }
    }

    private boolean isToolBroken(ItemStack tool) {
        int maxDurability = tool.getType().getMaxDurability();
        return maxDurability > 0 && getDamage(tool) >= maxDurability;
    }

    // Проверка блоков, поставленных игроками через OurWorldMining.

    private boolean isPlayerPlaced(Block block) {
        Plugin mining =
                Bukkit.getPluginManager().getPlugin("OurWorldMining");

        if (mining == null || !mining.isEnabled()) {
            return false;
        }

        try {
            Method method = mining.getClass().getMethod(
                    "isPlayerPlaced",
                    Block.class
            );

            return Boolean.TRUE.equals(
                    method.invoke(mining, block)
            );
        } catch (ReflectiveOperationException exception) {
            getLogger().warning(
                    "Не удалось проверить блок через OurWorldMining: "
                            + exception.getMessage()
            );
            return false;
        }
    }

    private String key(Block block) {
        return block.getWorld().getUID()
                + ":"
                + block.getX()
                + ":"
                + block.getY()
                + ":"
                + block.getZ();
    }
}
