package com.ic2port.fabric.v26.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluids;

/** Client GUI for Crop Harvester (guicropharvester.png) and Crop Matron (guicropmatron.png). */
public final class CropMachineScreen1201 extends AbstractContainerScreen<CropMachineScreenHandler1201> {
    private static final Identifier HARVESTER_TEX = OriginalGui1201.texture("guicropharvester.png");
    private static final Identifier MATRON_TEX = OriginalGui1201.texture("guicropmatron.png");

    public CropMachineScreen1201(CropMachineScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, handler.isMatron() ? 192 : 166);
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
        boolean matron = menu.isMatron();
        Identifier tex = matron ? MATRON_TEX : HARVESTER_TEX;
        com.ic2port.fabric.v26.util.Draw121.tex(context, tex, x, y, 0, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
        double energyRatio = Math.max(0.0, Math.min(1.0, (double) menu.energy() / (double) menu.energyCapacity()));
        if (matron) {
            // Extra 16th slot framed cleanly at top of upgrade column
            OriginalGui1201.drawSlotFrame(context, x + 151, y + 7);
            GuiWidgets1201.drawEnergyBolt(context, x + 134, y + 81, energyRatio);
            GuiWidgets1201.drawFluidSpriteFill(context, x + 11, y + 26, 24, 47, Fluids.WATER,
                    (double) Math.max(0, menu.waterMb()) / Math.max(1, menu.waterCapMb()));
        } else {
            GuiWidgets1201.drawEnergyBolt(context, x + 15, y + 36, energyRatio);
        }
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
        int invY = menu.isMatron() ? 99 : 72;
        context.text(font, playerInventoryTitle, 8, invY, 0xFF404040, false);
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
        boolean matron = menu.isMatron();
        int boltX = matron ? leftPos + 134 : leftPos + 15;
        int boltY = matron ? topPos + 81 : topPos + 36;
        if (menu.getCarried().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
            context.setTooltipForNextFrame(font,
                    Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
        } else if (menu.getCarried().isEmpty() && matron && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 11, topPos + 26, 24, 47)) {
            context.setTooltipForNextFrame(font,
                    GuiWidgets1201.fluidAmountTooltip(Fluids.WATER, menu.waterMb(), menu.waterCapMb()),
                    mouseX, mouseY);
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
    }
}
