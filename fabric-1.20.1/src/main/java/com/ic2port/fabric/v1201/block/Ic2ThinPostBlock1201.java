package com.ic2port.fabric.v1201.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

/** Thin vertical column/fence block preserving empty blockstate variants. */
public final class Ic2ThinPostBlock1201 extends Block {
    private static final VoxelShape POST_SHAPE = Block.createCuboidShape(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

    public Ic2ThinPostBlock1201(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return POST_SHAPE;
    }
}
