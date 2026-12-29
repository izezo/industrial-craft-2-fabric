package com.ic2port.fabric.v26.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Client GUI for IC2 Fluid Pump matching original assets/ic2/guidef/pump.xml (176x166). */
public final class PumpScreen1201 extends AbstractContainerScreen<PumpScreenHandler1201> {
    public PumpScreen1201(PumpScreenHandler1201 handler, Inventory inventory, Component title) {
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
        // pump.xml: energygauge (12,28), progressdrop (36,34), fluidtank (70,16), pump_arrow (93,36)
        GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 27,
                Math.max(0.0, (double) menu.energy() / (double) Math.max(1L, menu.energyCapacity())));
        GuiWidgets1201.drawProgressDrop(context, x + 36, y + 34, menu.isPumping() ? 1.0 : 0.0);
        GuiWidgets1201.drawFluidTank(context, x + 70, y + 16, menu.fluid(),
                Math.max(0.0, (double) menu.fluidMb() / (double) Math.max(1, menu.capacityMb())));
        GuiWidgets1201.drawPumpArrowOverlay(context, x + 93, y + 36);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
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
        if (menu.getCarried().isEmpty()) {
            if (GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 8, topPos + 27, 16, 16)) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
            } else if (GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 31, topPos + 34, 32, 16)) {
                context.setTooltipForNextFrame(font,
                        Component.translatable(menu.isPumping() ? "tooltip.ic2port.pump_active" : "tooltip.ic2port.pump_idle"),
                        mouseX, mouseY);
            } else if (GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 70, topPos + 16, 20, 55)) {
                context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(
                        menu.fluid(), menu.fluidMb(), menu.capacityMb()), mouseX, mouseY);
            } else {
                //? if <26.4 {
                extractTooltip(context, mouseX, mouseY);
                //? }
            }
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
    }
}
