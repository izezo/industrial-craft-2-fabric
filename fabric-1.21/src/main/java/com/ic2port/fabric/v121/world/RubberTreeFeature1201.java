package com.ic2port.fabric.v121.world;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * Generates authentic IC2 Experimental rubber trees:
 * - Spawns strictly on dirt/grass soil (never on leaves or underwater)
 * - Straight trunk with directional wet resin spots (rubber_log_wet)
 * - Compact canopy crowned by the iconic 2-3 block 1x1 leaf spire
 */
public final class RubberTreeFeature1201 extends Feature<DefaultFeatureConfig> {
    private static final Direction[] HORIZONTAL = {
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST
    };

    public RubberTreeFeature1201() {
        super(DefaultFeatureConfig.CODEC);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        BlockPos origin = context.getOrigin();
        Random random = context.getRandom();
        PortConfig cfg = Ic2Config1201.get();
        if (!(world instanceof net.minecraft.server.world.ServerWorld)) {
            if (!cfg.enableWorldGeneration() || !cfg.generateRubberTrees()) {
                return false;
            }
            double chanceFactor = cfg.rubberTreeChanceFactor();
            if (chanceFactor < 1.0 && random.nextDouble() > chanceFactor) {
                return false;
            }
        }

        BlockPos below = origin.down();
        if (origin.getY() <= world.getBottomY() + 1 || origin.getY() + 10 >= topYExclusive(world)) {
            return false;
        }
        BlockState soil = world.getBlockState(below);
        if (!soil.isIn(BlockTags.DIRT)) {
            return false;
        }

        int trunkHeight = 4 + random.nextInt(3); // 4..6 blocks trunk
        int spireHeight = 2 + random.nextInt(2); // 2..3 blocks top spire
        int totalHeight = trunkHeight + 2 + spireHeight;
        if (origin.getY() + totalHeight + 1 >= topYExclusive(world)) {
            return false;
        }

        // Verify clear vertical column & canopy clearance
        for (int y = 0; y <= totalHeight; y++) {
            int radius = y == 0 || y >= trunkHeight + 2 ? 0 : (y <= trunkHeight - 3 ? 1 : (y <= trunkHeight - 1 ? 2 : 1));
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos check = origin.add(dx, y, dz);
                    BlockState existing = world.getBlockState(check);
                    if (!(y == 0 && dx == 0 && dz == 0 && existing.isIn(BlockTags.SAPLINGS))
                            && !canReplace(existing)) {
                        return false;
                    }
                }
            }
        }

        Block plainLog = Registries.BLOCK.get(Identifier.of("ic2port:rubber_log"));
        Block wetLog = Registries.BLOCK.get(Identifier.of("ic2port:rubber_log_wet"));
        Block leavesBlock = Registries.BLOCK.get(Identifier.of("ic2port:rubber_leaves"));
        BlockState leavesState = leavesBlock.getDefaultState()
                .with(LeavesBlock.PERSISTENT, false)
                .with(LeavesBlock.DISTANCE, 1);

        if (soil.isOf(Blocks.GRASS_BLOCK)) {
            setBlockState(world, below, Blocks.DIRT.getDefaultState());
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
                    BlockPos leafPos = origin.add(dx, yOff, dz);
                    if (canReplace(world.getBlockState(leafPos))) {
                        setBlockState(world, leafPos, leavesState);
                    }
                }
            }
        }

        // Characteristic IC2 1x1 spire rising 2-3 blocks above the canopy
        for (int yOff = trunkHeight + 2; yOff < totalHeight; yOff++) {
            BlockPos spirePos = origin.up(yOff);
            if (canReplace(world.getBlockState(spirePos))) {
                setBlockState(world, spirePos, leavesState);
            }
        }

        // Place trunk with directional wet resin spots (at least one above base)
        boolean placedWet = false;
        for (int y = 0; y < trunkHeight; y++) {
            BlockPos logPos = origin.up(y);
            boolean makeWet = y > 0 && (random.nextInt(4) == 0 || (!placedWet && y == trunkHeight - 1));
            BlockState logState;
            if (makeWet) {
                Direction facing = HORIZONTAL[random.nextInt(HORIZONTAL.length)];
                logState = wetLog.getDefaultState()
                        .with(PillarBlock.AXIS, Direction.Axis.Y)
                        .with(RubberLogBlock1201.FACING, facing);
                placedWet = true;
            } else {
                logState = plainLog.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Y);
            }
            setBlockState(world, logPos, logState);
        }

        return true;
    }

    private static int topYExclusive(net.minecraft.world.HeightLimitView world) {
        //? if <1.21.2 {
        return world.getTopY();
        //? } else {
        /*return world.getTopYInclusive() + 1;*/
        //? }
    }

    private static boolean canReplace(BlockState state) {
        return state.getFluidState().isEmpty() && (state.isAir() || state.isIn(BlockTags.LEAVES) || state.isIn(BlockTags.REPLACEABLE));
    }
}
