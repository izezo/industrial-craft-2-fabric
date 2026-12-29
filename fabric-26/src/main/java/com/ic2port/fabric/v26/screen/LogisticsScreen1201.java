package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Client GUI for logistics machines backed by authentic IC2 original PNG panels. */
public final class LogisticsScreen1201 extends AbstractContainerScreen<LogisticsScreenHandler1201> {
    private static final Identifier BATCH_CRAFTER_TEX = OriginalGui1201.texture("guibatchcrafter.png");
    private static final Identifier ENERGY_O_MAT_TEX = OriginalGui1201.texture("guienergyomatopen.png");
    private static final Identifier SORTING_TEX = OriginalGui1201.texture("guisortingmachine.png");
    private static final Identifier FLUID_DIST_TEX = OriginalGui1201.texture("guifluiddistributor.png");
    private static final Identifier FLUID_REG_TEX = OriginalGui1201.texture("guifluidregulator.png");
    private static final Identifier WEIGHTED_ITEM_TEX = OriginalGui1201.texture("guiweighteditemdistributor.png");
    private static final Identifier WEIGHTED_FLUID_TEX = OriginalGui1201.texture("guiweightedfluiddistributor.png");
    private static final Identifier CHUNK_LOADER_TEX = OriginalGui1201.texture("guichunkloader.png");

    private Button sortFaceBtn;
    private Button sortDefBtn;
    private Button rateUnitBtn;
    private Boolean lastConcentrateMode;
    private final Button[] rateDeltaBtns = new Button[8];
    private static final String[] RATE_TIPS = {"-1000", "-100", "-10", "-1", "+1", "+10", "+100", "+1000"};

