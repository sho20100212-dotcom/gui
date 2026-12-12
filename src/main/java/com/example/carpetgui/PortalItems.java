package com.example.carpetgui;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

/**
 * ネザーポータルとエンドポータルをアイテムとして登録し、
 * クリエイティブインベントリ・/give・スポイト（中クリック）・設置に対応させるクラス。
 */
public final class PortalItems {

    /** true の場合、黒曜石の枠なしで設置したネザーポータルも隣接更新で壊れなくなります。 */
    public static volatile boolean keepFloatingPortals = true;

    private static boolean registered = false;

    private PortalItems() {}

    public static void register() {
        if (registered) return;
        registered = true;

        RegistryKey<Item> netherKey = RegistryKey.of(RegistryKeys.ITEM, Identifier.ofVanilla("nether_portal"));
        Item netherPortalItem = new BlockItem(Blocks.NETHER_PORTAL,
                new Item.Settings().registryKey(netherKey).useBlockPrefixedTranslationKey()) {
            @Override
            protected BlockState getPlacementState(ItemPlacementContext context) {
                BlockState state = super.getPlacementState(context);
                if (state != null && state.contains(NetherPortalBlock.AXIS)) {
                    return state.with(NetherPortalBlock.AXIS,
                            context.getHorizontalPlayerFacing().rotateYClockwise().getAxis());
                }
                return state;
            }
        };
        Registry.register(Registries.ITEM, netherKey, netherPortalItem);
        Item.BLOCK_ITEMS.put(Blocks.NETHER_PORTAL, netherPortalItem);

        RegistryKey<Item> endKey = RegistryKey.of(RegistryKeys.ITEM, Identifier.ofVanilla("end_portal"));
        Item endPortalItem = new BlockItem(Blocks.END_PORTAL,
                new Item.Settings().registryKey(endKey).useBlockPrefixedTranslationKey());
        Registry.register(Registries.ITEM, endKey, endPortalItem);
        Item.BLOCK_ITEMS.put(Blocks.END_PORTAL, endPortalItem);

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> {
            entries.add(netherPortalItem);
            entries.add(endPortalItem);
        });
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.OPERATOR).register(entries -> {
            entries.add(netherPortalItem);
            entries.add(endPortalItem);
        });
    }
}
