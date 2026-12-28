package com.ic2port.fabric.v121.client;

import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.network.Ic2ClientPackets1201;
//? if <1.21.9 {
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
//? } else {
/*import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;*/
//? }
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;

/** Renders textured emissive 3D laser and Tesla beams received from S2C_LASER_BEAM packets. */
public final class MiningLaserRenderer1201 {
    private static final Identifier LASER_TEXTURE = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/laser.png");
    private static final Identifier BEAM_TEXTURE = Identifier.of(Ic2PortFabric1201.MOD_ID, "textures/entity/beam.png");

    private MiningLaserRenderer1201() { }

    public static void register() {
        //? if <1.21.9 {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(MiningLaserRenderer1201::renderBeams);
        //? } else {
        /*WorldRenderEvents.BEFORE_TRANSLUCENT.register(MiningLaserRenderer1201::renderBeams);*/
        //? }
    }

    private static void renderBeams(WorldRenderContext context) {
        List<Ic2ClientPackets1201.LaserBeam> beams = Ic2ClientPackets1201.activeBeams();
        if (beams.isEmpty()) return;
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) return;
        //? if <1.21.9 {
        Vec3d cam = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        //? } else {
        /*Vec3d cam = context.worldState().cameraRenderState.pos;
        MatrixStack matrices = context.matrices();*/
        //? }
        matrices.push();
        matrices.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f mat = matrices.peek().getPositionMatrix();
        MatrixStack.Entry norm = matrices.peek();

        for (Ic2ClientPackets1201.LaserBeam beam : beams) {
            Vec3d delta = beam.end.subtract(beam.start);
            double len = delta.length();
            if (len < 1e-4) continue;
            Vec3d dir = delta.multiply(1.0 / len);

            Vec3d up = Math.abs(dir.y) > 0.9 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
            Vec3d sideA = dir.crossProduct(up).normalize();
            Vec3d sideB = dir.crossProduct(sideA).normalize();

            int argb = beam.color;
            float a = ((argb >>> 24) & 0xFF) / 255.0f;
            if (a <= 0.0f) a = 0.92f;
            float fade = Math.max(0.0f, Math.min(1.0f, (beam.expiresAtMs - System.currentTimeMillis()) / 250.0f));
            a *= fade;
            if (a <= 0.01f) continue;
            float r = ((argb >>> 16) & 0xFF) / 255.0f;
            float g = ((argb >>> 8) & 0xFF) / 255.0f;
            float b = (argb & 0xFF) / 255.0f;
            boolean teslaArc = b > 0.7f && r < 0.6f;

            Identifier tex = teslaArc ? BEAM_TEXTURE : LASER_TEXTURE;
            VertexConsumer vc = consumers.getBuffer(com.ic2port.fabric.v121.util.Draw121.entityTranslucentEmissive(tex));
            float halfW = teslaArc ? 0.09f : 0.065f;
            float uMax = Math.max(1.0f, (float) len);

            drawRibbon(vc, mat, norm, beam.start, beam.end, sideA.multiply(halfW), sideB, r, g, b, a, uMax);
            drawRibbon(vc, mat, norm, beam.start, beam.end, sideB.multiply(halfW), sideA, r, g, b, a, uMax);
        }
        matrices.pop();
    }

    private static void drawRibbon(VertexConsumer vc, Matrix4f mat, MatrixStack.Entry norm,
            Vec3d start, Vec3d end, Vec3d offset, Vec3d nVec,
            float r, float g, float b, float a, float uMax) {
        int fullBright = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        float nx = (float) nVec.x, ny = (float) nVec.y, nz = (float) nVec.z;
        float sx1 = (float) (start.x - offset.x), sy1 = (float) (start.y - offset.y), sz1 = (float) (start.z - offset.z);
        float sx2 = (float) (start.x + offset.x), sy2 = (float) (start.y + offset.y), sz2 = (float) (start.z + offset.z);
        float ex1 = (float) (end.x - offset.x), ey1 = (float) (end.y - offset.y), ez1 = (float) (end.z - offset.z);
        float ex2 = (float) (end.x + offset.x), ey2 = (float) (end.y + offset.y), ez2 = (float) (end.z + offset.z);

        vc.vertex(mat, sx1, sy1, sz1).color(r, g, b, a).texture(0f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(fullBright).normal(norm, nx, ny, nz);
        vc.vertex(mat, sx2, sy2, sz2).color(r, g, b, a).texture(0f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(fullBright).normal(norm, nx, ny, nz);
        vc.vertex(mat, ex2, ey2, ez2).color(r, g, b, a).texture(uMax, 1f).overlay(OverlayTexture.DEFAULT_UV).light(fullBright).normal(norm, nx, ny, nz);
        vc.vertex(mat, ex1, ey1, ez1).color(r, g, b, a).texture(uMax, 0f).overlay(OverlayTexture.DEFAULT_UV).light(fullBright).normal(norm, nx, ny, nz);

        vc.vertex(mat, sx2, sy2, sz2).color(r, g, b, a).texture(0f, 1f).overlay(OverlayTexture.DEFAULT_UV).light(fullBright).normal(norm, -nx, -ny, -nz);
        vc.vertex(mat, sx1, sy1, sz1).color(r, g, b, a).texture(0f, 0f).overlay(OverlayTexture.DEFAULT_UV).light(fullBright).normal(norm, -nx, -ny, -nz);
        vc.vertex(mat, ex1, ey1, ez1).color(r, g, b, a).texture(uMax, 0f).overlay(OverlayTexture.DEFAULT_UV).light(fullBright).normal(norm, -nx, -ny, -nz);
        vc.vertex(mat, ex2, ey2, ez2).color(r, g, b, a).texture(uMax, 1f).overlay(OverlayTexture.DEFAULT_UV).light(fullBright).normal(norm, -nx, -ny, -nz);
    }
}
