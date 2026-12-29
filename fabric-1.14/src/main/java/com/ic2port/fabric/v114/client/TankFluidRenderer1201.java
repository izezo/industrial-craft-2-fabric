package com.ic2port.fabric.v114.client;

import com.ic2port.fabric.v114.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v114.fluid.TankBlockEntity1201;
import com.mojang.blaze3d.platform.GlStateManager;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

/** Renders 3D fluid fill level inside IC2 fluid tanks using the live stitched fluid sprite (MC 1.14.4). */
public final class TankFluidRenderer1201 extends BlockEntityRenderer<TankBlockEntity1201> {
    public TankFluidRenderer1201() { }

    @Override
    public void render(TankBlockEntity1201 entity, double x, double y, double z, float tickDelta, int destroyStage) {
        if (entity.tank.isResourceBlank() || entity.tank.getAmount() <= 0 || entity.capacity() <= 0) return;
        float ratio = Math.max(0.05f, Math.min(1.0f, (float) entity.tank.getAmount() / (float) entity.capacity()));
        Fluid fluid = entity.tank.getResource().getFluid();

        FluidRenderHandler handler = FluidRenderHandlerRegistry.INSTANCE.get(fluid);
        Sprite[] sprites = handler != null
                ? handler.getFluidSprites(entity.getWorld(), entity.getPos(), fluid.getDefaultState()) : null;
        Sprite sprite = (sprites != null && sprites.length > 0 && sprites[0] != null)
                ? sprites[0]
                : MinecraftClient.getInstance().getSpriteAtlas()
                        .getSprite(new Identifier("minecraft", "block/water_still"));

        int handlerColor = handler != null
                ? handler.getFluidColor(entity.getWorld(), entity.getPos(), fluid.getDefaultState()) : -1;
        int rgb;
        if (fluid == Fluids.WATER) {
            rgb = handlerColor != -1 ? (handlerColor & 0xFFFFFF) : 0x3F76E4;
        } else if (handler != null) {
            rgb = handlerColor != -1 ? (handlerColor & 0xFFFFFF) : 0xFFFFFF;
        } else {
            rgb = fluidColor(fluid);
        }
        float lightMul = 1.0f;
        if (fluid != Fluids.LAVA && fluid.getDefaultState().getBlockState().getLuminance() <= 0 && entity.getWorld() != null
                && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(entity.getWorld(), entity.getPos())) {
            lightMul = Math.max(0.08f, entity.getWorld().getBrightness(entity.getPos()));
        }
        float r = (((rgb >>> 16) & 0xFF) / 255.0f) * lightMul;
        float g = (((rgb >>> 8) & 0xFF) / 255.0f) * lightMul;
        float b = ((rgb & 0xFF) / 255.0f) * lightMul;
        float a = 0.88f;

        float minU = sprite.getMinU();
        float maxU = sprite.getMaxU();
        float minV = sprite.getMinV();
        float maxV = sprite.getMaxV();
        float sideMaxV = minV + (maxV - minV) * ratio;

        float min = 0.126f;
        float max = 0.874f;
        float y0 = 0.0635f;
        float y1 = y0 + ratio * 0.873f;

        GlStateManager.pushMatrix();
        GlStateManager.translated(x, y, z);
        MinecraftClient.getInstance().getTextureManager().bindTexture(SpriteAtlasTexture.BLOCK_ATLAS_TEX);
        GlStateManager.enableTexture();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.disableLighting();

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();
        bb.begin(GL11.GL_QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        // Top face
        quad(bb, min, y1, min, min, y1, max, max, y1, max, max, y1, min,
                minU, minV, maxU, maxV, r, g, b, a);
        // Four vertical walls
        quad(bb, min, y0, min, min, y1, min, max, y1, min, max, y0, min,
                minU, sideMaxV, maxU, minV, r * 0.9f, g * 0.9f, b * 0.9f, a);
        quad(bb, max, y0, max, max, y1, max, min, y1, max, min, y0, max,
                minU, sideMaxV, maxU, minV, r * 0.9f, g * 0.9f, b * 0.9f, a);
        quad(bb, min, y0, max, min, y1, max, min, y1, min, min, y0, min,
                minU, sideMaxV, maxU, minV, r * 0.85f, g * 0.85f, b * 0.85f, a);
        quad(bb, max, y0, min, max, y1, min, max, y1, max, max, y0, max,
                minU, sideMaxV, maxU, minV, r * 0.85f, g * 0.85f, b * 0.85f, a);
        tess.draw();

        GlStateManager.enableLighting();
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static int fluidColor(Fluid fluid) {
        if (fluid instanceof Ic2FluidType1201) {
            return ((Ic2FluidType1201) fluid).getColor();
        }
        return 0xFFFFFF;
    }

    private static void quad(BufferBuilder bb,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float u0, float v0, float u1, float v1,
            float r, float g, float b, float a) {
        bb.vertex(x1, y1, z1).texture(u0, v0).color(r, g, b, a).next();
        bb.vertex(x2, y2, z2).texture(u0, v1).color(r, g, b, a).next();
        bb.vertex(x3, y3, z3).texture(u1, v1).color(r, g, b, a).next();
        bb.vertex(x4, y4, z4).texture(u1, v0).color(r, g, b, a).next();
    }
}
