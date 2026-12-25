package com.ic2port.fabric.v26.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Block entity emitting Heat Units (hU) from one or more faces. */
public interface HeatSourceProvider1201 {
    int requestHeat(Direction onSideOfSource, int maxHu);

    static int pullFromSide(Level world, BlockPos receiverPos, Direction sideOnReceiver, int maxHu) {
        if (world == null || sideOnReceiver == null || maxHu <= 0) return 0;
        BlockPos neighborPos = receiverPos.relative(sideOnReceiver);
        if (!world.hasChunkAt(neighborPos)) return 0;
        BlockEntity be = world.getBlockEntity(neighborPos);
        if (be instanceof HeatSourceProvider1201 source) {
            return source.requestHeat(sideOnReceiver.getOpposite(), maxHu);
        }
        return 0;
    }

    static int pullAdjacentHeat(Level world, BlockPos receiverPos, int maxHu) {
        if (world == null || maxHu <= 0) return 0;
        int total = 0;
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = receiverPos.relative(dir);
            if (!world.hasChunkAt(neighborPos)) continue;
            BlockEntity be = world.getBlockEntity(neighborPos);
            if (be instanceof HeatSourceProvider1201 source) {
                int pulled = source.requestHeat(dir.getOpposite(), maxHu - total);
                total += pulled;
                if (total >= maxHu) break;
            }
        }
        return total;
    }
}
