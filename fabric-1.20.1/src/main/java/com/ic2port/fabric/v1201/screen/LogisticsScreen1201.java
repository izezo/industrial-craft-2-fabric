package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v1201.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluids;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.fluid.Fluid;
import net.minecraft.registry.Registries;

/** Client GUI for logistics, batch crafter, fluid distributor/regulator, Energy-O-Mat and Chunk Loader. */
public final class LogisticsScreen1201 extends HandledScreen<LogisticsScreenHandler1201> {
    private ButtonWidget sortFaceBtn;
    private ButtonWidget sortDefBtn;
    private ButtonWidget rateUnitBtn;

    public LogisticsScreen1201(LogisticsScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 186;
    }

    private String machineKey() {
        if (title.getContent() instanceof TranslatableTextContent tr && tr.getKey().startsWith("block.ic2port.")) {
            return tr.getKey().substring("block.ic2port.".length());
        }
        return "";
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
        return Text.translatable(keys[Math.max(0, Math.min(5, ord))]);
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
            sortFaceBtn = addDrawableChild(ButtonWidget.builder(
                    Text.translatable("screen.ic2port.sort_face", dirShort(handler.selectedSortDir())), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_CYCLE_SORT_FACE, -1))
                    .dimensions(x + 6, y + 76, 58, 13).build());
            sortDefBtn = addDrawableChild(ButtonWidget.builder(
                    Text.translatable("screen.ic2port.sort_def", dirShort(handler.defaultSortDir())), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_CYCLE_DEF_FACE, -1))
                    .dimensions(x + 66, y + 76, 58, 13).build());
        } else if ("energy_o_mat".equals(key)) {
            addDrawableChild(ButtonWidget.builder(Text.literal("-10k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.max(1, handler.euPerTradeK() - 10)))
                    .dimensions(x + 8, y + 76, 30, 13).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("-1k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.max(1, handler.euPerTradeK() - 1)))
                    .dimensions(x + 40, y + 76, 26, 13).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+1k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.min(100, handler.euPerTradeK() + 1)))
                    .dimensions(x + 68, y + 76, 26, 13).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("+10k"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_EU_TRADE,
                            Math.min(100, handler.euPerTradeK() + 10)))
                    .dimensions(x + 96, y + 76, 30, 13).build());
        } else if ("fluid_regulator".equals(key)) {
            rateUnitBtn = addDrawableChild(ButtonWidget.builder(
                    Text.translatable(handler.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt"), btn ->
                            Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                    .dimensions(x + 8, y + 20, 48, 13).build());
            int[] deltas = {-1000, -100, -10, -1};
            int[] bx = {8, 48, 84, 114};
            int[] bw = {38, 34, 28, 24};
            for (int i = 0; i < 4; i++) {
                int d = deltas[i];
                addDrawableChild(ButtonWidget.builder(Text.literal(String.valueOf(d)), btn ->
                        Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                                Math.max(1, Math.min(8000, handler.regulatorRateMb() + d))))
                        .dimensions(x + bx[i], y + 36, bw[i], 13).build());
                int p = -d;
                addDrawableChild(ButtonWidget.builder(Text.literal("+" + p), btn ->
                        Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                                Math.max(1, Math.min(8000, handler.regulatorRateMb() + p))))
                        .dimensions(x + bx[i], y + 52, bw[i], 13).build());
            }
        } else {
            if (hasModeControl(key)) {
                addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.mode_button"), btn ->
                        Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_TOGGLE_MODE, -1))
                        .dimensions(x + 8, y + 76, 42, 13).build());
            }
            if (hasRateControl(key)) {
                addDrawableChild(ButtonWidget.builder(Text.literal("-100"), btn ->
                        Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                                Math.max(100, handler.regulatorRateMb() - 100)))
                        .dimensions(x + 52, y + 76, 28, 13).build());
                addDrawableChild(ButtonWidget.builder(Text.literal("+100"), btn ->
                        Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, LogisticsBlockEntity1201.ACTION_SET_RATE,
                                Math.min(8000, handler.regulatorRateMb() + 100)))
                        .dimensions(x + 82, y + 76, 28, 13).build());
            }
        }
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        String key = machineKey();
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);
        if ("sorting_machine".equals(key) || "batch_crafter".equals(key) || "chunk_loader".equals(key)
                || "energy_o_mat".equals(key) || "fluid_regulator".equals(key)) {
            GuiWidgets1201.drawEnergyBolt(context, x + 154, y + 2,
                    Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity()));
        }
        if ("fluid_regulator".equals(key)) {
            int rawId = handler.fluidRawId();
            Fluid fluid = rawId > 0
                    ? Registries.FLUID.get(rawId) : Fluids.WATER;
            if (fluid == Fluids.EMPTY) fluid = Fluids.WATER;
            GuiWidgets1201.drawFluidBar(context, x + 148, y + 20, 14, 48, fluid,
                    (double) Math.max(0, handler.fluidMb()) / 8000.0);
        } else if (isFluidMachine(key)) {
            int rawId = handler.fluidRawId();
            Fluid fluid = rawId > 0
                    ? Registries.FLUID.get(rawId) : Fluids.WATER;
            if (fluid == Fluids.EMPTY) fluid = Fluids.WATER;
            GuiWidgets1201.drawFluidBar(context, x + 114, y + 77, 54, 11, fluid,
                    (double) Math.max(0, handler.fluidMb()) / 8000.0);
        }
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        String key = machineKey();
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 142, 0x404040);
        context.drawText(textRenderer, playerInventoryTitle, 8, 94, 0x404040, false);
        if ("sorting_machine".equals(key)) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.literal(handler.energy() + " EU"), 126, 78, 42, 0x404040);
        } else if ("energy_o_mat".equals(key)) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.literal(handler.euPerTradeK() + "k EU"), 128, 78, 40, 0x404040);
        } else if ("fluid_regulator".equals(key)) {
            Text unit = Text.translatable(handler.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt");
            Text status = Text.translatable("screen.ic2port.logistics_rate_info_unit",
                    handler.energy(), handler.regulatorRateMb(), unit);
            OriginalGui1201.drawFittedTitle(context, textRenderer, status, 8, 78, 134, 0x404040);
        } else if (isFluidMachine(key)) {
            String modeShort = Text.translatable(handler.concentrateMode()
                    ? "screen.ic2port.conc_short" : "screen.ic2port.dist_short").getString();
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.literal(modeShort + " (" + handler.regulatorRateMb() + " mB/t)"),
                    8, 38, 160, 0x404040);
        } else if (hasModeControl(key)) {
            int side = handler.chunkRadius() * 2 + 1;
            String modeLabel = key.equals("chunk_loader")
                    ? side + "x" + side + " | " + handler.energy() + " EU"
                    : Text.translatable(handler.concentrateMode()
                            ? "screen.ic2port.item_mode_priority" : "screen.ic2port.item_mode_rr").getString();
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.literal(modeLabel), 56, 78, 112, 0x404040);
        } else if ("batch_crafter".equals(key)) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.literal(handler.energy() + " / " + handler.energyCapacity() + " EU"),
                    8, 78, 160, 0x404040);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (sortFaceBtn != null) {
            sortFaceBtn.setMessage(Text.translatable("screen.ic2port.sort_face", dirShort(handler.selectedSortDir())));
        }
        if (sortDefBtn != null) {
            sortDefBtn.setMessage(Text.translatable("screen.ic2port.sort_def", dirShort(handler.defaultSortDir())));
        }
        if (rateUnitBtn != null) {
            rateUnitBtn.setMessage(Text.translatable(
                    handler.concentrateMode() ? "screen.ic2port.rate_mbs" : "screen.ic2port.rate_mbt"));
        }
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        String key = machineKey();
        Fluid fluid = handler.fluidRawId() > 0
                ? Registries.FLUID.get(handler.fluidRawId()) : Fluids.WATER;
        if (fluid == Fluids.EMPTY) fluid = Fluids.WATER;
        if (("sorting_machine".equals(key) || "batch_crafter".equals(key) || "chunk_loader".equals(key)
                || "energy_o_mat".equals(key) || "fluid_regulator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, x + 154, y + 2, 16, 16)) {
            context.drawTooltip(textRenderer,
                    Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if ("fluid_regulator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 148, y + 20, 14, 48)) {
            context.drawTooltip(textRenderer,
                    GuiWidgets1201.fluidAmountTooltip(fluid, handler.fluidMb(), 8000), mouseX, mouseY);
        } else if (!"fluid_regulator".equals(key) && isFluidMachine(key)
                && GuiWidgets1201.inRect(mouseX, mouseY, x + 114, y + 77, 54, 11)) {
            context.drawTooltip(textRenderer,
                    GuiWidgets1201.fluidAmountTooltip(fluid, handler.fluidMb(), 8000), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
