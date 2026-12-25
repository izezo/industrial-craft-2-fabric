package com.ic2port.fabric.v121.screen;

import com.ic2port.fabric.v121.fluid.Ic2FluidType1201;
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
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 96.0f, 64.0f, 16, 16, 256, 256);
        int filled = (int) Math.round(clamped * 13.0);
        if (filled > 0) {
            int offset = 14 - filled;
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y + offset, 0, 112.0f, 64.0f + offset, 16, filled, 256, 256);
        }
    }

    /** Draws the 16x16 IC2 fire/heat flame gauge filling bottom-to-top. */
    public static void drawHeatFlame(DrawContext context, int x, int y, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 96.0f, 80.0f, 16, 16, 256, 256);
        int filled = (int) Math.round(clamped * 13.0);
        if (filled > 0) {
            int srcRow = 13 - filled;
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y + 1 + srcRow, 0, 112.0f, 80.0f + srcRow, 13, filled, 256, 256);
        }
    }

    /** Draws the 32x32 IC2 horizontal energy bar (Bar style: bg at offset -4,-11; fg 24x9 filling left-to-right). */
    public static void drawEnergyBar(DrawContext context, int x, int y, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x - 4, y - 11, 0, 128.0f, 0.0f, 32, 32, 256, 256);
        int w = (int) Math.round(clamped * 24.0);
        if (w > 0) {
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 132.0f, 43.0f, w, 9, 256, 256);
        }
    }

    /** Draws the IC2 ProgressDrop gauge (bg 32x16 at offset -5,0; fg 22x15 filling left-to-right). */
    public static void drawProgressDrop(DrawContext context, int x, int y, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x - 5, y, 0, 160.0f, 96.0f, 32, 16, 256, 256);
        int w = (int) Math.round(clamped * 22.0);
        if (w > 0) {
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 165.0f, 112.0f, w, 15, 256, 256);
        }
    }

    /** Draws the IC2 Water Mill bucket gauge (14x16 filling bottom-to-top). */
    public static void drawWaterBucket(DrawContext context, int x, int y, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 96.0f, 111.0f, 14, 16, 256, 256);
        int filled = (int) Math.round(clamped * 16.0);
        if (filled > 0) {
            int srcOff = 16 - filled;
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y + srcOff, 0, 110.0f, 111.0f + srcOff, 14, filled, 256, 256);
        }
    }

    /** Draws the IC2 Wind Mill gauge (13x13 filling bottom-to-top). */
    public static void drawWindGauge(DrawContext context, int x, int y, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 242.0f, 63.0f, 13, 13, 256, 256);
        int filled = (int) Math.round(clamped * 13.0);
        if (filled > 0) {
            int srcOff = 13 - filled;
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y + srcOff, 0, 242.0f, 91.0f + srcOff, 13, filled, 256, 256);
        }
    }

    /** Draws the full-brightness static IC2 pump arrow pipe connector (36x13). */
    public static void drawPumpArrowOverlay(DrawContext context, int x, int y) {
        com.ic2port.fabric.v121.util.Draw121.tex(context, PUMP_ARROW, x, y, 0, 0.0f, 0.0f, 36, 13, 36, 13);
    }

    /**
     * Draws the authentic IC2 TankGauge (Normal 20x55 from common.png).
     * Fluid sits inside (x+4, y+4, 12x47) behind the graduation scale overlay.
     */
    public static void drawFluidTank(DrawContext context, int x, int y, Fluid fluid, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        if (clamped <= 0.0 || fluid == null || fluid == Fluids.EMPTY) {
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 70.0f, 100.0f, 20, 55, 256, 256);
            return;
        }
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 6.0f, 100.0f, 20, 55, 256, 256);
        drawFluidSpriteFill(context, x + 4, y + 4, 12, 47, fluid, clamped);
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, 38.0f, 100.0f, 20, 55, 256, 256);
    }

    /** Draws only the tiled stitched fluid sprite inside a pre-existing bevelled tank well. */
    public static void drawFluidSpriteFill(DrawContext context, int x, int y, int w, int h, Fluid fluid, double ratio) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        boolean horizontal = w > h * 2;
        int fillSize = (int) Math.round(clamped * (horizontal ? w : h));
        if (fillSize <= 0) return;
        Fluid targetFluid = fluid == null || fluid == Fluids.EMPTY ? Fluids.WATER : fluid;
        FluidRenderHandler handler = FluidRenderHandlerRegistry.INSTANCE.get(targetFluid);
        Sprite[] sprites = handler != null ? handler.getFluidSprites(null, null, targetFluid.getDefaultState()) : null;
        Sprite sprite = (sprites != null && sprites.length > 0 && sprites[0] != null)
                ? sprites[0]
                : com.ic2port.fabric.v121.util.Draw121.waterStill();
        int rgb;
        if (targetFluid == Fluids.LAVA) {
            rgb = 0xFFFFFFFF;
        } else if (targetFluid == Fluids.WATER) {
            rgb = 0xFF3F76E4;
        } else if (handler != null) {
            int c = handler.getFluidColor(null, null, targetFluid.getDefaultState());
            rgb = (c == -1) ? 0xFFFFFF : (c & 0xFFFFFF);
        } else {
            rgb = (targetFluid instanceof Ic2FluidType1201 t) ? t.getColor() : 0xFFFFFFFF;
        }
        float r = ((rgb >>> 16) & 0xFF) / 255.0f;
        float g = ((rgb >>> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;

        if (horizontal) {
            int remaining = fillSize;
            int curX = x;
            while (remaining > 0) {
                int step = Math.min(16, remaining);
                //? if <1.21.2 {
                context.drawSprite(curX, y, 0, step, h, sprite, r, g, b, 1.0f);
                //? } else if <1.21.6 {
                /*context.drawSpriteStretched(net.minecraft.client.render.RenderLayer::getGuiTextured, sprite, curX, y, step, h, 0xFF000000 | (rgb & 0xFFFFFF));*/
                //? } else {
                /*context.drawSpriteStretched(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, sprite, curX, y, step, h, 0xFF000000 | (rgb & 0xFFFFFF));*/
                //? }
                curX += step;
                remaining -= step;
            }
        } else {
            int bottom = y + h;
            int remaining = fillSize;
            while (remaining > 0) {
                int step = Math.min(16, remaining);
                int tileY = bottom - remaining;
                //? if <1.21.2 {
                context.drawSprite(x, tileY, 0, w, step, sprite, r, g, b, 1.0f);
                //? } else if <1.21.6 {
                /*context.drawSpriteStretched(net.minecraft.client.render.RenderLayer::getGuiTextured, sprite, x, tileY, w, step, 0xFF000000 | (rgb & 0xFFFFFF));*/
                //? } else {
                /*context.drawSpriteStretched(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, sprite, x, tileY, w, step, 0xFF000000 | (rgb & 0xFFFFFF));*/
                //? }
                remaining -= step;
            }
        }
    }

    /** Draws machine-appropriate progress icon/arrow left-to-right. */
    public static void drawProgressArrow(DrawContext context, int x, int y, double ratio, String machineKey) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        if ("macerator".equals(machineKey) || "crusher".equals(machineKey)) {
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y, 0, 165.0f, 32.0f, 21, 16, 256, 256);
            int w = (int) Math.round(clamped * 21.0);
            if (w > 0) com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y, 0, 165.0f, 48.0f, w, 16, 256, 256);
            return;
        }
        if ("extractor".equals(machineKey) || "drop".equals(machineKey)) {
            drawProgressDrop(context, x, y, clamped);
            return;
        }
        if ("recycler".equals(machineKey)) {
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y, 0, 133.0f, 64.0f, 18, 16, 256, 256);
            int w = (int) Math.round(clamped * 18.0);
            if (w > 0) com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y, 0, 133.0f, 80.0f, w, 16, 256, 256);
            return;
        }
        if ("compressor".equals(machineKey)) {
            com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y, 0, 165.0f, 64.0f, 22, 16, 256, 256);
            int w = (int) Math.round(clamped * 22.0);
            if (w > 0) com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y, 0, 165.0f, 80.0f, w, 16, 256, 256);
            return;
        }
        if ("pump".equals(machineKey)) {
            drawPumpArrowOverlay(context, x, y);
            return;
        }
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y, 0, 165.0f, 0.0f, 22, 16, 256, 256);
        int w = (int) Math.round(clamped * 22.0);
        if (w > 0) com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x + 1, y, 0, 165.0f, 16.0f, w, 16, 256, 256);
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
                    : com.ic2port.fabric.v121.util.Draw121.waterStill();
            int rgb;
            if (targetFluid == Fluids.LAVA) {
                rgb = 0xFFFFFFFF;
            } else if (targetFluid == Fluids.WATER) {
                rgb = 0xFF3F76E4;
            } else if (handler != null) {
                int c = handler.getFluidColor(null, null, targetFluid.getDefaultState());
                rgb = (c == -1) ? 0xFFFFFF : (c & 0xFFFFFF);
            } else {
                rgb = (targetFluid instanceof Ic2FluidType1201 t) ? t.getColor() : 0xFFFFFFFF;
            }
            float r = ((rgb >>> 16) & 0xFF) / 255.0f;
            float g = ((rgb >>> 8) & 0xFF) / 255.0f;
            float b = (rgb & 0xFF) / 255.0f;

            if (horizontal) {
                int remaining = fillSize;
                int curX = x;
                while (remaining > 0) {
                    int step = Math.min(16, remaining);
                    //? if <1.21.2 {
                context.drawSprite(curX, y, 0, step, h, sprite, r, g, b, 1.0f);
                //? } else if <1.21.6 {
                /*context.drawSpriteStretched(net.minecraft.client.render.RenderLayer::getGuiTextured, sprite, curX, y, step, h, 0xFF000000 | (rgb & 0xFFFFFF));*/
                //? } else {
                /*context.drawSpriteStretched(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, sprite, curX, y, step, h, 0xFF000000 | (rgb & 0xFFFFFF));*/
                //? }
                    curX += step;
                    remaining -= step;
                }
            } else {
                int bottom = y + h;
                int remaining = fillSize;
                while (remaining > 0) {
                    int step = Math.min(16, remaining);
                    int tileY = bottom - remaining;
                    //? if <1.21.2 {
                context.drawSprite(x, tileY, 0, w, step, sprite, r, g, b, 1.0f);
                //? } else if <1.21.6 {
                /*context.drawSpriteStretched(net.minecraft.client.render.RenderLayer::getGuiTextured, sprite, x, tileY, w, step, 0xFF000000 | (rgb & 0xFFFFFF));*/
                //? } else {
                /*context.drawSpriteStretched(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, sprite, x, tileY, w, step, 0xFF000000 | (rgb & 0xFFFFFF));*/
                //? }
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
