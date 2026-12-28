package com.ic2port.fabric.v114.client;

import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.machine.GeneratorBlock1201;
import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import org.lwjgl.opengl.GL11;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Renders 3D textured rotating windmill / waterwheel rotor blades on IC2 kinetic wind & water generators (MC 1.14.4). */
public final class RotorBlockEntityRenderer1201 extends BlockEntityRenderer<GeneratorBlockEntity1201> {
    private static final Map<String, Identifier> TEXTURE_CACHE = new ConcurrentHashMap<>();

    public RotorBlockEntityRenderer1201() { }

    @Override
    public void render(GeneratorBlockEntity1201 entity, double x, double y, double z, float tickDelta, int destroyStage) {
        String id = entity.generatorId();
        if (!"wind_kinetic_generator".equals(id) && !"water_kinetic_generator".equals(id)) {
            return;
        }
        if (!entity.hasInstalledRotor()) {
            return;
        }
        BlockState state = entity.hasWorld() ? entity.getCachedState() : null;
        Direction facing = state != null && state.contains(GeneratorBlock1201.FACING) ? state.get(GeneratorBlock1201.FACING) : Direction.NORTH;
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

        GlStateManager.pushMatrix();
        GlStateManager.translated(x + 0.5, y + 0.5, z + 0.5);
        switch (facing) {
            case SOUTH:
                GlStateManager.rotatef(180.0f, 0.0f, 1.0f, 0.0f);
                break;
            case WEST:
                GlStateManager.rotatef(90.0f, 0.0f, 1.0f, 0.0f);
                break;
            case EAST:
                GlStateManager.rotatef(-90.0f, 0.0f, 1.0f, 0.0f);
                break;
            default:
                break;
        }
        GlStateManager.translatef(0.0f, 0.0f, -0.56f);
        GlStateManager.rotatef(angle, 0.0f, 0.0f, 1.0f);

        MinecraftClient.getInstance().getTextureManager().bindTexture(texture);
        GlStateManager.enableTexture();
        GlStateManager.disableCull();
        GlStateManager.enableAlphaTest();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();

        // Volumetric 3D rotor hub axle box
        float hub = 0.20f;
        bb.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR_NORMAL);
        drawBox(bb, -hub, -hub, -0.08f, hub, hub, 0.08f, 0.0f, 0.0f, 0.25f, 0.25f);
        tess.draw();

        // Four volumetric 3D pitched blades rotated by 90 degrees each
        for (int blade = 0; blade < 4; blade++) {
            GlStateManager.pushMatrix();
            GlStateManager.rotatef(blade * 90.0f, 0.0f, 0.0f, 1.0f);
            GlStateManager.rotatef(12.0f, 0.0f, 1.0f, 0.0f);
            bb.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR_NORMAL);
            drawBox(bb, -bladeHalfW, 0.16f, -0.035f, bladeHalfW, radius, 0.035f, 0.0f, 0.25f, 0.5f, 1.0f);
            tess.draw();
            GlStateManager.popMatrix();
        }
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    @Override
    public boolean method_3563(GeneratorBlockEntity1201 blockEntity) {
        return true;
    }

    private static void drawBox(BufferBuilder bb,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float u0, float v0, float u1, float v1) {
        quad(bb, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1, u0, v0, u1, v1);
        quad(bb, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, u0, v0, u1, v1);
        quad(bb, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, u0, v0, u1, v1);
        quad(bb, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, u0, v0, u1, v1);
        quad(bb, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, u0, v0, u1, v1);
        quad(bb, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, u0, v0, u1, v1);
    }

    private static void quad(BufferBuilder bb,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float nx, float ny, float nz,
            float u0, float v0, float u1, float v1) {
        bb.vertex(x1, y1, z1).texture(u0, v1).color(1f, 1f, 1f, 1f).normal(nx, ny, nz).next();
        bb.vertex(x2, y2, z2).texture(u0, v0).color(1f, 1f, 1f, 1f).normal(nx, ny, nz).next();
        bb.vertex(x3, y3, z3).texture(u1, v0).color(1f, 1f, 1f, 1f).normal(nx, ny, nz).next();
        bb.vertex(x4, y4, z4).texture(u1, v1).color(1f, 1f, 1f, 1f).normal(nx, ny, nz).next();
    }
}
