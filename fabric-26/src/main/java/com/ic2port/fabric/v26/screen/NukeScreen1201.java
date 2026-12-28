package com.ic2port.fabric.v26.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Client GUI for the IC2 Nuke payload configuration screen (176x219 matching nuke.xml). */
public final class NukeScreen1201 extends AbstractContainerScreen<NukeScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guinuke.png");

    public NukeScreen1201(NukeScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 219);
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
        OriginalGui1201.drawMachine(context, TEXTURE, x, y, imageWidth, imageHeight);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        var titleLines = font.split(title, 44);
        for (int i = 0; i < Math.min(2, titleLines.size()); i++) {
            context.text(font, titleLines.get(i), 6, 6 + i * 9, 0xFF404040, false);
        }
        int power = menu.blastPower();
        Component powerText = Component.translatable("screen.ic2port.nuke_power", power > 0 ? power : "--");
        OriginalGui1201.drawFittedTitle(context, font, powerText, 126, 6, 44, 0xFF802020);
        int rad = menu.radiationRange();
        if (rad > 0) {
            Component radText = Component.translatable("screen.ic2port.nuke_radiation", rad);
            OriginalGui1201.drawFittedTitle(context, font, radText, 128, 18, 42, 0xFF206020);
        }
    }

    //? if <26.4 {
    @Override
    //? }
    protected void extractTooltip(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        //? if <26.4 {
        super.extractTooltip(context, mouseX, mouseY);
        //? }
        //? if >=26.4 {
        /*var _hw = getHoveredSlot();
        net.minecraft.world.inventory.Slot hoveredSlot = _hw != null ? _hw.slot() : null;*///? }
        if (menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()) {
            if (hoveredSlot.index == 0) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.nuke_core_slot"), mouseX, mouseY);
            } else if (hoveredSlot.index >= 1 && hoveredSlot.index <= 8) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.nuke_explosive_slot"), mouseX, mouseY);
            }
        }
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
        extractTooltip(context, mouseX, mouseY);
    }
}
