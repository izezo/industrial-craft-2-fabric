package com.ic2port.fabric.v1201.screen;

import net.minecraft.client.gui.DrawContext;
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
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawMachine(context, TEXTURE, x, y, backgroundWidth, backgroundHeight);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawTextWrapped(textRenderer, title, 6, 6, 44, 0x404040);
        int power = handler.blastPower();
        Text powerText = Text.translatable("screen.ic2port.nuke_power", power > 0 ? power : "--");
        context.drawTextWrapped(textRenderer, powerText, 126, 6, 44, 0x802020);
        int rad = handler.radiationRange();
        if (rad > 0) {
            Text radText = Text.translatable("screen.ic2port.nuke_radiation", rad);
            context.drawTextWrapped(textRenderer, radText, 126, 22, 44, 0x206020);
        }
    }

    @Override
    protected void drawMouseoverTooltip(DrawContext context, int mouseX, int mouseY) {
        super.drawMouseoverTooltip(context, mouseX, mouseY);
        if (focusedSlot != null && !focusedSlot.hasStack()) {
            if (focusedSlot.id == 0) {
                context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.nuke_core_slot"), mouseX, mouseY);
            } else if (focusedSlot.id >= 1 && focusedSlot.id <= 8) {
                context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.nuke_explosive_slot"), mouseX, mouseY);
            }
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
