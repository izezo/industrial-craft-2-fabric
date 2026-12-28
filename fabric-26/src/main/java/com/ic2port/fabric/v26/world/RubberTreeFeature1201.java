package com.ic2port.fabric.v26.world;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
//? if <26.3 {
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
//? }

/**
 * Generates authentic IC2 Experimental rubber trees:
 * - Spawns strictly on dirt/grass soil (never on leaves or underwater)
 * - Straight trunk with directional wet resin spots (rubber_log_wet)
 * - Compact canopy crowned by the iconic 2-3 block 1x1 leaf spire
 */
//? if <26.3 {
public final class RubberTreeFeature1201 extends Feature<NoneFeatureConfiguration> {
//? } else {
/*public final class RubberTreeFeature1201 implements Feature {
    public static final com.mojang.serialization.MapCodec<RubberTreeFeature1201> CODEC =
            com.mojang.serialization.MapCodec.unit(RubberTreeFeature1201::new);

    @Override
    public com.mojang.serialization.MapCodec<? extends Feature> codec() {
        return CODEC;
    }*///? }
    private static final Direction[] HORIZONTAL = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    //? if <26.3 {
    public RubberTreeFeature1201() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel world = context.level();
        BlockPos origin = context.origin();
        RandomSource random = context.random();
    //? } else {
    /*public RubberTreeFeature1201() {
    }

    @Override
    public boolean place(WorldGenLevel world, net.minecraft.world.level.chunk.ChunkGenerator generator, RandomSource random, BlockPos origin) {*///? }
        PortConfig cfg = Ic2Config1201.get();
        if (!(world instanceof net.minecraft.server.level.ServerLevel)) {
            if (!cfg.enableWorldGeneration() || !cfg.generateRubberTrees()) {
                return false;
            }
            double chanceFactor = cfg.rubberTreeChanceFactor();
            if (chanceFactor < 1.0 && random.nextDouble() > chanceFactor) {
                return false;
            }
        }

        BlockPos below = origin.below();
        if (origin.getY() <= world.getMinY() + 1 || origin.getY() + 10 >= (world.getMaxY() + 1)) {
            return false;
        }
        BlockState soil = world.getBlockState(below);
        if (!soil.is(BlockTags.DIRT) && !soil.is(BlockTags.GRASS_BLOCKS)) {
            return false;
        }

        int trunkHeight = 4 + random.nextInt(3); // 4..6 blocks trunk
        int spireHeight = 2 + random.nextInt(2); // 2..3 blocks top spire
        int totalHeight = trunkHeight + 2 + spireHeight;
        if (origin.getY() + totalHeight + 1 >= (world.getMaxY() + 1)) {
            return false;
        }

        // Verify clear vertical column & canopy clearance
        for (int y = 0; y <= totalHeight; y++) {
            int radius = y == 0 || y >= trunkHeight + 2 ? 0 : (y <= trunkHeight - 3 ? 1 : (y <= trunkHeight - 1 ? 2 : 1));
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos check = origin.offset(dx, y, dz);
                    BlockState existing = world.getBlockState(check);
                    if (!(y == 0 && dx == 0 && dz == 0 && existing.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, Identifier.withDefaultNamespace("saplings"))))
                            && !canReplace(existing)) {
                        return false;
                    }
                }
            }
        }

        Block plainLog = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log"));
        Block wetLog = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log_wet"));
        Block leavesBlock = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_leaves"));
        BlockState leavesState = leavesBlock.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, false)
                .setValue(LeavesBlock.DISTANCE, 1);

        if (soil.is(Blocks.GRASS_BLOCK)) {
            setBlock(world, below, Blocks.DIRT.defaultBlockState());
        }

        // Place leaf canopy before/around trunk top:
        // Rows relative to origin: [trunkHeight - 2 .. trunkHeight + 1]
        for (int yOff = trunkHeight - 2; yOff <= trunkHeight + 1; yOff++) {
            int maxR = yOff <= trunkHeight - 1 ? 2 : 1;
            for (int dx = -maxR; dx <= maxR; dx++) {
                for (int dz = -maxR; dz <= maxR; dz++) {
                    if (dx == 0 && dz == 0 && yOff < trunkHeight) continue;
                    // Trim outer corners of 5x5 layers, plus small random outer rounding
                    if (maxR == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    if (maxR == 1 && Math.abs(dx) == 1 && Math.abs(dz) == 1
                            && yOff == trunkHeight + 1 && random.nextInt(3) == 0) continue;
                    BlockPos leafPos = origin.offset(dx, yOff, dz);
                    if (canReplace(world.getBlockState(leafPos))) {
                        setBlock(world, leafPos, leavesState);
                    }
                }
            }
        }

        // Characteristic IC2 1x1 spire rising 2-3 blocks above the canopy
        for (int yOff = trunkHeight + 2; yOff < totalHeight; yOff++) {
            BlockPos spirePos = origin.above(yOff);
            if (canReplace(world.getBlockState(spirePos))) {
                setBlock(world, spirePos, leavesState);
            }
        }

        // Place trunk with directional wet resin spots (at least one above base)
        boolean placedWet = false;
        for (int y = 0; y < trunkHeight; y++) {
            BlockPos logPos = origin.above(y);
            boolean makeWet = y > 0 && (random.nextInt(4) == 0 || (!placedWet && y == trunkHeight - 1));
            BlockState logState;
            if (makeWet) {
                Direction facing = HORIZONTAL[random.nextInt(HORIZONTAL.length)];
                logState = wetLog.defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)
                        .setValue(RubberLogBlock1201.FACING, facing);
                placedWet = true;
            } else {
                logState = plainLog.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
            }
            setBlock(world, logPos, logState);
        }

        return true;
    }

    private static boolean canReplace(BlockState state) {
        return state.getFluidState().isEmpty() && (state.isAir() || state.is(BlockTags.LEAVES) || state.is(BlockTags.REPLACEABLE));
    }
}
