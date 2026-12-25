package com.ic2port.fabric.v26.util;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Helper attaching RegistryKey to Block/Item settings on MC 1.21.2+. */
public final class Reg121 {
    private Reg121() { }

    public static BlockBehaviour.Properties block(Identifier id, BlockBehaviour.Properties settings) {
        return settings.setId(ResourceKey.create(Registries.BLOCK, id));
    }

    public static BlockBehaviour.Properties block(String id, BlockBehaviour.Properties settings) {
        return block(Identifier.parse(id), settings);
    }

    public static BlockBehaviour.Properties block(String ns, String path, BlockBehaviour.Properties settings) {
        return block(Identifier.fromNamespaceAndPath(ns, path), settings);
    }

    public static Item.Properties item(Identifier id, Item.Properties settings) {
        return settings.setId(ResourceKey.create(Registries.ITEM, id));
    }

    public static Item.Properties item(String id, Item.Properties settings) {
        return item(Identifier.parse(id), settings);
    }

    public static Item.Properties item(String ns, String path, Item.Properties settings) {
        return item(Identifier.fromNamespaceAndPath(ns, path), settings);
    }

    public static Item.Properties blockItem(Identifier id, Item.Properties settings) {
        return settings.setId(ResourceKey.create(Registries.ITEM, id)).useBlockDescriptionPrefix();
    }

    public static Item.Properties blockItem(String ns, String path, Item.Properties settings) {
        return blockItem(Identifier.fromNamespaceAndPath(ns, path), settings);
    }
}
