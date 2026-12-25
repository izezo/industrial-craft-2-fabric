package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Client GUI for Turning Table (Lathe) displaying the 5-segment lathe carving profile. */
public final class LatheScreen1201 extends AbstractContainerScreen<LatheScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guilathe.png");

    public LatheScreen1201(LatheScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        for (int i = 0; i < 5; i++) {
            final int segment = i;
            addRenderableWidget(Button.builder(Component.literal("-"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, TurningTableBlockEntity1201.ACTION_CARVE_SEGMENT, segment))
                    .bounds(x + 44 + i * 18, y + 42, 16, 12).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.lathe_reset"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, TurningTableBlockEntity1201.ACTION_RESET_PROFILE, 0))
                .bounds(x + 44, y + 54, 42, 14).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.lathe_target"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, TurningTableBlockEntity1201.ACTION_CYCLE_TARGET, 0))
                .bounds(x + 90, y + 54, 44, 14).build());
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
        // Dark viewport framing the 5 carved lathe blank segments
        context.fill(x + 41, y + 23, x + 135, y + 40, 0xFF20242A);
        for (int i = 0; i < 5; i++) {
            int val = menu.profileSegment(i);
            int barH = Math.max(2, val * 3);
            int barY = y + 31 - barH / 2;
            int bx = x + 45 + i * 18;
            context.fill(bx, barY, bx + 14, barY + barH, 0xFFB0B8C4);
        }
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, font, title, 34, 5, 134, 0xFF404040);
        String tgt = menu.targetRecipe() == 0 ? "5-4-3-4-5" : "4-3-2-3-4";
        OriginalGui1201.drawFittedTitle(context, font, Component.literal(menu.kineticBuffer() + " kU | " + tgt), 44, 14, 118, 0xFF404040);
        context.text(font, playerInventoryTitle, 32, 72, 0xFF404040, false);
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
