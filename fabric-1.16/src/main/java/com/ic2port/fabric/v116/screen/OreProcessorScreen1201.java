package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import net.fabricmc.loader.api.FabricLoader;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import com.ic2port.fabric.v116.util.Reg119;
import com.ic2port.fabric.v116.util.Text119;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Processing machine GUI backed by MachineGuiLayout1201 & original IC2 XML/PNG specs. */
public final class OreProcessorScreen1201<T extends OreProcessorScreenHandler1201> extends HandledScreen<T> {
    private static final Identifier COMMON = OriginalGui1201.texture("common.png");
    private static final Identifier IND_IN = OriginalGui1201.texture("overlay/induction_furnace_input.png");
    private static final Identifier IND_OUT = OriginalGui1201.texture("overlay/induction_furnace_output.png");
    private ButtonWidget modeBtn;

    public OreProcessorScreen1201(T handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        MachineGuiLayout1201.Layout l = handler.layout();
        backgroundWidth = l.width();
        backgroundHeight = l.height();
    }

    public String machineKey() {
        String id = handler.machineId();
        if (id != null && !id.isEmpty()) return id;
        String trKey = Text119.translationKey(title);
        if (trKey.startsWith("block.ic2port.")) {
            return trKey.substring("block.ic2port.".length());
        }
        return "macerator";
    }

    private Text currentModeLabel(String id) {
        if (id.equals("metal_former")) {
            String[] keys = {"screen.ic2port.former.roll", "screen.ic2port.former.extrude", "screen.ic2port.former.cut"};
            return com.ic2port.fabric.v116.util.Text119.translatable(keys[Math.abs(handler.machineMode()) % keys.length]);
        }
        if (id.equals("canner") || id.equals("fluid_bottler")) {
            String[] keys = {"screen.ic2port.canner.fill", "screen.ic2port.canner.drain",
                    "screen.ic2port.canner.bottle", "screen.ic2port.canner.enrich"};
            return com.ic2port.fabric.v116.util.Text119.translatable(keys[Math.abs(handler.machineMode()) % keys.length]);
        }
        return com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.mode_button");
    }

