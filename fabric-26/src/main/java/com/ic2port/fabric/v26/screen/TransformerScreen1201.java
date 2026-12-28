package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Client GUI for Transformers using guitransfomer.png and 3 explicit mode buttons. */
public final class TransformerScreen1201 extends AbstractContainerScreen<TransformerScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guitransfomer.png");
    private Button redstoneBtn;
    private Button stepDownBtn;
    private Button stepUpBtn;

    public TransformerScreen1201(TransformerScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 219);
    }

    @Override
    protected void init() {
        super.init();
        redstoneBtn = addRenderableWidget(Button.builder(Component.literal("RS"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, 0))
                .bounds(leftPos + 8, topPos + 66, 52, 16).build());
        stepDownBtn = addRenderableWidget(Button.builder(Component.literal("\u2193"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, 1))
                .bounds(leftPos + 62, topPos + 66, 52, 16).build());
        stepUpBtn = addRenderableWidget(Button.builder(Component.literal("\u2191"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, 2))
                .bounds(leftPos + 116, topPos + 66, 52, 16).build());
        syncButtonState();
    }

    private void syncButtonState() {
        int m = menu.modeOrdinal();
        if (redstoneBtn != null) redstoneBtn.active = (m != 0);
        if (stepDownBtn != null) stepDownBtn.active = (m != 1);
        if (stepUpBtn != null) stepUpBtn.active = (m != 2);
    }

    //? if <26.4 {
    @Override public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractBackgroundImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractBackground(GuiGraphicsExtractor context) { extractBackgroundImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractBackgroundImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractBackground(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractBackground(context);*///? }
        OriginalGui1201.drawMachine(context, TEXTURE, leftPos, topPos, imageWidth, imageHeight);
        GuiWidgets1201.drawEnergyBolt(context, leftPos + 16, topPos + 32,
                (double) menu.energy() / (double) Math.max(1L, menu.capacity()));
        int activeIdx = Math.max(0, Math.min(2, menu.modeOrdinal()));
        int bx = leftPos + 7 + activeIdx * 54;
        int by = topPos + 65;
        int bw = 54;
        int bh = 18;
        int highlight = 0xff2db84d;
        context.fill(bx, by, bx + bw, by + 1, highlight);
        context.fill(bx, by + bh - 1, bx + bw, by + bh, highlight);
        context.fill(bx, by, bx + 1, by + bh, highlight);
        context.fill(bx + bw - 1, by, bx + bw, by + bh, highlight);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
        long inPacket = menu.stepUp() ? menu.lowPacket() : menu.highPacket();
        long outPacket = menu.stepUp() ? menu.highPacket() : menu.lowPacket();
        OriginalGui1201.drawFittedTitle(context, font,
                Component.literal(inPacket + " -> " + outPacket + " EU/t"), 50, 29, 90, 0xFF55FF88);
        OriginalGui1201.drawFittedTitle(context, font,
                Component.literal(menu.energy() + " / " + menu.capacity() + " EU"), 50, 45, 90, 0xFF55DDFF);
        String key = switch (menu.modeOrdinal()) {
            case 1 -> "screen.ic2port.transformer_step_down";
            case 2 -> "screen.ic2port.transformer_step_up";
            default -> "screen.ic2port.transformer_redstone";
        };
        OriginalGui1201.drawFittedTitle(context, font, Component.translatable(key), 8, 92, 160, 0xFF204080);
        OriginalGui1201.drawFittedTitle(context, font,
                Component.translatable("screen.ic2port.transformer_flow", inPacket, outPacket),
                8, 106, 160, 0xFF205828);
        context.text(font, playerInventoryTitle, 8, 125, 0xFF404040, false);
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        syncButtonState();
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if (GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 16, topPos + 32, 16, 16)) {
            context.setTooltipForNextFrame(font,
                    Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.capacity()),
                    mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 8, topPos + 66, 52, 16)) {
            context.setComponentTooltipForNextFrame(font, List.of(
                    Component.translatable("screen.ic2port.transformer_mode_full.0"),
                    Component.translatable("tooltip.ic2port.transformer_redstone_desc").withStyle(ChatFormatting.GRAY)),
                    mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 62, topPos + 66, 52, 16)) {
            context.setTooltipForNextFrame(font, Component.translatable("screen.ic2port.transformer_mode_full.1"), mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 116, topPos + 66, 52, 16)) {
            context.setTooltipForNextFrame(font, Component.translatable("screen.ic2port.transformer_mode_full.2"), mouseX, mouseY);
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
    }
}
