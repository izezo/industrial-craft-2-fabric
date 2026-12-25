package com.ic2port.fabric.v121.client;

import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.machine.GeneratorBlock1201;
import com.ic2port.fabric.v121.machine.GeneratorBlockEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Renders 3D textured rotating windmill / waterwheel rotor blades on IC2 kinetic wind & water generators. */
//? if <1.21.9 {
public final class RotorBlockEntityRenderer1201 implements BlockEntityRenderer<GeneratorBlockEntity1201> {
    private static final Map<String, Identifier> TEXTURE_CACHE = new ConcurrentHashMap<>();

    public RotorBlockEntityRenderer1201(BlockEntityRendererFactory.Context context) { }

    //? if <1.21.5 {
    @Override
    public void render(GeneratorBlockEntity1201 entity, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        renderRotor121(entity, tickDelta, matrices, consumers, light, overlay);
    }
    //? } else {
    /*@Override
    public void render(GeneratorBlockEntity1201 entity, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay, net.minecraft.util.math.Vec3d cameraPos) {
        renderRotor121(entity, tickDelta, matrices, consumers, light, overlay);
    }*/
    //? }

    private void renderRotor121(GeneratorBlockEntity1201 entity, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        String id = entity.generatorId();
        if (!"wind_kinetic_generator".equals(id) && !"water_kinetic_generator".equals(id)) {
            return;
        }
        if (!entity.hasInstalledRotor()) {
            return;
        }
        BlockState state = entity.getCachedState();
        Direction facing = state.contains(GeneratorBlock1201.FACING) ? state.get(GeneratorBlock1201.FACING) : Direction.NORTH;
        int renderLight = entity.getWorld() == null
                ? light
                : combineLight(light, WorldRenderer.getLightmapCoordinates(entity.getWorld(), entity.getPos().offset(facing)));
        float speed = entity.spinSpeedDegPerTick();
        long time = entity.getWorld() == null ? 0L : entity.getWorld().getTime();
        if (speed > 0.0f) {
            float effectiveDelta = entity.advanceClientRotorAngle(time, tickDelta, speed);
            entity.clientRotorAngle = (entity.clientRotorAngle + effectiveDelta * speed) % 360.0f;
        } else {
            entity.resetClientRotorRenderTick((time % 72000L) + tickDelta);
        }
        float angle = entity.clientRotorAngle;

        String material = entity.installedRotorMaterial();
        Identifier texture = TEXTURE_CACHE.computeIfAbsent(material, m ->
                Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/rotor/" + m + "_rotor_model.png"));
        float radius = entity.rotorRadius();
        float bladeHalfW = Math.max(0.18f, radius * 0.14f);

        matrices.push();
        matrices.translate(0.5, 0.5, 0.5);
        switch (facing) {
            case SOUTH -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
            case WEST -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
            case EAST -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0f));
            default -> { }
        }
        matrices.translate(0.0, 0.0, -0.56);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
        Matrix4f mat = matrices.peek().getPositionMatrix();
        MatrixStack.Entry norm = matrices.peek();

        // Volumetric 3D rotor hub axle box
        float hub = 0.20f;
        drawBox(vc, mat, norm, -hub, -hub, -0.08f, hub, hub, 0.08f,
                0.0f, 0.0f, 0.25f, 0.25f, renderLight, OverlayTexture.DEFAULT_UV);

        // Four volumetric 3D pitched blades rotated by 90 degrees each
        for (int blade = 0; blade < 4; blade++) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(blade * 90.0f));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(12.0f));
            Matrix4f bMat = matrices.peek().getPositionMatrix();
            MatrixStack.Entry bNorm = matrices.peek();
            drawBox(vc, bMat, bNorm,
                    -bladeHalfW, 0.16f, -0.035f,
                    bladeHalfW, radius, 0.035f,
                    0.0f, 0.25f, 0.5f, 1.0f, renderLight, OverlayTexture.DEFAULT_UV);
            matrices.pop();
        }
        matrices.pop();
    }

    //? if <1.21.6 {
    @Override public boolean rendersOutsideBoundingBox(GeneratorBlockEntity1201 blockEntity) {
        return true;
    }
    //? } else {
    /*@Override public boolean rendersOutsideBoundingBox() {
        return true;
    }*/
    //? }
