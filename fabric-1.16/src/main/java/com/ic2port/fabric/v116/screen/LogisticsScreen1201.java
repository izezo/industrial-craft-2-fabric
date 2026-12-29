package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluids;
import com.ic2port.fabric.v116.util.Text119;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.fluid.Fluid;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.util.Identifier;

/** Client GUI for logistics machines backed by authentic IC2 original PNG panels. */
public final class LogisticsScreen1201 extends HandledScreen<LogisticsScreenHandler1201> {
    private static final Identifier BATCH_CRAFTER_TEX = OriginalGui1201.texture("guibatchcrafter.png");
    private static final Identifier ENERGY_O_MAT_TEX = OriginalGui1201.texture("guienergyomatopen.png");
    private static final Identifier SORTING_TEX = OriginalGui1201.texture("guisortingmachine.png");
    private static final Identifier FLUID_DIST_TEX = OriginalGui1201.texture("guifluiddistributor.png");
    private static final Identifier FLUID_REG_TEX = OriginalGui1201.texture("guifluidregulator.png");
    private static final Identifier WEIGHTED_ITEM_TEX = OriginalGui1201.texture("guiweighteditemdistributor.png");
    private static final Identifier WEIGHTED_FLUID_TEX = OriginalGui1201.texture("guiweightedfluiddistributor.png");
    private static final Identifier CHUNK_LOADER_TEX = OriginalGui1201.texture("guichunkloader.png");

    private ButtonWidget sortFaceBtn;
    private ButtonWidget sortDefBtn;
    private ButtonWidget rateUnitBtn;

    public LogisticsScreen1201(LogisticsScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = handler.panelWidth();
        backgroundHeight = handler.panelHeight();
    }

    private String machineKey() {
        String id = handler.machineId();
        if (id != null && !id.isEmpty()) return id;
        String trKey = Text119.translationKey(title);
        if (trKey.startsWith("block.ic2port.")) {
            return trKey.substring("block.ic2port.".length());
        }
        return "item_buffer";
    }

    private boolean isFluidMachine(String key) {
        return key.equals("fluid_distributor") || key.equals("fluid_regulator") || key.equals("weighted_fluid_distributor");
    }

    private boolean hasModeControl(String key) {
        return key.equals("fluid_distributor") || key.equals("weighted_fluid_distributor")
                || key.equals("weighted_item_distributor") || key.equals("chunk_loader");
    }

    private boolean hasRateControl(String key) {
        return key.equals("fluid_distributor") || key.equals("weighted_fluid_distributor");
    }

    private static Text dirShort(int ord) {
        String[] keys = {
                "direction.ic2port.short.down", "direction.ic2port.short.up",
                "direction.ic2port.short.north", "direction.ic2port.short.south",
                "direction.ic2port.short.west", "direction.ic2port.short.east"
        };
        return com.ic2port.fabric.v116.util.Text119.translatable(keys[Math.max(0, Math.min(5, ord))]);
    }

