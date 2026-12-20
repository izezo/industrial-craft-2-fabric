package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.fluid.Ic2FluidType1201;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.Sprite;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.text.Text;

/**
 * Shared IC2 GUI gauge, progress sprite, fluid bar, and tooltip geometry helpers
 * backed by authentic {@code common.png}, {@code overlay/*.png}, and stitched fluid sprites.
 */
public final class GuiWidgets1201 {
    private static final Identifier COMMON = OriginalGui1201.texture("common.png");
    private static final Identifier PUMP_ARROW = OriginalGui1201.texture("overlay/pump_arrow.png");

    private GuiWidgets1201() { }

    public static boolean inRect(int mouseX, int mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** Returns a localized tooltip showing fluid name + mB / max mB when non-empty. */
    public static Text fluidAmountTooltip(Fluid fluid, int mb, int maxMb) {
        if (fluid == null || fluid == Fluids.EMPTY || mb <= 0) {
            return Text.translatable("tooltip.ic2port.fluid_amount", mb, maxMb);
        }
        return Text.translatable("tooltip.ic2port.fluid_named_amount",
                fluid.getDefaultState().getBlockState().getBlock().getName(), mb, maxMb);
    }

    /** Draws the 16x16 IC2 lightning bolt gauge filling bottom-to-top. */
    public static void drawEnergyBolt(DrawContext context, int x, int y, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        context.drawTexture(COMMON, x, y, 0, 96.0f, 64.0f, 16, 16, 256, 256);
        int filled = (int) Math.round(clamped * 13.0);
        if (filled > 0) {
            int offset = 14 - filled;
            context.drawTexture(COMMON, x, y + offset, 0, 112.0f, 64.0f + offset, 16, filled, 256, 256);
        }
    }

    /** Draws the 16x16 IC2 fire/heat flame gauge filling bottom-to-top. */
    public static void drawHeatFlame(DrawContext context, int x, int y, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        context.drawTexture(COMMON, x, y, 0, 96.0f, 80.0f, 16, 16, 256, 256);
        int filled = (int) Math.round(clamped * 13.0);
        if (filled > 0) {
            int srcRow = 13 - filled;
            context.drawTexture(COMMON, x + 1, y + 1 + srcRow, 0, 112.0f, 80.0f + srcRow, 13, filled, 256, 256);
        }
    }

    /** Draws machine-appropriate progress icon/arrow left-to-right. */
    public static void drawProgressArrow(DrawContext context, int x, int y, double ratio, String machineKey) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        if ("macerator".equals(machineKey) || "crusher".equals(machineKey)) {
            context.drawTexture(COMMON, x + 1, y, 0, 165.0f, 32.0f, 21, 16, 256, 256);
            int w = (int) Math.round(clamped * 21.0);
            if (w > 0) context.drawTexture(COMMON, x + 1, y, 0, 165.0f, 48.0f, w, 16, 256, 256);
            return;
        }
        if ("extractor".equals(machineKey)) {
            context.drawTexture(COMMON, x + 1, y, 0, 165.0f, 96.0f, 22, 16, 256, 256);
            int w = (int) Math.round(clamped * 22.0);
            if (w > 0) context.drawTexture(COMMON, x + 1, y, 0, 165.0f, 112.0f, w, 16, 256, 256);
            return;
        }
        if ("recycler".equals(machineKey)) {
            context.drawTexture(COMMON, x + 1, y, 0, 133.0f, 64.0f, 18, 16, 256, 256);
            int w = (int) Math.round(clamped * 18.0);
            if (w > 0) context.drawTexture(COMMON, x + 1, y, 0, 133.0f, 80.0f, w, 16, 256, 256);
            return;
        }
        if ("compressor".equals(machineKey)) {
            context.drawTexture(COMMON, x + 1, y, 0, 165.0f, 64.0f, 22, 16, 256, 256);
            int w = (int) Math.round(clamped * 22.0);
            if (w > 0) context.drawTexture(COMMON, x + 1, y, 0, 165.0f, 80.0f, w, 16, 256, 256);
            return;
        }
        if ("pump".equals(machineKey)) {
            context.setShaderColor(0.35f, 0.35f, 0.35f, 1.0f);
            context.drawTexture(PUMP_ARROW, x, y, 0, 0.0f, 0.0f, 36, 13, 36, 13);
            context.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            int w = (int) Math.round(clamped * 36.0);
            if (w > 0) context.drawTexture(PUMP_ARROW, x, y, 0, 0.0f, 0.0f, w, 13, 36, 13);
            return;
        }
        context.drawTexture(COMMON, x + 1, y, 0, 165.0f, 0.0f, 22, 16, 256, 256);
        int w = (int) Math.round(clamped * 22.0);
        if (w > 0) context.drawTexture(COMMON, x + 1, y, 0, 165.0f, 16.0f, w, 16, 256, 256);
    }

    /** Renders a framed GUI fluid bar filled with the live stitched Sprite for {@code fluid}. */
    public static void drawFluidBar(DrawContext context, int x, int y, int w, int h, Fluid fluid, double ratio) {
        context.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF555555);
        context.fill(x, y, x + w, y + h, 0xFF1E1E24);
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        boolean horizontal = w > h * 2;
        int fillSize = (int) Math.round(clamped * (horizontal ? w : h));
        if (fillSize > 0) {
            Fluid targetFluid = fluid == null || fluid == Fluids.EMPTY ? Fluids.WATER : fluid;
            FluidRenderHandler handler = FluidRenderHandlerRegistry.INSTANCE.get(targetFluid);
            Sprite[] sprites = handler != null ? handler.getFluidSprites(null, null, targetFluid.getDefaultState()) : null;
            Sprite sprite = (sprites != null && sprites.length > 0 && sprites[0] != null)
                    ? sprites[0]
                    : MinecraftClient.getInstance().getSpriteAtlas(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE)
                            .apply(new Identifier("minecraft", "block/water_still"));
            int rgb;
            if (targetFluid == Fluids.LAVA) {
                rgb = 0xFFFFFF;
            } else if (targetFluid == Fluids.WATER) {
                rgb = 0x3F76E4;
            } else if (handler != null) {
                int c = handler.getFluidColor(null, null, targetFluid.getDefaultState());
                rgb = (c == -1) ? 0xFFFFFF : (c & 0xFFFFFF);
            } else {
                rgb = (targetFluid instanceof Ic2FluidType1201 t) ? t.getColor() : 0xFFFFFF;
            }
            float r = ((rgb >>> 16) & 0xFF) / 255.0f;
            float g = ((rgb >>> 8) & 0xFF) / 255.0f;
            float b = (rgb & 0xFF) / 255.0f;

            if (horizontal) {
                int remaining = fillSize;
                int curX = x;
                while (remaining > 0) {
                    int step = Math.min(16, remaining);
                    context.drawSprite(curX, y, 0, step, h, sprite, r, g, b, 1.0f);
                    curX += step;
                    remaining -= step;
                }
            } else {
                int bottom = y + h;
                int remaining = fillSize;
                while (remaining > 0) {
                    int step = Math.min(16, remaining);
                    int tileY = bottom - remaining;
                    context.drawSprite(x, tileY, 0, w, step, sprite, r, g, b, 1.0f);
                    remaining -= step;
                }
            }
        }
        // Gauge graduation tick marks
        if (!horizontal) {
            for (int tickY = y + 8; tickY < y + h; tickY += 8) {
                context.fill(x, tickY, x + Math.min(4, w / 2), tickY + 1, 0xAA000000);
            }
        }
    }
}
