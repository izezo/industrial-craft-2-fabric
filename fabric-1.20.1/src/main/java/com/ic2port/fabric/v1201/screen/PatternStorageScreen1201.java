package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v1201.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for Pattern Storage with Prev/Next and Import/Export crystal buttons. */
public final class PatternStorageScreen1201 extends HandledScreen<PatternStorageScreenHandler1201> {
    public PatternStorageScreen1201(PatternStorageScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.pattern_prev"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, PatternStorageBlockEntity1201.ACTION_PREV, 0))
                .dimensions(x + 8, y + 24, 18, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.pattern_next"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, PatternStorageBlockEntity1201.ACTION_NEXT, 0))
                .dimensions(x + 28, y + 24, 18, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.pattern_import"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, PatternStorageBlockEntity1201.ACTION_IMPORT, 0))
                .dimensions(x + 48, y + 24, 48, 16).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.pattern_export"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, PatternStorageBlockEntity1201.ACTION_EXPORT, 0))
                .dimensions(x + 98, y + 24, 48, 16).build());
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        // Clean LCD display frame strictly above player inventory title (y=72)
        context.fill(x + 8, y + 43, x + 146, y + 69, 0xFF1A1E24);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        int idx = handler.patternCount() == 0 ? 0 : handler.selectedIndex() + 1;
        int rawId = handler.selectedItemRawId();
        Item selItem = rawId > 0 ? Registries.ITEM.get(rawId) : Items.AIR;
        if (selItem != Items.AIR) {
            context.drawItem(new ItemStack(selItem), 11, 48);
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.literal(selItem.getName().getString() + " (" + idx + "/" + handler.patternCount() + ")"),
                    30, 46, 112, 0x55FF88);
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable("screen.ic2port.pattern_cost", handler.selectedUuMb(), handler.selectedEuK()),
                    30, 56, 112, 0x55DDFF);
        } else {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable("screen.ic2port.pattern_index", idx, handler.patternCount()),
                    12, 46, 130, 0x55FF88);
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable("screen.ic2port.pattern_cost", handler.selectedUuMb(), handler.selectedEuK()),
                    12, 57, 130, 0x55DDFF);
        }
        context.drawText(textRenderer, playerInventoryTitle, 8, 72, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
