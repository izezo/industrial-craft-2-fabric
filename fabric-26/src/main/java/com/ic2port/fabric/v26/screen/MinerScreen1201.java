package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Client GUI for standard Miner (guiminer.png) and Advanced Miner (guiadvminer.png). */
public final class MinerScreen1201 extends AbstractContainerScreen<MinerScreenHandler1201> {
    private static final Identifier MINER_TEX = OriginalGui1201.texture("guiminer.png");
    private static final Identifier ADV_MINER_TEX = OriginalGui1201.texture("guiadvminer.png");
    private Button silkBtn;
    private Button resetBtn;
    private Button filterBtn;
    private Boolean lastSilk;
    private Boolean lastBlacklist;

    public MinerScreen1201(MinerScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, handler.isAdvanced() ? 203 : 166);
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        silkBtn = addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.miner_silk"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, MinerBlockEntity1201.ACTION_TOGGLE_SILK, -1))
                .bounds(x + 126, y + 46, 22, 16).build());
        filterBtn = addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.miner_filter"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, MinerBlockEntity1201.ACTION_TOGGLE_BLACKLIST, -1))
                .bounds(x + 126, y + 26, 22, 16).build());
        resetBtn = addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.miner_reset"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, MinerBlockEntity1201.ACTION_RESET, 0))
                .tooltip(Tooltip.create(Component.translatable("screen.ic2port.miner_reset")))
                .bounds(x + 126, y + 66, 22, 16).build());
        lastSilk = null;
        lastBlacklist = null;
        updateModeButtons();
    }

    private void updateModeButtons() {
        boolean adv = menu.isAdvanced();
        boolean silk = menu.silkTouch();
        boolean blacklist = menu.blacklist();
        if (silkBtn != null) {
            //? if <26.4 {
            silkBtn.visible = adv;
            //? } else {
            /*silkBtn.setVisible(adv);*///? }
            silkBtn.setMessage(Component.literal(silk ? "S" : "N"));
            if (lastSilk == null || lastSilk != silk) {
                silkBtn.setTooltip(Tooltip.create(Component.translatable(
                        silk ? "screen.ic2port.miner_silk" : "screen.ic2port.miner_norm")));
                lastSilk = silk;
            }
        }
        if (resetBtn != null) {
            //? if <26.4 {
            resetBtn.visible = adv;
            //? } else {
            /*resetBtn.setVisible(adv);*///? }
            resetBtn.setMessage(Component.literal("R"));
        }
        if (filterBtn != null) {
            //? if <26.4 {
            filterBtn.visible = adv;
            //? } else {
            /*filterBtn.setVisible(adv);*///? }
            filterBtn.setMessage(Component.literal(blacklist ? "B" : "W"));
            if (lastBlacklist == null || lastBlacklist != blacklist) {
                filterBtn.setTooltip(Tooltip.create(Component.translatable(
                        blacklist ? "screen.ic2port.blacklist_short" : "screen.ic2port.whitelist_short")));
                lastBlacklist = blacklist;
            }
        }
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
        if (menu.isAdvanced()) {
            OriginalGui1201.drawMachine(context, ADV_MINER_TEX, x, y, imageWidth, imageHeight);
            for (int i = 0; i < 5; i++) {
                OriginalGui1201.drawSlotFrame(context, x + 7 + i * 18, y + 99);
            }
            GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 51,
                    Math.max(0.0, (double) menu.energy() / (double) Math.max(1L, menu.energyCapacity())));
        } else {
            OriginalGui1201.drawMachine(context, MINER_TEX, x, y, imageWidth, imageHeight);
            GuiWidgets1201.drawEnergyBolt(context, x + 152, y + 40,
                    Math.max(0.0, (double) menu.energy() / (double) Math.max(1L, menu.energyCapacity())));
        }
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        if (menu.isAdvanced()) {
            OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
            String filterKey = menu.blacklist() ? "screen.ic2port.blacklist_short" : "screen.ic2port.whitelist_short";
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.literal("Y:" + menu.currentY() + " | ")
                            .append(Component.translatable(menu.silkTouch() ? "screen.ic2port.miner_silk" : "screen.ic2port.miner_norm")),
                    39, 30, 80, 0xFF55FF88);
            OriginalGui1201.drawFittedTitle(context, font, Component.translatable(filterKey), 100, 105, 66, 0xFF55DDFF);
        } else {
            OriginalGui1201.drawCenteredTitle(context, font,
                    title.copy().append(Component.literal(" (Y:" + menu.currentY() + ")")),
                    imageWidth, 6, 0xFF404040);
        }
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        updateModeButtons();
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        int boltX = menu.isAdvanced() ? leftPos + 8 : leftPos + 152;
        int boltY = menu.isAdvanced() ? topPos + 51 : topPos + 40;
        if (menu.getCarried().isEmpty()) {
            if (GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
                context.setTooltipForNextFrame(font,
                        Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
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
