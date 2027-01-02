
package org.ourworld.enchantments;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.data.EnchantmentRegistryEntry;
import io.papermc.paper.registry.event.RegistryEvents;
import io.papermc.paper.registry.keys.EnchantmentKeys;
import io.papermc.paper.registry.keys.ItemTypeKeys;
import io.papermc.paper.registry.keys.tags.ItemTypeTagKeys;
import io.papermc.paper.registry.set.RegistrySet;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.inventory.EquipmentSlotGroup;

import java.util.List;

public final class OWEBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {

        context.getLifecycleManager().registerEventHandler(
                RegistryEvents.compose(RegistryKey.ENCHANTMENT),
                event -> {

                    var allTools = RegistrySet.keySet(
                            RegistryKey.ITEM,
                            List.of(
                                    ItemTypeKeys.WOODEN_PICKAXE,
                                    ItemTypeKeys.STONE_PICKAXE,
                                    ItemTypeKeys.IRON_PICKAXE,
                                    ItemTypeKeys.GOLDEN_PICKAXE,
                                    ItemTypeKeys.DIAMOND_PICKAXE,
                                    ItemTypeKeys.NETHERITE_PICKAXE,

                                    ItemTypeKeys.WOODEN_AXE,
                                    ItemTypeKeys.STONE_AXE,
                                    ItemTypeKeys.IRON_AXE,
                                    ItemTypeKeys.GOLDEN_AXE,
                                    ItemTypeKeys.DIAMOND_AXE,
                                    ItemTypeKeys.NETHERITE_AXE,

                                    ItemTypeKeys.WOODEN_SHOVEL,
                                    ItemTypeKeys.STONE_SHOVEL,
                                    ItemTypeKeys.IRON_SHOVEL,
                                    ItemTypeKeys.GOLDEN_SHOVEL,
                                    ItemTypeKeys.DIAMOND_SHOVEL,
                                    ItemTypeKeys.NETHERITE_SHOVEL,

                                    ItemTypeKeys.WOODEN_HOE,
                                    ItemTypeKeys.STONE_HOE,
                                    ItemTypeKeys.IRON_HOE,
                                    ItemTypeKeys.GOLDEN_HOE,
                                    ItemTypeKeys.DIAMOND_HOE,
                                    ItemTypeKeys.NETHERITE_HOE
                            )
                    );

                    event.registry().register(
                            EnchantmentKeys.create(Key.key("ourworld:bur")),
                            builder -> builder
                                    .description(
                                            Component.text("Бур")
                                                    .color(NamedTextColor.GOLD)
                                                    .decorate(TextDecoration.BOLD)
                                    )
                                    .supportedItems(
                                            event.getOrCreateTag(
                                                    ItemTypeTagKeys.PICKAXES
                                            )
                                    )
                                    .weight(10)
                                    .maxLevel(1)
                                    .minimumCost(
                                            EnchantmentRegistryEntry.EnchantmentCost.of(1, 1)
                                    )
                                    .maximumCost(
                                            EnchantmentRegistryEntry.EnchantmentCost.of(3, 1)
                                    )
                                    .anvilCost(1)
                                    .activeSlots(EquipmentSlotGroup.MAINHAND)
                    );

                    event.registry().register(
                            EnchantmentKeys.create(Key.key("ourworld:excavator")),
                            builder -> builder
                                    .description(
                                            Component.text("Экскаватор")
                                                    .color(NamedTextColor.GOLD)
                                                    .decorate(TextDecoration.BOLD)
                                    )
                                    .supportedItems(
                                            event.getOrCreateTag(
                                                    ItemTypeTagKeys.SHOVELS
                                            )
                                    )
                                    .weight(10)
                                    .maxLevel(1)
                                    .minimumCost(
                                            EnchantmentRegistryEntry.EnchantmentCost.of(1, 1)
                                    )
                                    .maximumCost(
                                            EnchantmentRegistryEntry.EnchantmentCost.of(3, 1)
                                    )
                                    .anvilCost(1)
                                    .activeSlots(EquipmentSlotGroup.MAINHAND)
                    );

                    event.registry().register(
                            EnchantmentKeys.create(Key.key("ourworld:autosmelt")),
                            builder -> builder
                                    .description(
                                            Component.text("Автоплавка")
                                                    .color(NamedTextColor.GOLD)
                                                    .decorate(TextDecoration.BOLD)
                                    )
                                    .supportedItems(allTools)
                                    .weight(10)
                                    .maxLevel(1)
                                    .minimumCost(
                                            EnchantmentRegistryEntry.EnchantmentCost.of(1, 1)
                                    )
                                    .maximumCost(
                                            EnchantmentRegistryEntry.EnchantmentCost.of(3, 1)
                                    )
                                    .anvilCost(1)
                                    .activeSlots(EquipmentSlotGroup.MAINHAND)
                    );

                    event.registry().register(
                            EnchantmentKeys.create(Key.key("ourworld:magnet")),
                            builder -> builder
                                    .description(
                                            Component.text("Магнит")
                                                    .color(NamedTextColor.GOLD)
                                                    .decorate(TextDecoration.BOLD)
                                    )
                                    .supportedItems(allTools)
                                    .weight(10)
                                    .maxLevel(1)
                                    .minimumCost(
                                            EnchantmentRegistryEntry.EnchantmentCost.of(1, 1)
                                    )
                                    .maximumCost(
                                            EnchantmentRegistryEntry.EnchantmentCost.of(3, 1)
                                    )
                                    .anvilCost(1)
                                    .activeSlots(EquipmentSlotGroup.MAINHAND)
                    );
                }
        );
    }
}