    @Override
    protected void init() {
        super.init();
        String key = machineKey();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        sortFaceBtn = null;
        sortDefBtn = null;
        rateUnitBtn = null;
        if ("sorting_machine".equals(key)) {
            sortFaceBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(
                    com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.sort_face", dirShort(handler.selectedSortDir())), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_CYCLE_SORT_FACE, -1))
                    .dimensions(x + 24, y + 18, 52, 16).build());
            sortDefBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(
                    com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.sort_def", dirShort(handler.defaultSortDir())), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_CYCLE_DEF_FACE, -1))
                    .dimensions(x + 24, y + 38, 52, 16).build());
        } else if ("energy_o_mat".equals(key)) {
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("-10k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.max(1, handler.euPerTradeK() - 10)))
                    .dimensions(x + 86, y + 38, 38, 13).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("-1k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.max(1, handler.euPerTradeK() - 1)))
                    .dimensions(x + 126, y + 38, 38, 13).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("+1k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.min(100, handler.euPerTradeK() + 1)))
                    .dimensions(x + 86, y + 53, 38, 13).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("+10k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.min(100, handler.euPerTradeK() + 10)))
                    .dimensions(x + 126, y + 53, 38, 13).build());
        } else if ("fluid_regulator".equals(key)) {
            rateUnitBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(
                    com.ic2port.fabric.v116.util.Text119.translatable(handler.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt"), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .dimensions(x + 8, y + 19, 48, 13).build());
            int[] deltas = {-1000, -100, -10, -1, 1, 10, 100, 1000};
            String[] labels = {"--", "-", "-10", "-1", "+1", "+10", "+", "++"};
            String[] tips = {"-1000", "-100", "-10", "-1", "+1", "+10", "+100", "+1000"};
            int[] bx = {6, 26, 43, 66, 86, 105, 129, 148};
            int[] bw = {19, 16, 22, 19, 19, 23, 18, 21};
            for (int i = 0; i < 8; i++) {
                int d = deltas[i];
                addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal(labels[i]), btn ->
                        Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                                Math.max(1, Math.min(8000, handler.regulatorRateMb() + d))))
                        .tooltip(/*fq*/com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.literal(tips[i] + " " + com.ic2port.fabric.v116.util.Text119.translatable(handler.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt").getString())))
                        .dimensions(x + bx[i], y + 86, bw[i], 13).build());
            }
        } else if ("fluid_distributor".equals(key)) {
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.mode_button"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .dimensions(x + 93, y + 20, 67, 13).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("-100"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                            Math.max(100, handler.regulatorRateMb() - 100)))
                    .dimensions(x + 93, y + 85, 32, 13).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("+100"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                            Math.min(8000, handler.regulatorRateMb() + 100)))
                    .dimensions(x + 128, y + 85, 32, 13).build());
        } else if ("weighted_item_distributor".equals(key)) {
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.mode_button"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .dimensions(x + 12, y + 26, 52, 14).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.prio_short"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_CYCLE_PRIORITY, -1))
                    .dimensions(x + 68, y + 26, 36, 14).build());
        } else if ("weighted_fluid_distributor".equals(key)) {
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.mode_button"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .dimensions(x + 12, y + 26, 48, 14).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("-100"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                            Math.max(100, handler.regulatorRateMb() - 100)))
                    .dimensions(x + 64, y + 26, 32, 14).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.literal("+100"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                            Math.min(8000, handler.regulatorRateMb() + 100)))
                    .dimensions(x + 100, y + 26, 32, 14).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.prio_short"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_CYCLE_PRIORITY, -1))
                    .dimensions(x + 135, y + 26, 30, 14).build());
        } else if ("chunk_loader".equals(key)) {
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.mode_button"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .dimensions(x + 34, y + 24, 56, 14).build());
        }
    }

    private Identifier panelTexture(String key) {
        switch (key) {
    case "batch_crafter":
return BATCH_CRAFTER_TEX;
    case "energy_o_mat":
return ENERGY_O_MAT_TEX;
    case "sorting_machine":
return SORTING_TEX;
    case "fluid_distributor":
return FLUID_DIST_TEX;
    case "fluid_regulator":
return FLUID_REG_TEX;
    case "weighted_item_distributor":
return WEIGHTED_ITEM_TEX;
    case "weighted_fluid_distributor":
return WEIGHTED_FLUID_TEX;
    case "chunk_loader":
return CHUNK_LOADER_TEX;
    default:
return null;
}
    }

    private Fluid currentFluid() {
        int rawId = handler.fluidRawId();
        Fluid fluid = rawId > 0 ? Reg119.FLUID.get(rawId) : Fluids.WATER;
        return fluid == Fluids.EMPTY ? Fluids.WATER : fluid;
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        String key = machineKey();
        Identifier tex = panelTexture(key);
        if (tex != null) {
            context.drawTexture(tex, x, y, 0, 0.0f, 0.0f, backgroundWidth, backgroundHeight, 256, 256);
        } else {
            OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, handler);
        }
        double eRatio = Math.max(0.0, Math.min(1.0, (double) handler.energy() / (double) handler.energyCapacity()));
        switch (key) {
    case "batch_crafter":
        GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 44, eRatio);
        break;
    case "sorting_machine":
        {
            GuiWidgets1201.drawEnergyBolt(context, x + 170, y + 219, eRatio);
                int selRow = Math.max(0, Math.min(5, handler.selectedSortDir()));
                context.fill(x + 3, y + 17 + selRow * 20, x + 23, y + 37 + selRow * 20, 0x4444AA44);
        }
        break;
    case "energy_o_mat":
        GuiWidgets1201.drawEnergyBolt(context, x + 59, y + 52, eRatio);
        break;
    case "fluid_regulator":
        {
            GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 38, eRatio);
                GuiWidgets1201.drawFluidSpriteFill(context, x + 82, y + 38, 12, 47, currentFluid(),
                        (double) Math.max(0, handler.fluidMb()) / 8000.0);
        }
        break;
    case "fluid_distributor":
        GuiWidgets1201.drawFluidSpriteFill(context, x + 29, y + 38, 55, 47,
                    currentFluid(), (double) Math.max(0, handler.fluidMb()) / 8000.0);
        break;
    case "weighted_fluid_distributor":
        GuiWidgets1201.drawFluidSpriteFill(context, x + 31, y + 109, 114, 14,
                    currentFluid(), (double) Math.max(0, handler.fluidMb()) / 8000.0);
        break;
    case "chunk_loader":
        {
            GuiWidgets1201.drawEnergyBolt(context, x + 150, y + 22, eRatio);
                // Chunk grid preview inside open gray area (x=48..146, y=46..144)
                int r = Math.max(0, Math.min(3, handler.chunkRadius()));
                int gridCx = x + 98, gridCy = y + 96;
                int cell = 12;
                for (int dz = -3; dz <= 3; dz++) {
                    for (int dx = -3; dx <= 3; dx++) {
                        boolean loaded = Math.abs(dx) <= r && Math.abs(dz) <= r;
                        int cx = gridCx + dx * cell - cell / 2;
                        int cy = gridCy + dz * cell - cell / 2;
                        context.fill(cx, cy, cx + cell - 1, cy + cell - 1, loaded ? 0xFF33AA44 : 0xFF666666);
                    }
                }
        }
        break;
    default:
        {
            
        }
        break;
}
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        String key = machineKey();
        int titleMaxW = "batch_crafter".equals(key) ? 136 : backgroundWidth - 16;
        int tw = textRenderer.getWidth(title);
        int tx = tw >= titleMaxW ? 8 : (titleMaxW == 136 ? 8 + (titleMaxW - tw) / 2 : (backgroundWidth - tw) / 2);
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, tx, 6, titleMaxW, 0x404040);
        switch (key) {
    case "sorting_machine":
        OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.literal(handler.energy() + " EU"), 24, 62, 52, 0x404040);
        break;
    case "energy_o_mat":
        {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.euPerTradeK() + "k EU"), 86, 20, 78, 0x404040);
                context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
        }
        break;
    case "fluid_regulator":
        {
            Text unit = com.ic2port.fabric.v116.util.Text119.translatable(handler.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt");
                OriginalGui1201.drawFittedTitle(context, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.regulatorRateMb() + " " + unit.getString()), 103, 57, 66, 0x60FF60);
        }
        break;
    case "fluid_distributor":
        {
            String modeShort = com.ic2port.fabric.v116.util.Text119.translatable(handler.concentrateMode()
                        ? "screen.ic2port.conc_short" : "screen.ic2port.dist_short").getString();
                OriginalGui1201.drawFittedTitle(context, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(modeShort), 107, 46, 39, 0x60FF60);
                OriginalGui1201.drawFittedTitle(context, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.regulatorRateMb() + " " + com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.rate_mbt").getString()), 96, 72, 61, 0x60FF60);
                context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 91, 0x404040, false);
        }
        break;
    case "weighted_item_distributor":
        {
            String modeLabel = com.ic2port.fabric.v116.util.Text119.translatable(handler.concentrateMode()
                        ? "screen.ic2port.item_mode_priority" : "screen.ic2port.item_mode_rr").getString();
                OriginalGui1201.drawFittedTitle(context, textRenderer, com.ic2port.fabric.v116.util.Text119.literal(modeLabel), 12, 48, 152, 0x404040);
        }
        break;
    case "weighted_fluid_distributor":
        {
            String modeShort = com.ic2port.fabric.v116.util.Text119.translatable(handler.concentrateMode()
                        ? "screen.ic2port.conc_short" : "screen.ic2port.dist_short").getString();
                OriginalGui1201.drawFittedTitle(context, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(modeShort + " (" + handler.regulatorRateMb() + " " + com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.rate_mbt").getString() + ")"), 12, 48, 152, 0x404040);
        }
        break;
    case "chunk_loader":
        {
            int side = handler.chunkRadius() * 2 + 1;
                OriginalGui1201.drawFittedTitle(context, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(side + "x" + side + " | " + handler.energy() + " EU"), 94, 27, 54, 0x404040);
        }
        break;
    case "batch_crafter":
        {
            
        }
        break;
    default:
        context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 73, 0x404040, false);
        break;
}
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        if (sortFaceBtn != null) {
            sortFaceBtn.setMessage(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.sort_face", dirShort(handler.selectedSortDir())));
        }
        if (sortDefBtn != null) {
            sortDefBtn.setMessage(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.sort_def", dirShort(handler.defaultSortDir())));
        }
        if (rateUnitBtn != null) {
            rateUnitBtn.setMessage(com.ic2port.fabric.v116.util.Text119.translatable(
                    handler.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt"));
        }
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        String key = machineKey();
        if (playerInventory.getCursorStack().isEmpty()) {
            if ("batch_crafter".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 8, y + 44, 16, 16)) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if ("sorting_machine".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 170, y + 219, 16, 16)) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if ("energy_o_mat".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 59, y + 52, 16, 16)) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if ("fluid_regulator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 8, y + 38, 16, 16)) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if ("chunk_loader".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 150, y + 22, 16, 16)) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if ("fluid_regulator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 82, y + 38, 12, 47)) {
                context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(currentFluid(), handler.fluidMb(), 8000), mouseX, mouseY);
            } else if ("fluid_distributor".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 29, y + 38, 55, 47)) {
                context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(currentFluid(), handler.fluidMb(), 8000), mouseX, mouseY);
            } else if ("weighted_fluid_distributor".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 31, y + 109, 114, 14)) {
                context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(currentFluid(), handler.fluidMb(), 8000), mouseX, mouseY);
            } else {
                drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
            }
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