    public LogisticsScreen1201(LogisticsScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, handler.panelWidth(), handler.panelHeight());
    }

    private String machineKey() {
        String id = menu.machineId();
        if (id != null && !id.isEmpty()) return id;
        if (title.getContents() instanceof TranslatableContents tr && tr.getKey().startsWith("block.ic2port.")) {
            return tr.getKey().substring("block.ic2port.".length());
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

    private static Component dirShort(int ord) {
        String[] keys = {
                "direction.ic2port.short.down", "direction.ic2port.short.up",
                "direction.ic2port.short.north", "direction.ic2port.short.south",
                "direction.ic2port.short.west", "direction.ic2port.short.east"
        };
        return Component.translatable(keys[Math.max(0, Math.min(5, ord))]);
    }

    @Override
    protected void init() {
        super.init();
        String key = machineKey();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        sortFaceBtn = null;
        sortDefBtn = null;
        rateUnitBtn = null;
        lastConcentrateMode = null;
        if ("sorting_machine".equals(key)) {
            sortFaceBtn = addRenderableWidget(Button.builder(
                    Component.translatable("screen.ic2port.sort_face", dirShort(menu.selectedSortDir())), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_CYCLE_SORT_FACE, -1))
                    .bounds(x + 24, y + 18, 52, 16).build());
            sortDefBtn = addRenderableWidget(Button.builder(
                    Component.translatable("screen.ic2port.sort_def", dirShort(menu.defaultSortDir())), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_CYCLE_DEF_FACE, -1))
                    .bounds(x + 24, y + 38, 52, 16).build());
        } else if ("energy_o_mat".equals(key)) {
            addRenderableWidget(Button.builder(Component.literal("-10k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.max(1, menu.euPerTradeK() - 10)))
                    .bounds(x + 86, y + 38, 38, 13).build());
            addRenderableWidget(Button.builder(Component.literal("-1k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.max(1, menu.euPerTradeK() - 1)))
                    .bounds(x + 126, y + 38, 38, 13).build());
            addRenderableWidget(Button.builder(Component.literal("+1k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.min(100, menu.euPerTradeK() + 1)))
                    .bounds(x + 86, y + 53, 38, 13).build());
            addRenderableWidget(Button.builder(Component.literal("+10k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.min(100, menu.euPerTradeK() + 10)))
                    .bounds(x + 126, y + 53, 38, 13).build());
        } else if ("fluid_regulator".equals(key)) {
            rateUnitBtn = addRenderableWidget(Button.builder(
                    Component.translatable(menu.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt"), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .bounds(x + 8, y + 19, 48, 13).build());
            int[] deltas = {-1000, -100, -10, -1, 1, 10, 100, 1000};
            String[] labels = {"--", "-", "-10", "-1", "+1", "+10", "+", "++"};
            int[] bx = {6, 26, 43, 66, 86, 105, 129, 148};
            int[] bw = {19, 16, 22, 19, 19, 23, 18, 21};
            Component unitTip = Component.translatable(menu.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt");
            for (int i = 0; i < 8; i++) {
                int d = deltas[i];
                rateDeltaBtns[i] = addRenderableWidget(Button.builder(Component.literal(labels[i]), btn ->
                        Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_RATE,
                                Math.max(1, Math.min(8000, menu.regulatorRateMb() + d))))
                        .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(RATE_TIPS[i] + " ").append(unitTip)))
                        .bounds(x + bx[i], y + 86, bw[i], 13).build());
            }
        } else if ("fluid_distributor".equals(key)) {
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.mode_button"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .bounds(x + 93, y + 20, 67, 13).build());
            addRenderableWidget(Button.builder(Component.literal("-100"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_RATE,
                            Math.max(100, menu.regulatorRateMb() - 100)))
                    .bounds(x + 93, y + 85, 32, 13).build());
            addRenderableWidget(Button.builder(Component.literal("+100"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_RATE,
                            Math.min(8000, menu.regulatorRateMb() + 100)))
                    .bounds(x + 128, y + 85, 32, 13).build());
        } else if ("weighted_item_distributor".equals(key)) {
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.mode_button"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .bounds(x + 12, y + 26, 52, 14).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.prio_short"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_CYCLE_PRIORITY, -1))
                    .bounds(x + 68, y + 26, 36, 14).build());
        } else if ("weighted_fluid_distributor".equals(key)) {
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.mode_button"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .bounds(x + 12, y + 26, 48, 14).build());
            addRenderableWidget(Button.builder(Component.literal("-100"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_RATE,
                            Math.max(100, menu.regulatorRateMb() - 100)))
                    .bounds(x + 64, y + 26, 32, 14).build());
            addRenderableWidget(Button.builder(Component.literal("+100"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_SET_RATE,
                            Math.min(8000, menu.regulatorRateMb() + 100)))
                    .bounds(x + 100, y + 26, 32, 14).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.prio_short"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_CYCLE_PRIORITY, -1))
                    .bounds(x + 135, y + 26, 30, 14).build());
        } else if ("chunk_loader".equals(key)) {
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.mode_button"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .bounds(x + 34, y + 24, 56, 14).build());
        }
    }

    private Identifier panelTexture(String key) {
        return switch (key) {
            case "batch_crafter" -> BATCH_CRAFTER_TEX;
            case "energy_o_mat" -> ENERGY_O_MAT_TEX;
            case "sorting_machine" -> SORTING_TEX;
            case "fluid_distributor" -> FLUID_DIST_TEX;
            case "fluid_regulator" -> FLUID_REG_TEX;
            case "weighted_item_distributor" -> WEIGHTED_ITEM_TEX;
            case "weighted_fluid_distributor" -> WEIGHTED_FLUID_TEX;
            case "chunk_loader" -> CHUNK_LOADER_TEX;
            default -> null;
        };
    }

    private Fluid currentFluid() {
        int rawId = menu.fluidRawId();
        Fluid fluid = rawId > 0 ? BuiltInRegistries.FLUID.byId(rawId) : Fluids.WATER;
        return fluid == Fluids.EMPTY ? Fluids.WATER : fluid;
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
        String key = machineKey();
        Identifier tex = panelTexture(key);
        if (tex != null) {
            com.ic2port.fabric.v26.util.Draw121.tex(context, tex, x, y, 0, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
        } else {
            OriginalGui1201.drawDefault(context, x, y, imageWidth, imageHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, menu);
        }
        double eRatio = Math.max(0.0, Math.min(1.0, (double) menu.energy() / (double) menu.energyCapacity()));
        switch (key) {
            case "batch_crafter" -> GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 44, eRatio);
            case "sorting_machine" -> {
                GuiWidgets1201.drawEnergyBolt(context, x + 170, y + 219, eRatio);
                int selRow = Math.max(0, Math.min(5, menu.selectedSortDir()));
                context.fill(x + 3, y + 17 + selRow * 20, x + 23, y + 37 + selRow * 20, 0x4444AA44);
            }
            case "energy_o_mat" -> GuiWidgets1201.drawEnergyBolt(context, x + 59, y + 52, eRatio);
            case "fluid_regulator" -> {
                GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 38, eRatio);
                GuiWidgets1201.drawFluidSpriteFill(context, x + 82, y + 38, 12, 47, currentFluid(),
                        (double) Math.max(0, menu.fluidMb()) / 8000.0);
            }
            case "fluid_distributor" -> GuiWidgets1201.drawFluidSpriteFill(context, x + 29, y + 38, 55, 47,
                    currentFluid(), (double) Math.max(0, menu.fluidMb()) / 8000.0);
            case "weighted_fluid_distributor" -> GuiWidgets1201.drawFluidSpriteFill(context, x + 31, y + 109, 114, 14,
                    currentFluid(), (double) Math.max(0, menu.fluidMb()) / 8000.0);
            case "chunk_loader" -> {
                GuiWidgets1201.drawEnergyBolt(context, x + 150, y + 22, eRatio);
                // Chunk grid preview inside open gray area (x=48..146, y=46..144)
                int r = Math.max(0, Math.min(3, menu.chunkRadius()));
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
            default -> { }
        }
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        String key = machineKey();
        int titleMaxW = "batch_crafter".equals(key) ? 136 : imageWidth - 16;
        int tw = font.width(title);
        int tx = tw >= titleMaxW ? 8 : (titleMaxW == 136 ? 8 + (titleMaxW - tw) / 2 : (imageWidth - tw) / 2);
        OriginalGui1201.drawFittedTitle(context, font, title, tx, 6, titleMaxW, 0xFF404040);
        switch (key) {
            case "sorting_machine" -> OriginalGui1201.drawFittedTitle(context, font,
                    Component.literal(menu.energy() + " EU"), 24, 62, 52, 0xFF404040);
            case "energy_o_mat" -> {
                OriginalGui1201.drawFittedTitle(context, font,
                        Component.literal(menu.euPerTradeK() + "k EU"), 86, 20, 78, 0xFF404040);
                context.text(font, playerInventoryTitle, 8, 72, 0xFF404040, false);
            }
            case "fluid_regulator" -> {
                Component unit = Component.translatable(menu.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt");
                OriginalGui1201.drawFittedTitle(context, font,
                        Component.literal(menu.regulatorRateMb() + " " + unit.getString()), 103, 57, 66, 0xFF60FF60);
            }
            case "fluid_distributor" -> {
                String modeShort = Component.translatable(menu.concentrateMode()
                        ? "screen.ic2port.conc_short" : "screen.ic2port.dist_short").getString();
                OriginalGui1201.drawFittedTitle(context, font,
                        Component.literal(modeShort), 107, 46, 39, 0xFF60FF60);
                OriginalGui1201.drawFittedTitle(context, font,
                        Component.literal(menu.regulatorRateMb() + " ").append(Component.translatable("screen.ic2port.rate_mbt")), 96, 72, 61, 0xFF60FF60);
                context.text(font, playerInventoryTitle, 8, 91, 0xFF404040, false);
            }
            case "weighted_item_distributor" -> {
                String modeLabel = Component.translatable(menu.concentrateMode()
                        ? "screen.ic2port.item_mode_priority" : "screen.ic2port.item_mode_rr").getString();
                OriginalGui1201.drawFittedTitle(context, font, Component.literal(modeLabel), 12, 48, 152, 0xFF404040);
            }
            case "weighted_fluid_distributor" -> {
                String modeShort = Component.translatable(menu.concentrateMode()
                        ? "screen.ic2port.conc_short" : "screen.ic2port.dist_short").getString();
                OriginalGui1201.drawFittedTitle(context, font,
                        Component.literal(modeShort + " (" + menu.regulatorRateMb() + " ").append(Component.translatable("screen.ic2port.rate_mbt")).append(")"), 12, 48, 152, 0xFF404040);
            }
            case "chunk_loader" -> {
                int side = menu.chunkRadius() * 2 + 1;
                OriginalGui1201.drawFittedTitle(context, font,
                        Component.literal(side + "x" + side + " | " + menu.energy() + " EU"), 94, 27, 54, 0xFF404040);
            }
            case "batch_crafter" -> { }
            default -> context.text(font, playerInventoryTitle, 8, 73, 0xFF404040, false);
        }
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (sortFaceBtn != null) {
            sortFaceBtn.setMessage(Component.translatable("screen.ic2port.sort_face", dirShort(menu.selectedSortDir())));
        }
        if (sortDefBtn != null) {
            sortDefBtn.setMessage(Component.translatable("screen.ic2port.sort_def", dirShort(menu.defaultSortDir())));
        }
        if (rateUnitBtn != null) {
            boolean curConc = menu.concentrateMode();
            if (lastConcentrateMode == null || lastConcentrateMode != curConc) {
                lastConcentrateMode = curConc;
                Component unitTip = Component.translatable(menu.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt");
                rateUnitBtn.setMessage(unitTip);
                for (int i = 0; i < rateDeltaBtns.length; i++) {
                    if (rateDeltaBtns[i] != null) {
                        rateDeltaBtns[i].setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(RATE_TIPS[i] + " ").append(unitTip)));
                    }
                }
            }
        }
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        String key = machineKey();
        if (menu.getCarried().isEmpty()) {
            if ("batch_crafter".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 8, topPos + 44, 16, 16)) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
            } else if ("sorting_machine".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 170, topPos + 219, 16, 16)) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
            } else if ("energy_o_mat".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 59, topPos + 52, 16, 16)) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
            } else if ("fluid_regulator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 8, topPos + 38, 16, 16)) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
            } else if ("chunk_loader".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 150, topPos + 22, 16, 16)) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
            } else if ("fluid_regulator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 82, topPos + 38, 12, 47)) {
                context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(currentFluid(), menu.fluidMb(), 8000), mouseX, mouseY);
            } else if ("fluid_distributor".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 29, topPos + 38, 55, 47)) {
                context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(currentFluid(), menu.fluidMb(), 8000), mouseX, mouseY);
            } else if ("weighted_fluid_distributor".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 31, topPos + 109, 114, 14)) {
                context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(currentFluid(), menu.fluidMb(), 8000), mouseX, mouseY);
            } else {
                //? if <26.4 {
                extractTooltip(context, mouseX, mouseY);
                //? }
            }
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
    }
}
