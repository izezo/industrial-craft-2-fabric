package com.ic2port.fabric.v26.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public final class ReactorScreen1201 extends AbstractContainerScreen<ReactorScreenHandler1201> {
    private static final Identifier EU_TEXTURE = OriginalGui1201.texture("guinuclearreactor.png");
    private static final Identifier FLUID_TEXTURE = OriginalGui1201.texture("guinuclearreactorfluid.png");

    public ReactorScreen1201(ReactorScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 212, 243);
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
        Identifier tex = menu.fluidMode() ? FLUID_TEXTURE : EU_TEXTURE;
        com.ic2port.fabric.v26.util.Draw121.tex(context, tex, x, y, 0, 0.0f, 0.0f,
                imageWidth, imageHeight, 256, 256);

        if (menu.fluidMode()) {
            for (int i = 0; i < 54 && i < menu.slots.size(); i++) {
                var slot = menu.slots.get(i);
                int sx = x + slot.x - 1;
                int sy = y + slot.y - 1;
                context.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
                context.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
                context.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
                context.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
                context.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            }
        }

        int activeCols = Math.max(3, Math.min(9, 3 + menu.chambers()));
        for (int col = activeCols; col < 9; col++) {
            int slotX = x + 26 + col * 18;
            context.fill(slotX - 1, y + 24, slotX + 17, y + 25 + 6 * 18, 0x99181818);
        }

        int max = Math.max(1, menu.maxHeat());
        int heatW = (int) Math.min(97L, (long) Math.max(0, menu.heat()) * 97L / (long) max);
        if (heatW > 0) context.fill(x + 8, y + 137, x + 8 + heatW, y + 147, 0xffd24b3a);
        if (menu.fluidMode()) {
            GuiWidgets1201.drawFluidBar(context, x + 10, y + 54, 12, 47,
                    fluidOrDefault("coolant", Fluids.WATER),
                    (double) Math.max(0, menu.coolantMb()) / 10000.0);
            GuiWidgets1201.drawFluidBar(context, x + 190, y + 54, 12, 47,
                    fluidOrDefault("hot_coolant", Fluids.LAVA),
                    (double) Math.max(0, menu.hotCoolantMb()) / 10000.0);
        }
    }

    private static Fluid fluidOrDefault(String path, Fluid fallback) {
        Identifier id = Identifier.fromNamespaceAndPath("ic2port", path);
        return BuiltInRegistries.FLUID.containsKey(id) ? BuiltInRegistries.FLUID.getValue(id) : fallback;
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        Component chText = Component.translatable("screen.ic2port.reactor_chambers", menu.chambers());
        int chW = font.width(chText);
        OriginalGui1201.drawFittedTitle(context, font, title,
                8, 6, Math.max(40, imageWidth - 20 - chW), 0xFF404040);
        context.text(font, chText, imageWidth - 8 - chW, 6, 0xFF404040, false);
        String outText = menu.fluidMode()
                ? menu.outputRate() + " hU/t"
                : menu.outputRate() + " EU/t";
        OriginalGui1201.drawFittedTitle(context, font, Component.literal(outText),
                112, 139, menu.melted() ? 34 : 90, 0xFFE0E0E0);
        if (menu.melted()) {
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.translatable("screen.ic2port.reactor_melted"), 148, 139, 58, 0xFFFF5555);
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
        if (menu.getCarried().isEmpty() && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 8, topPos + 137, 98, 11)) {
            context.setTooltipForNextFrame(font,
                    Component.translatable("tooltip.ic2port.heat", menu.heat(), Math.max(1, menu.maxHeat())),
                    mouseX, mouseY);
        } else if (menu.getCarried().isEmpty() && menu.fluidMode() && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 10, topPos + 54, 12, 47)) {
            context.setTooltipForNextFrame(font,
                    GuiWidgets1201.fluidAmountTooltip(fluidOrDefault("coolant", Fluids.WATER), menu.coolantMb(), 10000), mouseX, mouseY);
        } else if (menu.getCarried().isEmpty() && menu.fluidMode() && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 190, topPos + 54, 12, 47)) {
            context.setTooltipForNextFrame(font,
                    GuiWidgets1201.fluidAmountTooltip(fluidOrDefault("hot_coolant", Fluids.LAVA), menu.hotCoolantMb(), 10000), mouseX, mouseY);
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
    }
}
