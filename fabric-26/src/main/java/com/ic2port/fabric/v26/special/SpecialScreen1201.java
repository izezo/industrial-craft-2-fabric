package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.screen.GuiWidgets1201;
import com.ic2port.fabric.v26.screen.OriginalGui1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public final class SpecialScreen1201 extends AbstractContainerScreen<SpecialScreenHandler1201> {
    private static final Identifier TRADE_OPEN_TEX = OriginalGui1201.texture("guitradeomatopen.png");

    public SpecialScreen1201(SpecialScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, handler.panelHeight());
        inventoryLabelY = imageHeight - 94;
    }

    @Override protected void init() {
        super.init();
        Button buy = Button.builder(Component.translatable("screen.ic2port.buy"), button -> {
            if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }).bounds(leftPos + 104, topPos + 34, 62, 20).build();
        //? if <26.4 {
        buy.visible = menu.isCustomer();
        //? } else {
        /*buy.setVisible(menu.isCustomer());*///? }
        addRenderableWidget(buy);
    }

    //? if <26.4 {
    @Override public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractBackgroundImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractBackground(GuiGraphicsExtractor context) { extractBackgroundImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractBackgroundImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractBackground(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractBackground(context);*///? }
        if (menu.isCustomer()) {
            com.ic2port.fabric.v26.util.Draw121.tex(context, TRADE_OPEN_TEX, leftPos, topPos, 0, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
        } else {
            OriginalGui1201.drawDefault(context, leftPos, topPos, imageWidth, imageHeight);
            OriginalGui1201.drawSlotFrames(context, leftPos, topPos, menu);
            if (menu.isTrade()) {
                drawSlotRing(context, leftPos + 7, topPos + 29, 0xFF3A7CE8);
                drawSlotRing(context, leftPos + 25, topPos + 29, 0xFF3AC85A);
            } else if (!menu.isSafe()) {
                GuiWidgets1201.drawEnergyBolt(context, leftPos + 52, topPos + 36,
                        Math.max(0.0, Math.min(1.0, (double) menu.energy() / 100_000.0)));
            }
        }
    }

    private static void drawSlotRing(GuiGraphicsExtractor context, int sx, int sy, int color) {
        context.fill(sx, sy, sx + 18, sy + 1, color);
        context.fill(sx, sy + 17, sx + 18, sy + 18, color);
        context.fill(sx, sy, sx + 1, sy + 18, color);
        context.fill(sx + 17, sy, sx + 18, sy + 18, color);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
        if (menu.isTrade() && !menu.isCustomer()) {
            OriginalGui1201.drawFittedTitle(context, font, Component.translatable("screen.ic2port.trade_help"), 8, 17, 160, 0xFF404040);
        } else if (!menu.isTrade() && !menu.isSafe()) {
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.literal(menu.energy() + " / 100000 EU"), 8, 58, 160, 0xFF404040);
        }
        context.text(font, playerInventoryTitle, 8, inventoryLabelY, 0xFF404040, false);
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        for (var child : children()) if (child instanceof Button button) button.visible = menu.isCustomer();
        //? } else {
        /*for (var child : children()) if (child instanceof Button button) button.setVisible(menu.isCustomer());*///? }
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        if (!menu.isTrade() && !menu.isSafe() && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 52, topPos + 36, 16, 16)) {
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), 100_000L), mouseX, mouseY);
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
    }
}
