package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client GUI for the IC2 Nuke payload configuration screen (176x219 matching nuke.xml). */
public final class NukeScreen1201 extends ContainerScreen<NukeScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guinuke.png");

    public NukeScreen1201(NukeScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = 219;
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
        java.util.List<String> titleLines = font.wrapStringToWidthAsList(title.asFormattedString(), 44);
        for (int i = 0; i < Math.min(2, titleLines.size()); i++) {
            context.drawText(font, titleLines.get(i), 6, 6 + i * 9, 0x404040, false);
        }
        int power = container.blastPower();
        Text powerText = com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.nuke_power", power > 0 ? power : "--");
        OriginalGui1201.drawFittedTitle(context, font, powerText, 126, 6, 44, 0x802020);
        int rad = container.radiationRange();
        if (rad > 0) {
            Text radText = com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.nuke_radiation", rad);
            OriginalGui1201.drawFittedTitle(context, font, radText, 128, 18, 42, 0x206020);
        }
    }

    @Override
    protected void drawMouseoverTooltip(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        super.drawMouseoverTooltip(mouseX, mouseY);
        if (playerInventory.getCursorStack().isEmpty() && focusedSlot != null && !focusedSlot.hasStack()) {
            if (focusedSlot.id == 0) {
                context.drawTooltip(font, com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.nuke_core_slot"), mouseX, mouseY);
            } else if (focusedSlot.id >= 1 && focusedSlot.id <= 8) {
                context.drawTooltip(font, com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.nuke_explosive_slot"), mouseX, mouseY);
            }
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        drawMouseoverTooltip(mouseX, mouseY);
    }
}
