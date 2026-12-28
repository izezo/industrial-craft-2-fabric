package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluids;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client GUI for Crop Harvester (guicropharvester.png) and Crop Matron (guicropmatron.png). */
public final class CropMachineScreen1201 extends HandledScreen<CropMachineScreenHandler1201> {
    private static final Identifier HARVESTER_TEX = OriginalGui1201.texture("guicropharvester.png");
    private static final Identifier MATRON_TEX = OriginalGui1201.texture("guicropmatron.png");

    public CropMachineScreen1201(CropMachineScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = handler.isMatron() ? 192 : 166;
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        boolean matron = handler.isMatron();
        Identifier tex = matron ? MATRON_TEX : HARVESTER_TEX;
        context.drawTexture(tex, x, y, 0, 0.0f, 0.0f, backgroundWidth, backgroundHeight, 256, 256);
        double energyRatio = Math.max(0.0, Math.min(1.0, (double) handler.energy() / (double) handler.energyCapacity()));
        if (matron) {
            // Extra 16th slot framed cleanly at top of upgrade column
            OriginalGui1201.drawSlotFrame(context, x + 151, y + 7);
            GuiWidgets1201.drawEnergyBolt(context, x + 134, y + 81, energyRatio);
            GuiWidgets1201.drawFluidSpriteFill(context, x + 11, y + 26, 24, 47, Fluids.WATER,
                    (double) Math.max(0, handler.waterMb()) / Math.max(1, handler.waterCapMb()));
        } else {
            GuiWidgets1201.drawEnergyBolt(context, x + 15, y + 36, energyRatio);
        }
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0x404040);
        int invY = handler.isMatron() ? 99 : 72;
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, invY, 0x404040, false);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        boolean matron = handler.isMatron();
        int boltX = matron ? x + 134 : x + 15;
        int boltY = matron ? y + 81 : y + 36;
        if (playerInventory.getCursorStack().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
            context.drawTooltip(textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if (playerInventory.getCursorStack().isEmpty() && matron && GuiWidgets1201.inRect(mouseX, mouseY, x + 11, y + 26, 24, 47)) {
            context.drawTooltip(textRenderer,
                    GuiWidgets1201.fluidAmountTooltip(Fluids.WATER, handler.waterMb(), handler.waterCapMb()),
                    mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
