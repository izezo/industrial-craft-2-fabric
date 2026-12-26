package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for Turning Table (Lathe) displaying the 5-segment lathe carving profile. */
public final class LatheScreen1201 extends HandledScreen<LatheScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guilathe.png");

    public LatheScreen1201(LatheScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        for (int i = 0; i < 5; i++) {
            final int segment = i;
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("-"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, TurningTableBlockEntity1201.ACTION_CARVE_SEGMENT, segment))
                    .dimensions(x + 44 + i * 18, y + 42, 16, 12).build());
        }
        addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.lathe_reset"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, TurningTableBlockEntity1201.ACTION_RESET_PROFILE, 0))
                .dimensions(x + 44, y + 54, 42, 14).build());
        addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.lathe_target"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, TurningTableBlockEntity1201.ACTION_CYCLE_TARGET, 0))
                .dimensions(x + 90, y + 54, 44, 14).build());
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawMachine(context, TEXTURE, x, y, backgroundWidth, backgroundHeight);
        // Dark viewport framing the 5 carved lathe blank segments
        context.fill(x + 41, y + 23, x + 135, y + 40, 0xFF20242A);
        for (int i = 0; i < 5; i++) {
            int val = handler.profileSegment(i);
            int barH = Math.max(2, val * 3);
            int barY = y + 31 - barH / 2;
            int bx = x + 45 + i * 18;
            context.fill(bx, barY, bx + 14, barY + barH, 0xFFB0B8C4);
        }
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 34, 5, 134, 0x404040);
        String tgt = handler.targetRecipe() == 0 ? "5-4-3-4-5" : "4-3-2-3-4";
        OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.literal(handler.kineticBuffer() + " kU | " + tgt), 44, 14, 118, 0x404040);
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 32, 72, 0x404040, false);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
    }
}
