package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client GUI for the 12-slot lead-lined Containment Box. */
public final class ContainmentBoxScreen1201 extends HandledScreen<ContainmentBoxScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guicontainmentbox.png");

    public ContainmentBoxScreen1201(ContainmentBoxScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawMachine(context, TEXTURE, x, y, backgroundWidth, backgroundHeight);
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        int invX = (backgroundWidth - textRenderer.getWidth(com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"))) / 2;
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), invX, 74, 0x404040, false);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
    }
}
