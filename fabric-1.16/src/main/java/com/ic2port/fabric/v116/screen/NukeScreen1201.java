package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Client GUI for the IC2 Nuke payload configuration screen (176x219 matching nuke.xml). */
public final class NukeScreen1201 extends HandledScreen<NukeScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guinuke.png");

    public NukeScreen1201(NukeScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 219;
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
        java.util.List<net.minecraft.text.OrderedText> titleLines = textRenderer.wrapLines(title, 44);
        for (int i = 0; i < Math.min(2, titleLines.size()); i++) {
            context.drawText(textRenderer, titleLines.get(i), 6, 6 + i * 9, 0x404040, false);
        }
        int power = handler.blastPower();
        Text powerText = com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.nuke_power", power > 0 ? power : "--");
        OriginalGui1201.drawFittedTitle(context, textRenderer, powerText, 126, 6, 44, 0x802020);
        int rad = handler.radiationRange();
        if (rad > 0) {
            Text radText = com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.nuke_radiation", rad);
            OriginalGui1201.drawFittedTitle(context, textRenderer, radText, 128, 18, 42, 0x206020);
        }
    }

    @Override
    protected void drawMouseoverTooltip(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        super.drawMouseoverTooltip(matrices, mouseX, mouseY);
        if (playerInventory.getCursorStack().isEmpty() && focusedSlot != null && !focusedSlot.hasStack()) {
            if (focusedSlot.id == 0) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.nuke_core_slot"), mouseX, mouseY);
            } else if (focusedSlot.id >= 1 && focusedSlot.id <= 8) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.nuke_explosive_slot"), mouseX, mouseY);
            }
        }
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
    }
}
