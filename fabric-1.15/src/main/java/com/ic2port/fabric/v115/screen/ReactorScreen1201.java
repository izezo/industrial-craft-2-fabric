package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import com.ic2port.fabric.v115.util.Reg119;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class ReactorScreen1201 extends ContainerScreen<ReactorScreenHandler1201> {
    private static final Identifier EU_TEXTURE = OriginalGui1201.texture("guinuclearreactor.png");
    private static final Identifier FLUID_TEXTURE = OriginalGui1201.texture("guinuclearreactorfluid.png");

    public ReactorScreen1201(ReactorScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 212;
        containerHeight = 243;
    }

    @Override protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        Identifier tex = container.fluidMode() ? FLUID_TEXTURE : EU_TEXTURE;
        context.drawTexture(tex, x, y, 0, 0.0f, 0.0f,
                containerWidth, containerHeight, 256, 256);

        if (container.fluidMode()) {
            for (int i = 0; i < 54 && i < container.slots.size(); i++) {
                net.minecraft.container.Slot slot = container.slots.get(i);
                int sx = x + slot.xPosition - 1;
                int sy = y + slot.yPosition - 1;
                context.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
                context.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
                context.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
                context.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
                context.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            }
        }

        int activeCols = Math.max(3, Math.min(9, 3 + container.chambers()));
        for (int col = activeCols; col < 9; col++) {
            int slotX = x + 26 + col * 18;
            context.fill(slotX - 1, y + 24, slotX + 17, y + 25 + 6 * 18, 0x99181818);
        }

        int max = Math.max(1, container.maxHeat());
        int heatW = (int) Math.min(97L, (long) Math.max(0, container.heat()) * 97L / (long) max);
        if (heatW > 0) context.fill(x + 8, y + 137, x + 8 + heatW, y + 147, 0xffd24b3a);
        if (container.fluidMode()) {
            GuiWidgets1201.drawFluidBar(context, x + 10, y + 54, 12, 47,
                    fluidOrDefault("coolant", Fluids.WATER),
                    (double) Math.max(0, container.coolantMb()) / 10000.0);
            GuiWidgets1201.drawFluidBar(context, x + 190, y + 54, 12, 47,
                    fluidOrDefault("hot_coolant", Fluids.LAVA),
                    (double) Math.max(0, container.hotCoolantMb()) / 10000.0);
        }
    }

    private static Fluid fluidOrDefault(String path, Fluid fallback) {
        Identifier id = new Identifier("ic2port", path);
        return com.ic2port.fabric.v115.util.Reg119.containsId(Reg119.FLUID, id) ? Reg119.FLUID.get(id) : fallback;
    }

    @Override protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        Text chText = com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.reactor_chambers", container.chambers());
        int chW = font.getStringWidth(chText.asFormattedString());
        OriginalGui1201.drawFittedTitle(context, font, title,
                8, 6, Math.max(40, containerWidth - 20 - chW), 0x404040);
        context.drawText(font, chText, containerWidth - 8 - chW, 6, 0x404040, false);
        String outText = container.fluidMode()
                ? container.outputRate() + " hU/t"
                : container.outputRate() + " EU/t";
        OriginalGui1201.drawFittedTitle(context, font, com.ic2port.fabric.v115.util.Text119.literal(outText),
                112, 139, container.melted() ? 34 : 90, 0xE0E0E0);
        if (container.melted()) {
            OriginalGui1201.drawFittedTitle(context, font,
                    com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.reactor_melted"), 148, 139, 58, 0xFF5555);
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        if (playerInventory.getCursorStack().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, x + 8, y + 137, 98, 11)) {
            context.drawTooltip(font,
                    com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.heat", container.heat(), Math.max(1, container.maxHeat())),
                    mouseX, mouseY);
        } else if (playerInventory.getCursorStack().isEmpty() && container.fluidMode() && GuiWidgets1201.inRect(mouseX, mouseY, x + 10, y + 54, 12, 47)) {
            context.drawTooltip(font,
                    GuiWidgets1201.fluidAmountTooltip(fluidOrDefault("coolant", Fluids.WATER), container.coolantMb(), 10000), mouseX, mouseY);
        } else if (playerInventory.getCursorStack().isEmpty() && container.fluidMode() && GuiWidgets1201.inRect(mouseX, mouseY, x + 190, y + 54, 12, 47)) {
            context.drawTooltip(font,
                    GuiWidgets1201.fluidAmountTooltip(fluidOrDefault("hot_coolant", Fluids.LAVA), container.hotCoolantMb(), 10000), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(mouseX, mouseY);
        }
    }
}
