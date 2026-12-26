package com.ic2port.fabric.v121.util;

import net.minecraft.client.gui.DrawContext;
//? if <1.21.4 {
import net.minecraft.screen.PlayerScreenHandler;
//? }
//? if <1.21.6 {
import net.minecraft.client.render.RenderLayer;
//? } else {
/*import net.minecraft.client.gl.RenderPipelines;*/
//? }
import net.minecraft.util.Identifier;

/** Cross-version DrawContext helpers across MC 1.21.x. */
@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public final class Draw121 {
    private Draw121() { }

    public static void tex(DrawContext ctx, Identifier tex, int x, int y, int z,
            float u, float v, int width, int height, int texWidth, int texHeight) {
        //? if <1.21.2 {
        ctx.drawTexture(tex, x, y, z, u, v, width, height, texWidth, texHeight);
        //? } else if <1.21.6 {
        /*ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y, u, v, width, height, texWidth, texHeight);*/
        //? } else {
        /*ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, width, height, texWidth, texHeight);*/
        //? }
    }

    public static void tex(DrawContext ctx, Identifier tex, int x, int y,
            int u, int v, int width, int height) {
        //? if <1.21.2 {
        ctx.drawTexture(tex, x, y, u, v, width, height);
        //? } else if <1.21.6 {
        /*ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y, (float) u, (float) v, width, height, 256, 256);*/
        //? } else {
        /*ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, x, y, (float) u, (float) v, width, height, 256, 256);*/
        //? }
    }

    public static void tex(DrawContext ctx, Identifier tex, int x, int y,
            float u, float v, int width, int height, int texWidth, int texHeight) {
        //? if <1.21.2 {
        ctx.drawTexture(tex, x, y, u, v, width, height, texWidth, texHeight);
        //? } else if <1.21.6 {
        /*ctx.drawTexture(RenderLayer::getGuiTextured, tex, x, y, u, v, width, height, texWidth, texHeight);*/
        //? } else {
        /*ctx.drawTexture(RenderPipelines.GUI_TEXTURED, tex, x, y, u, v, width, height, texWidth, texHeight);*/
        //? }
    }

    public static void push(DrawContext ctx) {
        //? if <1.21.6 {
        ctx.getMatrices().push();
        //? } else {
        /*ctx.getMatrices().pushMatrix();*/
        //? }
    }

    public static void pop(DrawContext ctx) {
        //? if <1.21.6 {
        ctx.getMatrices().pop();
        //? } else {
        /*ctx.getMatrices().popMatrix();*/
        //? }
    }

    public static void translate(DrawContext ctx, float x, float y) {
        //? if <1.21.6 {
        ctx.getMatrices().translate(x, y, 0.0f);
        //? } else {
        /*ctx.getMatrices().translate(x, y);*/
        //? }
    }

    public static void scale(DrawContext ctx, float sx, float sy) {
        //? if <1.21.6 {
        ctx.getMatrices().scale(sx, sy, 1.0f);
        //? } else {
        /*ctx.getMatrices().scale(sx, sy);*/
        //? }
    }

    public static boolean hasShiftDown() {
        //? if <1.21.9 {
        return net.minecraft.client.gui.screen.Screen.hasShiftDown();
        //? } else {
        /*return net.minecraft.client.MinecraftClient.getInstance().isShiftPressed();*/
        //? }
    }

    public static net.minecraft.client.texture.Sprite waterStill() {
        //? if <1.21.9 {
        return net.minecraft.client.MinecraftClient.getInstance()
                .getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE)
                .apply(Identifier.of("minecraft", "block/water_still"));
        //? } else {
        /*return net.minecraft.client.MinecraftClient.getInstance()
                .getAtlasManager()
                .getAtlasTexture(net.minecraft.util.Atlases.BLOCKS)
                .getSprite(Identifier.of("minecraft", "block/water_still"));*/
        //? }
    }

    public static net.minecraft.client.render.RenderLayer entityCutoutNoCull(Identifier texture) {
        //? if <1.21.11 {
        return net.minecraft.client.render.RenderLayer.getEntityCutoutNoCull(texture);
        //? } else {
        /*return net.minecraft.client.render.RenderLayers.entityCutoutNoCull(texture);*/
        //? }
    }

    public static net.minecraft.client.render.RenderLayer entityTranslucent(Identifier texture) {
        //? if <1.21.11 {
        return net.minecraft.client.render.RenderLayer.getEntityTranslucent(texture);
        //? } else {
        /*return net.minecraft.client.render.RenderLayers.entityTranslucent(texture);*/
        //? }
    }

    public static net.minecraft.client.render.RenderLayer entityTranslucentEmissive(Identifier texture) {
        //? if <1.21.11 {
        return net.minecraft.client.render.RenderLayer.getEntityTranslucentEmissive(texture);
        //? } else {
        /*return net.minecraft.client.render.RenderLayers.entityTranslucentEmissive(texture);*/
        //? }
    }

    public static net.minecraft.client.render.RenderLayer waterMask() {
        //? if <1.21.11 {
        return net.minecraft.client.render.RenderLayer.getWaterMask();
        //? } else {
        /*return net.minecraft.client.render.RenderLayers.waterMask();*/
        //? }
    }
}
