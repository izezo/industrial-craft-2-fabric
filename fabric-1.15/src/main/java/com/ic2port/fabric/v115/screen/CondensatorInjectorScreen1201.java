package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;

/** Client GUI for Reactor Condensator Injectors matching rci_rsh.xml / rci_lzh.xml (176x166). */
public final class CondensatorInjectorScreen1201 extends ContainerScreen<CondensatorInjectorScreenHandler1201> {
    public CondensatorInjectorScreen1201(CondensatorInjectorScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 176;
        containerHeight = 166;
    }

    @Override
    protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        OriginalGui1201.drawDefault(context, x, y, containerWidth, containerHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, container);
        // rci_rsh.xml / rci_lzh.xml: energygauge (7,55) -> 16x16 sprite at offset (-4,-1)
        double ratio = container.energyCapacity() > 0
                ? (double) container.energy() / (double) container.energyCapacity() : 0.0;
        GuiWidgets1201.drawEnergyBolt(context, x + 7, y + 52, ratio);
    }

    @Override
    protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 6, 0x404040);
        Text hint = com.ic2port.fabric.v115.util.Text119.translatable(container.isLzh() ? "screen.ic2port.rci_lzh_hint" : "screen.ic2port.rci_rsh_hint");
        java.util.List<String> wrapped = font.wrapStringToWidthAsList(hint.asFormattedString(), 52);
        int lines = Math.min(3, wrapped.size());
        for (int i = 0; i < lines; i++) {
            context.drawText(font, wrapped.get(i), 6, 17 + i * 8, 0x404040, false);
        }
        OriginalGui1201.drawFittedTitle(context, font,
                com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.rci_repaired", container.repairedTotal()), 6, 42, 52, 0x404040);
        context.drawText(font, com.ic2port.fabric.v115.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        if (playerInventory.getCursorStack().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, x + 7, y + 52, 16, 16)) {
            context.drawTooltip(font,
                    com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.energy", container.energy(), container.energyCapacity()),
                    mouseX, mouseY);
        } else {
            drawMouseoverTooltip(mouseX, mouseY);
        }
    }
}
