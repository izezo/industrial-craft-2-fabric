package com.ic2port.fabric.v121.special;

import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;

/** Renders Obscurator-applied texture cover over Construction Foam Walls. */
//? if <1.21.9 {
public final class CfWallRenderer1201 implements BlockEntityRenderer<CfWallBlockEntity1201> {
    private final BlockEntityRendererFactory.Context context;

    public CfWallRenderer1201(BlockEntityRendererFactory.Context context) {
        this.context = context;
    }

    //? if <1.21.5 {
    @Override
    public void render(CfWallBlockEntity1201 entity, float delta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        renderCf121(entity, delta, matrices, consumers, light, overlay);
    }
    //? } else {
    /*@Override
    public void render(CfWallBlockEntity1201 entity, float delta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay, net.minecraft.util.math.Vec3d cameraPos) {
        renderCf121(entity, delta, matrices, consumers, light, overlay);
    }*/
    //? }
    private void renderCf121(CfWallBlockEntity1201 entity, float delta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        if (entity.cover != null) {
            int renderLight = light;
            if (entity.getWorld() != null) {
                int bestBlock = 0;
                int bestSky = 0;
                for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.values()) {
                    var adj = entity.getPos().offset(dir);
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
            context.getRenderManager().renderBlockAsEntity(entity.cover, matrices, consumers, renderLight, overlay);
            matrices.pop();
        }
    }
}
//? } else {
/*public final class CfWallRenderer1201 implements BlockEntityRenderer<CfWallBlockEntity1201, CfWallRenderer1201.State> {
    public static final class State extends net.minecraft.client.render.block.entity.state.BlockEntityRenderState {
        public net.minecraft.block.BlockState cover;
        public int renderLight;
    }

    public CfWallRenderer1201(BlockEntityRendererFactory.Context context) { }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(CfWallBlockEntity1201 entity, State state, float tickProgress,
            net.minecraft.util.math.Vec3d cameraPos,
            net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.cover = entity.cover;
        state.renderLight = state.lightmapCoordinates;
        if (entity.cover != null && entity.getWorld() != null) {
            int bestBlock = 0;
            int bestSky = 0;
            for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.values()) {
                var adj = entity.getPos().offset(dir);
                if (!entity.getWorld().isChunkLoaded(adj.getX() >> 4, adj.getZ() >> 4)) continue;
                int packed = net.minecraft.client.render.WorldRenderer.getLightmapCoordinates(entity.getWorld(), adj);
                bestBlock = Math.max(bestBlock, net.minecraft.client.render.LightmapTextureManager.getBlockLightCoordinates(packed));
                bestSky = Math.max(bestSky, net.minecraft.client.render.LightmapTextureManager.getSkyLightCoordinates(packed));
            }
            state.renderLight = net.minecraft.client.render.LightmapTextureManager.pack(bestBlock, bestSky);
        }
    }

    @Override
    public void render(State state, MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState cameraState) {
        if (state.cover != null) {
            matrices.push();
            matrices.translate(0.5, 0.5, 0.5);
            matrices.scale(1.002f, 1.002f, 1.002f);
            matrices.translate(-0.5, -0.5, -0.5);
            queue.submitBlock(matrices, state.cover, state.renderLight, net.minecraft.client.render.OverlayTexture.DEFAULT_UV, 0);
            matrices.pop();
        }
    }
}*/
//? }
