package com.ic2port.fabric.v26.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Client GUI for Reactor Condensator Injectors matching rci_rsh.xml / rci_lzh.xml (176x166). */
public final class CondensatorInjectorScreen1201 extends AbstractContainerScreen<CondensatorInjectorScreenHandler1201> {
    public CondensatorInjectorScreen1201(CondensatorInjectorScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 166);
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
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, imageWidth, imageHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, menu);
        // rci_rsh.xml / rci_lzh.xml: energygauge (7,55) -> 16x16 sprite at offset (-4,-1)
        double ratio = menu.energyCapacity() > 0
                ? (double) menu.energy() / (double) menu.energyCapacity() : 0.0;
        GuiWidgets1201.drawEnergyBolt(context, x + 7, y + 52, ratio);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
        Component hint = Component.translatable(menu.isLzh() ? "screen.ic2port.rci_lzh_hint" : "screen.ic2port.rci_rsh_hint");
        var wrapped = font.split(hint, 52);
        int lines = Math.min(3, wrapped.size());
        for (int i = 0; i < lines; i++) {
            context.text(font, wrapped.get(i), 6, 17 + i * 8, 0xFF404040, false);
        }
        OriginalGui1201.drawFittedTitle(context, font,
                Component.translatable("screen.ic2port.rci_repaired", menu.repairedTotal()), 6, 42, 52, 0xFF404040);
        context.text(font, playerInventoryTitle, 8, 72, 0xFF404040, false);
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        if (menu.getCarried().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 7, topPos + 52, 16, 16)) {
            context.setTooltipForNextFrame(font,
                    Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()),
                    mouseX, mouseY);
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
    }
}
