package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client GUI for the 12-slot lead-lined Containment Box. */
public final class ContainmentBoxScreen1201 extends ContainerScreen<ContainmentBoxScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guicontainmentbox.png");

    public ContainmentBoxScreen1201(ContainmentBoxScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = 166;
    }

    @Override
    protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        OriginalGui1201.drawMachine(context, TEXTURE, x, y, containerWidth, containerHeight);
    }

    @Override
    protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawFittedTitle(context, font, title, 8, 6, 160, 0x404040);
        int invX = (containerWidth - font.getStringWidth(com.ic2port.fabric.v115.util.Text119.translatable("container.inventory").asFormattedString())) / 2;
        context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), invX, 74, 0x404040, false);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        drawMouseoverTooltip(mouseX, mouseY);
    }
}
