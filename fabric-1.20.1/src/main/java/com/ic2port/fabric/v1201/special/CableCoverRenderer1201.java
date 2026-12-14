package com.ic2port.fabric.v1201.special;

import net.minecraft.client.render.*;
import net.minecraft.client.render.block.entity.*;
import net.minecraft.client.util.math.MatrixStack;

public final class CableCoverRenderer1201 implements BlockEntityRenderer<CableAppearance1201> {
    private final BlockEntityRendererFactory.Context context;
    public CableCoverRenderer1201(BlockEntityRendererFactory.Context context) { this.context = context; }
    @Override public void render(CableAppearance1201 entity, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, int overlay) {
        if (entity.cover != null) {
            context.getRenderManager().renderBlockAsEntity(entity.cover, matrices, consumers, light, overlay);
        } else if (entity.foamed) {
            net.minecraft.block.Block wall = net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port:construction_foam_wall"));
            if (wall != net.minecraft.block.Blocks.AIR) {
                context.getRenderManager().renderBlockAsEntity(wall.getDefaultState(), matrices, consumers, light, overlay);
            }
        }
    }
}
