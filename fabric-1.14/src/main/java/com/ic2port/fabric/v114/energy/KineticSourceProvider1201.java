package com.ic2port.fabric.v114.energy;

import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** Block entity emitting Kinetic Units (kU) from one or more faces. */
public interface KineticSourceProvider1201 {
    int requestKinetic(Direction onSideOfSource, int maxKu);

    static int pullFromSide(World world, BlockPos receiverPos, Direction sideOnReceiver, int maxKu) {
        if (world == null || sideOnReceiver == null || maxKu <= 0) return 0;
        BlockPos neighborPos = receiverPos.offset(sideOnReceiver);
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, neighborPos)) return 0;
        BlockEntity be = world.getBlockEntity(neighborPos);
        if (be instanceof KineticSourceProvider1201) { KineticSourceProvider1201 source = (KineticSourceProvider1201) (be); 
            return source.requestKinetic(sideOnReceiver.getOpposite(), maxKu);
        }
        return 0;
    }

    static int pullAdjacentKinetic(World world, BlockPos receiverPos, int maxKu) {
        if (world == null || maxKu <= 0) return 0;
        int total = 0;
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = receiverPos.offset(dir);
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, neighborPos)) continue;
            BlockEntity be = world.getBlockEntity(neighborPos);
            if (be instanceof KineticSourceProvider1201) { KineticSourceProvider1201 source = (KineticSourceProvider1201) (be); 
                int pulled = source.requestKinetic(dir.getOpposite(), maxKu - total);
                total += pulled;
                if (total >= maxKu) break;
            }
        }
        return total;
    }
}
