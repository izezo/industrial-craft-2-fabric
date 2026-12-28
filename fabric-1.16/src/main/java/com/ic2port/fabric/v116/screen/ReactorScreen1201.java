package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ReactorScreen1201 extends HandledScreen<ReactorScreenHandler1201> {
    private static final Identifier EU_TEXTURE = OriginalGui1201.texture("guinuclearreactor.png");
    private static final Identifier FLUID_TEXTURE = OriginalGui1201.texture("guinuclearreactorfluid.png");

    public ReactorScreen1201(ReactorScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 212;
        backgroundHeight = 243;
    }

    @Override protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        Identifier tex = handler.fluidMode() ? FLUID_TEXTURE : EU_TEXTURE;
        context.drawTexture(tex, x, y, 0, 0.0f, 0.0f,
                backgroundWidth, backgroundHeight, 256, 256);

        if (handler.fluidMode()) {
            for (int i = 0; i < 54 && i < handler.slots.size(); i++) {
                net.minecraft.screen.slot.Slot slot = handler.slots.get(i);
                int sx = x + slot.x - 1;
                int sy = y + slot.y - 1;
                context.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
                context.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
                context.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
                context.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
                context.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            }
        }

        int activeCols = Math.max(3, Math.min(9, 3 + handler.chambers()));
        for (int col = activeCols; col < 9; col++) {
            int slotX = x + 26 + col * 18;
            context.fill(slotX - 1, y + 24, slotX + 17, y + 25 + 6 * 18, 0x99181818);
        }

        int max = Math.max(1, handler.maxHeat());
        int heatW = (int) Math.min(97L, (long) Math.max(0, handler.heat()) * 97L / (long) max);
        if (heatW > 0) context.fill(x + 8, y + 137, x + 8 + heatW, y + 147, 0xffd24b3a);
        if (handler.fluidMode()) {
            GuiWidgets1201.drawFluidBar(context, x + 10, y + 54, 12, 47,
                    fluidOrDefault("coolant", Fluids.WATER),
                    (double) Math.max(0, handler.coolantMb()) / 10000.0);
            GuiWidgets1201.drawFluidBar(context, x + 190, y + 54, 12, 47,
                    fluidOrDefault("hot_coolant", Fluids.LAVA),
                    (double) Math.max(0, handler.hotCoolantMb()) / 10000.0);
        }
    }

    private static Fluid fluidOrDefault(String path, Fluid fallback) {
        Identifier id = new Identifier("ic2port", path);
        return com.ic2port.fabric.v116.util.Reg119.containsId(Reg119.FLUID, id) ? Reg119.FLUID.get(id) : fallback;
    }

    @Override protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        Text chText = com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.reactor_chambers", handler.chambers());
        int chW = textRenderer.getWidth(chText);
        OriginalGui1201.drawFittedTitle(context, textRenderer, title,
                8, 6, Math.max(40, backgroundWidth - 20 - chW), 0x404040);
        context.drawText(textRenderer, chText, backgroundWidth - 8 - chW, 6, 0x404040, false);
        String outText = handler.fluidMode()
                ? handler.outputRate() + " hU/t"
                : handler.outputRate() + " EU/t";
        OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.literal(outText),
                112, 139, handler.melted() ? 34 : 90, 0xE0E0E0);
        if (handler.melted()) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.reactor_melted"), 148, 139, 58, 0xFF5555);
        }
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        if (playerInventory.getCursorStack().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, x + 8, y + 137, 98, 11)) {
            context.drawTooltip(textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.heat", handler.heat(), Math.max(1, handler.maxHeat())),
                    mouseX, mouseY);
        } else if (playerInventory.getCursorStack().isEmpty() && handler.fluidMode() && GuiWidgets1201.inRect(mouseX, mouseY, x + 10, y + 54, 12, 47)) {
            context.drawTooltip(textRenderer,
                    GuiWidgets1201.fluidAmountTooltip(fluidOrDefault("coolant", Fluids.WATER), handler.coolantMb(), 10000), mouseX, mouseY);
        } else if (playerInventory.getCursorStack().isEmpty() && handler.fluidMode() && GuiWidgets1201.inRect(mouseX, mouseY, x + 190, y + 54, 12, 47)) {
            context.drawTooltip(textRenderer,
                    GuiWidgets1201.fluidAmountTooltip(fluidOrDefault("hot_coolant", Fluids.LAVA), handler.hotCoolantMb(), 10000), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
