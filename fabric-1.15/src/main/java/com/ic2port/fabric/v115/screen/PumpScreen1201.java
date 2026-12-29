package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Client GUI for IC2 Fluid Pump matching original assets/ic2/guidef/pump.xml (176x166). */
public final class PumpScreen1201 extends ContainerScreen<PumpScreenHandler1201> {
    public PumpScreen1201(PumpScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = 166;
    }

    @Override
    protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, containerWidth, containerHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, container);
        // pump.xml: energygauge (12,28), progressdrop (36,34), fluidtank (70,16), pump_arrow (93,36)
        GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 27,
                Math.max(0.0, (double) container.energy() / (double) Math.max(1L, container.energyCapacity())));
        GuiWidgets1201.drawProgressDrop(context, x + 36, y + 34, container.isPumping() ? 1.0 : 0.0);
        GuiWidgets1201.drawFluidTank(context, x + 70, y + 16, container.fluid(),
                Math.max(0.0, (double) container.fluidMb() / (double) Math.max(1, container.capacityMb())));
        GuiWidgets1201.drawPumpArrowOverlay(context, x + 93, y + 36);
    }

    @Override
    protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 6, 0x404040);
        context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        if (playerInventory.getCursorStack().isEmpty()) {
            if (GuiWidgets1201.inRect(mouseX, mouseY, x + 8, y + 27, 16, 16)) {
                context.drawTooltip(font, com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.energy", container.energy(), container.energyCapacity()), mouseX, mouseY);
            } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 31, y + 34, 32, 16)) {
                context.drawTooltip(font,
                        com.ic2port.fabric.v115.util.Text119.translatable(container.isPumping() ? "tooltip.ic2port.pump_active" : "tooltip.ic2port.pump_idle"),
                        mouseX, mouseY);
            } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 70, y + 16, 20, 55)) {
                context.drawTooltip(font, GuiWidgets1201.fluidAmountTooltip(
                        container.fluid(), container.fluidMb(), container.capacityMb()), mouseX, mouseY);
            } else {
                drawMouseoverTooltip(mouseX, mouseY);
            }
        } else {
            drawMouseoverTooltip(mouseX, mouseY);
        }
    }
}
