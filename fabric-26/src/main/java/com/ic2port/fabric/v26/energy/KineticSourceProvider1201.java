package com.ic2port.fabric.v26.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Block entity emitting Kinetic Units (kU) from one or more faces. */
public interface KineticSourceProvider1201 {
    int requestKinetic(Direction onSideOfSource, int maxKu);

    static int pullFromSide(Level world, BlockPos receiverPos, Direction sideOnReceiver, int maxKu) {
        if (world == null || sideOnReceiver == null || maxKu <= 0) return 0;
        BlockPos neighborPos = receiverPos.relative(sideOnReceiver);
        if (!world.hasChunkAt(neighborPos)) return 0;
        BlockEntity be = world.getBlockEntity(neighborPos);
        if (be instanceof KineticSourceProvider1201 source) {
            return source.requestKinetic(sideOnReceiver.getOpposite(), maxKu);
        }
        return 0;
    }

    static int pullAdjacentKinetic(Level world, BlockPos receiverPos, int maxKu) {
        if (world == null || maxKu <= 0) return 0;
        int total = 0;
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = receiverPos.relative(dir);
            if (!world.hasChunkAt(neighborPos)) continue;
            BlockEntity be = world.getBlockEntity(neighborPos);
            if (be instanceof KineticSourceProvider1201 source) {
                int pulled = source.requestKinetic(dir.getOpposite(), maxKu - total);
                total += pulled;
                if (total >= maxKu) break;
            }
        }
        return total;
    }
}
