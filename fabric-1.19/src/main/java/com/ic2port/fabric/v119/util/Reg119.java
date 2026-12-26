package com.ic2port.fabric.v119.util;

import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.fluid.Fluid;
import net.minecraft.item.Item;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeature;
//? if >=1.19.3 {
import net.minecraft.registry.DefaultedRegistry;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
//?} else {
/*import net.minecraft.util.registry.DefaultedRegistry;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryKey;*/
//?}

/** Unified registry access for 1.18.2-1.19.4 ({@code Registries} vs {@code Registry}). */
public final class Reg119 {
    //? if >=1.19.3 {
    public static final DefaultedRegistry<Item> ITEM = Registries.ITEM;
    public static final DefaultedRegistry<Block> BLOCK = Registries.BLOCK;
    public static final DefaultedRegistry<Fluid> FLUID = Registries.FLUID;
    public static final Registry<BlockEntityType<?>> BLOCK_ENTITY_TYPE = Registries.BLOCK_ENTITY_TYPE;
    public static final DefaultedRegistry<EntityType<?>> ENTITY_TYPE = Registries.ENTITY_TYPE;
    public static final Registry<SoundEvent> SOUND_EVENT = Registries.SOUND_EVENT;
    public static final Registry<StatusEffect> STATUS_EFFECT = Registries.STATUS_EFFECT;
    public static final Registry<RecipeSerializer<?>> RECIPE_SERIALIZER = Registries.RECIPE_SERIALIZER;
    public static final Registry<ScreenHandlerType<?>> SCREEN_HANDLER = Registries.SCREEN_HANDLER;
    public static final Registry<Feature<?>> FEATURE = Registries.FEATURE;
    public static final RegistryKey<Registry<PlacedFeature>> PLACED_FEATURE_KEY = RegistryKeys.PLACED_FEATURE;
    public static final RegistryKey<Registry<ConfiguredFeature<?, ?>>> CONFIGURED_FEATURE_KEY = RegistryKeys.CONFIGURED_FEATURE;
    public static final RegistryKey<Registry<Item>> ITEM_KEY = RegistryKeys.ITEM;
    public static final RegistryKey<Registry<Block>> BLOCK_KEY = RegistryKeys.BLOCK;
    public static final RegistryKey<Registry<Fluid>> FLUID_KEY = RegistryKeys.FLUID;
    //?} else {
    /*public static final DefaultedRegistry<Item> ITEM = Registry.ITEM;
    public static final DefaultedRegistry<Block> BLOCK = Registry.BLOCK;
    public static final DefaultedRegistry<Fluid> FLUID = Registry.FLUID;
    public static final Registry<BlockEntityType<?>> BLOCK_ENTITY_TYPE = Registry.BLOCK_ENTITY_TYPE;
    public static final DefaultedRegistry<EntityType<?>> ENTITY_TYPE = Registry.ENTITY_TYPE;
    public static final Registry<SoundEvent> SOUND_EVENT = Registry.SOUND_EVENT;
    public static final Registry<StatusEffect> STATUS_EFFECT = Registry.STATUS_EFFECT;
    public static final Registry<RecipeSerializer<?>> RECIPE_SERIALIZER = Registry.RECIPE_SERIALIZER;
    public static final Registry<ScreenHandlerType<?>> SCREEN_HANDLER = Registry.SCREEN_HANDLER;
    public static final Registry<Feature<?>> FEATURE = Registry.FEATURE;
    public static final RegistryKey<Registry<PlacedFeature>> PLACED_FEATURE_KEY = Registry.PLACED_FEATURE_KEY;
    public static final RegistryKey<Registry<ConfiguredFeature<?, ?>>> CONFIGURED_FEATURE_KEY = Registry.CONFIGURED_FEATURE_KEY;
    public static final RegistryKey<Registry<Item>> ITEM_KEY = Registry.ITEM_KEY;
    public static final RegistryKey<Registry<Block>> BLOCK_KEY = Registry.BLOCK_KEY;
    public static final RegistryKey<Registry<Fluid>> FLUID_KEY = Registry.FLUID_KEY;*/
    //?}

    private Reg119() { }

    public static <T> T register(Registry<? super T> registry, Identifier id, T value) {
        return Registry.register(registry, id, value);
    }

    public static SoundEvent soundEvent(Identifier id) {
        //? if >=1.19.3 {
        return SoundEvent.of(id);
        //?} else {
        /*return new SoundEvent(id);*/
        //?}
    }
}
