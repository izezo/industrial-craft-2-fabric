package com.ic2port.fabric.v115.client;

import com.ic2port.fabric.v115.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v115.fluid.TankBlockEntity1201;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderDispatcher;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.container.PlayerContainer;
import net.minecraft.util.Identifier;
import net.minecraft.client.util.math.Matrix3f;
import net.minecraft.client.util.math.Matrix4f;

/** Renders 3D fluid fill level inside IC2 fluid tanks using the live stitched fluid sprite. */
public final class TankFluidRenderer1201 extends BlockEntityRenderer<TankBlockEntity1201> {
    public TankFluidRenderer1201(BlockEntityRenderDispatcher dispatcher) { super(dispatcher); }

    @Override
    public void render(TankBlockEntity1201 entity, float tickDelta, MatrixStack matrices,
            VertexConsumerProvider consumers, int light, int overlay) {
        if (entity.tank.isResourceBlank() || entity.tank.getAmount() <= 0 || entity.capacity() <= 0) return;
        float ratio = Math.max(0.05f, Math.min(1.0f, (float) entity.tank.getAmount() / (float) entity.capacity()));
        Fluid fluid = entity.tank.getResource().getFluid();

        FluidRenderHandler handler = FluidRenderHandlerRegistry.INSTANCE.get(fluid);
        Sprite[] sprites = handler != null
                ? handler.getFluidSprites(entity.getWorld(), entity.getPos(), fluid.getDefaultState()) : null;
        Sprite sprite = (sprites != null && sprites.length > 0 && sprites[0] != null)
                ? sprites[0]
                : MinecraftClient.getInstance().getSpriteAtlas(PlayerContainer.BLOCK_ATLAS_TEXTURE)
                        .apply(new Identifier("minecraft", "block/water_still"));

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
        float r = ((rgb >>> 16) & 0xFF) / 255.0f;
        float g = ((rgb >>> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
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

        int renderLight = fluid.getDefaultState().getBlockState().getLuminance() > 0
                ? 15728880
                : (entity.getWorld() == null
                        ? light
                        : combineLight(light, WorldRenderer.getLightmapCoordinates(entity.getWorld(), entity.getPos().up())));

        matrices.push();
        Matrix4f mat = matrices.peek().getModel();
        Matrix3f norm = matrices.peek().getNormal();
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getEntityTranslucentCull(PlayerContainer.BLOCK_ATLAS_TEXTURE));
        // Top face
        quad(vc, mat, norm, min, y1, min, min, y1, max, max, y1, max, max, y1, min,
                minU, minV, maxU, maxV, r, g, b, a, renderLight, 0, 1, 0);
        // Four vertical walls
        quad(vc, mat, norm, min, y0, min, min, y1, min, max, y1, min, max, y0, min,
                minU, sideMaxV, maxU, minV, r * 0.9f, g * 0.9f, b * 0.9f, a, renderLight, 0, 0, -1);
        quad(vc, mat, norm, max, y0, max, max, y1, max, min, y1, max, min, y0, max,
                minU, sideMaxV, maxU, minV, r * 0.9f, g * 0.9f, b * 0.9f, a, renderLight, 0, 0, 1);
        quad(vc, mat, norm, min, y0, max, min, y1, max, min, y1, min, min, y0, min,
                minU, sideMaxV, maxU, minV, r * 0.85f, g * 0.85f, b * 0.85f, a, renderLight, -1, 0, 0);
        quad(vc, mat, norm, max, y0, min, max, y1, min, max, y1, max, max, y0, max,
                minU, sideMaxV, maxU, minV, r * 0.85f, g * 0.85f, b * 0.85f, a, renderLight, 1, 0, 0);
        matrices.pop();
    }

    private static int combineLight(int a, int b) {
        int block = Math.max(LightmapTextureManager.getBlockLightCoordinates(a),
                LightmapTextureManager.getBlockLightCoordinates(b));
        int sky = Math.max(LightmapTextureManager.getSkyLightCoordinates(a),
                LightmapTextureManager.getSkyLightCoordinates(b));
        return LightmapTextureManager.pack(block, sky);
    }

    private static int fluidColor(Fluid fluid) {
        if (fluid instanceof Ic2FluidType1201) { Ic2FluidType1201 type = (Ic2FluidType1201) (fluid); return type.getColor(); }
        return 0xFFFFFF;
    }

    private static void quad(VertexConsumer vc, Matrix4f mat, Matrix3f norm,
            float x1, float y1, float z1, float x2, float y2, float z2,
            float x3, float y3, float z3, float x4, float y4, float z4,
            float u0, float v0, float u1, float v1,
            float r, float g, float b, float a, int light, float nx, float ny, float nz) {
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(u0, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(norm, nx, ny, nz).next();
        vc.vertex(mat, x4, y4, z4).color(r, g, b, a).texture(u1, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(norm, nx, ny, nz).next();
    }
}
