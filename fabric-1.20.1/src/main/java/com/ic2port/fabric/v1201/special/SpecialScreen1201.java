package com.ic2port.fabric.v1201.special;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import com.ic2port.fabric.v1201.screen.OriginalGui1201;
import net.minecraft.client.gui.widget.ButtonWidget;

public final class SpecialScreen1201 extends HandledScreen<SpecialScreenHandler1201> {
    public SpecialScreen1201(SpecialScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title); backgroundWidth = 176; backgroundHeight = 227; playerInventoryTitleY = 118;
    }
    @Override protected void init() {
        super.init();
        ButtonWidget buy = ButtonWidget.builder(Text.translatable("screen.ic2port.buy"), button -> {
            if (client != null && client.interactionManager != null) client.interactionManager.clickButton(handler.syncId, 0);
        }).dimensions(x + 38, y + 92, 100, 20).build();
        buy.visible = handler.isCustomer();
        addDrawableChild(buy);
    }
    @Override protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        if (handler.isTrade()) {
            drawSlotRing(context, x + 7, y + 35, 0xFF3A7CE8);
            drawSlotRing(context, x + 25, y + 35, 0xFF3AC85A);
        }
    }

    private static void drawSlotRing(DrawContext context, int sx, int sy, int color) {
        context.fill(sx, sy, sx + 18, sy + 1, color);
        context.fill(sx, sy + 17, sx + 18, sy + 18, color);
        context.fill(sx, sy, sx + 1, sy + 18, color);
        context.fill(sx + 17, sy, sx + 18, sy + 18, color);
    }

    @Override protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        Text help = handler.isCustomer()
                ? Text.translatable("screen.ic2port.trade_customer")
                : handler.isTrade() ? Text.translatable("screen.ic2port.trade_help")
                : handler.isSafe() ? Text.translatable("screen.ic2port.safe_help")
                : Text.translatable("screen.ic2port.terraform_help");
        OriginalGui1201.drawFittedTitle(context, textRenderer, help, 8, 22, 160, 0x404040);
        if (!handler.isTrade() && !handler.isSafe()) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.literal(handler.energy() + " / 100000 EU"), 36, 40, 132, 0x404040);
        }
        context.drawText(textRenderer, playerInventoryTitle, 8, 118, 0x404040, false);
    }
    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        for (var child : children()) if (child instanceof ButtonWidget button) button.visible = handler.isCustomer();
        renderBackground(context); super.render(context, mouseX, mouseY, delta); drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
