package com.ic2port.fabric.v115.client;

import com.ic2port.fabric.v115.Ic2PortFabric1201;
import com.ic2port.fabric.v115.machine.GeneratorBlock1201;
import com.ic2port.fabric.v115.machine.GeneratorBlockEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
/*ra*/import net.minecraft.client.util.math.Vector3f;
import net.minecraft.client.util.math.Matrix3f;
import net.minecraft.client.util.math.Matrix4f;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Renders 3D textured rotating windmill / waterwheel rotor blades on IC2 kinetic wind & water generators. */
public final class RotorBlockEntityRenderer1201 extends BlockEntityRenderer<GeneratorBlockEntity1201> {
    private static final Map<String, Identifier> TEXTURE_CACHE = new ConcurrentHashMap<>();

    public RotorBlockEntityRenderer1201(BlockEntityRenderDispatcher dispatcher) { super(dispatcher); }

    @Override
    public void render(GeneratorBlockEntity1201 entity, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        String id = entity.generatorId();
        if (!"wind_kinetic_generator".equals(id) && !"water_kinetic_generator".equals(id)) {
            return;
        }
        if (!entity.hasInstalledRotor()) {
            return;
        }
        BlockState state = entity.hasWorld() ? entity.getCachedState() : null;
        Direction facing = state != null && state.contains(GeneratorBlock1201.FACING) ? state.get(GeneratorBlock1201.FACING) : Direction.NORTH;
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
                new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/rotor/" + m + "_rotor_model.png"));
        float radius = entity.rotorRadius();
        float bladeHalfW = Math.max(0.18f, radius * 0.14f);

        matrices.push();
        matrices.translate(0.5, 0.5, 0.5);
        switch (facing) {
    case SOUTH:
        matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(180.0f));
        break;
    case WEST:
        matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(90.0f));
        break;
    case EAST:
        matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(-90.0f));
        break;
    default:
        {
            
        }
        break;
}
        matrices.translate(0.0, 0.0, -0.56);
        matrices.multiply(Vector3f.POSITIVE_Z.getDegreesQuaternion(angle));

        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture));
        Matrix4f mat = matrices.peek().getModel();
        Matrix3f norm = matrices.peek().getNormal();

        // Volumetric 3D rotor hub axle box
        float hub = 0.20f;
        drawBox(vc, mat, norm, -hub, -hub, -0.08f, hub, hub, 0.08f,
                0.0f, 0.0f, 0.25f, 0.25f, renderLight, OverlayTexture.DEFAULT_UV);

        // Four volumetric 3D pitched blades rotated by 90 degrees each
        for (int blade = 0; blade < 4; blade++) {
            matrices.push();
            matrices.multiply(Vector3f.POSITIVE_Z.getDegreesQuaternion(blade * 90.0f));
            matrices.multiply(Vector3f.POSITIVE_Y.getDegreesQuaternion(12.0f));
            Matrix4f bMat = matrices.peek().getModel();
            Matrix3f bNorm = matrices.peek().getNormal();
            drawBox(vc, bMat, bNorm,
                    -bladeHalfW, 0.16f, -0.035f,
                    bladeHalfW, radius, 0.035f,
                    0.0f, 0.25f, 0.5f, 1.0f, renderLight, OverlayTexture.DEFAULT_UV);
            matrices.pop();
        }
        matrices.pop();
    }

    @Override public boolean rendersOutsideBoundingBox(GeneratorBlockEntity1201 blockEntity) {
        return true;
    }

    public int getRenderDistance() {
        return 128;
    }

    private static int combineLight(int a, int b) {
        int block = Math.max(LightmapTextureManager.getBlockLightCoordinates(a),
                LightmapTextureManager.getBlockLightCoordinates(b));
        int sky = Math.max(LightmapTextureManager.getSkyLightCoordinates(a),
                LightmapTextureManager.getSkyLightCoordinates(b));
        return LightmapTextureManager.pack(block, sky);
    }

    private static void drawBox(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        quad(vc, mat, norm, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, u0, v0, u1, v1, light, overlay);
        quad(vc, mat, norm, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, u0, v0, u1, v1, light, overlay);
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1, int light, int overlay) {
        vc.vertex(mat, x1, y1, z1).color(1f, 1f, 1f, 1f).texture(u0, v1).overlay(overlay).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x2, y2, z2).color(1f, 1f, 1f, 1f).texture(u0, v0).overlay(overlay).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x3, y3, z3).color(1f, 1f, 1f, 1f).texture(u1, v0).overlay(overlay).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x4, y4, z4).color(1f, 1f, 1f, 1f).texture(u1, v1).overlay(overlay).light(light).normal(norm, nx, ny, nz).next();
    }
}
