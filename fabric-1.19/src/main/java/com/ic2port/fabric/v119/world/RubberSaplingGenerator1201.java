package com.ic2port.fabric.v119.world;

import net.minecraft.block.sapling.SaplingGenerator;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.gen.feature.ConfiguredFeature;
//? if <1.19.3 {
/*import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.registry.entry.RegistryEntry;*/
//?}

public final class RubberSaplingGenerator1201 extends SaplingGenerator {
    //? if >=1.19.3 {
    @Override protected RegistryKey<ConfiguredFeature<?, ?>> getTreeFeature(Random random, boolean bees) {
        return RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, new Identifier("ic2port:rubber_tree"));
    }
    //?} else {
    /*private static final RegistryEntry<ConfiguredFeature<DefaultFeatureConfig, ?>> RUBBER_TREE_ENTRY =
            RegistryEntry.of(new ConfiguredFeature<>(OreGeneration1201.RUBBER_TREE_FEATURE, DefaultFeatureConfig.INSTANCE));
    @Override protected RegistryEntry<? extends ConfiguredFeature<?, ?>> getTreeFeature(Random random, boolean bees) {
        return RUBBER_TREE_ENTRY;
    }*/
    //?}
}
