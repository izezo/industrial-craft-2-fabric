package com.ic2port.fabric.v114.client;

import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import org.lwjgl.opengl.GL11;

/** Renders 3D Personal Safe animated hinged vault door & handle using authentic personal_chest_front.png (MC 1.14.4). */
public final class PersonalSafeRenderer1201 extends BlockEntityRenderer<SpecialMachineBlockEntity1201> {
    private static final Identifier TEXTURE =
            new Identifier(Ic2PortFabric1201.MOD_ID, "textures/block/ic2/personal/personal_chest_front.png");
    private static final Identifier BACK_TEXTURE =
            new Identifier(Ic2PortFabric1201.MOD_ID, "textures/block/ic2/personal/personal_chest_leftrightback.png");

    public PersonalSafeRenderer1201() { }

    @Override
    public void render(SpecialMachineBlockEntity1201 entity, double x, double y, double z, float tickDelta, int destroyStage) {
        if (!entity.isSafe()) return;
        BlockState state = entity.hasWorld() ? entity.getCachedState() : null;
        Direction facing = state != null && state.contains(Properties.HORIZONTAL_FACING)
                ? state.get(Properties.HORIZONTAL_FACING) : Direction.NORTH;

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

        // Hinge flush inside [2..14] x [1..15] cavity (-0.375, 0, -0.4375) and swing outward when opened
        GlStateManager.translatef(-0.375f, 0.0f, -0.4375f);
        if (entity.isOpen()) {
            GlStateManager.rotatef(75.0f, 0.0f, 1.0f, 0.0f);
        }

        GlStateManager.enableTexture();
        GlStateManager.disableCull();
        GlStateManager.enableAlphaTest();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
        GlStateManager.color4f(1.0f, 1.0f, 1.0f, 1.0f);

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();

        // Exterior door front (-Z) and vault locking handle
        MinecraftClient.getInstance().getTextureManager().bindTexture(TEXTURE);
        bb.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR_NORMAL);
        quad(bb, 0.0f, -0.4375f, 0.0f, 0.0f, 0.4375f, 0.0f, 0.75f, 0.4375f, 0.0f, 0.75f, -0.4375f, 0.0f,
                0, 0, -1, 0.875f, 0.0625f, 0.125f, 0.9375f);
        drawBox(bb, 0.58f, -0.09f, -0.03125f, 0.65f, 0.09f, 0.0f, 0.75f, 0.375f, 0.875f, 0.625f);
        tess.draw();

        // Interior face (+Z) and 4 thin edges use plain riveted steel
        MinecraftClient.getInstance().getTextureManager().bindTexture(BACK_TEXTURE);
        bb.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR_NORMAL);
        float x0 = 0.001f, y0 = -0.4365f, z0 = 0.0f, x1 = 0.749f, y1 = 0.4365f, z1 = 0.0625f;
        quad(bb, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1, 0, 0, 1, 0.125f, 0.0625f, 0.875f, 0.9375f);
        quad(bb, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0, -1, 0, 0, 0.0625f, 0.0625f, 0.125f, 0.9375f);
        quad(bb, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1, 1, 0, 0, 0.875f, 0.0625f, 0.9375f, 0.9375f);
        quad(bb, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, 0.125f, 0.0f, 0.875f, 0.0625f);
        quad(bb, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, 0.125f, 0.9375f, 0.875f, 1.0f);
        tess.draw();

        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    private static void drawBox(BufferBuilder bb,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float u0, float v0, float u1, float v1) {
        quad(bb, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0, 0, 0, -1, u1, v0, u0, v1);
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
