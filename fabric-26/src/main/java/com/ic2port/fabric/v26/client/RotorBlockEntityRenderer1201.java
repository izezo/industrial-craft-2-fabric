package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.machine.GeneratorBlock1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

/** Renders 3D textured rotating windmill / waterwheel rotor blades on IC2 kinetic wind & water generators. */
public final class RotorBlockEntityRenderer1201 implements BlockEntityRenderer<GeneratorBlockEntity1201, RotorBlockEntityRenderer1201.State> {
    private static final Map<String, Identifier> TEXTURE_CACHE = new ConcurrentHashMap<>();

    public static final class State extends net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState {
        public boolean shouldRender;
        public Direction facing = Direction.NORTH;
        public int renderLight;
        public float angle;
        public Identifier texture;
        public float radius;
        public float bladeHalfW;
    }

    public RotorBlockEntityRenderer1201(BlockEntityRendererProvider.Context context) { }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GeneratorBlockEntity1201 entity, State state, float tickDelta,
            net.minecraft.world.phys.Vec3 cameraPos,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(entity, state, tickDelta, cameraPos, crumblingOverlay);
        String id = entity.generatorId();
        state.shouldRender = ("wind_kinetic_generator".equals(id) || "water_kinetic_generator".equals(id)) && entity.hasInstalledRotor();
        if (!state.shouldRender) return;
        BlockState bs = entity.getBlockState();
        state.facing = bs.hasProperty(GeneratorBlock1201.FACING) ? bs.getValue(GeneratorBlock1201.FACING) : Direction.NORTH;
        state.renderLight = entity.getLevel() == null
                ? state.lightCoords
                //? if <26.2 {
                : combineLight(state.lightCoords, LevelRenderer.getLightCoords(entity.getLevel(), entity.getBlockPos().relative(state.facing)));
                //? } else {
                /*: combineLight(state.lightCoords, LightCoordsUtil.getLightCoords(entity.getLevel(), entity.getBlockPos().relative(state.facing)));*///? }
        float speed = entity.spinSpeedDegPerTick();
        long time = entity.getLevel() == null ? 0L : entity.getLevel().getGameTime();
        if (speed > 0.0f) {
            float effectiveDelta = entity.advanceClientRotorAngle(time, tickDelta, speed);
            entity.clientRotorAngle = (entity.clientRotorAngle + effectiveDelta * speed) % 360.0f;
        } else {
            entity.resetClientRotorRenderTick((time % 72000L) + tickDelta);
        }
        state.angle = entity.clientRotorAngle;
        String material = entity.installedRotorMaterial();
        state.texture = TEXTURE_CACHE.computeIfAbsent(material, m ->
                Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "textures/entity/rotor/" + m + "_rotor_model.png"));
        state.radius = entity.rotorRadius();
        state.bladeHalfW = Math.max(0.18f, state.radius * 0.14f);
    }

    @Override
    public void submit(State state, PoseStack matrices,
            net.minecraft.client.renderer.SubmitNodeCollector queue,
            net.minecraft.client.renderer.state.level.CameraRenderState cameraState) {
        if (!state.shouldRender || state.texture == null) return;
        int rl = state.renderLight;
        float radius = state.radius;
        float bladeHalfW = state.bladeHalfW;
        matrices.pushPose();
        matrices.translate(0.5, 0.5, 0.5);
        switch (state.facing) {
            case SOUTH -> com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(180.0f));
            case WEST -> com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(90.0f));
            case EAST -> com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(-90.0f));
            default -> { }
        }
        matrices.translate(0.0, 0.0, -0.56);
        com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.ZP.rotationDegrees(state.angle));
        RenderType layer = com.ic2port.fabric.v26.util.Draw121.entityCutoutNoCull(state.texture);
        float hub = 0.20f;
        queue.submitCustomGeometry(matrices, layer, (norm, vc) ->
                drawBox(vc, norm.pose(), norm, -hub, -hub, -0.08f, hub, hub, 0.08f,
                        0.0f, 0.0f, 0.25f, 0.25f, rl, OverlayTexture.NO_OVERLAY));
        for (int blade = 0; blade < 4; blade++) {
            matrices.pushPose();
            com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.ZP.rotationDegrees(blade * 90.0f));
            com.ic2port.fabric.v26.util.World121.rotatePose(matrices, Axis.YP.rotationDegrees(12.0f));
            queue.submitCustomGeometry(matrices, layer, (bNorm, vc) ->
                    drawBox(vc, bNorm.pose(), bNorm,
                            -bladeHalfW, 0.16f, -0.035f,
                            bladeHalfW, radius, 0.035f,
                            0.0f, 0.25f, 0.5f, 1.0f, rl, OverlayTexture.NO_OVERLAY));
            matrices.popPose();
        }
        matrices.popPose();
    }

    @Override public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override public int getViewDistance() {
        return 128;
    }

    private static int combineLight(int a, int b) {
        int block = Math.max(LightCoordsUtil.block(a),
                LightCoordsUtil.block(b));
        int sky = Math.max(LightCoordsUtil.sky(a),
                LightCoordsUtil.sky(b));
        return LightCoordsUtil.pack(block, sky);
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat, PoseStack.Pose norm,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        quad(vc, mat, norm, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, u0, v0, u1, v1, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, PoseStack.Pose norm,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        vc.addVertex(mat, x1, y1, z1).setColor(1f, 1f, 1f, 1f).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x2, y2, z2).setColor(1f, 1f, 1f, 1f).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x3, y3, z3).setColor(1f, 1f, 1f, 1f).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, x4, y4, z4).setColor(1f, 1f, 1f, 1f).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(norm, nx, ny, nz);
    }
}
