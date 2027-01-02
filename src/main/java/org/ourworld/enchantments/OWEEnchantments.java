
package org.ourworld.enchantments;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.keys.EnchantmentKeys;
import net.kyori.adventure.key.Key;
import org.bukkit.enchantments.Enchantment;

public final class OWEEnchantments {

    private OWEEnchantments() {
    }

    public static final var BUR =
            EnchantmentKeys.create(Key.key("ourworld", "bur"));

    public static final var EXCAVATOR =
            EnchantmentKeys.create(Key.key("ourworld", "excavator"));

    public static final var AUTOSMELT =
            EnchantmentKeys.create(Key.key("ourworld", "autosmelt"));

    public static final var MAGNET =
            EnchantmentKeys.create(Key.key("ourworld", "magnet"));

    public static Enchantment getBur() {
        return get(BUR);
    }

    public static Enchantment getExcavator() {
        return get(EXCAVATOR);
    }

    public static Enchantment getAutoSmelt() {
        return get(AUTOSMELT);
    }

    public static Enchantment getMagnet() {
        return get(MAGNET);
    }

    private static Enchantment get(
            io.papermc.paper.registry.TypedKey<Enchantment> key
    ) {
        return RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT)
                .getOrThrow(key);
    }
}
