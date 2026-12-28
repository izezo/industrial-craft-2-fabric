package com.ic2port.fabric.v114.world;

import net.minecraft.block.BlockState;
import net.minecraft.block.sapling.SaplingGenerator;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorld;
import net.minecraft.world.gen.feature.AbstractTreeFeature;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.FeatureConfig;

import java.util.Random;

/** MC 1.14.4 SaplingGenerator growing authentic IC2 rubber trees (with wet resin spots and leaf spire). */
public final class RubberSaplingGenerator1201 extends SaplingGenerator {
    @Override
    protected AbstractTreeFeature<DefaultFeatureConfig> createTreeFeature(Random random) {
        return null;
    }

    @Override
    public boolean generate(IWorld world, BlockPos pos, BlockState state, Random random) {
        return OreGeneration1201.RUBBER_TREE_FEATURE.generate(world, null, random, pos, FeatureConfig.DEFAULT);
    }
}
