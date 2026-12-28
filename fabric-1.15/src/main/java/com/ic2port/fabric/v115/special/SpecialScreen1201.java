package com.ic2port.fabric.v115.special;

import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import com.ic2port.fabric.v115.screen.GuiWidgets1201;
import com.ic2port.fabric.v115.screen.OriginalGui1201;
import net.minecraft.client.gui.widget.ButtonWidget;

public final class SpecialScreen1201 extends ContainerScreen<SpecialScreenHandler1201> {
    private static final Identifier TRADE_OPEN_TEX = OriginalGui1201.texture("guitradeomatopen.png");

    public SpecialScreen1201(SpecialScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = container.panelHeight();
        // playerInventoryTitleY = containerHeight - 94
    }

    @Override protected void init() {
        super.init();
        ButtonWidget buy = com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.buy"), button -> {
            if (minecraft != null && minecraft.interactionManager != null) minecraft.interactionManager.clickButton(container.syncId, 0);
        }).dimensions(x + 104, y + 34, 62, 20).build();
        buy.visible = container.isCustomer();
        addButton(buy);
    }

    @Override protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        if (container.isCustomer()) {
            context.drawTexture(TRADE_OPEN_TEX, x, y, 0, 0.0f, 0.0f, containerWidth, containerHeight, 256, 256);
        } else {
            OriginalGui1201.drawDefault(context, x, y, containerWidth, containerHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, container);
            if (container.isTrade()) {
                drawSlotRing(context, x + 7, y + 29, 0xFF3A7CE8);
                drawSlotRing(context, x + 25, y + 29, 0xFF3AC85A);
            } else if (!container.isSafe()) {
                GuiWidgets1201.drawEnergyBolt(context, x + 52, y + 36,
                        Math.max(0.0, Math.min(1.0, (double) container.energy() / 100_000.0)));
            }
        }
    }

    private static void drawSlotRing(Draw119 context, int sx, int sy, int color) {
        context.fill(sx, sy, sx + 18, sy + 1, color);
        context.fill(sx, sy + 17, sx + 18, sy + 18, color);
        context.fill(sx, sy, sx + 1, sy + 18, color);
        context.fill(sx + 17, sy, sx + 18, sy + 18, color);
    }

    @Override protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 6, 0x404040);
        if (container.isTrade() && !container.isCustomer()) {
            OriginalGui1201.drawFittedTitle(context, font, com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.trade_help"), 8, 17, 160, 0x404040);
        } else if (!container.isTrade() && !container.isSafe()) {
            OriginalGui1201.drawFittedTitle(context, font,
                    com.ic2port.fabric.v115.util.Text119.literal(container.energy() + " / 100000 EU"), 8, 58, 160, 0x404040);
        }
        context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), 8, (containerHeight - 94), 0x404040, false);
    }

    @Override public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        for (net.minecraft.client.gui.Element child : children()) if (child instanceof ButtonWidget) { ButtonWidget button = (ButtonWidget) (child); button.visible = container.isCustomer(); }
        renderBackground();
        super.render(mouseX, mouseY, delta);
        if (!container.isTrade() && !container.isSafe() && GuiWidgets1201.inRect(mouseX, mouseY, x + 52, y + 36, 16, 16)) {
            context.drawTooltip(font, com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.energy", container.energy(), 100_000L), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(mouseX, mouseY);
        }
    }
}
