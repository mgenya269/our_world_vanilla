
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
import org.bukkit.inventory.ItemType;

import java.util.List;

public final class OWEBootstrap implements PluginBootstrap {

    @Override
    public void bootstrap(BootstrapContext context) {

        context.getLifecycleManager().registerEventHandler(
                RegistryEvents.compose(RegistryKey.ENCHANTMENT),
                event -> {

                    var pickaxes =
                            event.getOrCreateTag(ItemTypeTagKeys.PICKAXES);

                    var shovels =
                            event.getOrCreateTag(ItemTypeTagKeys.SHOVELS);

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

                    register(
                            event,
                            "bur",
                            "Бур",
                            pickaxes
                    );

                    register(
                            event,
                            "excavator",
                            "Экскаватор",
                            shovels
                    );

                    register(
                            event,
                            "autosmelt",
                            "Автоплавка",
                            allTools
                    );

                    register(
                            event,
                            "magnet",
                            "Магнит",
                            allTools
                    );
                }
        );
    }

    private void register(
            io.papermc.paper.registry.event.RegistryComposeEvent<
                    org.bukkit.enchantments.Enchantment,
                    EnchantmentRegistryEntry.Builder
                    > event,
            String id,
            String name,
            io.papermc.paper.registry.set.RegistryKeySet<ItemType> items
    ) {

        event.registry().register(
                EnchantmentKeys.create(Key.key("ourworld", id)),
                builder -> builder
                        .description(
                                Component.text(name)
                                        .color(NamedTextColor.GOLD)
                                        .decorate(TextDecoration.BOLD)
                        )
                        .supportedItems(items)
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
}
