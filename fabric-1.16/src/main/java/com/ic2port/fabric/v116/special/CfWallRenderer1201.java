package com.ic2port.fabric.v116.special;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;

/** Renders Obscurator-applied texture cover over Construction Foam Walls. */
public final class CfWallRenderer1201 extends BlockEntityRenderer<CfWallBlockEntity1201> {
    public CfWallRenderer1201(BlockEntityRenderDispatcher dispatcher) {
        super(dispatcher);
    }

    @Override
    public void render(CfWallBlockEntity1201 entity, float delta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        if (entity.cover != null) {
            int renderLight = light;
            if (entity.getWorld() != null) {
                int bestBlock = 0;
                int bestSky = 0;
                for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.values()) {
                    net.minecraft.util.math.BlockPos adj = entity.getPos().offset(dir);
                    if (!entity.getWorld().isChunkLoaded(adj.getX() >> 4, adj.getZ() >> 4)) continue;
                    int packed = net.minecraft.client.render.WorldRenderer.getLightmapCoordinates(entity.getWorld(), adj);
                    bestBlock = Math.max(bestBlock, net.minecraft.client.render.LightmapTextureManager.getBlockLightCoordinates(packed));
                    bestSky = Math.max(bestSky, net.minecraft.client.render.LightmapTextureManager.getSkyLightCoordinates(packed));
                }
                renderLight = net.minecraft.client.render.LightmapTextureManager.pack(bestBlock, bestSky);
            }
            matrices.push();
            matrices.translate(0.5, 0.5, 0.5);
            matrices.scale(1.002f, 1.002f, 1.002f);
            matrices.translate(-0.5, -0.5, -0.5);
            net.minecraft.client.MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(entity.cover, matrices, consumers, renderLight, overlay);
            matrices.pop();
        }
    }
}
