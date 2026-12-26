package com.ic2port.fabric.v116.world;

import net.minecraft.block.sapling.SaplingGenerator;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.feature.size.TwoLayersFeatureSize;
import net.minecraft.world.gen.foliage.BlobFoliagePlacer;
import net.minecraft.world.gen.stateprovider.SimpleBlockStateProvider;
import net.minecraft.world.gen.trunk.StraightTrunkPlacer;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.Random;

/** MC 1.16.5 SaplingGenerator returning a configured rubber tree feature. */
public final class RubberSaplingGenerator1201 extends SaplingGenerator {
    @Override
    protected ConfiguredFeature<TreeFeatureConfig, ?> createTreeFeature(Random random, boolean bees) {
        return Feature.TREE.configure(new TreeFeatureConfig.Builder(
                new SimpleBlockStateProvider(Registry.BLOCK.get(new Identifier("ic2port:rubber_log")).getDefaultState()),
                new SimpleBlockStateProvider(Registry.BLOCK.get(new Identifier("ic2port:rubber_leaves")).getDefaultState()),
                new BlobFoliagePlacer(net.minecraft.world.gen.UniformIntDistribution.of(2),
                        net.minecraft.world.gen.UniformIntDistribution.of(0), 3),
                new StraightTrunkPlacer(4, 2, 0),
                new TwoLayersFeatureSize(1, 0, 1))
                .ignoreVines()
                .build());
    }
}
