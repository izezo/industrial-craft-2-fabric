package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MachineStatusScreen1201 extends AbstractContainerScreen<StorageScreenHandler1201> {
    private static final ItemStack REDSTONE_ICON = new ItemStack(Items.REDSTONE);

    public MachineStatusScreen1201(StorageScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176, 196);
    }

    @Override protected void init() {
        super.init();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        addRenderableWidget(Button.builder(Component.empty(), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, 0))
                .bounds(x + 152, y + 4, 20, 20)
                .build());
    }

    //? if <26.4 {
    @Override public void extractBackground(GuiGraphicsExtractor c, int mouseX, int mouseY, float delta) { extractBackgroundImpl(c, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractBackground(GuiGraphicsExtractor c) { extractBackgroundImpl(c, c.mouseX(), c.mouseY(), c.partialTicks()); }*///? }
    private void extractBackgroundImpl(GuiGraphicsExtractor c, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractBackground(c, mouseX, mouseY, delta);
        //? } else {
        /*super.extractBackground(c);*///? }
        int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
        long capacity = Math.max(1L, menu.capacity());
        Identifier texture = OriginalGui1201.machineTexture(title);
        if (texture == null) {
            texture = OriginalGui1201.texture("guielectricblock.png");
        }
        com.ic2port.fabric.v26.util.Draw121.tex(c, texture, x, y, 0, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
        int amount = (int) Math.min(24L, menu.stored() * 24 / capacity);
        if (amount > 0) c.fill(x + 79, y + 38, x + 79 + amount, y + 47, 0xff35c5a4);
    }

    private static String formatEu(long val) {
        if (val >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.1fM", val / 1_000_000.0);
        }
        return String.valueOf(val);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor c, int mx, int my) { extractLabelsImpl(c, mx, my); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor c) { extractLabelsImpl(c, c.mouseX(), c.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor c, int mx, int my) {
        OriginalGui1201.drawFittedTitle(c, font, title, 8, 6, 140, 0xFF404040);
        OriginalGui1201.drawFittedTitle(c, font, Component.translatable("screen.ic2port.power_level"), 79, 25, 88, 0xFF404040);
        c.text(font, formatEu(menu.stored()), 110, 35, 0xFF404040, false);
        c.text(font, "/" + formatEu(menu.capacity()), 110, 45, 0xFF404040, false);
        if (menu.outputRate() > 0) {
            OriginalGui1201.drawFittedTitle(c, font,
                    Component.translatable("screen.ic2port.eu_output", menu.outputRate()), 80, 58, 90, 0xFF404040);
        }
        c.text(font, Component.translatable("screen.ic2port.armor"), 8, 73, 0xFF404040, false);

        int mode = Math.max(0, Math.min(6, menu.modeOrdinal()));
        var modeLines = font.split(Component.translatable("screen.ic2port.redstone_short." + mode), 84);
        for (int i = 0; i < Math.min(2, modeLines.size()); i++) {
            c.text(font, modeLines.get(i), 84, 80 + i * 10, 0xFF7a1c1c, false);
        }
        c.text(font, playerInventoryTitle, 8, 104, 0xFF404040, false);
        c.item(REDSTONE_ICON, 154, 6); /* LOW-ZORDER */
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor c, int mouseX, int mouseY, float delta) { extractRenderStateImpl(c, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor c) { extractRenderStateImpl(c, c.mouseX(), c.mouseY(), c.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor c, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractRenderState(c, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(c);*///? }
        if (menu.getCarried().isEmpty() && (GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 152, topPos + 4, 20, 20)
                || GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 82, topPos + 76, 88, 26))) {
            int mode = Math.max(0, Math.min(6, menu.modeOrdinal()));
            c.setComponentTooltipForNextFrame(font, List.of(
                    Component.translatable("screen.ic2port.redstone_mode." + mode).withStyle(ChatFormatting.RED),
                    Component.translatable("tooltip.ic2port.click_cycle_mode").withStyle(ChatFormatting.GRAY)),
                    mouseX, mouseY);
        } else if (menu.getCarried().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 79, topPos + 38, 26, 10)) {
            c.setTooltipForNextFrame(font,
                    Component.translatable("tooltip.ic2port.energy", menu.stored(), menu.capacity()),
                    mouseX, mouseY);
        } else {
            //? if <26.4 {
            extractTooltip(c, mouseX, mouseY);
            //? }
        }
    }
}
