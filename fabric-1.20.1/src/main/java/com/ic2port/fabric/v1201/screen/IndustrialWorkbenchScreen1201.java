package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v1201.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

/** Client GUI for Industrial Workbench with persistent grid, 18-slot buffer, and tool slots. */
public final class IndustrialWorkbenchScreen1201 extends HandledScreen<IndustrialWorkbenchScreenHandler1201> {
    public IndustrialWorkbenchScreen1201(IndustrialWorkbenchScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 202;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.wb_craft"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CRAFT, 0))
                .dimensions(x + 134, y + 17, 36, 14).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.wb_craft_all"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CRAFT_ALL, 0))
                .dimensions(x + 134, y + 34, 36, 14).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.wb_clear"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CLEAR, 0))
                .dimensions(x + 134, y + 51, 36, 14).build());
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        GuiWidgets1201.drawProgressArrow(context, x + 84, y + 35, 0.0, "industrial_workbench");
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        context.drawText(textRenderer, playerInventoryTitle, 8, 110, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
