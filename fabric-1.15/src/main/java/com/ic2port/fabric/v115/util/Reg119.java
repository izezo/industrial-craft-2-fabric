package com.ic2port.fabric.v115.util;

import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.container.ContainerType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.fluid.Fluid;
import net.minecraft.item.Item;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.DefaultedRegistry;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.gen.feature.Feature;

/** Unified MC 1.15.2 registry access matching Reg119 signatures. */
public final class Reg119 {
    public static final DefaultedRegistry<Item> ITEM = Registry.ITEM;
    public static final DefaultedRegistry<Block> BLOCK = Registry.BLOCK;
    public static final DefaultedRegistry<Fluid> FLUID = Registry.FLUID;
    public static final Registry<BlockEntityType<?>> BLOCK_ENTITY_TYPE = Registry.BLOCK_ENTITY_TYPE;
    public static final DefaultedRegistry<EntityType<?>> ENTITY_TYPE = Registry.ENTITY_TYPE;
    public static final Registry<SoundEvent> SOUND_EVENT = Registry.SOUND_EVENT;
    public static final Registry<StatusEffect> STATUS_EFFECT = Registry.STATUS_EFFECT;
    public static final Registry<RecipeSerializer<?>> RECIPE_SERIALIZER = Registry.RECIPE_SERIALIZER;
    public static final Registry<ContainerType<?>> SCREEN_HANDLER = Registry.CONTAINER;
    public static final Registry<Feature<?>> FEATURE = Registry.FEATURE;

    private Reg119() { }

    public static <T> T register(Registry<? super T> registry, Identifier id, T value) {
        return Registry.register(registry, id, value);
    }

    public static boolean containsId(Registry<?> registry, Identifier id) {
        return registry != null && id != null && registry.getIds().contains(id);
    }

    public static SoundEvent soundEvent(Identifier id) {
        return new SoundEvent(id);
    }
}