//? } else {
/*public final class RotorBlockEntityRenderer1201 implements BlockEntityRenderer<GeneratorBlockEntity1201, RotorBlockEntityRenderer1201.State> {
    private static final Map<String, Identifier> TEXTURE_CACHE = new ConcurrentHashMap<>();

    public static final class State extends net.minecraft.client.render.block.entity.state.BlockEntityRenderState {
        public boolean shouldRender;
        public Direction facing = Direction.NORTH;
        public int renderLight;
        public float angle;
        public Identifier texture;
        public float radius;
        public float bladeHalfW;
    }

    public RotorBlockEntityRenderer1201(BlockEntityRendererFactory.Context context) { }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(GeneratorBlockEntity1201 entity, State state, float tickDelta,
            net.minecraft.util.math.Vec3d cameraPos,
            net.minecraft.client.render.command.ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay) {
        BlockEntityRenderer.super.updateRenderState(entity, state, tickDelta, cameraPos, crumblingOverlay);
        String id = entity.generatorId();
        state.shouldRender = ("wind_kinetic_generator".equals(id) || "water_kinetic_generator".equals(id)) && entity.hasInstalledRotor();
        if (!state.shouldRender) return;
        BlockState bs = entity.getCachedState();
        state.facing = bs.contains(GeneratorBlock1201.FACING) ? bs.get(GeneratorBlock1201.FACING) : Direction.NORTH;
        state.renderLight = entity.getWorld() == null
                ? state.lightmapCoordinates
                : combineLight(state.lightmapCoordinates, WorldRenderer.getLightmapCoordinates(entity.getWorld(), entity.getPos().offset(state.facing)));
        float speed = entity.spinSpeedDegPerTick();
        long time = entity.getWorld() == null ? 0L : entity.getWorld().getTime();
        if (speed > 0.0f) {
            float effectiveDelta = entity.advanceClientRotorAngle(time, tickDelta, speed);
            entity.clientRotorAngle = (entity.clientRotorAngle + effectiveDelta * speed) % 360.0f;
        } else {
            entity.resetClientRotorRenderTick((time % 72000L) + tickDelta);
        }
        state.angle = entity.clientRotorAngle;
        String material = entity.installedRotorMaterial();
        state.texture = TEXTURE_CACHE.computeIfAbsent(material, m ->
                Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/rotor/" + m + "_rotor_model.png"));
        state.radius = entity.rotorRadius();
        state.bladeHalfW = Math.max(0.18f, state.radius * 0.14f);
    }

    @Override
    public void render(State state, MatrixStack matrices,
            net.minecraft.client.render.command.OrderedRenderCommandQueue queue,
            net.minecraft.client.render.state.CameraRenderState cameraState) {
        if (!state.shouldRender || state.texture == null) return;
        int rl = state.renderLight;
        float radius = state.radius;
        float bladeHalfW = state.bladeHalfW;
        matrices.push();
        matrices.translate(0.5, 0.5, 0.5);
        switch (state.facing) {
            case SOUTH -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0f));
            case WEST -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90.0f));
            case EAST -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0f));
            default -> { }
        }
        matrices.translate(0.0, 0.0, -0.56);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(state.angle));
        RenderLayer layer = com.ic2port.fabric.v121.util.Draw121.entityCutoutNoCull(state.texture);
        float hub = 0.20f;
        queue.submitCustom(matrices, layer, (norm, vc) ->
                drawBox(vc, norm.getPositionMatrix(), norm, -hub, -hub, -0.08f, hub, hub, 0.08f,
                        0.0f, 0.0f, 0.25f, 0.25f, rl, OverlayTexture.DEFAULT_UV));
        for (int blade = 0; blade < 4; blade++) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(blade * 90.0f));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(12.0f));
            queue.submitCustom(matrices, layer, (bNorm, vc) ->
                    drawBox(vc, bNorm.getPositionMatrix(), bNorm,
                            -bladeHalfW, 0.16f, -0.035f,
                            bladeHalfW, radius, 0.035f,
                            0.0f, 0.25f, 0.5f, 1.0f, rl, OverlayTexture.DEFAULT_UV));
            matrices.pop();
        }
        matrices.pop();
    }

    @Override public boolean rendersOutsideBoundingBox() {
        return true;
    }*/
//? }

    @Override public int getRenderDistance() {
        return 128;
    }

    private static int combineLight(int a, int b) {
        int block = Math.max(LightmapTextureManager.getBlockLightCoordinates(a),
                LightmapTextureManager.getBlockLightCoordinates(b));
        int sky = Math.max(LightmapTextureManager.getSkyLightCoordinates(a),
                LightmapTextureManager.getSkyLightCoordinates(b));
        return LightmapTextureManager.pack(block, sky);
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat, MatrixStack.Entry norm,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        quad(vc, mat, norm, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, u0, v0, u1, v1, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, MatrixStack.Entry norm,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        vc.vertex(mat, x1, y1, z1).color(1f, 1f, 1f, 1f).texture(u0, v1).overlay(overlay).light(light).normal(norm, nx, ny, nz);
        vc.vertex(mat, x2, y2, z2).color(1f, 1f, 1f, 1f).texture(u0, v0).overlay(overlay).light(light).normal(norm, nx, ny, nz);
        vc.vertex(mat, x3, y3, z3).color(1f, 1f, 1f, 1f).texture(u1, v0).overlay(overlay).light(light).normal(norm, nx, ny, nz);
        vc.vertex(mat, x4, y4, z4).color(1f, 1f, 1f, 1f).texture(u1, v1).overlay(overlay).light(light).normal(norm, nx, ny, nz);
    }
}
