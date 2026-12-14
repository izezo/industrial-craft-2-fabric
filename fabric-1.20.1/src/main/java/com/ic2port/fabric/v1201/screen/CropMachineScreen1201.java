package com.ic2port.fabric.v1201.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluids;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client GUI for Crop Harvester and Crop Matron. */
public final class CropMachineScreen1201 extends HandledScreen<CropMachineScreenHandler1201> {
    public CropMachineScreen1201(CropMachineScreenHandler1201 handler, PlayerInventory inventory, Text title) {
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
        GuiWidgets1201.drawEnergyBolt(context, x + 154, y + 6,
                Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity()));
        if (handler.isMatron()) {
            GuiWidgets1201.drawFluidBar(context, x + 161, y + 27, 8, 36, Fluids.WATER,
                    (double) Math.max(0, handler.waterMb()) / Math.max(1, handler.waterCapMb()));
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 142, 0x404040);
        Text info = handler.isMatron()
                ? Text.translatable("screen.ic2port.crop_eu_water", handler.energy(), handler.waterMb())
                : Text.translatable("screen.ic2port.crop_eu", handler.energy());
        OriginalGui1201.drawFittedTitle(context, textRenderer, info, 8, 17, 142, 0x404040);
        context.drawText(textRenderer, playerInventoryTitle, 8, 72, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        if (GuiWidgets1201.inRect(mouseX, mouseY, x + 154, y + 6, 16, 16)) {
            context.drawTooltip(textRenderer,
                    Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if (handler.isMatron() && GuiWidgets1201.inRect(mouseX, mouseY, x + 161, y + 27, 8, 36)) {
            context.drawTooltip(textRenderer,
                    Text.translatable("tooltip.ic2port.fluid_amount", handler.waterMb(), handler.waterCapMb()),
                    mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
