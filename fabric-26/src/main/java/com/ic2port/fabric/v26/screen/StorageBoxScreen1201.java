package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Client GUI for tiered IC2 storage boxes (Wooden/Bronze/Iron/Steel/Iridium). */
public final class StorageBoxScreen1201 extends AbstractContainerScreen<StorageBoxScreenHandler1201> {
    private static final Identifier VANILLA_CHEST = Identifier.fromNamespaceAndPath("minecraft", "textures/gui/container/generic_54.png");
    private Button prevBtn;
    private Button nextBtn;

    public StorageBoxScreen1201(StorageBoxScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 222);
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        prevBtn = addRenderableWidget(Button.builder(Component.literal("<"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, StorageBoxScreenHandler1201.ACTION_PREV_PAGE, 0))
                .bounds(leftPos + 114, topPos + 4, 14, 12).build());
        nextBtn = addRenderableWidget(Button.builder(Component.literal(">"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, StorageBoxScreenHandler1201.ACTION_NEXT_PAGE, 0))
                .bounds(leftPos + 154, topPos + 4, 14, 12).build());
        updatePageButtons();
    }

    private void updatePageButtons() {
        boolean multi = menu.pageCount() > 1;
        //? if <26.4 {
        if (prevBtn != null) prevBtn.visible = multi;
        if (nextBtn != null) nextBtn.visible = multi;
        //? } else {
        /*if (prevBtn != null) prevBtn.setVisible(multi);
        if (nextBtn != null) nextBtn.setVisible(multi);*///? }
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
        com.ic2port.fabric.v26.util.Draw121.tex(context, VANILLA_CHEST, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        for (int i = 0; i < StorageBoxScreenHandler1201.PAGE_SIZE && i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (!slot.isActive()) {
                context.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17, topPos + slot.y + 17, 0x99181818);
            }
        }
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, font, title, 8, 6,
                menu.pageCount() > 1 ? 102 : 160, 0xFF404040);
        if (menu.pageCount() > 1) {
            Component pageText = Component.literal((menu.currentPage() + 1) + "/" + menu.pageCount());
            int pw = font.width(pageText);
            context.text(font, pageText, 130 + (22 - pw) / 2, 6, 0xFF404040, false);
        }
        context.text(font, playerInventoryTitle, 8, inventoryLabelY, 0xFF404040, false);
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        updatePageButtons();
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        //? if <26.4 {
        extractTooltip(context, mouseX, mouseY);
        //? }
    }
}
