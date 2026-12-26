package com.ic2port.fabric.v116.special;

import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import com.ic2port.fabric.v116.screen.GuiWidgets1201;
import com.ic2port.fabric.v116.screen.OriginalGui1201;
import net.minecraft.client.gui.widget.ButtonWidget;

public final class SpecialScreen1201 extends HandledScreen<SpecialScreenHandler1201> {
    private static final Identifier TRADE_OPEN_TEX = OriginalGui1201.texture("guitradeomatopen.png");

    public SpecialScreen1201(SpecialScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = handler.panelHeight();
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override protected void init() {
        super.init();
        ButtonWidget buy = com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.buy"), button -> {
            if (client != null && client.interactionManager != null) client.interactionManager.clickButton(handler.syncId, 0);
        }).dimensions(x + 104, y + 34, 62, 20).build();
        buy.visible = handler.isCustomer();
        addButton(buy);
    }

    @Override protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        if (handler.isCustomer()) {
            context.drawTexture(TRADE_OPEN_TEX, x, y, 0, 0.0f, 0.0f, backgroundWidth, backgroundHeight, 256, 256);
        } else {
            OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, handler);
            if (handler.isTrade()) {
                drawSlotRing(context, x + 7, y + 29, 0xFF3A7CE8);
                drawSlotRing(context, x + 25, y + 29, 0xFF3AC85A);
            } else if (!handler.isSafe()) {
                GuiWidgets1201.drawEnergyBolt(context, x + 52, y + 36,
                        Math.max(0.0, Math.min(1.0, (double) handler.energy() / 100_000.0)));
            }
        }
    }

    private static void drawSlotRing(Draw119 context, int sx, int sy, int color) {
        context.fill(sx, sy, sx + 18, sy + 1, color);
        context.fill(sx, sy + 17, sx + 18, sy + 18, color);
        context.fill(sx, sy, sx + 1, sy + 18, color);
        context.fill(sx + 17, sy, sx + 18, sy + 18, color);
    }

    @Override protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0x404040);
        if (handler.isTrade() && !handler.isCustomer()) {
            OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.trade_help"), 8, 17, 160, 0x404040);
        } else if (!handler.isTrade() && !handler.isSafe()) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.literal(handler.energy() + " / 100000 EU"), 8, 58, 160, 0x404040);
        }
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, playerInventoryTitleY, 0x404040, false);
    }

    @Override public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        for (net.minecraft.client.gui.Element child : children()) if (child instanceof ButtonWidget) { ButtonWidget button = (ButtonWidget) (child); button.visible = handler.isCustomer(); }
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        if (!handler.isTrade() && !handler.isSafe() && GuiWidgets1201.inRect(mouseX, mouseY, x + 52, y + 36, 16, 16)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), 100_000L), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
