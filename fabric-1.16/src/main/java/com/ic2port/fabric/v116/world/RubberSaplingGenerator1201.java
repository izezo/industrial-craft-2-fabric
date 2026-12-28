package com.ic2port.fabric.v116.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.sapling.SaplingGenerator;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.TreeFeatureConfig;

import java.util.Random;

/** MC 1.16.5 SaplingGenerator growing authentic IC2 rubber trees (with wet resin spots and leaf spire). */
public final class RubberSaplingGenerator1201 extends SaplingGenerator {
    @Override
    protected ConfiguredFeature<TreeFeatureConfig, ?> createTreeFeature(Random random, boolean bees) {
        return null;
    }

    @Override
    public boolean generate(ServerWorld world, ChunkGenerator chunkGenerator, BlockPos pos, BlockState state, Random random) {
        return OreGeneration1201.RUBBER_TREE_FEATURE.generate(world, chunkGenerator, random, pos, DefaultFeatureConfig.INSTANCE);
    }
}
