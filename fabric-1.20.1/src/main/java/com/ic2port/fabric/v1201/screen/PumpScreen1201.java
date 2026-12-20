package com.ic2port.fabric.v1201.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Client GUI for IC2 Fluid Pump with 8-bucket fluid sprite gauge, EU bolt, and tooltips. */
public final class PumpScreen1201 extends HandledScreen<PumpScreenHandler1201> {
    public PumpScreen1201(PumpScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        GuiWidgets1201.drawEnergyBolt(context, x + 10, y + 24,
                Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity()));
        GuiWidgets1201.drawProgressArrow(context, x + 28, y + 37, handler.isPumping() ? 1.0 : 0.0, "pump");
        GuiWidgets1201.drawFluidBar(context, x + 92, y + 18, 16, 48, handler.fluid(),
                Math.max(0.0, (double) handler.fluidMb() / (double) handler.capacityMb()));
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        context.drawText(textRenderer, playerInventoryTitle, 8, 72, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        if (GuiWidgets1201.inRect(mouseX, mouseY, x + 10, y + 24, 16, 16)) {
            context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 28, y + 37, 36, 13)) {
            context.drawTooltip(textRenderer,
                    Text.translatable(handler.isPumping() ? "tooltip.ic2port.pump_active" : "tooltip.ic2port.pump_idle"),
                    mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 92, y + 18, 16, 48)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(
                    handler.fluid(), handler.fluidMb(), handler.capacityMb()), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
