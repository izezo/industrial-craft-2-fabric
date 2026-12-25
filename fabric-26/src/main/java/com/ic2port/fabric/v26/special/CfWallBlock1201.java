package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Hardened Construction Foam Wall supporting Painter coloring and Obscurator texture disguise. */
public final class CfWallBlock1201 extends ModelBlockWithEntity1201 {
    public CfWallBlock1201(Properties settings) {
        super(settings);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CfWallBlockEntity1201(pos, state);
    }
}