    @Override protected void init() {
        super.init();
        String id = machineKey();
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        if (id.equals("metal_former")) {
            modeBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(currentModeLabel(id), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, -1))
                    .dimensions(x + 49, y + 56, 52, 14).build());
        } else if (id.equals("canner")) {
            modeBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(currentModeLabel(id), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, -1))
                    .dimensions(x + 61, y + 80, 54, 16).build());
        } else if (id.equals("fluid_bottler")) {
            modeBtn = addButton(com.ic2port.fabric.v116.util.Btn119.builder(currentModeLabel(id), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, -1))
                    .dimensions(x + 50, y + 17, 62, 14).build());
        }
    }

    @Override protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        MachineGuiLayout1201.Layout l = handler.layout();
        String key = machineKey();

        switch (l.mode()) {
    case FULL_PNG:
        context.drawTexture(l.texture(), x, y, 0, 0.0f, 0.0f, l.width(), l.height(), 256, 256);
        break;
    case ORE_WASHER_PARTIAL:
        {
            OriginalGui1201.drawDefault(context, x, y, l.width(), l.height());
                context.drawTexture(l.texture(), x + 37, y + 16, 0, 37.0f, 16.0f, 87, 63, 256, 256);
                OriginalGui1201.drawSlotFrames(context, x, y, handler);
        }
        break;
    case CENTRIFUGE_PARTIAL:
        {
            OriginalGui1201.drawDefault(context, x, y, l.width(), l.height());
                context.drawTexture(l.texture(), x + 40, y + 18, 0, 40.0f, 18.0f, 80, 60, 256, 256);
                OriginalGui1201.drawSlotFrames(context, x, y, handler);
        }
        break;
    case INDUCTION_OVERLAY:
        {
            OriginalGui1201.drawDefault(context, x, y, l.width(), l.height());
                OriginalGui1201.drawSlotFrames(context, x, y, handler);
                context.drawTexture(IND_IN, x + 42, y + 16, 0, 0.0f, 0.0f, 34, 18, 34, 18);
                context.drawTexture(IND_OUT, x + 110, y + 30, 0, 0.0f, 0.0f, 38, 26, 38, 26);
        }
        break;
    case DEFAULT_XML:
        {
            OriginalGui1201.drawDefault(context, x, y, l.width(), l.height());
                OriginalGui1201.drawSlotFrames(context, x, y, handler);
                if (l.bigOutput()) {
                    OriginalGui1201.drawBigSlotFrame(context, x + l.outputs()[0].x() - 5, y + l.outputs()[0].y() - 5);
                }
        }
        break;
}

        int duration = Math.max(1, handler.duration());
        double progressRatio = Math.min(1.0, (double) Math.max(0, handler.progress()) / (double) duration);
        double energyRatio = Math.min(1.0, Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity()));
        double heatRatio = Math.min(1.0, Math.max(0.0, (double) handler.heat() / (double) Math.max(1, handler.maxHeat())));

        if (l.bolt() != null && !isNonEuKey(key)) {
            GuiWidgets1201.drawEnergyBolt(context, x + l.bolt().x(), y + l.bolt().y(), energyRatio);
        }

        // Draw authentic progress gauges
        switch (key) {
    case "ore_washer":
        {
            int h = (int) Math.round(progressRatio * 18.0);
                if (h > 0) context.drawTexture(l.texture(), x + 103, y + 39 + (18 - h), 0, 177.0f, 118.0f + (18 - h), 18, h, 256, 256);
        }
        break;
    case "thermal_centrifuge":
        {
            context.drawTexture(COMMON, x + 84, y + 25, 0, 246.0f, 32.0f, 5, 30, 256, 256);
                int ph = (int) Math.round(progressRatio * 28.0);
                if (ph > 0) context.drawTexture(COMMON, x + 85, y + 26 + (28 - ph), 0, 252.0f, 33.0f + (28 - ph), 3, ph, 256, 256);
                context.drawTexture(COMMON, x + 68, y + 67, 0, 224.0f, 47.0f, 22, 6, 256, 256);
                int hw = (int) Math.round(heatRatio * 20.0);
                if (hw > 0) context.drawTexture(COMMON, x + 69, y + 68, 0, 225.0f, 54.0f, hw, 4, 256, 256);
        }
        break;
    case "metal_former":
        {
            context.drawTexture(COMMON, x + 44, y + 40 - 3, 0, 192.0f, 0.0f, 64, 16, 256, 256);
                int pw = (int) Math.round(progressRatio * 46.0);
                if (pw > 0) context.drawTexture(COMMON, x + 52, y + 40, 0, 200.0f, 19.0f, pw, 9, 256, 256);
        }
        break;
    case "block_cutter":
        {
            int pw = (int) Math.round(progressRatio * 46.0);
                if (pw > 0) context.drawTexture(l.texture(), x + 55, y + 33, 0, 176.0f, 15.0f, pw, 17, 256, 256);
        }
        break;
    case "blast_furnace":
        {
            int hw = (int) Math.round(heatRatio * 20.0);
                if (hw > 0) context.drawTexture(l.texture(), x + 71, y + 71, 0, 177.0f, 2.0f, hw, 4, 256, 256);
                if (progressRatio > 0.0) context.drawTexture(l.texture(), x + 71, y + 30, 0, 176.0f, 23.0f, 27, 27, 256, 256);
        }
        break;
    case "canner":
        {
            int pw = (int) Math.round(progressRatio * 23.0);
                if (pw > 0) context.drawTexture(l.texture(), x + 74, y + 22, 0, 233.0f, 0.0f, pw, 15, 256, 256);
        }
        break;
    case "fluid_bottler":
        {
            int pw = (int) Math.round(progressRatio * 17.0);
                if (pw > 0) context.drawTexture(l.texture(), x + 99, y + 56, 0, 198.0f, 0.0f, pw, 13, 256, 256);
        }
        break;
    case "electrolyzer":
        {
            int pw = (int) Math.round(progressRatio * 24.0);
                if (pw > 0) context.drawTexture(l.texture(), x + 74, y + 22, 0, 176.0f, 18.0f, pw, 9, 256, 256);
        }
        break;
    case "fermenter":
        {
            int pw = (int) Math.round(progressRatio * 40.0);
                if (pw > 0) context.drawTexture(l.texture(), x + 42, y + 41, 0, 177.0f, 1.0f, pw, 7, 256, 256);
                int hw = (int) Math.round(heatRatio * 40.0);
                if (hw > 0) context.drawTexture(l.texture(), x + 38, y + 88, 0, 177.0f, 10.0f, hw, 3, 256, 256);
        }
        break;
    case "condenser":
        {
            int pw = (int) Math.round(progressRatio * 82.0);
                if (pw > 0) context.drawTexture(l.texture(), x + 47, y + 63, 0, 1.0f, 185.0f, pw, 7, 256, 256);
        }
        break;
    case "coke_kiln":
    case "burning_box":
    case "crucible":
        {
            GuiWidgets1201.drawHeatFlame(context, x + l.progress().x(), y + l.progress().y(), progressRatio);
        }
        break;
    case "solar_distiller":
    case "liquid_heat_exchanger":
    case "steam_repressurizer":
        {
            
        }
        break;
    default:
        GuiWidgets1201.drawProgressArrow(context, x + l.progress().x(), y + l.progress().y(), progressRatio, key);
        break;
}

        // Draw fluid tanks inside authentic IC2 wells or common.png TankGauge
        if (l.inTank() != null && !"electrolyzer".equals(key)) {
            Fluid inFluid = resolveInputFluid(key, handler.inputFluidRawId());
            double r = Math.min(1.0, (double) Math.max(0, handler.inputFluidMb()) / (double) l.fluidCapMb());
            if ("ore_washer".equals(key) || "uu_assembly_bench".equals(key) || "canner".equals(key)) {
                GuiWidgets1201.drawFluidTank(context, x + l.inTank().x(), y + l.inTank().y(), inFluid, r);
            } else {
                if ("fluid_bottler".equals(key)) {
                    context.drawTexture(l.texture(), x + 76, y + 34, 0, 177.0f, 15.0f, 19, 54, 256, 256);
                }
                GuiWidgets1201.drawFluidSpriteFill(context, x + l.inTank().x(), y + l.inTank().y(),
                        l.inTank().w(), l.inTank().h(), inFluid, r);
            }
        }
        if (l.outTank() != null && !"electrolyzer".equals(key)) {
            Fluid outFluid = resolveOutputFluid(key, handler.outputFluidRawId());
            double r = Math.min(1.0, (double) Math.max(0, handler.outputFluidMb()) / (double) l.fluidCapMb());
            if ("coke_kiln".equals(key) || "crucible".equals(key) || "canner".equals(key)) {
                GuiWidgets1201.drawFluidTank(context, x + l.outTank().x(), y + l.outTank().y(), outFluid, r);
            } else {
                if ("fermenter".equals(key)) {
                    context.drawTexture(l.texture(), x + 126, y + 23, 0, 177.0f, 16.0f, 19, 54, 256, 256);
                }
                GuiWidgets1201.drawFluidSpriteFill(context, x + l.outTank().x(), y + l.outTank().y(),
                        l.outTank().w(), l.outTank().h(), outFluid, r);
            }
        }
        if ("electrolyzer".equals(key)) {
            Fluid inFluid = resolveInputFluid(key, handler.inputFluidRawId());
            double ir = Math.min(1.0, (double) Math.max(0, handler.inputFluidMb()) / (double) l.fluidCapMb());
            GuiWidgets1201.drawFluidTank(context, x + 28, y + 18, inFluid, ir);
            Fluid outFluid = resolveOutputFluid(key, handler.outputFluidRawId());
            double or = Math.min(1.0, (double) Math.max(0, handler.outputFluidMb()) / (double) l.fluidCapMb());
            GuiWidgets1201.drawFluidTank(context, x + 130, y + 18, outFluid, or);
            // Oxygen byproduct tank centered cleanly between the input/output tanks above player invY=84
            Fluid byFluid = handler.byproductFluidRawId() > 0
                    ? /*fq*/com.ic2port.fabric.v116.util.Reg119.FLUID.get(handler.byproductFluidRawId())
                    : /*fq*/com.ic2port.fabric.v116.util.Reg119.FLUID.get(new net.minecraft.util.Identifier("ic2port:oxygen"));
            double br = Math.min(1.0, (double) Math.max(0, handler.byproductFluidMb()) / (double) l.fluidCapMb());
            context.fill(x + 76, y + 36, x + 96, y + 74, 0xFF373737);
            context.fill(x + 77, y + 37, x + 95, y + 73, 0xFF8B8B8B);
            GuiWidgets1201.drawFluidSpriteFill(context, x + 78, y + 38, 16, 34, byFluid, br);
        }
    }

    private static boolean isNonEuKey(String key) {
        return "blast_furnace".equals(key) || "fermenter".equals(key) || "coke_kiln".equals(key)
                || "crucible".equals(key) || "burning_box".equals(key)
                || "liquid_heat_exchanger".equals(key) || "solar_distiller".equals(key)
                || "steam_repressurizer".equals(key);
    }

    private static Fluid resolveInputFluid(String key, int rawId) {
        if (rawId > 0) {
            Fluid f = Reg119.FLUID.get(rawId);
            if (f != Fluids.EMPTY) return f;
        }
        if ("fermenter".equals(key)) return fluidOrWater("biomass");
        if ("condenser".equals(key)) return fluidOrWater("steam");
        if ("electrolyzer".equals(key)) return fluidOrWater("distilled_water");
        if ("liquid_heat_exchanger".equals(key)) return fluidOrWater("hot_coolant");
        if ("blast_furnace".equals(key)) return fluidOrWater("air");
        if ("uu_assembly_bench".equals(key)) return fluidOrWater("uu_matter");
        if ("steam_repressurizer".equals(key)) return fluidOrWater("steam");
        return Fluids.WATER;
    }

    private static Fluid resolveOutputFluid(String key, int rawId) {
        if (rawId > 0) {
            Fluid f = Reg119.FLUID.get(rawId);
            if (f != Fluids.EMPTY) return f;
        }
        if ("coke_kiln".equals(key)) return fluidOrWater("creosote");
        if ("fermenter".equals(key)) return fluidOrWater("biogas");
        if ("electrolyzer".equals(key)) return fluidOrWater("hydrogen");
        if ("liquid_heat_exchanger".equals(key)) return fluidOrWater("coolant");
        if ("steam_repressurizer".equals(key)) return fluidOrWater("superheated_steam");
        return fluidOrWater("distilled_water");
    }

    private static Fluid fluidOrWater(String name) {
        Identifier id = new Identifier("ic2port", name);
        return com.ic2port.fabric.v116.util.Reg119.containsId(Reg119.FLUID, id) ? Reg119.FLUID.get(id) : Fluids.WATER;
    }

    @Override protected void drawForeground(MatrixStack matrices, int mouseX, int mouseY) {
        Draw119 context = Draw119.of(matrices);
        MachineGuiLayout1201.Layout l = handler.layout();
        String key = machineKey();
        int titleMaxW = "metal_former".equals(key) || "ore_washer".equals(key) || "solar_distiller".equals(key)
                ? 122 : backgroundWidth - 16;
        int titleY = "fluid_bottler".equals(key) ? 5 : 6;
        int tw = textRenderer.getWidth(title);
        int tx = tw >= titleMaxW ? 8 : (titleMaxW == 122 ? 8 + (titleMaxW - tw) / 2 : (backgroundWidth - tw) / 2);
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, tx, titleY, titleMaxW, 0x404040);
        if ("induction_furnace".equals(key)) {
            int heatPct = Math.min(100, Math.max(0, handler.heat() * 100 / Math.max(1, handler.maxHeat())));
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.literal(heatPct + "%"), 10, 36, 30, heatPct >= 50 ? 0xA03010 : 0x404040);
        } else if ("liquid_heat_exchanger".equals(key)) {
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.hu_buffer", handler.heat()), 20, 31, 136, 0x60FF60);
        }
        boolean omitInvTitle = "canner".equals(key) || "solid_canner".equals(key) || "blast_furnace".equals(key)
                || "fermenter".equals(key) || "liquid_heat_exchanger".equals(key)
                || "electrolyzer".equals(key) || "ore_washer".equals(key);
        if (!omitInvTitle) {
            context.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, l.invY() - 12, 0x404040, false);
        }
    }

    private static boolean hasRecipeViewerOverlay() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("jei");
    }

    private static boolean hasRecipeClickArea(String key) {
        switch (key) {
    case "macerator":
    case "compressor":
    case "extractor":
    case "metal_former":
    case "block_cutter":
    case "electric_furnace":
    case "induction_furnace":
    case "ore_washer":
    case "thermal_centrifuge":
    case "blast_furnace":
    case "canner":
    case "solid_canner":
    case "fluid_bottler":
    case "fermenter":
    case "electrolyzer":
    case "condenser":
    case "solar_distiller":
    case "coke_kiln":
    case "crucible":
    case "recycler":
    case "liquid_heat_exchanger":
    case "uu_assembly_bench":
return true;
    default:
return false;
}
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        if (modeBtn != null) {
            modeBtn.setMessage(currentModeLabel(machineKey()));
        }
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        String key = machineKey();
        MachineGuiLayout1201.Layout l = handler.layout();
        int heatW = ((java.util.function.Supplier<Integer>) (() -> { switch (key) {
            case "fermenter":
                return 40;
            case "liquid_heat_exchanger":
                return 136;
            case "induction_furnace":
                return 30;
            case "coke_kiln":
            case "burning_box":
            case "crucible":
                return 16;
            default:
                return 22;
        } })).get();
        int heatH = ((java.util.function.Supplier<Integer>) (() -> { switch (key) {
            case "blast_furnace":
            case "thermal_centrifuge":
                return 6;
            case "fermenter":
                return 5;
            case "coke_kiln":
            case "burning_box":
            case "crucible":
                return 16;
            default:
                return 10;
        } })).get();
        boolean sharedFlame = "coke_kiln".equals(key) || "burning_box".equals(key) || "crucible".equals(key);
        if (playerInventory.getCursorStack().isEmpty()) {
            if (l.bolt() != null && !isNonEuKey(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + l.bolt().x(), y + l.bolt().y(), 16, 16)) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if (sharedFlame && l.heat() != null && GuiWidgets1201.inRect(mouseX, mouseY, x + l.heat().x(), y + l.heat().y(), heatW, heatH)) {
                if (hasRecipeViewerOverlay() && hasRecipeClickArea(key)) {
                    context.drawTooltip(textRenderer,
                            com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.heat", handler.heat(), Math.max(1, handler.maxHeat())),
                            mouseX, mouseY);
                } else {
                    int pct = handler.duration() <= 0 ? 0 : Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
                    context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Col116.listOf(
                            com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.heat", handler.heat(), Math.max(1, handler.maxHeat())),
                            com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.progress", pct)), mouseX, mouseY);
                }
            } else if (l.heat() != null && GuiWidgets1201.inRect(mouseX, mouseY, x + l.heat().x(), y + l.heat().y(), heatW, heatH)) {
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.heat", handler.heat(), Math.max(1, handler.maxHeat())), mouseX, mouseY);
            } else if (!(hasRecipeViewerOverlay() && hasRecipeClickArea(key))
                    && GuiWidgets1201.inRect(mouseX, mouseY, x + l.progress().x(), y + l.progress().y(), l.progress().w(), l.progress().h())) {
                int pct = handler.duration() <= 0 ? 0 : Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
                context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.progress", pct), mouseX, mouseY);
            } else if ("electrolyzer".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 76, y + 36, 20, 38)) {
                Fluid byFluid = handler.byproductFluidRawId() > 0
                        ? /*fq*/com.ic2port.fabric.v116.util.Reg119.FLUID.get(handler.byproductFluidRawId())
                        : /*fq*/com.ic2port.fabric.v116.util.Reg119.FLUID.get(new net.minecraft.util.Identifier("ic2port:oxygen"));
                context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(byFluid, handler.byproductFluidMb(), l.fluidCapMb()), mouseX, mouseY);
            } else if (l.inTank() != null && GuiWidgets1201.inRect(mouseX, mouseY, x + l.inTank().x(), y + l.inTank().y(), l.inTank().w(), l.inTank().h())) {
                Fluid inFluid = resolveInputFluid(key, handler.inputFluidRawId());
                context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(inFluid, handler.inputFluidMb(), l.fluidCapMb()), mouseX, mouseY);
            } else if (l.outTank() != null && GuiWidgets1201.inRect(mouseX, mouseY, x + l.outTank().x(), y + l.outTank().y(), l.outTank().w(), l.outTank().h())) {
                Fluid outFluid = resolveOutputFluid(key, handler.outputFluidRawId());
                context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(outFluid, handler.outputFluidMb(), l.fluidCapMb()), mouseX, mouseY);
            } else {
                drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
            }
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
