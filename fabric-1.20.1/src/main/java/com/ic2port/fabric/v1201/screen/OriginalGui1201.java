package com.ic2port.fabric.v1201.screen;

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

    /** Renders recessed 18x18 Minecraft inventory slot frames behind every enabled Slot. */
    public static void drawSlotFrames(DrawContext context, int x, int y, ScreenHandler handler) {
        for (Slot slot : handler.slots) {
            if (!slot.isEnabled()) continue;
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            context.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
            context.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
            context.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
            context.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
            context.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
        }
    }

    public static void drawMachine(DrawContext context, Identifier texture, int x, int y,
            int width, int height) {
        context.drawTexture(texture, x, y, 0, 0.0f, 0.0f,
                width, height, 256, 256);
    }

    public static Identifier texture(String file) {
        return new Identifier("ic2port", "textures/gui/original/" + file);
    }

    public static String trimTitle(TextRenderer tr, Text text, int maxWidth) {
        String s = text.getString();
        if (tr.getWidth(s) <= maxWidth) return s;
        int dotsW = tr.getWidth("...");
        if (maxWidth <= dotsW) return tr.trimToWidth(s, maxWidth);
        return tr.trimToWidth(s, maxWidth - dotsW) + "...";
    }

    /** Draws a screen/status title scaled down cleanly to fit {@code maxWidth} without ellipsis when slightly wider. */
    public static void drawFittedTitle(DrawContext context, TextRenderer tr,
            Text text, int x, int y, int maxWidth, int color) {
        int w = tr.getWidth(text);
        if (w <= maxWidth || w <= 0) {
            context.drawText(tr, text, x, y, color, false);
            return;
        }
        float scale = Math.max(0.68f, (float) maxWidth / (float) w);
        context.getMatrices().push();
        context.getMatrices().translate(x, y + (8.0f * (1.0f - scale)) * 0.5f, 0.0f);
        context.getMatrices().scale(scale, scale, 1.0f);
        String fitted = trimTitle(tr, text, Math.max(16, (int) Math.floor(maxWidth / scale)));
        context.drawText(tr, fitted, 0, 0, color, false);
        context.getMatrices().pop();
    }

    private static void part(DrawContext context, int x, int y, int width, int height, int u, int v) {
        context.drawTexture(COMMON, x, y, 0, (float) u, (float) v,
                width, height, 256, 256);
    }
}
