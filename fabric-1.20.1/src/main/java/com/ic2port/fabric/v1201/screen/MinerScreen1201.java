package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v1201.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for standard Miner and Advanced Miner. */
public final class MinerScreen1201 extends HandledScreen<MinerScreenHandler1201> {
    private ButtonWidget silkBtn;
    private ButtonWidget resetBtn;
    private ButtonWidget filterBtn;

    public MinerScreen1201(MinerScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 205;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        silkBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.miner_silk"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, MinerBlockEntity1201.ACTION_TOGGLE_SILK, -1))
                .dimensions(x + 48, y + 21, 66, 14).build());
        resetBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.lathe_reset"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, MinerBlockEntity1201.ACTION_RESET, 0))
                .dimensions(x + 48, y + 55, 38, 14).build());
        filterBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.miner_filter"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, MinerBlockEntity1201.ACTION_TOGGLE_BLACKLIST, -1))
                .dimensions(x + 48, y + 38, 66, 14).build());
        updateModeButtons();
    }

    private void updateModeButtons() {
        boolean adv = handler.isAdvanced();
        if (silkBtn != null) {
            silkBtn.visible = adv;
            silkBtn.setMessage(Text.translatable(handler.silkTouch()
                    ? "screen.ic2port.miner_silk" : "screen.ic2port.miner_norm"));
        }
        if (resetBtn != null) resetBtn.visible = adv;
        if (filterBtn != null) {
            filterBtn.visible = adv;
            filterBtn.setMessage(Text.translatable(handler.blacklist()
                    ? "screen.ic2port.blacklist_short" : "screen.ic2port.whitelist_short"));
        }
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        GuiWidgets1201.drawEnergyBolt(context, x + 88, y + 57,
                Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity()));
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        if (handler.isAdvanced()) {
            String filterKey = handler.blacklist() ? "screen.ic2port.blacklist_short" : "screen.ic2port.whitelist_short";
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.literal("Y:" + handler.currentY()),
                    8, 41, 38, 0x404040);
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable(handler.silkTouch() ? "screen.ic2port.miner_silk" : "screen.ic2port.miner_norm"),
                    8, 51, 38, 0x404040);
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable(filterKey), 8, 61, 38, 0x404040);
        } else {
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable("screen.ic2port.miner_y_mode",
                    handler.currentY(), Text.translatable("screen.ic2port.miner_norm")),
                    8, 44, 102, 0x404040);
        }
        context.drawText(textRenderer, playerInventoryTitle, 8, 112, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateModeButtons();
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        if (GuiWidgets1201.inRect(mouseX, mouseY, x + 88, y + 57, 16, 16)) {
            context.drawTooltip(textRenderer,
                    Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
