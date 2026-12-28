package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import java.util.Locale;

public final class MachineStatusScreen1201 extends HandledScreen<StorageScreenHandler1201> {
    private static final ItemStack REDSTONE_ICON = new ItemStack(Items.REDSTONE);

    public MachineStatusScreen1201(StorageScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 196;
    }

    @Override protected void init() {
        super.init();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.empty(), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, 0))
                .dimensions(x + 152, y + 4, 20, 20)
                .build());
    }

    @Override protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 c = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        long capacity = Math.max(1L, handler.capacity());
        Identifier texture = OriginalGui1201.machineTexture(title);
        if (texture == null) {
            texture = OriginalGui1201.texture("guielectricblock.png");
        }
        c.drawTexture(texture, x, y, 0, 0.0f, 0.0f, backgroundWidth, backgroundHeight, 256, 256);
        int amount = (int) Math.min(24L, handler.stored() * 24 / capacity);
        if (amount > 0) c.fill(x + 79, y + 38, x + 79 + amount, y + 47, 0xff35c5a4);
    }

    private static String formatEu(long val) {
        if (val >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.1fM", val / 1_000_000.0);
        }
        return String.valueOf(val);
    }

    @Override protected void drawForeground(MatrixStack matrices, int mx, int my) {
        Draw119 c = Draw119.of(matrices);
        OriginalGui1201.drawFittedTitle(c, textRenderer, title, 8, 6, 140, 0x404040);
        OriginalGui1201.drawFittedTitle(c, textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.power_level"), 79, 25, 88, 0x404040);
        c.drawText(textRenderer, formatEu(handler.stored()), 110, 35, 0x404040, false);
        c.drawText(textRenderer, "/" + formatEu(handler.capacity()), 110, 45, 0x404040, false);
        if (handler.outputRate() > 0) {
            OriginalGui1201.drawFittedTitle(c, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.eu_output", handler.outputRate()), 80, 58, 90, 0x404040);
        }
        c.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.armor"), 8, 73, 0x404040, false);

        int mode = Math.max(0, Math.min(6, handler.modeOrdinal()));
        java.util.List<net.minecraft.text.OrderedText> modeLines = textRenderer.wrapLines(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.redstone_short." + mode), 84);
        for (int i = 0; i < Math.min(2, modeLines.size()); i++) {
            c.drawText(textRenderer, modeLines.get(i), 84, 80 + i * 10, 0x7a1c1c, false);
        }
        c.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 104, 0x404040, false);
            c.drawItem(REDSTONE_ICON, 154, 6); /* LOW-ZORDER */
    }

    @Override public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 c = Draw119.of(matrices);
        renderBackground(c.getMatrices());
        super.render(c.getMatrices(), mouseX, mouseY, delta);
        if (!playerInventory.getCursorStack().isEmpty()) {
            return;
        }
        if (GuiWidgets1201.inRect(mouseX, mouseY, x + 152, y + 4, 20, 20)
                || GuiWidgets1201.inRect(mouseX, mouseY, x + 82, y + 76, 88, 26)) {
            int mode = Math.max(0, Math.min(6, handler.modeOrdinal()));
            c.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Col116.listOf(
                    com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.redstone_mode." + mode).formatted(Formatting.RED),
                    com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.click_cycle_mode").formatted(Formatting.GRAY)),
                    mouseX, mouseY);
        } else if (GuiWidgets1201.inRect(mouseX, mouseY, x + 79, y + 38, 26, 10)) {
            c.drawTooltip(textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.stored(), handler.capacity()),
                    mouseX, mouseY);
        } else {
            drawMouseoverTooltip(c.getMatrices(), mouseX, mouseY);
        }
    }
}
