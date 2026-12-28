package com.ic2port.fabric.v26.special;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Renders Obscurator-applied texture cover over Construction Foam Walls. */
public final class CfWallRenderer1201 implements BlockEntityRenderer<CfWallBlockEntity1201, CfWallRenderer1201.State> {
    private final BlockModelResolver blockModelResolver;

    public static final class State extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState {
        public final BlockModelRenderState modelState = new BlockModelRenderState();
        public boolean hasCover;
        public int renderLight;
    }

    public CfWallRenderer1201(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CfWallBlockEntity1201 entity, State state, float tickProgress,
            net.minecraft.world.phys.Vec3 cameraPos,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.hasCover = entity.cover != null;
        state.renderLight = state.lightCoords;
        if (entity.cover != null) {
            blockModelResolver.update(state.modelState, entity.cover, BlockDisplayContext.create());
            if (entity.getLevel() != null) {
                int bestBlock = 0;
                int bestSky = 0;
                for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                    var adj = entity.getBlockPos().relative(dir);
                    if (!entity.getLevel().hasChunk(adj.getX() >> 4, adj.getZ() >> 4)) continue;
                    //? if <26.2 {
                    int packed = net.minecraft.client.renderer.LevelRenderer.getLightCoords(entity.getLevel(), adj);
                    //? } else {
                    /*int packed = net.minecraft.util.LightCoordsUtil.getLightCoords(entity.getLevel(), adj);*///? }
                    bestBlock = Math.max(bestBlock, net.minecraft.util.LightCoordsUtil.block(packed));
                    bestSky = Math.max(bestSky, net.minecraft.util.LightCoordsUtil.sky(packed));
                }
                state.renderLight = net.minecraft.util.LightCoordsUtil.pack(bestBlock, bestSky);
            }
        } else {
            state.modelState.clear();
        }
    }

    @Override
    public void submit(State state, PoseStack matrices,
            net.minecraft.client.renderer.SubmitNodeCollector queue,
            net.minecraft.client.renderer.state.level.CameraRenderState cameraState) {
        if (state.hasCover) {
            matrices.pushPose();
            matrices.translate(0.5, 0.5, 0.5);
            matrices.scale(1.002f, 1.002f, 1.002f);
            matrices.translate(-0.5, -0.5, -0.5);
            state.modelState.submit(matrices, queue, state.renderLight, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0);
            matrices.popPose();
        }
    }
}
