package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.fabricmc.loader.api.FabricLoader;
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

/** Processing machine GUI backed by MachineGuiLayout1201 & original IC2 XML/PNG specs. */
public final class OreProcessorScreen1201<T extends OreProcessorScreenHandler1201> extends AbstractContainerScreen<T> {
    private static final Identifier COMMON = OriginalGui1201.texture("common.png");
    private static final Identifier IND_IN = OriginalGui1201.texture("overlay/induction_furnace_input.png");
    private static final Identifier IND_OUT = OriginalGui1201.texture("overlay/induction_furnace_output.png");
    private Button modeBtn;

    public OreProcessorScreen1201(T handler, Inventory inventory, Component title) {
        super(handler, inventory, title, handler.layout().width(), handler.layout().height());
    }

    public String machineKey() {
        String id = menu.machineId();
        if (id != null && !id.isEmpty()) return id;
        if (title.getContents() instanceof TranslatableContents tr && tr.getKey().startsWith("block.ic2port.")) {
            return tr.getKey().substring("block.ic2port.".length());
        }
        return "macerator";
    }

    private Component currentModeLabel(String id) {
        if (id.equals("metal_former")) {
            String[] keys = {"screen.ic2port.former.roll", "screen.ic2port.former.extrude", "screen.ic2port.former.cut"};
            return Component.translatable(keys[Math.abs(menu.machineMode()) % keys.length]);
        }
        if (id.equals("canner") || id.equals("fluid_bottler")) {
            String[] keys = {"screen.ic2port.canner.fill", "screen.ic2port.canner.drain",
                    "screen.ic2port.canner.bottle", "screen.ic2port.canner.enrich"};
            return Component.translatable(keys[Math.abs(menu.machineMode()) % keys.length]);
        }
        return Component.translatable("screen.ic2port.mode_button");
    }

