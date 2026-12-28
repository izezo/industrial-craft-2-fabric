package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.List;

/** Client GUI for Transformers using guitransfomer.png and 3 explicit mode buttons. */
public final class TransformerScreen1201 extends ContainerScreen<TransformerScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guitransfomer.png");
    private ButtonWidget redstoneBtn;
    private ButtonWidget stepDownBtn;
    private ButtonWidget stepUpBtn;

    public TransformerScreen1201(TransformerScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = 219;
    }

    @Override
    protected void init() {
        super.init();
        redstoneBtn = addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal("RS"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 0))
                .dimensions(x + 8, y + 66, 52, 16).build());
        stepDownBtn = addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal("\u2193"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 1))
                .dimensions(x + 62, y + 66, 52, 16).build());
        stepUpBtn = addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal("\u2191"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 2))
                .dimensions(x + 116, y + 66, 52, 16).build());
        syncButtonState();
    }

    private void syncButtonState() {
        int m = container.modeOrdinal();
        if (redstoneBtn != null) redstoneBtn.active = (m != 0);
        if (stepDownBtn != null) stepDownBtn.active = (m != 1);
        if (stepUpBtn != null) stepUpBtn.active = (m != 2);
    }

    @Override
    protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawMachine(context, TEXTURE, x, y, containerWidth, containerHeight);
        GuiWidgets1201.drawEnergyBolt(context, x + 16, y + 32,
                (double) container.energy() / (double) Math.max(1L, container.capacity()));
        int activeIdx = Math.max(0, Math.min(2, container.modeOrdinal()));
        int bx = x + 7 + activeIdx * 54;
        int by = y + 65;
        int bw = 54;
        int bh = 18;
        int highlight = 0xff2db84d;
        context.fill(bx, by, bx + bw, by + 1, highlight);
        context.fill(bx, by + bh - 1, bx + bw, by + bh, highlight);
        context.fill(bx, by, bx + 1, by + bh, highlight);
        context.fill(bx + bw - 1, by, bx + bw, by + bh, highlight);
    }

    @Override
    protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 6, 0x404040);
        long inPacket = container.stepUp() ? container.lowPacket() : container.highPacket();
        long outPacket = container.stepUp() ? container.highPacket() : container.lowPacket();
        OriginalGui1201.drawFittedTitle(context, font,
                com.ic2port.fabric.v115.util.Text119.literal(inPacket + " -> " + outPacket + " EU/t"), 50, 29, 90, 0x55FF88);
        OriginalGui1201.drawFittedTitle(context, font,
                com.ic2port.fabric.v115.util.Text119.literal(container.energy() + " / " + container.capacity() + " EU"), 50, 45, 90, 0x55DDFF);
        String key = ((java.util.function.Supplier<String>) (() -> { switch (container.modeOrdinal()) {
            case 1:
                return "screen.ic2port.transformer_step_down";
            case 2:
                return "screen.ic2port.transformer_step_up";
            default:
                return "screen.ic2port.transformer_redstone";
        } })).get();
        OriginalGui1201.drawFittedTitle(context, font, com.ic2port.fabric.v115.util.Text119.translatable(key), 8, 92, 160, 0x204080);
        OriginalGui1201.drawFittedTitle(context, font,
                com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.transformer_flow", inPacket, outPacket),
                8, 106, 160, 0x205828);
        context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), 8, 125, 0x404040, false);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        syncButtonState();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        if (!playerInventory.getCursorStack().isEmpty()) {
            return;
        }
        if (GuiWidgets1201.inRect(mouseX, mouseY, x + 16, y + 32, 16, 16)) {
            context.drawTooltip(font,
                    com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.energy", container.energy(), container.capacity()),
                    mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 8, y + 66, 52, 16)) {
            context.drawTooltip(font, com.ic2port.fabric.v115.util.Col116.listOf(
                    com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.transformer_mode_full.0"),
                    com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.transformer_redstone_desc").formatted(Formatting.GRAY)),
                    mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 62, y + 66, 52, 16)) {
            context.drawTooltip(font, com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.transformer_mode_full.1"), mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 116, y + 66, 52, 16)) {
            context.drawTooltip(font, com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.transformer_mode_full.2"), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(mouseX, mouseY);
        }
    }
}
