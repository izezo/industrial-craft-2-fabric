package com.ic2port.fabric.v115.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.sapling.SaplingGenerator;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.IWorld;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.BranchedTreeFeatureConfig;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FeatureConfig;
import net.minecraft.world.gen.foliage.BlobFoliagePlacer;
import net.minecraft.world.gen.stateprovider.SimpleBlockStateProvider;

import java.util.Random;

/** MC 1.15.2 SaplingGenerator growing authentic IC2 rubber trees (with wet resin spots and leaf spire). */
public final class RubberSaplingGenerator1201 extends SaplingGenerator {
    @Override
    protected ConfiguredFeature<BranchedTreeFeatureConfig, ?> createTreeFeature(Random random, boolean bees) {
        return Feature.NORMAL_TREE.configure(new BranchedTreeFeatureConfig.Builder(
                new SimpleBlockStateProvider(Registry.BLOCK.get(new Identifier("ic2port:rubber_log")).getDefaultState()),
                new SimpleBlockStateProvider(Registry.BLOCK.get(new Identifier("ic2port:rubber_leaves")).getDefaultState()),
                new BlobFoliagePlacer(2, 0))
                .baseHeight(4)
                .heightRandA(2)
                .foliageHeight(3)
                .noVines()
                .build());
    }

    @Override
    public boolean generate(IWorld world, ChunkGenerator<?> chunkGenerator, BlockPos pos, BlockState state, Random random) {
        return OreGeneration1201.RUBBER_TREE_FEATURE.generate(world, chunkGenerator, random, pos, FeatureConfig.DEFAULT);
    }
}
