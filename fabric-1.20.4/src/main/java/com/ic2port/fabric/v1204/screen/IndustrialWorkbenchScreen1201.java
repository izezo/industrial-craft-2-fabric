package com.ic2port.fabric.v1204.screen;

import com.ic2port.fabric.v1204.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v1204.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for Industrial Workbench backed by guiindustrialworkbench.png (194x228 L-shaped panel). */
public final class IndustrialWorkbenchScreen1201 extends HandledScreen<IndustrialWorkbenchScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guiindustrialworkbench.png");

    public IndustrialWorkbenchScreen1201(IndustrialWorkbenchScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 194;
        backgroundHeight = 228;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.wb_craft"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CRAFT, 0))
                .dimensions(x + 150, y + 43, 36, 14).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.wb_craft_all"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CRAFT_ALL, 0))
                .dimensions(x + 150, y + 60, 36, 14).build());
        addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.wb_clear"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CLEAR, 0))
                .dimensions(x + 150, y + 77, 36, 14).build());
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        context.drawTexture(TEXTURE, x, y, 0, 0.0f, 0.0f, backgroundWidth, backgroundHeight, 256, 256);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 5, 0x404040);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
