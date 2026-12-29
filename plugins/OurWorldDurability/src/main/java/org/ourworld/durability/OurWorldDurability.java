
package org.ourworld.durability;

import io.papermc.paper.event.entity.EntityDamageItemEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class OurWorldDurability extends JavaPlugin implements Listener {

    private static final int BREAK_PROTECTION = 2;
    private static final int ELYTRA_WARNING = 30;

    // Основной инвентарь + хотбар.
    private static final int STORAGE_SLOTS = 36;

    // Слоты экипировки и второй руки.
    private static final int LAST_EQUIPMENT_SLOT = 40;

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("OurWorldDurability enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("OurWorldDurability disabled.");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityDamageItem(EntityDamageItemEvent event) {

        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        ItemStack eventItem = event.getItem();

        if (eventItem == null || eventItem.getType().isAir()) {
            return;
        }

        Material material = eventItem.getType();

        int maxDurability = material.getMaxDurability();

        if (maxDurability <= 0 || event.getDamage() <= 0) {
            return;
        }

        // Обычная броня должна ломаться самостоятельно.
        // Элитра обрабатывается отдельно.
        if (isArmor(material)) {
            return;
        }

        ItemMeta eventMeta = eventItem.getItemMeta();

        if (!(eventMeta instanceof Damageable damageable)) {
            return;
        }

        int currentDamage = damageable.getDamage();

        int remainingBefore = maxDurability - currentDamage;
        int remainingAfter = remainingBefore - event.getDamage();

        // Предупреждение для элитры при пересечении отметки 30.
        if (material == Material.ELYTRA
                && remainingBefore > ELYTRA_WARNING
                && remainingAfter <= ELYTRA_WARNING) {

            player.playSound(
                    player.getLocation(),
                    Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                    0.8f,
                    0.7f
            );
        }

        // Пока после получения урона останется больше 2,
        // предмет продолжает использоваться обычно.
        if (remainingAfter > BREAK_PROTECTION) {
            return;
        }

        PlayerInventory inventory = player.getInventory();

        // Ищем именно повреждаемый предмет.
        Slot damagedSlot = findDamagedSlot(inventory, eventItem);

        if (damagedSlot == null) {
            getLogger().warning(
                    "Could not safely locate damaged item for "
                            + player.getName()
            );
            return;
        }

        ItemStack damagedItem = damagedSlot.get();

        // Отменяем поломку.
        event.setCancelled(true);

        // Сохраняем старому предмету ровно 2 единицы прочности.
        setDamage(
                damagedItem,
                maxDurability - BREAK_PROTECTION
        );

        // Ищем замену той же категории.
        Slot replacementSlot = findReplacement(
                inventory,
                damagedItem,
                damagedSlot
        );

        if (replacementSlot != null) {

            ItemStack replacement = replacementSlot.get();

            // Меняем предметы местами.
            replacementSlot.set(damagedItem);
            damagedSlot.set(replacement);

            player.updateInventory();

            return;
        }

        // Если замены нет, убираем предмет из исходного слота.
        damagedSlot.set(null);

        // Ищем свободное место во всём основном инвентаре.
        // Слоты брони и второй руки сюда не входят.
        int freeSlot = findFreeStorageSlot(
                inventory,
                damagedSlot
        );

        if (freeSlot != -1) {

            inventory.setItem(freeSlot, damagedItem);

        } else {

            // Если инвентарь полностью заполнен,
            // выбрасываем сохранённый предмет рядом с игроком.
            player.getWorld().dropItemNaturally(
                    player.getLocation(),
                    damagedItem
            );
        }

        player.updateInventory();
    }

    /**
     * Находит повреждаемый предмет.
     *
     * Сначала проверяется совпадение объекта.
     * Если объект отличается, допускается поиск по содержимому,
     * но только при наличии ровно одного совпадения.
     */
    private Slot findDamagedSlot(
            PlayerInventory inventory,
            ItemStack target
    ) {

        // Сначала точное совпадение объекта.
        for (int i = 0; i <= LAST_EQUIPMENT_SLOT; i++) {

            ItemStack current = inventory.getItem(i);

            if (current == target) {
                return new Slot(inventory, i);
            }
        }

        // Затем безопасный поиск по содержимому.
        Slot found = null;
        int matches = 0;

        for (int i = 0; i <= LAST_EQUIPMENT_SLOT; i++) {

            ItemStack current = inventory.getItem(i);

            if (sameStack(current, target)) {
                found = new Slot(inventory, i);
                matches++;
            }
        }

        // Если есть несколько одинаковых предметов,
        // не выбираем случайный.
        return matches == 1 ? found : null;
    }

    /**
     * Ищет подходящую замену в хотбаре и основном инвентаре.
     */
    private Slot findReplacement(
            PlayerInventory inventory,
            ItemStack damagedItem,
            Slot damagedSlot
    ) {

        String category = getCategory(damagedItem.getType());

        for (int i = 0; i < STORAGE_SLOTS; i++) {

            Slot candidateSlot = new Slot(inventory, i);

            if (candidateSlot.equals(damagedSlot)) {
                continue;
            }

            ItemStack candidate = candidateSlot.get();

            if (candidate == null || candidate.getType().isAir()) {
                continue;
            }

            if (candidate.getAmount() != 1) {
                continue;
            }

            if (!getCategory(candidate.getType()).equals(category)) {
                continue;
            }

            int candidateMax = candidate.getType().getMaxDurability();

            if (candidateMax <= 0) {
                continue;
            }

            // Не используем в качестве замены предмет,
            // у которого уже осталось 2 единицы прочности или меньше.
            ItemMeta meta = candidate.getItemMeta();

            if (!(meta instanceof Damageable candidateDamage)) {
                continue;
            }

            int candidateRemaining =
                    candidateMax - candidateDamage.getDamage();

            if (candidateRemaining <= BREAK_PROTECTION) {
                continue;
            }

            return candidateSlot;
        }

        return null;
    }

    /**
     * Ищет свободный слот для повреждённого предмета.
     *
     * Проверяются только слоты 0–35.
     * Исходный слот исключается, чтобы предмет не остался
     * в прежнем месте, если он находился в руке.
     */
    private int findFreeStorageSlot(
            PlayerInventory inventory,
            Slot damagedSlot
    ) {

        for (int i = 0; i < STORAGE_SLOTS; i++) {

            if (damagedSlot.getIndex() == i) {
                continue;
            }

            ItemStack current = inventory.getItem(i);

            if (current == null || current.getType().isAir()) {
                return i;
            }
        }

        return -1;
    }

    /**
     * Устанавливает прочность предмета.
     */
    private void setDamage(ItemStack item, int damage) {

        ItemMeta meta = item.getItemMeta();

        if (!(meta instanceof Damageable damageable)) {
            return;
        }

        damageable.setDamage(Math.max(0, damage));
        item.setItemMeta(meta);
    }

    /**
     * Проверяет, относится ли предмет к обычной броне.
     */
    private boolean isArmor(Material material) {

        String name = material.name();

        return name.endsWith("_HELMET")
                || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS")
                || name.equals("TURTLE_HELMET");
    }

    /**
     * Определяет категорию предмета.
     *
     * Материалы внутри одной категории взаимозаменяемы.
     */
    private String getCategory(Material material) {

        String name = material.name();

        if (name.endsWith("_PICKAXE")) return "PICKAXE";
        if (name.endsWith("_AXE")) return "AXE";
        if (name.endsWith("_SHOVEL")) return "SHOVEL";
        if (name.endsWith("_HOE")) return "HOE";
        if (name.endsWith("_SWORD")) return "SWORD";

        if (name.equals("ELYTRA")) return "ELYTRA";
        if (name.equals("SHIELD")) return "SHIELD";
        if (name.equals("BOW")) return "BOW";
        if (name.equals("CROSSBOW")) return "CROSSBOW";
        if (name.equals("TRIDENT")) return "TRIDENT";
        if (name.equals("FISHING_ROD")) return "FISHING_ROD";
        if (name.equals("SHEARS")) return "SHEARS";
        if (name.equals("FLINT_AND_STEEL")) return "FLINT_AND_STEEL";
        if (name.equals("BRUSH")) return "BRUSH";
        if (name.equals("MACE")) return "MACE";

        // Для остальных предметов с прочностью
        // замена возможна только на тот же материал.
        return "MATERIAL:" + name;
    }

    /**
     * Сравнивает два предмета с учётом количества.
     */
    private boolean sameStack(ItemStack first, ItemStack second) {

        if (first == null || second == null) {
            return false;
        }

        return first.getAmount() == second.getAmount()
                && first.isSimilar(second);
    }

    /**
     * Представляет конкретный слот инвентаря.
     */
    private static final class Slot {

        private final PlayerInventory inventory;
        private final int index;

        private Slot(PlayerInventory inventory, int index) {
            this.inventory = inventory;
            this.index = index;
        }

        private ItemStack get() {
            return inventory.getItem(index);
        }

        private void set(ItemStack item) {
            inventory.setItem(index, item);
        }

        private int getIndex() {
            return index;
        }

        @Override
        public boolean equals(Object object) {

            if (!(object instanceof Slot other)) {
                return false;
            }

            return inventory == other.inventory
                    && index == other.index;
        }

        @Override
        public int hashCode() {
            return 31 * System.identityHashCode(inventory) + index;
        }
    }
}
