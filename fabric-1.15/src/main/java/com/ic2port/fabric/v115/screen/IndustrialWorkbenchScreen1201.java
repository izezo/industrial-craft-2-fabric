package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v115.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v115.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.ContainerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for Industrial Workbench backed by guiindustrialworkbench.png (194x228 L-shaped panel). */
public final class IndustrialWorkbenchScreen1201 extends ContainerScreen<IndustrialWorkbenchScreenHandler1201> {
    private static final Identifier TEXTURE = OriginalGui1201.texture("guiindustrialworkbench.png");

    public IndustrialWorkbenchScreen1201(IndustrialWorkbenchScreenHandler1201 container, PlayerInventory inventory, Text title) {
        super(container, inventory, title);
        containerWidth = 194;
        containerHeight = 228;
    }

    @Override
    protected void init() {
        super.init();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.wb_craft"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CRAFT, 0))
                .dimensions(x + 150, y + 43, 36, 14).build());
        addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.wb_craft_all"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CRAFT_ALL, 0))
                .dimensions(x + 150, y + 60, 36, 14).build());
        addButton(com.ic2port.fabric.v115.util.Btn119.builder(com.ic2port.fabric.v115.util.Text119.translatable("screen.ic2port.wb_clear"), btn ->
                Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_WB_CLEAR, 0))
                .dimensions(x + 150, y + 77, 36, 14).build());
    }

    @Override
    protected void drawBackground(float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        int x = (width - containerWidth) / 2;
        int y = (height - containerHeight) / 2;
        context.drawTexture(TEXTURE, x, y, 0, 0.0f, 0.0f, containerWidth, containerHeight, 256, 256);
    }

    @Override
    protected void drawForeground(int mouseX, int mouseY) {
        Draw119 context = Draw119.of();
        OriginalGui1201.drawCenteredTitle(context, font, title, containerWidth, 5, 0x404040);
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of();
        renderBackground();
        super.render(mouseX, mouseY, delta);
        drawMouseoverTooltip(mouseX, mouseY);
    }
}
