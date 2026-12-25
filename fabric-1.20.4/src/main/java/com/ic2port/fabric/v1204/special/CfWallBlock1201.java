package com.ic2port.fabric.v1204.special;

import com.ic2port.fabric.v1204.block.ModelBlockWithEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Hardened Construction Foam Wall supporting Painter coloring and Obscurator texture disguise. */
public final class CfWallBlock1201 extends ModelBlockWithEntity1201 {
    public CfWallBlock1201(Settings settings) {
        super(settings);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CfWallBlockEntity1201(pos, state);
    }
}
