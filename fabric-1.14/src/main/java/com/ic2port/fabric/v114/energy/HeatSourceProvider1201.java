package com.ic2port.fabric.v114.energy;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Block entity emitting Heat Units (hU) from one or more faces. */
public interface HeatSourceProvider1201 {
    int requestHeat(Direction onSideOfSource, int maxHu);

    static int pullFromSide(World world, BlockPos receiverPos, Direction sideOnReceiver, int maxHu) {
        if (world == null || sideOnReceiver == null || maxHu <= 0) return 0;
        BlockPos neighborPos = receiverPos.offset(sideOnReceiver);
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, neighborPos)) return 0;
        BlockEntity be = world.getBlockEntity(neighborPos);
        if (be instanceof HeatSourceProvider1201) { HeatSourceProvider1201 source = (HeatSourceProvider1201) (be); 
            return source.requestHeat(sideOnReceiver.getOpposite(), maxHu);
        }
        return 0;
    }

    static int pullAdjacentHeat(World world, BlockPos receiverPos, int maxHu) {
        if (world == null || maxHu <= 0) return 0;
        int total = 0;
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = receiverPos.offset(dir);
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, neighborPos)) continue;
            BlockEntity be = world.getBlockEntity(neighborPos);
            if (be instanceof HeatSourceProvider1201) { HeatSourceProvider1201 source = (HeatSourceProvider1201) (be); 
                int pulled = source.requestHeat(dir.getOpposite(), maxHu - total);
                total += pulled;
                if (total >= maxHu) break;
            }
        }
        return total;
    }
}
