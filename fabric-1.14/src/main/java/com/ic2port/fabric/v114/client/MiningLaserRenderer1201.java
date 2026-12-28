package com.ic2port.fabric.v114.client;

import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.network.Ic2ClientPackets1201;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.opengl.GL11;

import java.util.List;

/** Renders textured 3D laser and Tesla beams received from S2C_LASER_BEAM packets on MC 1.14.4. */
public final class MiningLaserRenderer1201 {
    private static final Identifier LASER_TEXTURE = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/laser.png");
    private static final Identifier BEAM_TEXTURE = new Identifier(Ic2PortFabric1201.MOD_ID, "textures/entity/beam.png");

    private MiningLaserRenderer1201() { }

    public static void register() {
        // Hooked via WorldRendererMixin on MC 1.14.4.
    }

    public static void renderBeams(Camera camera) {
        List<Ic2ClientPackets1201.LaserBeam> beams = Ic2ClientPackets1201.activeBeams();
        if (beams.isEmpty() || camera == null) return;
        Vec3d cam = camera.getPos();

        GlStateManager.pushMatrix();
        GlStateManager.translated(-cam.x, -cam.y, -cam.z);
        GlStateManager.enableTexture();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableCull();
        GlStateManager.disableLighting();
        GlStateManager.depthMask(false);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();

        long now = System.currentTimeMillis();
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
            float fade = Math.max(0.0f, Math.min(1.0f, (beam.expiresAtMs - now) / 250.0f));
            a *= fade;
            if (a <= 0.01f) continue;
            float r = ((argb >>> 16) & 0xFF) / 255.0f;
            float g = ((argb >>> 8) & 0xFF) / 255.0f;
            float b = (argb & 0xFF) / 255.0f;
            boolean teslaArc = b > 0.7f && r < 0.6f;

            Identifier tex = teslaArc ? BEAM_TEXTURE : LASER_TEXTURE;
            MinecraftClient.getInstance().getTextureManager().bindTexture(tex);
            float halfW = teslaArc ? 0.09f : 0.065f;
            float uMax = Math.max(1.0f, (float) len);

            bb.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
            drawRibbon(bb, beam.start, beam.end, sideA.multiply(halfW), r, g, b, a, uMax);
            drawRibbon(bb, beam.start, beam.end, sideB.multiply(halfW), r, g, b, a, uMax);
            tess.draw();
        }

        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.enableCull();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static void drawRibbon(BufferBuilder bb,
            Vec3d start, Vec3d end, Vec3d offset,
            float r, float g, float b, float a, float uMax) {
        double sx1 = start.x - offset.x, sy1 = start.y - offset.y, sz1 = start.z - offset.z;
        double sx2 = start.x + offset.x, sy2 = start.y + offset.y, sz2 = start.z + offset.z;
        double ex1 = end.x - offset.x, ey1 = end.y - offset.y, ez1 = end.z - offset.z;
        double ex2 = end.x + offset.x, ey2 = end.y + offset.y, ez2 = end.z + offset.z;

        bb.vertex(sx1, sy1, sz1).texture(0.0, 0.0).color(r, g, b, a).next();
        bb.vertex(sx2, sy2, sz2).texture(0.0, 1.0).color(r, g, b, a).next();
        bb.vertex(ex2, ey2, ez2).texture(uMax, 1.0).color(r, g, b, a).next();
        bb.vertex(ex1, ey1, ez1).texture(uMax, 0.0).color(r, g, b, a).next();

        bb.vertex(sx2, sy2, sz2).texture(0.0, 1.0).color(r, g, b, a).next();
        bb.vertex(sx1, sy1, sz1).texture(0.0, 0.0).color(r, g, b, a).next();
        bb.vertex(ex1, ey1, ez1).texture(uMax, 0.0).color(r, g, b, a).next();
        bb.vertex(ex2, ey2, ez2).texture(uMax, 1.0).color(r, g, b, a).next();
    }
}
