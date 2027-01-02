package org.ourworld.enchantments;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.keys.EnchantmentKeys;
import io.papermc.paper.registry.keys.ItemTypeKeys;
import io.papermc.paper.registry.set.RegistrySet;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;

import java.util.List;

public final class OWEBootstrap implements PluginBootstrap {

    private static final TypedKey<Enchantment> BUR_KEY =
            EnchantmentKeys.create(Key.key("ourworld:bur"));
    private static final TypedKey<Enchantment> EXCAVATOR_KEY =
            EnchantmentKeys.create(Key.key("ourworld:excavator"));
    private static final TypedKey<Enchantment> AUTOSMELT_KEY =
            EnchantmentKeys.create(Key.key("ourworld:autosmelt"));
    private static final TypedKey<Enchantment> MAGNET_KEY =
            EnchantmentKeys.create(Key.key("ourworld:magnet"));

    @Override
    public void bootstrap(BootstrapContext context) {
        var pickaxes = RegistrySet.keySet(
                RegistryKey.ITEM,
                List.of(
                        ItemTypeKeys.WOODEN_PICKAXE,
                        ItemTypeKeys.STONE_PICKAXE,
                        ItemTypeKeys.COPPER_PICKAXE,
                        ItemTypeKeys.IRON_PICKAXE,
                        ItemTypeKeys.GOLDEN_PICKAXE,
                        ItemTypeKeys.DIAMOND_PICKAXE,
                        ItemTypeKeys.NETHERITE_PICKAXE
                )
        );

        var shovels = RegistrySet.keySet(
                RegistryKey.ITEM,
                List.of(
                        ItemTypeKeys.WOODEN_SHOVEL,
                        ItemTypeKeys.STONE_SHOVEL,
                        ItemTypeKeys.COPPER_SHOVEL,
                        ItemTypeKeys.IRON_SHOVEL,
                        ItemTypeKeys.GOLDEN_SHOVEL,
                        ItemTypeKeys.DIAMOND_SHOVEL,
                        ItemTypeKeys.NETHERITE_SHOVEL
                )
        );

        var allTools = RegistrySet.keySet(
                RegistryKey.ITEM,
                List.of(
                        ItemTypeKeys.WOODEN_PICKAXE,
                        ItemTypeKeys.STONE_PICKAXE,
                        ItemTypeKeys.COPPER_PICKAXE,
                        ItemTypeKeys.IRON_PICKAXE,
                        ItemTypeKeys.GOLDEN_PICKAXE,
                        ItemTypeKeys.DIAMOND_PICKAXE,
                        ItemTypeKeys.NETHERITE_PICKAXE,

                        ItemTypeKeys.WOODEN_AXE,
                        ItemTypeKeys.STONE_AXE,
                        ItemTypeKeys.COPPER_AXE,
                        ItemTypeKeys.IRON_AXE,
                        ItemTypeKeys.GOLDEN_AXE,
                        ItemTypeKeys.DIAMOND_AXE,
                        ItemTypeKeys.NETHERITE_AXE,

                        ItemTypeKeys.WOODEN_SHOVEL,
                        ItemTypeKeys.STONE_SHOVEL,
                        ItemTypeKeys.COPPER_SHOVEL,
                        ItemTypeKeys.IRON_SHOVEL,
                        ItemTypeKeys.GOLDEN_SHOVEL,
                        ItemTypeKeys.DIAMOND_SHOVEL,
                        ItemTypeKeys.NETHERITE_SHOVEL,

                        ItemTypeKeys.WOODEN_HOE,
                        ItemTypeKeys.STONE_HOE,
                        ItemTypeKeys.COPPER_HOE,
                        ItemTypeKeys.IRON_HOE,
                        ItemTypeKeys.GOLDEN_HOE,
                        ItemTypeKeys.DIAMOND_HOE,
                        ItemTypeKeys.NETHERITE_HOE
                )
        );

        var burConflicts = RegistrySet.keySet(
                RegistryKey.ENCHANTMENT,
                List.of(EXCAVATOR_KEY)
        );
        var excavatorConflicts = RegistrySet.keySet(
                RegistryKey.ENCHANTMENT,
                List.of(BUR_KEY)
        );

        context.getLifecycleManager().registerEventHandler(
                RegistryEvents.ENCHANTMENT.compose(),
                event -> {
                    event.registry().register(BUR_KEY, builder -> base(builder, "Бур")
                            .supportedItems(pickaxes)
                            .exclusiveWith(burConflicts));

                    event.registry().register(EXCAVATOR_KEY, builder -> base(builder, "Экскаватор")
                            .supportedItems(shovels)
                            .exclusiveWith(excavatorConflicts));

                    event.registry().register(AUTOSMELT_KEY, builder -> base(builder, "Автоплавка")
                            .supportedItems(allTools));

                    event.registry().register(MAGNET_KEY, builder -> base(builder, "Магнит")
                            .supportedItems(allTools));
                }
        );
    }

    private static EnchantmentRegistryEntry.Builder base(
            EnchantmentRegistryEntry.Builder builder,
            String name
    ) {
        return builder
                .description(Component.text(name)
                        .color(NamedTextColor.GOLD)
                        .decorate(TextDecoration.BOLD))
                .weight(1)
                .maxLevel(1)
                .minimumCost(EnchantmentRegistryEntry.EnchantmentCost.of(1, 1))
                .maximumCost(EnchantmentRegistryEntry.EnchantmentCost.of(3, 1))
                .anvilCost(1)
                .activeSlots(EquipmentSlotGroup.MAINHAND);
    }
}
