package com.ic2port.fabric.v121.screen;

import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** Original IC2 GUI atlas selection and tiled default background. */
public final class OriginalGui1201 {
    private static final Identifier COMMON = texture("common.png");
    private static final Map<String, String> MACHINE_TEXTURES = Map.ofEntries(
            Map.entry("batbox", "guielectricblock.png"),
            Map.entry("cesu", "guielectricblock.png"),
            Map.entry("mfe", "guielectricblock.png"),
            Map.entry("mfsu", "guielectricblock.png"),
            Map.entry("chargepad_batbox", "guielectricblock.png"),
            Map.entry("chargepad_cesu", "guielectricblock.png"),
            Map.entry("chargepad_mfe", "guielectricblock.png"),
            Map.entry("chargepad_mfsu", "guielectricblock.png"),
            Map.entry("storage", "guielectricblock.png"),
            Map.entry("mass_fabricator", "guimatter.png"),
            Map.entry("matter_generator", "guimatter.png"),
            Map.entry("trade_o_mat", "guitradeomatopen.png"),
            Map.entry("lathe", "guilathe.png"),
            Map.entry("nuke", "guinuke.png"));

    private OriginalGui1201() { }

    public static Identifier machineTexture(Text title) {
        String file = MACHINE_TEXTURES.get(machineId(title));
        return file == null ? null : texture(file);
    }

    public static int machineHeight(Text title) {
        String id = machineId(title);
        return switch (id) {
            case "batbox", "cesu", "mfe", "mfsu", "storage",
                    "chargepad_batbox", "chargepad_cesu", "chargepad_mfe", "chargepad_mfsu" -> 196;
            case "batch_crafter" -> 206;
            default -> 166;
        };
    }

    private static String machineId(Text title) {
        if (!(title.getContent() instanceof TranslatableTextContent translated)) return "";
        String key = translated.getKey();
        return key.startsWith("block.ic2port.") ? key.substring("block.ic2port.".length()) : "";
    }

    public static void drawDefault(DrawContext context, int x, int y, int width, int height) {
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
    public static void drawSlotFrame(DrawContext context, int x, int y) {
        part(context, x, y, 18, 18, 103, 7);
    }

    /** Draws an authentic IC2 26x26 large output slot frame from common.png (u=99, v=35). */
    public static void drawBigSlotFrame(DrawContext context, int x, int y) {
        part(context, x, y, 26, 26, 99, 35);
    }

    /** Renders recessed 18x18 Minecraft inventory slot frames behind every enabled Slot. */
    public static void drawSlotFrames(DrawContext context, int x, int y, ScreenHandler handler) {
        for (Slot slot : handler.slots) {
            if (!slot.isEnabled()) continue;
            drawSlotFrame(context, x + slot.x - 1, y + slot.y - 1);
        }
    }

    /** Draws a title horizontally centered within {@code backgroundWidth}, scaling down cleanly if needed. */
    public static void drawCenteredTitle(DrawContext context, TextRenderer tr,
            Text text, int backgroundWidth, int y, int color) {
        int maxW = Math.max(24, backgroundWidth - 16);
        int w = tr.getWidth(text);
        int drawX = w >= maxW ? 8 : (backgroundWidth - w) / 2;
        drawFittedTitle(context, tr, text, drawX, y, maxW, color);
    }

    public static void drawMachine(DrawContext context, Identifier texture, int x, int y,
            int width, int height) {
        com.ic2port.fabric.v121.util.Draw121.tex(context, texture, x, y, 0, 0.0f, 0.0f,
                width, height, 256, 256);
    }

    public static Identifier texture(String file) {
        return Identifier.of("ic2port", "textures/gui/original/" + file);
    }

    public static String trimTitle(TextRenderer tr, Text text, int maxWidth) {
        String s = text.getString();
        if (tr.getWidth(s) <= maxWidth) return s;
        int dotsW = tr.getWidth("...");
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
    public static void drawFittedTitle(DrawContext context, TextRenderer tr,
            Text text, int x, int y, int maxWidth, int color) {
        int argb = (color & 0xFF000000) == 0 ? (0xFF000000 | color) : color;
        int w = tr.getWidth(text);
        if (w <= maxWidth || w <= 0) {
            context.drawText(tr, text, x, y, argb, false);
            FittedTextObserver obs = FITTED_TEXT_OBSERVER;
            if (obs != null) obs.onDraw(text.getString(), text.getString(), x, y, w, 8, false);
            return;
        }
        float scale = Math.max(0.68f, (float) maxWidth / (float) w);
        com.ic2port.fabric.v121.util.Draw121.push(context);
        com.ic2port.fabric.v121.util.Draw121.translate(context, x, y + (8.0f * (1.0f - scale)) * 0.5f);
        com.ic2port.fabric.v121.util.Draw121.scale(context, scale, scale);
        String raw = text.getString();
        String fitted = trimTitle(tr, text, Math.max(16, (int) Math.floor(maxWidth / scale)));
        context.drawText(tr, fitted, 0, 0, argb, false);
        com.ic2port.fabric.v121.util.Draw121.pop(context);
        FittedTextObserver obs = FITTED_TEXT_OBSERVER;
        if (obs != null) {
            boolean truncated = !fitted.equals(raw) && fitted.endsWith("...");
            int renderedW = Math.min(maxWidth, Math.round(tr.getWidth(fitted) * scale));
            obs.onDraw(raw, fitted, x, y, renderedW, Math.max(6, Math.round(8 * scale)), truncated);
        }
    }

    private static void part(DrawContext context, int x, int y, int width, int height, int u, int v) {
        com.ic2port.fabric.v121.util.Draw121.tex(context, COMMON, x, y, 0, (float) u, (float) v,
                width, height, 256, 256);
    }
}
