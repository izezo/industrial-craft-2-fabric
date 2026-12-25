package com.ic2port.fabric.v121.util;

import net.minecraft.block.AbstractBlock;
import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

/** Helper attaching RegistryKey to Block/Item settings on MC 1.21.2+. */
public final class Reg121 {
    private Reg121() { }

    public static AbstractBlock.Settings block(Identifier id, AbstractBlock.Settings settings) {
        //? if >=1.21.2 {
        /*return settings.registryKey(RegistryKey.of(RegistryKeys.BLOCK, id));*/
        //? } else {
        return settings;
        //? }
    }

    public static AbstractBlock.Settings block(String id, AbstractBlock.Settings settings) {
        return block(Identifier.of(id), settings);
    }

    public static AbstractBlock.Settings block(String ns, String path, AbstractBlock.Settings settings) {
        return block(Identifier.of(ns, path), settings);
    }

    public static Item.Settings item(Identifier id, Item.Settings settings) {
        //? if >=1.21.2 {
        /*return settings.registryKey(RegistryKey.of(RegistryKeys.ITEM, id));*/
        //? } else {
        return settings;
        //? }
    }

    public static Item.Settings item(String id, Item.Settings settings) {
        return item(Identifier.of(id), settings);
    }

    public static Item.Settings item(String ns, String path, Item.Settings settings) {
        return item(Identifier.of(ns, path), settings);
    }

    public static Item.Settings blockItem(Identifier id, Item.Settings settings) {
        //? if >=1.21.2 {
        /*return settings.registryKey(RegistryKey.of(RegistryKeys.ITEM, id)).useBlockPrefixedTranslationKey();*/
        //? } else {
        return item(id, settings);
        //? }
    }

    public static Item.Settings blockItem(String ns, String path, Item.Settings settings) {
        return blockItem(Identifier.of(ns, path), settings);
    }
}
