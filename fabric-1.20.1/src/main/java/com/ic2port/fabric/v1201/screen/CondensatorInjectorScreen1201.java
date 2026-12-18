package com.ic2port.fabric.v1201.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Client GUI for Reactor Condensator Injectors (rci_rsh / rci_lzh). */
public final class CondensatorInjectorScreen1201 extends HandledScreen<CondensatorInjectorScreenHandler1201> {
    public CondensatorInjectorScreen1201(CondensatorInjectorScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        Text hint = Text.translatable(handler.isLzh() ? "screen.ic2port.rci_lzh_hint" : "screen.ic2port.rci_rsh_hint");
        var wrapped = textRenderer.wrapLines(hint, 64);
        int lines = Math.min(3, wrapped.size());
        for (int i = 0; i < lines; i++) {
            context.drawText(textRenderer, wrapped.get(i), 6, 20 + i * 9, 0x404040, false);
        }
        OriginalGui1201.drawFittedTitle(context, textRenderer,
                Text.translatable("screen.ic2port.rci_repaired", handler.repairedTotal()), 6, 56, 52, 0x404040);
        context.drawText(textRenderer, playerInventoryTitle, 8, 72, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
