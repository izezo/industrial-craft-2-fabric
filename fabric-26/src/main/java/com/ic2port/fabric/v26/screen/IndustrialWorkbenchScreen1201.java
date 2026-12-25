package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Client GUI for Industrial Workbench backed by guiindustrialworkbench.png (194x228 L-shaped panel). */
public final class IndustrialWorkbenchScreen1201 extends AbstractContainerScreen<IndustrialWorkbenchScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guiindustrialworkbench.png");

    public IndustrialWorkbenchScreen1201(IndustrialWorkbenchScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 194, 228);
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.wb_craft"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_WB_CRAFT, 0))
                .bounds(x + 150, y + 43, 36, 14).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.wb_craft_all"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_WB_CRAFT_ALL, 0))
                .bounds(x + 150, y + 60, 36, 14).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.wb_clear"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_WB_CLEAR, 0))
                .bounds(x + 150, y + 77, 36, 14).build());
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
        com.ic2port.fabric.v26.util.Draw121.tex(context, TEXTURE, x, y, 0, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 5, 0xFF404040);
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
        //? if <26.4 {
        extractTooltip(context, mouseX, mouseY);
        //? }
    }
}
