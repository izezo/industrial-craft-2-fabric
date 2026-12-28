package com.ic2port.fabric.v115.world;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v115.config.Ic2Config1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PillarBlock;
import com.ic2port.fabric.v115.util.Reg119;
import net.minecraft.tag.BlockTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
/*mc-rng*/import java.util.Random;
import net.minecraft.world.IWorld;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;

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
        super(DefaultFeatureConfig::deserialize);
    }

    @Override
    public boolean generate(IWorld world, ChunkGenerator<? extends net.minecraft.world.gen.chunk.ChunkGeneratorConfig> generator, Random random, BlockPos origin, DefaultFeatureConfig config) {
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
        if (origin.getY() <= 0 + 1 || origin.getY() + 10 >= 256) {
            return false;
        }
        BlockState soil = world.getBlockState(below);
        if (!com.ic2port.fabric.v115.util.Misc116.isDirt116(soil)) {
            return false;
        }

        int trunkHeight = 4 + random.nextInt(3); // 4..6 blocks trunk
        int spireHeight = 2 + random.nextInt(2); // 2..3 blocks top spire
        int totalHeight = trunkHeight + 2 + spireHeight;
        if (origin.getY() + totalHeight + 1 >= 256) {
            return false;
        }

        // Verify clear vertical column & canopy clearance
        for (int y = 0; y <= totalHeight; y++) {
            int radius = y == 0 || y >= trunkHeight + 2 ? 0 : (y <= trunkHeight - 3 ? 1 : (y <= trunkHeight - 1 ? 2 : 1));
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos check = origin.add(dx, y, dz);
                    BlockState existing = world.getBlockState(check);
                    if (!(y == 0 && dx == 0 && dz == 0 && existing.matches(BlockTags.SAPLINGS))
                            && !canReplace(existing)) {
                        return false;
                    }
                }
            }
        }

        Block plainLog = Reg119.BLOCK.get(new Identifier("ic2port:rubber_log"));
        Block wetLog = Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_wet"));
        Block leavesBlock = Reg119.BLOCK.get(new Identifier("ic2port:rubber_leaves"));
        BlockState leavesState = leavesBlock.getDefaultState()
                .with(LeavesBlock.PERSISTENT, false)
                .with(LeavesBlock.DISTANCE, 1);

        if (com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.GRASS_BLOCK)) {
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

    private static boolean canReplace(BlockState state) {
        return state.getFluidState().isEmpty() && (state.isAir() || state.matches(BlockTags.LEAVES) || state.getMaterial().isReplaceable());
    }
}
