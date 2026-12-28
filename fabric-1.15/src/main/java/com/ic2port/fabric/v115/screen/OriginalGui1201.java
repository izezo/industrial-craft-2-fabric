package com.ic2port.fabric.v115.screen;

import java.util.Map;
import com.ic2port.fabric.v115.util.Draw119;
import com.ic2port.fabric.v115.util.Text119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;

/** Original IC2 GUI atlas selection and tiled default background. */
public final class OriginalGui1201 {
    private static final Identifier COMMON = texture("common.png");
    private static final Map<String, String> MACHINE_TEXTURES = com.ic2port.fabric.v115.util.Col116.mapOfEntries(
            com.ic2port.fabric.v115.util.Col116.entry("batbox", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("cesu", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("mfe", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("mfsu", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("chargepad_batbox", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("chargepad_cesu", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("chargepad_mfe", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("chargepad_mfsu", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("storage", "guielectricblock.png"),
            com.ic2port.fabric.v115.util.Col116.entry("mass_fabricator", "guimatter.png"),
            com.ic2port.fabric.v115.util.Col116.entry("matter_generator", "guimatter.png"),
            com.ic2port.fabric.v115.util.Col116.entry("trade_o_mat", "guitradeomatopen.png"),
            com.ic2port.fabric.v115.util.Col116.entry("lathe", "guilathe.png"),
            com.ic2port.fabric.v115.util.Col116.entry("nuke", "guinuke.png"));

    private OriginalGui1201() { }

    public static Identifier machineTexture(Text title) {
        String file = MACHINE_TEXTURES.get(machineId(title));
        return file == null ? null : texture(file);
    }

    public static int machineHeight(Text title) {
        String id = machineId(title);
        switch (id) {
    case "batbox":
    case "cesu":
    case "mfe":
    case "mfsu":
    case "storage":
    case "chargepad_batbox":
    case "chargepad_cesu":
    case "chargepad_mfe":
    case "chargepad_mfsu":
return 196;
    case "batch_crafter":
return 206;
    default:
return 166;
}
    }

    private static String machineId(Text title) {
        String key = Text119.translationKey(title);
        return key.startsWith("block.ic2port.") ? key.substring("block.ic2port.".length()) : "";
    }

    public static void drawDefault(Draw119 context, int x, int y, int width, int height) {
        // Outer dark border + crisp classic 3D-beveled light-grey Minecraft/IC2 panel
        context.fill(x + 1, y, x + width - 1, y + height, 0xFF000000);
        context.fill(x, y + 1, x + width, y + height - 1, 0xFF000000);
        context.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFC6C6C6);
        context.fill(x + 1, y + 1, x + width - 2, y + 3, 0xFFFFFFFF);
        context.fill(x + 1, y + 1, x + 3, y + height - 2, 0xFFFFFFFF);
        context.fill(x + 2, y + height - 3, x + width - 1, y + height - 1, 0xFF555555);
        context.fill(x + width - 3, y + 2, x + width - 1, y + height - 1, 0xFF555555);
    }

    /** Draws an authentic IC2 18x18 normal slot frame from common.png (u=103, v=7). */
    public static void drawSlotFrame(Draw119 context, int x, int y) {
        part(context, x, y, 18, 18, 103, 7);
    }

    /** Draws an authentic IC2 26x26 large output slot frame from common.png (u=99, v=35). */
    public static void drawBigSlotFrame(Draw119 context, int x, int y) {
        part(context, x, y, 26, 26, 99, 35);
    }

    /** Renders recessed 18x18 Minecraft inventory slot frames behind every enabled Slot. */
    public static void drawSlotFrames(Draw119 context, int x, int y, Container handler) {
        for (Slot slot : handler.slots) {
            if (!com.ic2port.fabric.v115.util.Misc116.slotEnabled(slot)) continue;
            drawSlotFrame(context, x + slot.xPosition - 1, y + slot.yPosition - 1);
        }
    }

    /** Draws a title horizontally centered within {@code backgroundWidth}, scaling down cleanly if needed. */
    public static void drawCenteredTitle(Draw119 context, TextRenderer tr,
            Text text, int backgroundWidth, int y, int color) {
        int maxW = Math.max(24, backgroundWidth - 16);
        int w = tr.getStringWidth(text.asFormattedString());
        int drawX = w >= maxW ? 8 : (backgroundWidth - w) / 2;
        drawFittedTitle(context, tr, text, drawX, y, maxW, color);
    }

    public static void drawMachine(Draw119 context, Identifier texture, int x, int y,
            int width, int height) {
        context.drawTexture(texture, x, y, 0, 0.0f, 0.0f,
                width, height, 256, 256);
    }

    public static Identifier texture(String file) {
        return new Identifier("ic2port", "textures/gui/original/" + file);
    }

    public static String trimTitle(TextRenderer tr, Text text, int maxWidth) {
        String s = text.getString();
        if (tr.getStringWidth(s) <= maxWidth) return s;
        int dotsW = tr.getStringWidth("...");
        if (maxWidth <= dotsW) return tr.trimToWidth(s, maxWidth);
        return tr.trimToWidth(s, maxWidth - dotsW) + "...";
    }

    @FunctionalInterface
    public interface FittedTextObserver {
        void onDraw(String raw, String fitted, int x, int y, int width, int height, boolean truncated);
    }

    /** Optional hook used by ClientSelfTest1201 to detect text truncation and slot/button overlaps. */
    public static volatile FittedTextObserver FITTED_TEXT_OBSERVER;

    /** Draws a screen/status title scaled down cleanly to fit {@code maxWidth} without ellipsis when slightly wider. */
    public static void drawFittedTitle(Draw119 context, TextRenderer tr,
            Text text, int x, int y, int maxWidth, int color) {
        int w = tr.getStringWidth(text.asFormattedString());
        if (w <= maxWidth || w <= 0) {
            context.drawText(tr, text, x, y, color, false);
            FittedTextObserver obs = FITTED_TEXT_OBSERVER;
            if (obs != null) obs.onDraw(text.getString(), text.getString(), x, y, w, 8, false);
            return;
        }
        float scale = Math.max(0.68f, (float) maxWidth / (float) w);
        context.push2d();
        context.translate2d(x, y + (8.0f * (1.0f - scale)) * 0.5f, 0.0f);
        context.scale2d(scale, scale, 1.0f);
        String raw = text.getString();
        String fitted = trimTitle(tr, text, Math.max(16, (int) Math.floor(maxWidth / scale)));
        context.drawText(tr, fitted, 0, 0, color, false);
        context.pop2d();
        FittedTextObserver obs = FITTED_TEXT_OBSERVER;
        if (obs != null) {
            boolean truncated = !fitted.equals(raw) && fitted.endsWith("...");
            int renderedW = Math.min(maxWidth, Math.round(tr.getStringWidth(fitted) * scale));
            obs.onDraw(raw, fitted, x, y, renderedW, Math.max(6, Math.round(8 * scale)), truncated);
        }
    }

    private static void part(Draw119 context, int x, int y, int width, int height, int u, int v) {
        context.drawTexture(COMMON, x, y, 0, (float) u, (float) v,
                width, height, 256, 256);
    }
}
