package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** Client GUI for Transformers using guitransfomer.png and 3 explicit mode buttons. */
public final class TransformerScreen1201 extends HandledScreen<TransformerScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guitransfomer.png");
    private ButtonWidget redstoneBtn;
    private ButtonWidget stepDownBtn;
    private ButtonWidget stepUpBtn;

    public TransformerScreen1201(TransformerScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        redstoneBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.transformer_redstone"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 0))
                .dimensions(x + 108, y + 18, 60, 16).build());
        stepDownBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.transformer_step_down"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 1))
                .dimensions(x + 108, y + 36, 60, 16).build());
        stepUpBtn = addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.transformer_step_up"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 2))
                .dimensions(x + 108, y + 54, 60, 16).build());
        syncButtonState();
    }

    private void syncButtonState() {
        int m = handler.modeOrdinal();
        if (redstoneBtn != null) redstoneBtn.active = (m != 0);
        if (stepDownBtn != null) stepDownBtn.active = (m != 1);
        if (stepUpBtn != null) stepUpBtn.active = (m != 2);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        GuiWidgets1201.drawEnergyBolt(context, x + 12, y + 28,
                (double) handler.energy() / (double) Math.max(1L, handler.capacity()));
        int activeIdx = Math.max(0, Math.min(2, handler.modeOrdinal()));
        int bx = x + 107;
        int by = y + 17 + activeIdx * 18;
        int bw = 62;
        int bh = 18;
        int highlight = 0xff2db84d;
        context.fill(bx, by, bx + bw, by + 1, highlight);
        context.fill(bx, by + bh - 1, bx + bw, by + bh, highlight);
        context.fill(bx, by, bx + 1, by + bh, highlight);
        context.fill(bx + bw - 1, by, bx + bw, by + bh, highlight);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        String key = switch (handler.modeOrdinal()) {
            case 1 -> "screen.ic2port.transformer_step_down";
            case 2 -> "screen.ic2port.transformer_step_up";
            default -> "screen.ic2port.transformer_redstone";
        };
        OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable(key), 34, 24, 70, 0x204080);
        long inPacket = handler.stepUp() ? handler.lowPacket() : handler.highPacket();
        long outPacket = handler.stepUp() ? handler.highPacket() : handler.lowPacket();
        OriginalGui1201.drawFittedTitle(context, textRenderer,
                Text.translatable("screen.ic2port.transformer_flow", inPacket, outPacket),
                8, 54, 96, 0x205828);
        context.drawText(textRenderer, playerInventoryTitle, 8, 72, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        syncButtonState();
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        if (GuiWidgets1201.inRect(mouseX, mouseY, x + 12, y + 28, 16, 16)) {
            context.drawTooltip(textRenderer,
                    Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.capacity()),
                    mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 108, y + 18, 60, 16)) {
            context.drawTooltip(textRenderer, List.of(
                    Text.translatable("screen.ic2port.transformer_mode_full.0"),
                    Text.translatable("tooltip.ic2port.transformer_redstone_desc").formatted(Formatting.GRAY)),
                    mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 108, y + 36, 60, 16)) {
            context.drawTooltip(textRenderer, Text.translatable("screen.ic2port.transformer_mode_full.1"), mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 108, y + 54, 60, 16)) {
            context.drawTooltip(textRenderer, Text.translatable("screen.ic2port.transformer_mode_full.2"), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
