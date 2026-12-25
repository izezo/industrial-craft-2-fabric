package com.ic2port.fabric.v1202.block;

import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;

/** Machine blocks use their JSON models rather than an entity renderer. */
public abstract class ModelBlockWithEntity1201 extends BlockWithEntity {
    protected ModelBlockWithEntity1201(Settings settings) { super(settings); }

    @Override public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }
}
