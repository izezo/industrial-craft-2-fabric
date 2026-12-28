package com.ic2port.fabric.v115.util;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.container.PlayerContainer;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** MC 1.15.2 2D rendering wrapper matching Draw119 signatures over RenderSystem + DrawableHelper. */
public final class Draw119 {
    private static final Draw119 INSTANCE = new Draw119();
    private final MatrixStack matrices = new MatrixStack();

    private Draw119() { }

    public static Draw119 of() {
        return INSTANCE;
    }

    public static Draw119 of(MatrixStack ignored) {
        return INSTANCE;
    }

    public MatrixStack getMatrices() {
        return matrices;
    }

    public void push2d() {
        RenderSystem.pushMatrix();
    }

    public void translate2d(float x, float y, float z) {
        RenderSystem.translatef(x, y, z);
    }

    public void scale2d(float x, float y, float z) {
        RenderSystem.scalef(x, y, z);
    }

    public void pop2d() {
        RenderSystem.popMatrix();
    }

    public net.minecraft.client.render.VertexConsumerProvider.Immediate getVertexConsumers() {
        return MinecraftClient.getInstance().getBufferBuilders().getEntityVertexConsumers();
    }

    public void draw() {
        getVertexConsumers().draw();
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        DrawableHelper.fill(x1, y1, x2, y2, color);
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
        org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
        org.lwjgl.opengl.GL11.glScissor(sx, sy, sw, sh);
    }

    public void disableScissor() {
        org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST);
    }

    public void drawTexture(Identifier texture, int x, int y, int u, int v, int width, int height) {
        drawTexture(texture, x, y, 0, (float) u, (float) v, width, height, 256, 256);
    }

    public void drawTexture(Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        drawTexture(texture, x, y, 0, u, v, width, height, textureWidth, textureHeight);
    }

    public void drawTexture(Identifier texture, int x, int y, int z, float u, float v, int width, int height, int textureWidth, int textureHeight) {
        MinecraftClient.getInstance().getTextureManager().bindTexture(texture);
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        DrawableHelper.blit(x, y, width, height, u, v, width, height, textureWidth, textureHeight);
    }

    public void drawTexture(Identifier texture, int x, int y, int width, int height, float u, float v, int regionWidth, int regionHeight, int textureWidth, int textureHeight) {
        MinecraftClient.getInstance().getTextureManager().bindTexture(texture);
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        DrawableHelper.blit(x, y, width, height, u, v, regionWidth, regionHeight, textureWidth, textureHeight);
    }

    public void drawSprite(int x, int y, int z, int width, int height, Sprite sprite) {
        drawSprite(x, y, z, width, height, sprite, 1.0f, 1.0f, 1.0f, 1.0f);
    }

    public void drawSprite(int x, int y, int z, int width, int height, Sprite sprite, float r, float g, float b, float a) {
        MinecraftClient.getInstance().getTextureManager().bindTexture(PlayerContainer.BLOCK_ATLAS_TEXTURE);
        RenderSystem.color4f(r, g, b, a);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        DrawableHelper.blit(x, y, z, width, height, sprite);
        RenderSystem.color4f(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private static String fmt(Text text) {
        return text == null ? "" : text.asFormattedString();
    }

    public int drawText(TextRenderer tr, Text text, int x, int y, int color, boolean shadow) {
        return drawText(tr, fmt(text), x, y, color, shadow);
    }

    public int drawText(TextRenderer tr, String text, int x, int y, int color, boolean shadow) {
        String s = text == null ? "" : text;
        return shadow ? tr.drawWithShadow(s, (float) x, (float) y, color) : tr.draw(s, (float) x, (float) y, color);
    }

    public int drawTextWithShadow(TextRenderer tr, Text text, int x, int y, int color) {
        return tr.drawWithShadow(fmt(text), (float) x, (float) y, color);
    }

    public int drawTextWithShadow(TextRenderer tr, String text, int x, int y, int color) {
        return tr.drawWithShadow(text == null ? "" : text, (float) x, (float) y, color);
    }

    public void drawCenteredTextWithShadow(TextRenderer tr, Text text, int centerX, int y, int color) {
        drawCenteredTextWithShadow(tr, fmt(text), centerX, y, color);
    }

    public void drawCenteredTextWithShadow(TextRenderer tr, String text, int centerX, int y, int color) {
        String s = text == null ? "" : text;
        tr.drawWithShadow(s, (float) (centerX - tr.getStringWidth(s) / 2), (float) y, color);
    }

    public void drawItem(ItemStack stack, int x, int y) {
        if (stack == null || stack.isEmpty()) return;
        ItemRenderer ir = MinecraftClient.getInstance().getItemRenderer();
        RenderSystem.enableDepthTest();
        net.minecraft.client.render.DiffuseLighting.enableGuiDepthLighting();
        try {
            ir.renderGuiItem(stack, x, y);
        } finally {
            net.minecraft.client.render.DiffuseLighting.disableGuiDepthLighting();
        }
    }

    public void drawItemInSlot(TextRenderer tr, ItemStack stack, int x, int y) {
        drawItemInSlot(tr, stack, x, y, null);
    }

    public void drawItemInSlot(TextRenderer tr, ItemStack stack, int x, int y, String countOverride) {
        if (stack == null || stack.isEmpty()) return;
        ItemRenderer ir = MinecraftClient.getInstance().getItemRenderer();
        ir.renderGuiItemOverlay(tr, stack, x, y, countOverride);
    }

    public void drawTooltip(TextRenderer tr, Text text, int x, int y) {
        Screen s = MinecraftClient.getInstance().currentScreen;
        if (s != null && text != null) {
            s.renderTooltip(fmt(text), x, y);
        }
    }

    public void drawTooltip(TextRenderer tr, List<Text> lines, int x, int y) {
        Screen s = MinecraftClient.getInstance().currentScreen;
        if (s != null && lines != null && !lines.isEmpty()) {
            List<String> out = new ArrayList<String>(lines.size());
            for (Text t : lines) {
                out.add(fmt(t));
            }
            s.renderTooltip(out, x, y);
        }
    }

    /** {@code data} is ignored on MC 1.15.2 because {@code TooltipData} was added in 1.17. */
    public void drawTooltip(TextRenderer tr, List<Text> lines, Optional<?> data, int x, int y) {
        drawTooltip(tr, lines, x, y);
    }

    public void drawItemTooltip(TextRenderer tr, ItemStack stack, int x, int y) {
        Screen s = MinecraftClient.getInstance().currentScreen;
        if (s != null && stack != null && !stack.isEmpty()) {
            s.renderTooltip(s.getTooltipFromItem(stack), x, y);
        }
    }
}
