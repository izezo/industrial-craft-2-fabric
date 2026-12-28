package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Client GUI for Reactor Condensator Injectors matching rci_rsh.xml / rci_lzh.xml (176x166). */
public final class CondensatorInjectorScreen1201 extends HandledScreen<CondensatorInjectorScreenHandler1201> {
    public CondensatorInjectorScreen1201(CondensatorInjectorScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        // rci_rsh.xml / rci_lzh.xml: energygauge (7,55) -> 16x16 sprite at offset (-4,-1)
        double ratio = handler.energyCapacity() > 0
                ? (double) handler.energy() / (double) handler.energyCapacity() : 0.0;
        GuiWidgets1201.drawEnergyBolt(context, x + 7, y + 52, ratio);
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0x404040);
        Text hint = com.ic2port.fabric.v116.util.Text119.translatable(handler.isLzh() ? "screen.ic2port.rci_lzh_hint" : "screen.ic2port.rci_rsh_hint");
        java.util.List<net.minecraft.text.OrderedText> wrapped = textRenderer.wrapLines(hint, 52);
        int lines = Math.min(3, wrapped.size());
        for (int i = 0; i < lines; i++) {
            context.drawText(textRenderer, wrapped.get(i), 6, 17 + i * 8, 0x404040, false);
        }
        OriginalGui1201.drawFittedTitle(context, textRenderer,
                com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.rci_repaired", handler.repairedTotal()), 6, 42, 52, 0x404040);
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        if (playerInventory.getCursorStack().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, x + 7, y + 52, 16, 16)) {
            context.drawTooltip(textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()),
                    mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
