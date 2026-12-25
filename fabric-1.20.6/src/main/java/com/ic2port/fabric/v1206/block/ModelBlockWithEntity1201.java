package com.ic2port.fabric.v1206.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;

/** Machine blocks use their JSON models rather than an entity renderer. */
public abstract class ModelBlockWithEntity1201 extends BlockWithEntity {
    protected ModelBlockWithEntity1201(Settings settings) { super(settings); }

    @Override protected MapCodec<? extends BlockWithEntity> getCodec() {
        return MapCodec.unit(this);
    }

    @Override public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }
}
