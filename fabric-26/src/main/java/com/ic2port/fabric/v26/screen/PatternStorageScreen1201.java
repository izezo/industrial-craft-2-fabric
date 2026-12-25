package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Client GUI for Pattern Storage using authentic guipatternstorage.png (176x166). */
public final class PatternStorageScreen1201 extends AbstractContainerScreen<PatternStorageScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guipatternstorage.png");

    public PatternStorageScreen1201(PatternStorageScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.pattern_prev"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, PatternStorageBlockEntity1201.ACTION_PREV, 0))
                .bounds(x + 38, y + 20, 14, 16).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.pattern_next"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, PatternStorageBlockEntity1201.ACTION_NEXT, 0))
                .bounds(x + 53, y + 20, 14, 16).build());
        addRenderableWidget(Button.builder(Component.literal("<<"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, PatternStorageBlockEntity1201.ACTION_IMPORT, 0))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("screen.ic2port.pattern_import")))
                .bounds(x + 69, y + 20, 39, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">>"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, PatternStorageBlockEntity1201.ACTION_EXPORT, 0))
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("screen.ic2port.pattern_export")))
                .bounds(x + 110, y + 20, 39, 16).build());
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
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        OriginalGui1201.drawMachine(context, TEXTURE, x, y, imageWidth, imageHeight);
        OriginalGui1201.drawSlotFrame(context, x + 151, y + 19);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
        int idx = menu.patternCount() == 0 ? 0 : menu.selectedIndex() + 1;
        int rawId = menu.selectedItemRawId();
        Item selItem = rawId > 0 ? BuiltInRegistries.ITEM.byId(rawId) : Items.AIR;
        if (selItem != null && selItem != Items.AIR) {
            context.item(new ItemStack(selItem), 12, 51);
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.literal(selItem.getName(new ItemStack(selItem)).getString() + " (" + idx + "/" + menu.patternCount() + ")"),
                    32, 48, 132, 0xFF55FF88);
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.translatable("screen.ic2port.pattern_cost", menu.selectedUuMb(), menu.selectedEuK()),
                    32, 60, 132, 0xFF55DDFF);
        } else {
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.translatable("screen.ic2port.pattern_index", idx, menu.patternCount()),
                    12, 48, 152, 0xFF55FF88);
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.translatable("screen.ic2port.pattern_cost", menu.selectedUuMb(), menu.selectedEuK()),
                    12, 60, 152, 0xFF55DDFF);
        }
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        //? if <26.4 {
        extractTooltip(context, mouseX, mouseY);
        //? }
    }
}
