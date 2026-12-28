package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
//? if <26.4 {
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
//? } else {
/*import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;*///? }
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;

/** Renders textured emissive 3D laser and Tesla beams received from S2C_LASER_BEAM packets. */
public final class MiningLaserRenderer1201 {
    private static final Identifier LASER_TEXTURE = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "textures/entity/laser.png");
    private static final Identifier BEAM_TEXTURE = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "textures/entity/beam.png");

    private MiningLaserRenderer1201() { }

    public static void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(MiningLaserRenderer1201::renderBeams);
    }

    //? if <26.4 {
    private static void renderBeams(LevelRenderContext context) {
    //? } else {
    /*private static void renderBeams(LevelSubmitContext context) {*///? }
        List<Ic2ClientPackets1201.LaserBeam> beams = Ic2ClientPackets1201.activeBeams();
        if (beams.isEmpty()) return;
        Vec3 cam = context.levelState().cameraRenderState.pos;
        PoseStack matrices = context.poseStack();
        matrices.pushPose();
        matrices.translate(-cam.x, -cam.y, -cam.z);

        for (Ic2ClientPackets1201.LaserBeam beam : beams) {
            Vec3 delta = beam.end.subtract(beam.start);
            double len = delta.length();
            if (len < 1e-4) continue;
            Vec3 dir = delta.scale(1.0 / len);

            Vec3 up = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 sideA = dir.cross(up).normalize();
            Vec3 sideB = dir.cross(sideA).normalize();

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
            float halfW = teslaArc ? 0.09f : 0.065f;
            float uMax = Math.max(1.0f, (float) len);
            Vec3 offA = sideA.scale(halfW);
            Vec3 offB = sideB.scale(halfW);
            float fa = a;
            context.submitNodeCollector().submitCustomGeometry(
                    matrices,
                    com.ic2port.fabric.v26.util.Draw121.entityTranslucentEmissive(tex),
                    (pose, vc) -> {
                        Matrix4f mat = pose.pose();
                        drawRibbon(vc, mat, pose, beam.start, beam.end, offA, sideB, r, g, b, fa, uMax);
                        drawRibbon(vc, mat, pose, beam.start, beam.end, offB, sideA, r, g, b, fa, uMax);
                    });
        }
        matrices.popPose();
    }

    private static void drawRibbon(VertexConsumer vc, Matrix4f mat, PoseStack.Pose norm,
            Vec3 start, Vec3 end, Vec3 offset, Vec3 nVec,
            float r, float g, float b, float a, float uMax) {
        int fullBright = LightCoordsUtil.FULL_BRIGHT;
        float nx = (float) nVec.x, ny = (float) nVec.y, nz = (float) nVec.z;
        float sx1 = (float) (start.x - offset.x), sy1 = (float) (start.y - offset.y), sz1 = (float) (start.z - offset.z);
        float sx2 = (float) (start.x + offset.x), sy2 = (float) (start.y + offset.y), sz2 = (float) (start.z + offset.z);
        float ex1 = (float) (end.x - offset.x), ey1 = (float) (end.y - offset.y), ez1 = (float) (end.z - offset.z);
        float ex2 = (float) (end.x + offset.x), ey2 = (float) (end.y + offset.y), ez2 = (float) (end.z + offset.z);

        vc.addVertex(mat, sx1, sy1, sz1).setColor(r, g, b, a).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(fullBright).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, sx2, sy2, sz2).setColor(r, g, b, a).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(fullBright).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, ex2, ey2, ez2).setColor(r, g, b, a).setUv(uMax, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(fullBright).setNormal(norm, nx, ny, nz);
        vc.addVertex(mat, ex1, ey1, ez1).setColor(r, g, b, a).setUv(uMax, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(fullBright).setNormal(norm, nx, ny, nz);

        vc.addVertex(mat, sx2, sy2, sz2).setColor(r, g, b, a).setUv(0f, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(fullBright).setNormal(norm, -nx, -ny, -nz);
        vc.addVertex(mat, sx1, sy1, sz1).setColor(r, g, b, a).setUv(0f, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(fullBright).setNormal(norm, -nx, -ny, -nz);
        vc.addVertex(mat, ex1, ey1, ez1).setColor(r, g, b, a).setUv(uMax, 0f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(fullBright).setNormal(norm, -nx, -ny, -nz);
        vc.addVertex(mat, ex2, ey2, ez2).setColor(r, g, b, a).setUv(uMax, 1f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(fullBright).setNormal(norm, -nx, -ny, -nz);
    }
}
