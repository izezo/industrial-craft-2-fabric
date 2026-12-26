package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for tiered IC2 storage boxes (Wooden/Bronze/Iron/Steel/Iridium). */
public final class StorageBoxScreen1201 extends HandledScreen<StorageBoxScreenHandler1201> {
    private static final Identifier VANILLA_CHEST = new Identifier("minecraft", "textures/gui/container/generic_54.png");
    private ButtonWidget prevBtn;
    private ButtonWidget nextBtn;

    public StorageBoxScreen1201(StorageBoxScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 222;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        prevBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("<"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, StorageBoxScreenHandler1201.ACTION_PREV_PAGE, 0))
                .dimensions(x + 114, y + 4, 14, 12).build());
        nextBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal(">"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, StorageBoxScreenHandler1201.ACTION_NEXT_PAGE, 0))
                .dimensions(x + 154, y + 4, 14, 12).build());
        updatePageButtons();
    }

    private void updatePageButtons() {
        boolean multi = handler.pageCount() > 1;
        if (prevBtn != null) prevBtn.visible = multi;
        if (nextBtn != null) nextBtn.visible = multi;
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        context.drawTexture(VANILLA_CHEST, x, y, 0, 0, backgroundWidth, backgroundHeight, 256, 256);
        for (int i = 0; i < StorageBoxScreenHandler1201.PAGE_SIZE && i < handler.slots.size(); i++) {
            net.minecraft.screen.slot.Slot slot = handler.slots.get(i);
            if (!com.ic2port.fabric.v116.util.Misc116.slotEnabled(slot)) {
                context.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0x99181818);
            }
        }
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6,
                handler.pageCount() > 1 ? 102 : 160, 0x404040);
        if (handler.pageCount() > 1) {
            Text pageText = com.ic2port.fabric.v116.util.Text119.literal((handler.currentPage() + 1) + "/" + handler.pageCount());
            int pw = textRenderer.getWidth(pageText);
            context.drawText(textRenderer, pageText, 130 + (22 - pw) / 2, 6, 0x404040, false);
        }
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, playerInventoryTitleY, 0x404040, false);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        updatePageButtons();
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
    }
}
