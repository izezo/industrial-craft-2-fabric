package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Client GUI for IC2 Fluid Pump matching original assets/ic2/guidef/pump.xml (176x166). */
public final class PumpScreen1201 extends HandledScreen<PumpScreenHandler1201> {
    public PumpScreen1201(PumpScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        // pump.xml: energygauge (12,28), progressdrop (36,34), fluidtank (70,16), pump_arrow (93,36)
        GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 27,
                Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity())));
        GuiWidgets1201.drawProgressDrop(context, x + 36, y + 34, handler.isPumping() ? 1.0 : 0.0);
        GuiWidgets1201.drawFluidTank(context, x + 70, y + 16, handler.fluid(),
                Math.max(0.0, (double) handler.fluidMb() / (double) Math.max(1, handler.capacityMb())));
        GuiWidgets1201.drawPumpArrowOverlay(context, x + 93, y + 36);
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0x404040);
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        if (playerInventory.getCursorStack().isEmpty()) {
            if (GuiWidgets1201.inRect(mouseX, mouseY, x + 8, y + 27, 16, 16)) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 31, y + 34, 32, 16)) {
                context.drawTooltip(textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable(handler.isPumping() ? "tooltip.ic2port.pump_active" : "tooltip.ic2port.pump_idle"),
                        mouseX, mouseY);
            } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 70, y + 16, 20, 55)) {
                context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(
                        handler.fluid(), handler.fluidMb(), handler.capacityMb()), mouseX, mouseY);
            } else {
                drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
            }
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
