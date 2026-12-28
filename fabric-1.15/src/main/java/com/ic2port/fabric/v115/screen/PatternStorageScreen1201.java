package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v115.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import com.ic2port.fabric.v115.util.Reg119;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for Pattern Storage using authentic guipatternstorage.png (176x166). */
public final class PatternStorageScreen1201 extends ContainerScreen<PatternStorageScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guipatternstorage.png");

    public PatternStorageScreen1201(PatternStorageScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_prev"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, PatternStorageBlockEntity1201.ACTION_PREV, 0))
                .dimensions(x + 38, y + 20, 14, 16).build());
        addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_next"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, PatternStorageBlockEntity1201.ACTION_NEXT, 0))
                .dimensions(x + 53, y + 20, 14, 16).build());
        addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal("<<"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, PatternStorageBlockEntity1201.ACTION_IMPORT, 0))
                .tooltip(/*fq*/com.ic2port.fabric.v115.util.Btn119.tooltipOf(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_import")))
                .dimensions(x + 69, y + 20, 39, 16).build());
        addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.literal(">>"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, PatternStorageBlockEntity1201.ACTION_EXPORT, 0))
                .tooltip(/*fq*/com.ic2port.fabric.v115.util.Btn119.tooltipOf(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_export")))
                .dimensions(x + 110, y + 20, 39, 16).build());
    }

    @Override
    protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        OriginalGui1201.drawMachine(context, TEXTURE, x, y, containerWidth, containerHeight);
        OriginalGui1201.drawSlotFrame(context, x + 151, y + 19);
    }

    @Override
    protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 6, 0x404040);
        int idx = container.patternCount() == 0 ? 0 : container.selectedIndex() + 1;
        int rawId = container.selectedItemRawId();
        Item selItem = rawId > 0 ? Reg119.ITEM.get(rawId) : Items.AIR;
        if (selItem != null && selItem != Items.AIR) {
            context.drawItem(new ItemStack(selItem), 12, 51);
            OriginalGui1201.drawFittedTitle(context, font,
                    com.ic2port.fabric.v115.util.Text119.literal(selItem.getName().getString() + " (" + idx + "/" + container.patternCount() + ")"),
                    32, 48, 132, 0x55FF88);
            OriginalGui1201.drawFittedTitle(context, font,
                    com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_cost", container.selectedUuMb(), container.selectedEuK()),
                    32, 60, 132, 0x55DDFF);
        } else {
            OriginalGui1201.drawFittedTitle(context, font,
                    com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_index", idx, container.patternCount()),
                    12, 48, 152, 0x55FF88);
            OriginalGui1201.drawFittedTitle(context, font,
                    com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.pattern_cost", container.selectedUuMb(), container.selectedEuK()),
                    12, 60, 152, 0x55DDFF);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        drawMouseoverTooltip(mouseX, mouseY);
    }
}