    @Override protected void init() {
        super.init();
        String id = machineKey();
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        if (id.equals("metal_former")) {
            modeBtn = addRenderableWidget(Button.builder(currentModeLabel(id), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, -1))
                    .bounds(x + 49, y + 56, 52, 14).build());
        } else if (id.equals("canner")) {
            modeBtn = addRenderableWidget(Button.builder(currentModeLabel(id), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, -1))
                    .bounds(x + 61, y + 80, 54, 16).build());
        } else if (id.equals("fluid_bottler")) {
            modeBtn = addRenderableWidget(Button.builder(currentModeLabel(id), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, 1, -1))
                    .bounds(x + 50, y + 17, 62, 14).build());
        }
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
        MachineGuiLayout1201.Layout l = menu.layout();
        String key = machineKey();

        switch (l.mode()) {
            case FULL_PNG -> com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x, y, 0, 0.0f, 0.0f, l.width(), l.height(), 256, 256);
            case ORE_WASHER_PARTIAL -> {
                OriginalGui1201.drawDefault(context, x, y, l.width(), l.height());
                com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 37, y + 16, 0, 37.0f, 16.0f, 87, 63, 256, 256);
                OriginalGui1201.drawSlotFrames(context, x, y, menu);
            }
            case CENTRIFUGE_PARTIAL -> {
                OriginalGui1201.drawDefault(context, x, y, l.width(), l.height());
                com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 40, y + 18, 0, 40.0f, 18.0f, 80, 60, 256, 256);
                OriginalGui1201.drawSlotFrames(context, x, y, menu);
            }
            case INDUCTION_OVERLAY -> {
                OriginalGui1201.drawDefault(context, x, y, l.width(), l.height());
                OriginalGui1201.drawSlotFrames(context, x, y, menu);
                com.ic2port.fabric.v26.util.Draw121.tex(context, IND_IN, x + 42, y + 16, 0, 0.0f, 0.0f, 34, 18, 34, 18);
                com.ic2port.fabric.v26.util.Draw121.tex(context, IND_OUT, x + 110, y + 30, 0, 0.0f, 0.0f, 38, 26, 38, 26);
            }
            case DEFAULT_XML -> {
                OriginalGui1201.drawDefault(context, x, y, l.width(), l.height());
                OriginalGui1201.drawSlotFrames(context, x, y, menu);
                if (l.bigOutput()) {
                    OriginalGui1201.drawBigSlotFrame(context, x + l.outputs()[0].x() - 5, y + l.outputs()[0].y() - 5);
                }
            }
        }

        int duration = Math.max(1, menu.duration());
        double progressRatio = Math.min(1.0, (double) Math.max(0, menu.progress()) / (double) duration);
        double energyRatio = Math.min(1.0, Math.max(0.0, (double) menu.energy() / (double) menu.energyCapacity()));
        double heatRatio = Math.min(1.0, Math.max(0.0, (double) menu.heat() / (double) Math.max(1, menu.maxHeat())));

        if (l.bolt() != null && !isNonEuKey(key)) {
            GuiWidgets1201.drawEnergyBolt(context, x + l.bolt().x(), y + l.bolt().y(), energyRatio);
        }

        // Draw authentic progress gauges
        switch (key) {
            case "ore_washer" -> {
                int h = (int) Math.round(progressRatio * 18.0);
                if (h > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 103, y + 39 + (18 - h), 0, 177.0f, 118.0f + (18 - h), 18, h, 256, 256);
            }
            case "thermal_centrifuge" -> {
                com.ic2port.fabric.v26.util.Draw121.tex(context, COMMON, x + 84, y + 25, 0, 246.0f, 32.0f, 5, 30, 256, 256);
                int ph = (int) Math.round(progressRatio * 28.0);
                if (ph > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, COMMON, x + 85, y + 26 + (28 - ph), 0, 252.0f, 33.0f + (28 - ph), 3, ph, 256, 256);
                com.ic2port.fabric.v26.util.Draw121.tex(context, COMMON, x + 68, y + 67, 0, 224.0f, 47.0f, 22, 6, 256, 256);
                int hw = (int) Math.round(heatRatio * 20.0);
                if (hw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, COMMON, x + 69, y + 68, 0, 225.0f, 54.0f, hw, 4, 256, 256);
            }
            case "metal_former" -> {
                com.ic2port.fabric.v26.util.Draw121.tex(context, COMMON, x + 44, y + 40 - 3, 0, 192.0f, 0.0f, 64, 16, 256, 256);
                int pw = (int) Math.round(progressRatio * 46.0);
                if (pw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, COMMON, x + 52, y + 40, 0, 200.0f, 19.0f, pw, 9, 256, 256);
            }
            case "block_cutter" -> {
                int pw = (int) Math.round(progressRatio * 46.0);
                if (pw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 55, y + 33, 0, 176.0f, 15.0f, pw, 17, 256, 256);
            }
            case "blast_furnace" -> {
                int hw = (int) Math.round(heatRatio * 20.0);
                if (hw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 71, y + 71, 0, 177.0f, 2.0f, hw, 4, 256, 256);
                if (progressRatio > 0.0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 71, y + 30, 0, 176.0f, 23.0f, 27, 27, 256, 256);
            }
            case "canner" -> {
                int pw = (int) Math.round(progressRatio * 23.0);
                if (pw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 74, y + 22, 0, 233.0f, 0.0f, pw, 15, 256, 256);
            }
            case "fluid_bottler" -> {
                int pw = (int) Math.round(progressRatio * 17.0);
                if (pw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 99, y + 56, 0, 198.0f, 0.0f, pw, 13, 256, 256);
            }
            case "electrolyzer" -> {
                int pw = (int) Math.round(progressRatio * 24.0);
                if (pw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 74, y + 22, 0, 176.0f, 18.0f, pw, 9, 256, 256);
            }
            case "fermenter" -> {
                int pw = (int) Math.round(progressRatio * 40.0);
                if (pw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 42, y + 41, 0, 177.0f, 1.0f, pw, 7, 256, 256);
                int hw = (int) Math.round(heatRatio * 40.0);
                if (hw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 38, y + 88, 0, 177.0f, 10.0f, hw, 3, 256, 256);
            }
            case "condenser" -> {
                int pw = (int) Math.round(progressRatio * 82.0);
                if (pw > 0) com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 47, y + 63, 0, 1.0f, 185.0f, pw, 7, 256, 256);
            }
            case "coke_kiln", "burning_box", "crucible" -> {
                GuiWidgets1201.drawHeatFlame(context, x + l.progress().x(), y + l.progress().y(), progressRatio);
            }
            case "solar_distiller", "liquid_heat_exchanger", "steam_repressurizer" -> { }
            default -> GuiWidgets1201.drawProgressArrow(context, x + l.progress().x(), y + l.progress().y(), progressRatio, key);
        }

        // Draw fluid tanks inside authentic IC2 wells or common.png TankGauge
        if (l.inTank() != null && !"electrolyzer".equals(key)) {
            Fluid inFluid = resolveInputFluid(key, menu.inputFluidRawId());
            double r = Math.min(1.0, (double) Math.max(0, menu.inputFluidMb()) / (double) l.fluidCapMb());
            if ("ore_washer".equals(key) || "uu_assembly_bench".equals(key) || "canner".equals(key)) {
                GuiWidgets1201.drawFluidTank(context, x + l.inTank().x(), y + l.inTank().y(), inFluid, r);
            } else {
                if ("fluid_bottler".equals(key)) {
                    com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 76, y + 34, 0, 177.0f, 15.0f, 19, 54, 256, 256);
                }
                GuiWidgets1201.drawFluidSpriteFill(context, x + l.inTank().x(), y + l.inTank().y(),
                        l.inTank().w(), l.inTank().h(), inFluid, r);
            }
        }
        if (l.outTank() != null && !"electrolyzer".equals(key)) {
            Fluid outFluid = resolveOutputFluid(key, menu.outputFluidRawId());
            double r = Math.min(1.0, (double) Math.max(0, menu.outputFluidMb()) / (double) l.fluidCapMb());
            if ("coke_kiln".equals(key) || "crucible".equals(key) || "canner".equals(key)) {
                GuiWidgets1201.drawFluidTank(context, x + l.outTank().x(), y + l.outTank().y(), outFluid, r);
            } else {
                if ("fermenter".equals(key)) {
                    com.ic2port.fabric.v26.util.Draw121.tex(context, l.texture(), x + 126, y + 23, 0, 177.0f, 16.0f, 19, 54, 256, 256);
                }
                GuiWidgets1201.drawFluidSpriteFill(context, x + l.outTank().x(), y + l.outTank().y(),
                        l.outTank().w(), l.outTank().h(), outFluid, r);
            }
        }
        if ("electrolyzer".equals(key)) {
            Fluid inFluid = resolveInputFluid(key, menu.inputFluidRawId());
            double ir = Math.min(1.0, (double) Math.max(0, menu.inputFluidMb()) / (double) l.fluidCapMb());
            GuiWidgets1201.drawFluidTank(context, x + 28, y + 18, inFluid, ir);
            Fluid outFluid = resolveOutputFluid(key, menu.outputFluidRawId());
            double or = Math.min(1.0, (double) Math.max(0, menu.outputFluidMb()) / (double) l.fluidCapMb());
            GuiWidgets1201.drawFluidTank(context, x + 130, y + 18, outFluid, or);
            // Oxygen byproduct tank centered cleanly between the input/output tanks above player invY=84
            Fluid byFluid = menu.byproductFluidRawId() > 0
                    ? net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(menu.byproductFluidRawId())
                    : net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(net.minecraft.resources.Identifier.parse("ic2port:oxygen"));
            double br = Math.min(1.0, (double) Math.max(0, menu.byproductFluidMb()) / (double) l.fluidCapMb());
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
            Fluid f = BuiltInRegistries.FLUID.byId(rawId);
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
            Fluid f = BuiltInRegistries.FLUID.byId(rawId);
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
        Identifier id = Identifier.fromNamespaceAndPath("ic2port", name);
        return BuiltInRegistries.FLUID.containsKey(id) ? BuiltInRegistries.FLUID.getValue(id) : Fluids.WATER;
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        MachineGuiLayout1201.Layout l = menu.layout();
        String key = machineKey();
        int titleMaxW = "metal_former".equals(key) || "ore_washer".equals(key) || "solar_distiller".equals(key)
                ? 122 : imageWidth - 16;
        int titleY = "fluid_bottler".equals(key) ? 5 : 6;
        int tw = font.width(title);
        int tx = tw >= titleMaxW ? 8 : (titleMaxW == 122 ? 8 + (titleMaxW - tw) / 2 : (imageWidth - tw) / 2);
        OriginalGui1201.drawFittedTitle(context, font, title, tx, titleY, titleMaxW, 0xFF404040);
        if ("induction_furnace".equals(key)) {
            int heatPct = Math.min(100, Math.max(0, menu.heat() * 100 / Math.max(1, menu.maxHeat())));
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.literal(heatPct + "%"), 10, 36, 30, heatPct >= 50 ? 0xFFA03010 : 0xFF404040);
        } else if ("liquid_heat_exchanger".equals(key)) {
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.translatable("screen.ic2port.hu_buffer", menu.heat()), 20, 31, 136, 0xFF60FF60);
        }
        boolean omitInvTitle = "canner".equals(key) || "solid_canner".equals(key) || "blast_furnace".equals(key)
                || "fermenter".equals(key) || "liquid_heat_exchanger".equals(key)
                || "electrolyzer".equals(key) || "ore_washer".equals(key);
        if (!omitInvTitle) {
            context.text(font, playerInventoryTitle, 8, l.invY() - 12, 0xFF404040, false);
        }
    }

    private static boolean hasRecipeViewerOverlay() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("jei") || loader.isModLoaded("roughlyenoughitems");
    }

    private static boolean hasRecipeClickArea(String key) {
        return switch (key) {
            case "macerator", "compressor", "extractor", "metal_former", "block_cutter",
                    "electric_furnace", "induction_furnace", "ore_washer", "thermal_centrifuge",
                    "blast_furnace", "canner", "solid_canner", "fluid_bottler", "fermenter",
                    "electrolyzer", "condenser", "solar_distiller", "coke_kiln", "crucible", "recycler",
                    "liquid_heat_exchanger", "uu_assembly_bench" -> true;
            default -> false;
        };
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (modeBtn != null) {
            modeBtn.setMessage(currentModeLabel(machineKey()));
        }
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        String key = machineKey();
        MachineGuiLayout1201.Layout l = menu.layout();
        int heatW = switch (key) {
            case "fermenter" -> 40;
            case "liquid_heat_exchanger" -> 136;
            case "induction_furnace" -> 30;
            case "coke_kiln", "burning_box", "crucible" -> 16;
            default -> 22;
        };
        int heatH = switch (key) {
            case "blast_furnace", "thermal_centrifuge" -> 6;
            case "fermenter" -> 5;
            case "coke_kiln", "burning_box", "crucible" -> 16;
            default -> 10;
        };
        boolean sharedFlame = "coke_kiln".equals(key) || "burning_box".equals(key) || "crucible".equals(key);
        if (menu.getCarried().isEmpty()) {
            if (l.bolt() != null && !isNonEuKey(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + l.bolt().x(), topPos + l.bolt().y(), 16, 16)) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
            } else if (sharedFlame && l.heat() != null && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + l.heat().x(), topPos + l.heat().y(), heatW, heatH)) {
                if (hasRecipeViewerOverlay() && hasRecipeClickArea(key)) {
                    context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.heat", menu.heat(), Math.max(1, menu.maxHeat())), mouseX, mouseY);
                } else {
                    int pct = menu.duration() <= 0 ? 0 : Math.min(100, menu.progress() * 100 / Math.max(1, menu.duration()));
                    context.setComponentTooltipForNextFrame(font, java.util.List.of(
                            Component.translatable("tooltip.ic2port.heat", menu.heat(), Math.max(1, menu.maxHeat())),
                            Component.translatable("tooltip.ic2port.progress", pct)), mouseX, mouseY);
                }
            } else if (l.heat() != null && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + l.heat().x(), topPos + l.heat().y(), heatW, heatH)) {
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.heat", menu.heat(), Math.max(1, menu.maxHeat())), mouseX, mouseY);
            } else if (!(hasRecipeViewerOverlay() && hasRecipeClickArea(key))
                    && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + l.progress().x(), topPos + l.progress().y(), l.progress().w(), l.progress().h())) {
                int pct = menu.duration() <= 0 ? 0 : Math.min(100, menu.progress() * 100 / Math.max(1, menu.duration()));
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.progress", pct), mouseX, mouseY);
            } else if ("electrolyzer".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 76, topPos + 36, 20, 38)) {
                Fluid byFluid = menu.byproductFluidRawId() > 0
                        ? net.minecraft.core.registries.BuiltInRegistries.FLUID.byId(menu.byproductFluidRawId())
                        : net.minecraft.core.registries.BuiltInRegistries.FLUID.getValue(net.minecraft.resources.Identifier.parse("ic2port:oxygen"));
                context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(byFluid, menu.byproductFluidMb(), l.fluidCapMb()), mouseX, mouseY);
            } else if (l.inTank() != null && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + l.inTank().x(), topPos + l.inTank().y(), l.inTank().w(), l.inTank().h())) {
                Fluid inFluid = resolveInputFluid(key, menu.inputFluidRawId());
                context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(inFluid, menu.inputFluidMb(), l.fluidCapMb()), mouseX, mouseY);
            } else if (l.outTank() != null && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + l.outTank().x(), topPos + l.outTank().y(), l.outTank().w(), l.outTank().h())) {
                Fluid outFluid = resolveOutputFluid(key, menu.outputFluidRawId());
                context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(outFluid, menu.outputFluidMb(), l.fluidCapMb()), mouseX, mouseY);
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
