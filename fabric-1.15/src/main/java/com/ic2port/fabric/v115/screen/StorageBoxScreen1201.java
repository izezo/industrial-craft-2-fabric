package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for tiered IC2 storage boxes (Wooden/Bronze/Iron/Steel/Iridium). */
public final class StorageBoxScreen1201 extends ContainerScreen<StorageBoxScreenHandler1201> {
    private static final Identifier VANILLA_CHEST = new Identifier("minecraft", "textures/gui/container/generic_54.png");
    private ButtonWidget prevBtn;
    private ButtonWidget nextBtn;

    public StorageBoxScreen1201(StorageBoxScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = 222;
        // playerInventoryTitleY = containerHeight - 94
    }

    @Override
    protected void init() {
        super.init();
        prevBtn = addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal("<"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, StorageBoxScreenHandler1201.ACTION_PREV_PAGE, 0))
                .dimensions(x + 114, y + 4, 14, 12).build());
        nextBtn = addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal(">"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, StorageBoxScreenHandler1201.ACTION_NEXT_PAGE, 0))
                .dimensions(x + 154, y + 4, 14, 12).build());
        updatePageButtons();
    }

    private void updatePageButtons() {
        boolean multi = container.pageCount() > 1;
        if (prevBtn != null) prevBtn.visible = multi;
        if (nextBtn != null) nextBtn.visible = multi;
    }

    @Override
    protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        context.drawTexture(VANILLA_CHEST, x, y, 0, 0, containerWidth, containerHeight, 256, 256);
        for (int i = 0; i < StorageBoxScreenHandler1201.PAGE_SIZE && i < container.slots.size(); i++) {
            net.minecraft.container.Slot slot = container.slots.get(i);
            if (!com.ic2port.fabric.v115.util.Misc116.slotEnabled(slot)) {
                context.fill(x + slot.xPosition - 1, y + slot.yPosition - 1, x + slot.xPosition + 17, y + slot.yPosition + 17, 0x99181818);
            }
        }
    }

    @Override
    protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawFittedTitle(context, font, title, 8, 6,
                container.pageCount() > 1 ? 102 : 160, 0x404040);
        if (container.pageCount() > 1) {
            Text pageText = com.ic2port.fabric.v115.util.Text119.literal((container.currentPage() + 1) + "/" + container.pageCount());
            int pw = font.getStringWidth(pageText.asFormattedString());
            context.drawText(font, pageText, 130 + (22 - pw) / 2, 6, 0x404040, false);
        }
        context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), 8, (containerHeight - 94), 0x404040, false);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        updatePageButtons();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        drawMouseoverTooltip(mouseX, mouseY);
    }
}
