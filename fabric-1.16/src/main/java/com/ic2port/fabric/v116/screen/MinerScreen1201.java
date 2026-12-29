package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
/* tooltip */
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for standard Miner (guiminer.png) and Advanced Miner (guiadvminer.png). */
public final class MinerScreen1201 extends HandledScreen<MinerScreenHandler1201> {
    private static final Identifier MINER_TEX = OriginalGui1201.texture("guiminer.png");
    private static final Identifier ADV_MINER_TEX = OriginalGui1201.texture("guiadvminer.png");
    private ButtonWidget silkBtn;
    private ButtonWidget resetBtn;
    private ButtonWidget filterBtn;
    private Boolean lastSilk;
    private Boolean lastBlacklist;

    public MinerScreen1201(MinerScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = handler.isAdvanced() ? 203 : 166;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        silkBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.miner_silk"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, MinerBlockEntity1201.ACTION_TOGGLE_SILK, -1))
                .dimensions(x + 126, y + 46, 22, 16).build());
        filterBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.miner_filter"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, MinerBlockEntity1201.ACTION_TOGGLE_BLACKLIST, -1))
                .dimensions(x + 126, y + 26, 22, 16).build());
        resetBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.miner_reset"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, MinerBlockEntity1201.ACTION_RESET, 0))
                .tooltip(com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.miner_reset")))
                .dimensions(x + 126, y + 66, 22, 16).build());
        lastSilk = null;
        lastBlacklist = null;
        updateModeButtons();
    }

    private void updateModeButtons() {
        boolean adv = handler.isAdvanced();
        boolean silk = handler.silkTouch();
        boolean blacklist = handler.blacklist();
        if (silkBtn != null) {
            silkBtn.visible = adv;
            silkBtn.setMessage(com.ic2port.fabric.v116.util.Text119.literal(silk ? "S" : "N"));
            if (lastSilk == null || lastSilk != silk) {
                //? if >=1.19.3 {
                /*silkBtn.setTooltip(com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable(
                        silk ? "screen.ic2port.miner_silk" : "screen.ic2port.miner_norm")));
                *///?}
                lastSilk = silk;
            }
        }
        if (resetBtn != null) {
            resetBtn.visible = adv;
            resetBtn.setMessage(com.ic2port.fabric.v116.util.Text119.literal("R"));
        }
        if (filterBtn != null) {
            filterBtn.visible = adv;
            filterBtn.setMessage(com.ic2port.fabric.v116.util.Text119.literal(blacklist ? "B" : "W"));
            if (lastBlacklist == null || lastBlacklist != blacklist) {
                //? if >=1.19.3 {
                /*filterBtn.setTooltip(com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable(
                        blacklist ? "screen.ic2port.blacklist_short" : "screen.ic2port.whitelist_short")));
                *///?}
                lastBlacklist = blacklist;
            }
        }
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        if (handler.isAdvanced()) {
            OriginalGui1201.drawMachine(context, ADV_MINER_TEX, x, y, backgroundWidth, backgroundHeight);
            for (int i = 0; i < 5; i++) {
                OriginalGui1201.drawSlotFrame(context, x + 7 + i * 18, y + 99);
            }
            GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 51,
                    Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity())));
        } else {
            OriginalGui1201.drawMachine(context, MINER_TEX, x, y, backgroundWidth, backgroundHeight);
            GuiWidgets1201.drawEnergyBolt(context, x + 152, y + 40,
                    Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity())));
        }
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        if (handler.isAdvanced()) {
            OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0x404040);
            String filterKey = handler.blacklist() ? "screen.ic2port.blacklist_short" : "screen.ic2port.whitelist_short";
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.literal("Y:" + handler.currentY() + " | ")
                            .append(com.ic2port.fabric.v116.util.Text119.translatable(handler.silkTouch() ? "screen.ic2port.miner_silk" : "screen.ic2port.miner_norm")),
                    39, 30, 80, 0x55FF88);
            OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.translatable(filterKey), 100, 105, 66, 0x55DDFF);
        } else {
            OriginalGui1201.drawCenteredTitle(context, textRenderer,
                    title.copy().append(com.ic2port.fabric.v116.util.Text119.literal(" (Y:" + handler.currentY() + ")")),
                    backgroundWidth, 6, 0x404040);
        }
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        updateModeButtons();
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        int boltX = handler.isAdvanced() ? x + 8 : x + 152;
        int boltY = handler.isAdvanced() ? y + 51 : y + 40;
        if (playerInventory.getCursorStack().isEmpty()) {
            if (GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
                context.drawTooltip(textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else {
                drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
            }
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
