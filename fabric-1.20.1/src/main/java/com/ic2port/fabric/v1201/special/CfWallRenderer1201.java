package com.ic2port.fabric.v1201.special;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;

/** Renders Obscurator-applied texture cover over Construction Foam Walls. */
public final class CfWallRenderer1201 implements BlockEntityRenderer<CfWallBlockEntity1201> {
    private final BlockEntityRendererFactory.Context context;

    public CfWallRenderer1201(BlockEntityRendererFactory.Context context) {
        this.context = context;
    }

    @Override
    public void render(CfWallBlockEntity1201 entity, float delta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        if (entity.cover != null) {
            context.getRenderManager().renderBlockAsEntity(entity.cover, matrices, consumers, light, overlay);
        }
    }
}
