package com.ic2port.fabric.v119.util;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Compatibility shim mirroring MC 1.20's {@code Draw119} over 1.18.2-1.19.4
 * {@link MatrixStack} + {@link DrawableHelper} + {@link RenderSystem}.
 */
public final class Draw119 {
    private final MatrixStack matrices;

    private Draw119(MatrixStack matrices) {
        this.matrices = matrices;
    }

    public static Draw119 of(MatrixStack matrices) {
        return new Draw119(matrices);
    }

    public MatrixStack getMatrices() {
        return this.matrices;
    }

    public VertexConsumerProvider.Immediate getVertexConsumers() {
        return MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
    }

    public void draw() {
        getVertexConsumers().draw();
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        DrawableHelper.fill(this.matrices, x1, y1, x2, y2, color);
    }

    public void drawBorder(int x, int y, int width, int height, int color) {
        fill(x, y, x + width, y + 1, color);
        fill(x, y + height - 1, x + width, y + height, color);
        fill(x, y + 1, x + 1, y + height - 1, color);
        fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    public void enableScissor(int x1, int y1, int x2, int y2) {
        MinecraftClient client = MinecraftClient.getInstance();
        double scale = client.getWindow().getScaleFactor();
        int fbHeight = client.getWindow().getFramebufferHeight();
        int sx = (int) Math.floor(x1 * scale);
        int sy = (int) Math.floor(fbHeight - y2 * scale);
        int sw = Math.max(0, (int) Math.ceil((x2 - x1) * scale));
        int sh = Math.max(0, (int) Math.ceil((y2 - y1) * scale));
        RenderSystem.enableScissor(sx, sy, sw, sh);
    }

    public void disableScissor() {
        RenderSystem.disableScissor();
    }

    public void drawTexture(Identifier texture, int x, int y, int u, int v, int width, int height) {
        drawTexture(texture, x, y, 0, (float) u, (float) v, width, height, 256, 256);
    }

    public void drawTexture(Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        drawTexture(texture, x, y, 0, u, v, width, height, textureWidth, textureHeight);
    }

    public void drawTexture(Identifier texture, int x, int y, int z, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        //? if >=1.19.3 {
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        //?} else {
        /*RenderSystem.setShader(GameRenderer::getPositionTexShader);*/
        //?}
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        //? if >=1.19.4 {
        DrawableHelper.drawTexture(this.matrices, x, y, z, u, v, width, height, textureWidth, textureHeight);
        //?} else {
        /*DrawableHelper.drawTexture(this.matrices, x, y, width, height, u, v, width, height, textureWidth, textureHeight);*/
        //?}
    }

    public void drawTexture(Identifier texture, int x, int y, int width, int height, float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        //? if >=1.19.3 {
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        //?} else {
        /*RenderSystem.setShader(GameRenderer::getPositionTexShader);*/
        //?}
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        DrawableHelper.drawTexture(this.matrices, x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
    }

    public void drawSprite(int x, int y, int z, int width, int height, Sprite sprite) {
        drawSprite(x, y, z, width, height, sprite, 1.0f, 1.0f, 1.0f, 1.0f);
    }

    public void drawSprite(int x, int y, int z, int width, int height, Sprite sprite, float r, float g, float b, float a) {
        //? if >=1.19.3 {
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        //?} else {
        /*RenderSystem.setShader(GameRenderer::getPositionTexShader);*/
        //?}
        RenderSystem.setShaderTexture(0, PlayerScreenHandler.BLOCK_ATLAS_TEXTURE);
        RenderSystem.setShaderColor(r, g, b, a);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        DrawableHelper.drawSprite(this.matrices, x, y, z, width, height, sprite);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    public int drawText(TextRenderer tr, Text text, int x, int y, int color, boolean shadow) {
        return shadow ? tr.drawWithShadow(this.matrices, text, x, y, color) : tr.draw(this.matrices, text, x, y, color);
    }

    public int drawText(TextRenderer tr, String text, int x, int y, int color, boolean shadow) {
        return shadow ? tr.drawWithShadow(this.matrices, text, x, y, color) : tr.draw(this.matrices, text, x, y, color);
    }

    public int drawText(TextRenderer tr, OrderedText text, int x, int y, int color, boolean shadow) {
        return shadow ? tr.drawWithShadow(this.matrices, text, x, y, color) : tr.draw(this.matrices, text, x, y, color);
    }

    public int drawTextWithShadow(TextRenderer tr, Text text, int x, int y, int color) {
        return tr.drawWithShadow(this.matrices, text, x, y, color);
    }

    public int drawTextWithShadow(TextRenderer tr, String text, int x, int y, int color) {
        return tr.drawWithShadow(this.matrices, text, x, y, color);
    }

    public int drawTextWithShadow(TextRenderer tr, OrderedText text, int x, int y, int color) {
        return tr.drawWithShadow(this.matrices, text, x, y, color);
    }

    public void drawCenteredTextWithShadow(TextRenderer tr, Text text, int centerX, int y, int color) {
        //? if >=1.19.4 {
        DrawableHelper.drawCenteredTextWithShadow(this.matrices, tr, text, centerX, y, color);
        //?} else {
        /*DrawableHelper.drawCenteredText(this.matrices, tr, text, centerX, y, color);*/
        //?}
    }

    public void drawCenteredTextWithShadow(TextRenderer tr, String text, int centerX, int y, int color) {
        //? if >=1.19.4 {
        DrawableHelper.drawCenteredTextWithShadow(this.matrices, tr, text, centerX, y, color);
        //?} else {
        /*DrawableHelper.drawCenteredText(this.matrices, tr, text, centerX, y, color);*/
        //?}
    }

    public void drawItem(ItemStack stack, int x, int y) {
        if (stack == null || stack.isEmpty()) return;
        ItemRenderer ir = MinecraftClient.getInstance().getItemRenderer();
        //? if >=1.19.4 {
        ir.renderInGui(this.matrices, stack, x, y);
        //?} else {
        /*MatrixStack mv = RenderSystem.getModelViewStack();
        mv.push();
        mv.multiplyPositionMatrix(this.matrices.peek().getPositionMatrix());
        RenderSystem.applyModelViewMatrix();
        ir.renderInGui(stack, x, y);
        mv.pop();
        RenderSystem.applyModelViewMatrix();*/
        //?}
    }

    public void drawItemInSlot(TextRenderer tr, ItemStack stack, int x, int y) {
        drawItemInSlot(tr, stack, x, y, null);
    }

    public void drawItemInSlot(TextRenderer tr, ItemStack stack, int x, int y, String countOverride) {
        if (stack == null || stack.isEmpty()) return;
        ItemRenderer ir = MinecraftClient.getInstance().getItemRenderer();
        //? if >=1.19.4 {
        ir.renderGuiItemOverlay(this.matrices, tr, stack, x, y, countOverride);
        //?} else {
        /*MatrixStack mv = RenderSystem.getModelViewStack();
        mv.push();
        mv.multiplyPositionMatrix(this.matrices.peek().getPositionMatrix());
        RenderSystem.applyModelViewMatrix();
        ir.renderGuiItemOverlay(tr, stack, x, y, countOverride);
        mv.pop();
        RenderSystem.applyModelViewMatrix();*/
        //?}
    }

    public void drawTooltip(TextRenderer tr, Text text, int x, int y) {
        Screen s = MinecraftClient.getInstance().currentScreen;
        if (s != null) {
            s.renderTooltip(this.matrices, text, x, y);
        }
    }

    public void drawTooltip(TextRenderer tr, List<Text> lines, int x, int y) {
        Screen s = MinecraftClient.getInstance().currentScreen;
        if (s != null && lines != null && !lines.isEmpty()) {
            s.renderTooltip(this.matrices, lines, Optional.empty(), x, y);
        }
    }

    public void drawTooltip(TextRenderer tr, List<Text> lines, Optional<?> data, int x, int y) {
        Screen s = MinecraftClient.getInstance().currentScreen;
        if (s != null && lines != null && !lines.isEmpty()) {
            Optional<net.minecraft.client.item.TooltipData> tooltipData =
                    data != null && data.isPresent() && data.get() instanceof net.minecraft.client.item.TooltipData
                            ? Optional.of((net.minecraft.client.item.TooltipData) data.get())
                            : Optional.empty();
            s.renderTooltip(this.matrices, lines, tooltipData, x, y);
        }
    }

    public void drawItemTooltip(TextRenderer tr, ItemStack stack, int x, int y) {
        Screen s = MinecraftClient.getInstance().currentScreen;
        if (s != null && stack != null && !stack.isEmpty()) {
            s.renderTooltip(this.matrices, s.getTooltipFromItem(stack), stack.getTooltipData(), x, y);
        }
    }
}
