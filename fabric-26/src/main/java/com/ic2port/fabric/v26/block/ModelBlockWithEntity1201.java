package com.ic2port.fabric.v26.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Machine blocks use their JSON models rather than an entity renderer. */
public abstract class ModelBlockWithEntity1201 extends BaseEntityBlock {
    protected ModelBlockWithEntity1201(Properties settings) { super(settings); }

    //? if <26.3 {
    @Override protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }
    //? }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
