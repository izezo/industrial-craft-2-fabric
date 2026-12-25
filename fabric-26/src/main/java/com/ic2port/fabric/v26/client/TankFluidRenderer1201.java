package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v26.fluid.TankBlockEntity1201;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Renders 3D fluid fill level inside IC2 fluid tanks using the live stitched fluid sprite. */
public final class TankFluidRenderer1201 implements BlockEntityRenderer<TankBlockEntity1201, TankFluidRenderer1201.State> {
    public static final class State extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState {
        public boolean shouldRender;
        public float ratio;
        public TextureAtlasSprite sprite;
        public float r, g, b;
        public int renderLight;
    }

    public TankFluidRenderer1201(BlockEntityRendererProvider.Context context) { }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TankBlockEntity1201 entity, State state, float tickProgress,
            net.minecraft.world.phys.Vec3 cameraPos,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(entity, state, tickProgress, cameraPos, crumblingOverlay);
        state.shouldRender = !entity.tank.isResourceBlank() && entity.tank.getAmount() > 0 && entity.capacity() > 0;
        if (!state.shouldRender) return;
        state.ratio = Math.max(0.05f, Math.min(1.0f, (float) entity.tank.getAmount() / (float) entity.capacity()));
        Fluid fluid = entity.tank.getResource().getFluid();
        state.sprite = com.ic2port.fabric.v26.util.Draw121.fluidSprite(fluid);
        int rgb = com.ic2port.fabric.v26.util.Draw121.fluidColor(fluid);
        state.r = ((rgb >>> 16) & 0xFF) / 255.0f;
        state.g = ((rgb >>> 8) & 0xFF) / 255.0f;
        state.b = (rgb & 0xFF) / 255.0f;
        state.renderLight = fluid.defaultFluidState().createLegacyBlock().getLightEmission() > 0
                ? LightCoordsUtil.FULL_BRIGHT
                : (entity.getLevel() == null
                        ? state.lightCoords
                        //? if <26.2 {
                        : combineLight(state.lightCoords, LevelRenderer.getLightCoords(entity.getLevel(), entity.getBlockPos().above())));
                        //? } else {
                        /*: combineLight(state.lightCoords, LightCoordsUtil.getLightCoords(entity.getLevel(), entity.getBlockPos().above())));*///? }
    }

    @Override
    public void submit(State state, PoseStack matrices,
            net.minecraft.client.renderer.SubmitNodeCollector queue,
            net.minecraft.client.renderer.state.level.CameraRenderState cameraState) {
        if (!state.shouldRender || state.sprite == null) return;
        float ratio = state.ratio;
        float minU = state.sprite.getU0();
        float maxU = state.sprite.getU1();
        float minV = state.sprite.getV0();
        float maxV = state.sprite.getV1();
        float sideMaxV = minV + (maxV - minV) * ratio;
        float min = 0.126f, max = 0.874f, y0 = 0.0635f, y1 = y0 + ratio * 0.873f;
        float r = state.r, g = state.g, b = state.b, a = 0.88f;
        int rl = state.renderLight;
        queue.submitCustomGeometry(matrices, com.ic2port.fabric.v26.util.Draw121.entityTranslucent(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS), (norm, vc) -> {
            Matrix4f mat = norm.pose();
            quad(vc, mat, norm, min, y1, min, min, y1, max, max, y1, max, max, y1, min,
                    minU, minV, maxU, maxV, r, g, b, a, rl, 0, 1, 0);
            quad(vc, mat, norm, min, y0, min, min, y1, min, max, y1, min, max, y0, min,
                    minU, sideMaxV, maxU, minV, r * 0.9f, g * 0.9f, b * 0.9f, a, rl, 0, 0, -1);
            quad(vc, mat, norm, max, y0, max, max, y1, max, min, y1, max, min, y0, max,
                    minU, sideMaxV, maxU, minV, r * 0.9f, g * 0.9f, b * 0.9f, a, rl, 0, 0, 1);
            quad(vc, mat, norm, min, y0, max, min, y1, max, min, y1, min, min, y0, min,
                    minU, sideMaxV, maxU, minV, r * 0.85f, g * 0.85f, b * 0.85f, a, rl, -1, 0, 0);
            quad(vc, mat, norm, max, y0, min, max, y1, min, max, y1, max, max, y0, max,
                    minU, sideMaxV, maxU, minV, r * 0.85f, g * 0.85f, b * 0.85f, a, rl, 1, 0, 0);
        });
    }

    private static int combineLight(int a, int b) {
        int block = Math.max(LightCoordsUtil.block(a),
                LightCoordsUtil.block(b));
        int sky = Math.max(LightCoordsUtil.sky(a),
                LightCoordsUtil.sky(b));
        return LightCoordsUtil.pack(block, sky);
    }

    private static int fluidColor(Fluid fluid) {
        if (fluid instanceof Ic2FluidType1201 type) return type.getColor();
        return 0xFFFFFF;
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose norm,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float u0, float v0, float u1, float v1,
            float r, float g, float b, float a, int light, float nx, float ny, float nz) {
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x4, y4, z4).setColor(r, g, b, a).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(norm, nx, ny, nz);
    }
}
