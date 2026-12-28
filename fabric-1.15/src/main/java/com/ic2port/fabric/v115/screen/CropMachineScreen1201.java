package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluids;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client GUI for Crop Harvester (guicropharvester.png) and Crop Matron (guicropmatron.png). */
public final class CropMachineScreen1201 extends ContainerScreen<CropMachineScreenHandler1201> {
    private static final Identifier HARVESTER_TEX = OriginalGui1201.texture("guicropharvester.png");
    private static final Identifier MATRON_TEX = OriginalGui1201.texture("guicropmatron.png");

    public CropMachineScreen1201(CropMachineScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = container.isMatron() ? 192 : 166;
    }

    @Override
    protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        boolean matron = container.isMatron();
        Identifier tex = matron ? MATRON_TEX : HARVESTER_TEX;
        context.drawTexture(tex, x, y, 0, 0.0f, 0.0f, containerWidth, containerHeight, 256, 256);
        double energyRatio = Math.max(0.0, Math.min(1.0, (double) container.energy() / (double) container.energyCapacity()));
        if (matron) {
            // Extra 16th slot framed cleanly at top of upgrade column
            OriginalGui1201.drawSlotFrame(context, x + 151, y + 7);
            GuiWidgets1201.drawEnergyBolt(context, x + 134, y + 81, energyRatio);
            GuiWidgets1201.drawFluidSpriteFill(context, x + 11, y + 26, 24, 47, Fluids.WATER,
                    (double) Math.max(0, container.waterMb()) / Math.max(1, container.waterCapMb()));
        } else {
            GuiWidgets1201.drawEnergyBolt(context, x + 15, y + 36, energyRatio);
        }
    }

    @Override
    protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 6, 0x404040);
        int invY = container.isMatron() ? 99 : 72;
        context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), 8, invY, 0x404040, false);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        boolean matron = container.isMatron();
        int boltX = matron ? x + 134 : x + 15;
        int boltY = matron ? y + 81 : y + 36;
        if (playerInventory.getCursorStack().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
            context.drawTooltip(font,
                    com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.energy", container.energy(), container.energyCapacity()), mouseX, mouseY);
        } else if (playerInventory.getCursorStack().isEmpty() && matron && GuiWidgets1201.inRect(mouseX, mouseY, x + 11, y + 26, 24, 47)) {
            context.drawTooltip(font,
                    GuiWidgets1201.fluidAmountTooltip(Fluids.WATER, container.waterMb(), container.waterCapMb()),
                    mouseX, mouseY);
        } else {
            drawMouseoverTooltip(mouseX, mouseY);
        }
    }
}
