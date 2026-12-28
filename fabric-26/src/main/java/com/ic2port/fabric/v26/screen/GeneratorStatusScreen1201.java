package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Client GUI for all IC2 EU, hU, kU, Solar, Geothermal, and Steam generators backed by original IC2 assets. */
public final class GeneratorStatusScreen1201 extends AbstractContainerScreen<GeneratorScreenHandler1201> {
    private static final Identifier SOLAR_SUN = OriginalGui1201.texture("overlay/solar_sun.png");
    private static final Identifier FLUID_GEN_TEX = OriginalGui1201.texture("guifluidgenerator.png");
    private static final Identifier SOLID_HEAT_TEX = OriginalGui1201.texture("guisolidheatgenerator.png");
    private static final Identifier FLUID_HEAT_TEX = OriginalGui1201.texture("guifluidheatgenerator.png");
    private static final Identifier ELECTRIC_HEAT_TEX = OriginalGui1201.texture("guielectricheatgenerator.png");
    private static final Identifier RT_HEAT_TEX = OriginalGui1201.texture("guirtheatgenerator.png");
    private static final Identifier STIRLING_TEX = OriginalGui1201.texture("guistirlinggenerator.png");
    private static final Identifier KINETIC_TEX = OriginalGui1201.texture("guikineticgenerator.png");
    private static final Identifier ELECTRIC_KINETIC_TEX = OriginalGui1201.texture("guielectrickineticgenerator.png");
    private static final Identifier WIND_KINETIC_TEX = OriginalGui1201.texture("guiwindkineticgenerator.png");
    private static final Identifier WATER_KINETIC_TEX = OriginalGui1201.texture("guiwaterkineticgenerator.png");
    private static final Identifier STEAM_KINETIC_TEX = OriginalGui1201.texture("guisteamkineticgenerator.png");
    private static final Identifier STIRLING_KINETIC_TEX = OriginalGui1201.texture("guistirlingkineticgenerator.png");
    private static final Identifier STEAM_GEN_TEX = OriginalGui1201.texture("guisteamgenerator.png");
    private static final Identifier STEAM_REPRESS_TEX = OriginalGui1201.texture("guisteamrepressurizer.png");

    public GeneratorStatusScreen1201(GeneratorScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, handler.panelWidth(), handler.panelHeight());
    }

    private String generatorKey() {
        String id = menu.generatorId();
        if (id != null && !id.isEmpty()) return id;
        if (title.getContents() instanceof TranslatableContents tr && tr.getKey().startsWith("block.ic2port.")) {
            return tr.getKey().substring("block.ic2port.".length());
        }
        return "generator";
    }

    @Override
    protected void init() {
        super.init();
        if ("steam_generator".equals(generatorKey())) {
            int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.steam_btn_p_up"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, GeneratorBlockEntity1201.ACTION_PRESSURE_UP, com.ic2port.fabric.v26.util.Draw121.hasShiftDown() ? 5 : 1))
                    .tooltip(Tooltip.create(Component.translatable("tooltip.ic2port.steam_pressure_up")))
                    .bounds(x + 21, y + 20, 34, 13).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.steam_btn_p_down"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, GeneratorBlockEntity1201.ACTION_PRESSURE_DOWN, com.ic2port.fabric.v26.util.Draw121.hasShiftDown() ? 5 : 1))
                    .tooltip(Tooltip.create(Component.translatable("tooltip.ic2port.steam_pressure_down")))
                    .bounds(x + 21, y + 48, 34, 13).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.steam_btn_r_up"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, GeneratorBlockEntity1201.ACTION_RATE_UP, com.ic2port.fabric.v26.util.Draw121.hasShiftDown() ? 10 : 1))
                    .tooltip(Tooltip.create(Component.translatable("tooltip.ic2port.steam_rate_up")))
                    .bounds(x + 90, y + 158, 44, 13).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.steam_btn_r_down"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, GeneratorBlockEntity1201.ACTION_RATE_DOWN, com.ic2port.fabric.v26.util.Draw121.hasShiftDown() ? 10 : 1))
                    .tooltip(Tooltip.create(Component.translatable("tooltip.ic2port.steam_rate_down")))
                    .bounds(x + 90, y + 185, 44, 13).build());
        }
    }

    private Identifier panelTexture(String key) {
        return switch (key) {
            case "semifluid_generator" -> FLUID_GEN_TEX;
            case "solid_heat_generator" -> SOLID_HEAT_TEX;
            case "fluid_heat_generator" -> FLUID_HEAT_TEX;
            case "electric_heat_generator" -> ELECTRIC_HEAT_TEX;
            case "rt_heat_generator" -> RT_HEAT_TEX;
            case "stirling_generator" -> STIRLING_TEX;
            case "kinetic_generator" -> KINETIC_TEX;
            case "electric_kinetic_generator" -> ELECTRIC_KINETIC_TEX;
            case "wind_kinetic_generator" -> WIND_KINETIC_TEX;
            case "water_kinetic_generator" -> WATER_KINETIC_TEX;
            case "steam_kinetic_generator" -> STEAM_KINETIC_TEX;
            case "stirling_kinetic_generator" -> STIRLING_KINETIC_TEX;
            case "steam_generator" -> STEAM_GEN_TEX;
            case "steam_repressurizer" -> STEAM_REPRESS_TEX;
            default -> null;
        };
    }

    private static boolean isRotorKinetic(String key) {
        return "wind_kinetic_generator".equals(key) || "water_kinetic_generator".equals(key);
    }

    private static boolean isNonEuGenerator(String key) {
        return switch (key) {
            case "solid_heat_generator", "fluid_heat_generator", "rt_heat_generator",
                    "wind_kinetic_generator", "water_kinetic_generator", "steam_kinetic_generator",
                    "stirling_kinetic_generator", "manual_kinetic_generator", "steam_generator",
                    "steam_engine", "steam_repressurizer" -> true;
            default -> false;
        };
    }

    private static boolean usesComponentSlot(String key) {
        return key.equals("electric_heat_generator") || key.equals("electric_kinetic_generator")
                || key.equals("rt_generator") || key.equals("rt_heat_generator");
    }

    private static boolean isEuConsumerKey(String key) {
        return key.equals("electric_heat_generator") || key.equals("electric_kinetic_generator");
    }

    private Fluid resolveInputFluid(String key) {
        int rawId = menu.inputFluidRawId();
        if (rawId > 0) {
            Fluid f = BuiltInRegistries.FLUID.byId(rawId);
            if (f != Fluids.EMPTY) return f;
        }
        return switch (key) {
            case "geothermal_generator", "fluid_heat_generator" -> Fluids.LAVA;
            case "semifluid_generator" -> fluidOrDefault("biogas", Fluids.WATER);
            case "steam_kinetic_generator", "steam_engine", "steam_repressurizer" -> fluidOrDefault("steam", Fluids.WATER);
            case "stirling_kinetic_generator" -> fluidOrDefault("coolant", Fluids.WATER);
            default -> Fluids.WATER;
        };
    }

    private Fluid resolveOutputFluid(String key) {
        int rawId = menu.outputFluidRawId();
        if (rawId > 0) {
            Fluid f = BuiltInRegistries.FLUID.byId(rawId);
            if (f != Fluids.EMPTY) return f;
        }
        if ("steam_kinetic_generator".equals(key)) return fluidOrDefault("distilled_water", Fluids.WATER);
        if ("steam_repressurizer".equals(key)) return fluidOrDefault("superheated_steam", Fluids.WATER);
        if ("stirling_kinetic_generator".equals(key)) return fluidOrDefault("hot_coolant", Fluids.LAVA);
        return fluidOrDefault("steam", Fluids.WATER);
    }

    private static Fluid fluidOrDefault(String name, Fluid fallback) {
        Identifier id = Identifier.fromNamespaceAndPath("ic2port", name);
        return BuiltInRegistries.FLUID.containsKey(id) ? BuiltInRegistries.FLUID.getValue(id) : fallback;
    }

    private double energyRatio() {
        return Math.min(1.0, Math.max(0.0, (double) menu.energy() / (double) menu.energyCapacity()));
    }

    private double burnRatio() {
        return menu.totalBurnTicks() == 0 ? 0.0
                : Math.min(1.0, (double) menu.burnTicks() / (double) menu.totalBurnTicks());
    }

    //? if <26.4 {
    @Override public void extractBackground(GuiGraphicsExtractor c, int mouseX, int mouseY, float delta) { extractBackgroundImpl(c, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractBackground(GuiGraphicsExtractor c) { extractBackgroundImpl(c, c.mouseX(), c.mouseY(), c.partialTicks()); }*///? }
    private void extractBackgroundImpl(GuiGraphicsExtractor c, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractBackground(c, mouseX, mouseY, delta);
        //? } else {
        /*super.extractBackground(c);*///? }
        int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
        String key = generatorKey();
        Identifier tex = panelTexture(key);
        if (tex != null) {
            com.ic2port.fabric.v26.util.Draw121.tex(c, tex, x, y, 0, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
        } else {
            OriginalGui1201.drawDefault(c, x, y, imageWidth, imageHeight);
            OriginalGui1201.drawSlotFrames(c, x, y, menu);
        }

        double eRatio = energyRatio();
        double bRatio = burnRatio();
        switch (key) {
            case "generator" -> {
                GuiWidgets1201.drawHeatFlame(c, x + 57, y + 36, bRatio);
                GuiWidgets1201.drawEnergyBar(c, x + 100, y + 39, eRatio);
            }
            case "geothermal_generator" -> {
                GuiWidgets1201.drawFluidTank(c, x + 56, y + 16, resolveInputFluid(key),
                        Math.min(1.0, menu.fluidInMb() / 8000.0));
                GuiWidgets1201.drawEnergyBar(c, x + 110, y + 30, eRatio);
            }
            case "semifluid_generator" -> {
                com.ic2port.fabric.v26.util.Draw121.tex(c, FLUID_GEN_TEX, x + 70, y + 20, 0, 176.0f, 17.0f, 20, 55, 256, 256);
                GuiWidgets1201.drawFluidSpriteFill(c, x + 74, y + 24, 12, 47, resolveInputFluid(key),
                        Math.min(1.0, menu.fluidInMb() / 8000.0));
                GuiWidgets1201.drawEnergyBar(c, x + 112, y + 29, eRatio);
            }
            case "solar_generator" -> com.ic2port.fabric.v26.util.Draw121.tex(c, SOLAR_SUN, x + 81, y + 45, 0, menu.isLit() ? 14.0f : 0.0f, 0.0f, 14, 14, 28, 14);
            case "wind_generator" -> GuiWidgets1201.drawWindGauge(c, x + 82, y + 45,
                    Math.min(1.0, menu.windStrength() / 300.0));
            case "water_generator" -> GuiWidgets1201.drawWaterBucket(c, x + 82, y + 36,
                    Math.min(1.0, Math.max(bRatio, menu.fluidInMb() / 2000.0)));
            case "rt_generator", "creative_generator" -> GuiWidgets1201.drawEnergyBar(c, x + ("rt_generator".equals(key) ? 115 : 110), y + 39, eRatio);
            case "solid_heat_generator" -> {
                int fh = (int) Math.round(bRatio * 14.0);
                if (fh > 0) com.ic2port.fabric.v26.util.Draw121.tex(c, SOLID_HEAT_TEX, x + 81, y + 29 + (14 - fh), 0, 176.0f, 14.0f - fh, 14, fh, 256, 256);
            }
            case "fluid_heat_generator" -> {
                com.ic2port.fabric.v26.util.Draw121.tex(c, FLUID_HEAT_TEX, x + 70, y + 20, 0, 176.0f, 17.0f, 20, 55, 256, 256);
                GuiWidgets1201.drawFluidSpriteFill(c, x + 74, y + 24, 12, 47, resolveInputFluid(key),
                        Math.min(1.0, menu.fluidInMb() / 8000.0));
            }
            case "electric_heat_generator", "electric_kinetic_generator" -> GuiWidgets1201.drawEnergyBolt(c, x + 8, y + 43, eRatio);
            case "stirling_generator" -> {
                OriginalGui1201.drawSlotFrame(c, x + 151, y + 34);
                int w = (int) Math.round(eRatio * 58.0);
                if (w > 0) com.ic2port.fabric.v26.util.Draw121.tex(c, STIRLING_TEX, x + 59, y + 33, 0, 176.0f, 15.0f, w, 14, 256, 256);
            }
            case "kinetic_generator" -> {
                OriginalGui1201.drawSlotFrame(c, x + 151, y + 34);
                com.ic2port.fabric.v26.util.Draw121.tex(c, KINETIC_TEX, x + 59, y + 33, 0, 176.0f, 30.0f, 58, 14, 256, 256);
                int w = (int) Math.round(eRatio * 58.0);
                if (w > 0) com.ic2port.fabric.v26.util.Draw121.tex(c, KINETIC_TEX, x + 59, y + 33, 0, 176.0f, 15.0f, w, 14, 256, 256);
            }
            case "wind_kinetic_generator" -> {
                if (menu.kineticStatus() != 0) {
                    com.ic2port.fabric.v26.util.Draw121.tex(c, WIND_KINETIC_TEX, x + 132, y + 20, 0, 176.0f, 0.0f, 30, 26, 256, 256);
                }
            }
            case "stirling_kinetic_generator" -> {
                GuiWidgets1201.drawFluidSpriteFill(c, x + 19, y + 48, 12, 42, resolveInputFluid(key),
                        Math.min(1.0, menu.fluidInMb() / 2000.0));
                GuiWidgets1201.drawFluidSpriteFill(c, x + 145, y + 48, 12, 42, resolveOutputFluid(key),
                        Math.min(1.0, menu.fluidOutMb() / 2000.0));
            }
            case "steam_generator" -> {
                // Paint over baked legacy micro-button pixels directly above/below the pressure LCD strip
                c.fill(x + 21, y + 20, x + 55, y + 34, 0xFFC6C6C6);
                c.fill(x + 21, y + 48, x + 55, y + 61, 0xFFC6C6C6);
                c.fill(x + 90, y + 158, x + 134, y + 171, 0xFFC6C6C6);
                c.fill(x + 90, y + 185, x + 134, y + 198, 0xFFC6C6C6);
                int th = (int) Math.round(Math.min(1.0, Math.max(0.0, menu.boilerTemp() / 500.0)) * 76.0);
                if (th > 0) com.ic2port.fabric.v26.util.Draw121.tex(c, STEAM_GEN_TEX, x + 13, y + 70 + (76 - th), 0, 177.0f, 1.0f + (76 - th), 7, th, 256, 256);
                int ch = (int) Math.round(Math.min(1.0, Math.max(0.0, menu.boilerCalcificationPct() / 100.0)) * 58.0);
                if (ch > 0) com.ic2port.fabric.v26.util.Draw121.tex(c, STEAM_GEN_TEX, x + 155, y + 61 + (58 - ch), 0, 187.0f, 1.0f + (58 - ch), 7, ch, 256, 256);
                GuiWidgets1201.drawFluidSpriteFill(c, x + 10, y + 155, 75, 47, resolveInputFluid(key),
                        Math.min(1.0, menu.fluidInMb() / 8000.0));
            }
            case "steam_repressurizer" -> {
                GuiWidgets1201.drawFluidSpriteFill(c, x + 15, y + 19, 38, 47, resolveInputFluid(key),
                        Math.min(1.0, menu.fluidInMb() / 8000.0));
                GuiWidgets1201.drawFluidSpriteFill(c, x + 123, y + 19, 38, 47, resolveOutputFluid(key),
                        Math.min(1.0, menu.fluidOutMb() / 8000.0));
            }
            default -> {
                // manual_kinetic_generator & steam_engine fallback on OriginalGui1201.drawDefault
                if ("steam_engine".equals(key)) {
                    GuiWidgets1201.drawFluidTank(c, x + 16, y + 16, resolveInputFluid(key),
                            Math.min(1.0, menu.fluidInMb() / 8000.0));
                }
            }
        }
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor c, int mx, int my) { extractLabelsImpl(c, mx, my); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor c) { extractLabelsImpl(c, c.mouseX(), c.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor c, int mx, int my) {
        String key = generatorKey();
        OriginalGui1201.drawCenteredTitle(c, font, title, imageWidth, 6, 0xFF404040);
        switch (key) {
            case "solid_heat_generator", "rt_heat_generator" ->
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.translatable("screen.ic2port.hu_buffer", menu.heat()), 51, 69, 75, 0xFF60FF60);
            case "fluid_heat_generator" -> {
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.translatable("screen.ic2port.hu_buffer", menu.heat()), 97, 33, 69, 0xFF60FF60);
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.literal(menu.fluidInMb() + " mB"), 97, 52, 69, 0xFF60FF60);
            }
            case "electric_heat_generator" ->
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.translatable("screen.ic2port.hu_buffer", menu.heat()), 37, 69, 102, 0xFF60FF60);
            case "electric_kinetic_generator" ->
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.literal(menu.kinetic() + " kU"), 32, 69, 113, 0xFF60FF60);
            case "stirling_generator" -> {
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.literal(menu.energy() + " EU | " + menu.heat() + " hU"), 44, 52, 90, 0xFF60FF60);
                c.text(font, playerInventoryTitle, 8, 72, 0xFF404040, false);
            }
            case "kinetic_generator" -> {
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.literal(menu.energy() + " EU | " + menu.kinetic() + " kU"), 44, 52, 90, 0xFF60FF60);
                c.text(font, playerInventoryTitle, 8, 72, 0xFF404040, false);
            }
            case "wind_kinetic_generator", "water_kinetic_generator" -> {
                Component line1 = "wind_kinetic_generator".equals(key)
                        ? Component.translatable("screen.ic2port.wind_val", menu.windStrength())
                                .append(Component.literal(" | " + menu.kineticRate() + " kU/t"))
                        : Component.literal(menu.kineticRate() + " kU/t | " + menu.kinetic() + " kU");
                OriginalGui1201.drawFittedTitle(c, font, line1, 20, 51, 137, 0xFF60FF60);
                int statusCode = menu.kineticStatus();
                Component statusText = switch (statusCode) {
                    case 1 -> Component.translatable("screen.ic2port.wind_no_rotor");
                    case 2 -> Component.translatable("screen.ic2port.wind_no_sky");
                    case 3 -> Component.translatable("screen.ic2port.wind_obstructed");
                    case 4 -> Component.translatable("screen.ic2port.wind_too_weak", menu.windStrength(), menu.requiredWind());
                    case 5 -> Component.translatable("screen.ic2port.water_no_water");
                    case 6 -> Component.translatable("screen.ic2port.water_needs_biome");
                    default -> Component.translatable("screen.ic2port.kinetic_active");
                };
                OriginalGui1201.drawFittedTitle(c, font, statusText, 20, 69, 137, statusCode == 0 ? 0xFF60FF60 : 0xFFFF6060);
            }
            case "steam_kinetic_generator" -> {
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.literal(menu.kineticRate() + " kU/t | " + menu.kinetic() + " kU"), 11, 54, 154, 0xFF60FF60);
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.literal(menu.fluidInMb() + " -> " + menu.fluidOutMb() + " mB"), 11, 71, 154, 0xFF60FF60);
            }
            case "steam_generator" -> {
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.translatable("screen.ic2port.pressure_val", menu.pressureSetting()), 24, 36, 40, 0xFF60FF60);
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.literal(menu.boilerTemp() + "\u00B0C"), 69, 28, 75, 0xFF60FF60);
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.translatable("screen.ic2port.hu_buffer", menu.heat()), 69, 48, 94, 0xFF60FF60);
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.translatable("screen.ic2port.steam_calcification", menu.boilerCalcificationPct()), 34, 136, 105,
                        menu.boilerCalcificationPct() >= 80 ? 0xFFFF6060 : 0xFF60FF60);
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.translatable("screen.ic2port.rate_val", menu.waterRateMb()), 94, 175, 55, 0xFF60FF60);
            }
            case "stirling_kinetic_generator" ->
                OriginalGui1201.drawFittedTitle(c, font, Component.literal(menu.kinetic() + " kU"), 42, 60, 92, 0xFF404040);
            case "wind_generator" -> {
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.translatable("screen.ic2port.wind_val", menu.windStrength()), 8, 36, 68, 0xFF404040);
                OriginalGui1201.drawFittedTitle(c, font,
                        Component.literal(menu.energy() + " EU"), 102, 36, 66, 0xFF404040);
                c.text(font, playerInventoryTitle, 8, 72, 0xFF404040, false);
            }
            case "manual_kinetic_generator", "steam_engine" -> {
                OriginalGui1201.drawFittedTitle(c, font, Component.literal(menu.kinetic() + " kU"), 44, 30, 120, 0xFF404040);
                c.text(font, playerInventoryTitle, 8, 72, 0xFF404040, false);
            }
            default -> {
                if (menu.energy() > 0 && !isNonEuGenerator(key)) {
                    int ey = "geothermal_generator".equals(key) || "semifluid_generator".equals(key) ? 16 : 20;
                    OriginalGui1201.drawFittedTitle(c, font, Component.literal(menu.energy() + " EU"), 102, ey, 66, 0xFF404040);
                }
                c.text(font, playerInventoryTitle, 8, 72, 0xFF404040, false);
            }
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
        String key = generatorKey();
        boolean rotorKinetic = isRotorKinetic(key);
        int fluidCapMb = "stirling_kinetic_generator".equals(key) ? 2000 : 8000;
        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if ("generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 100, topPos + 39, 24, 9)) {
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
        } else if ("generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 57, topPos + 36, 16, 16)) {
            int pct = menu.totalBurnTicks() == 0 ? 0 : Math.min(100, menu.burnTicks() * 100 / Math.max(1, menu.totalBurnTicks()));
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.burn_time", pct), mouseX, mouseY);
        } else if (("geothermal_generator".equals(key) || "semifluid_generator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + (key.equals("geothermal_generator") ? 56 : 70), topPos + (key.equals("geothermal_generator") ? 16 : 20), 20, 55)) {
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), menu.fluidInMb(), 8000), mouseX, mouseY);
        } else if (("geothermal_generator".equals(key) || "semifluid_generator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + (key.equals("geothermal_generator") ? 110 : 112), topPos + (key.equals("geothermal_generator") ? 30 : 29), 24, 9)) {
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
        } else if (("electric_heat_generator".equals(key) || "electric_kinetic_generator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 8, topPos + 43, 16, 16)) {
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
        } else if ("fluid_heat_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 70, topPos + 20, 20, 55)) {
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), menu.fluidInMb(), 8000), mouseX, mouseY);
        } else if ("solid_heat_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 81, topPos + 29, 14, 14)) {
            int pct = menu.totalBurnTicks() == 0 ? 0 : Math.min(100, menu.burnTicks() * 100 / Math.max(1, menu.totalBurnTicks()));
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.burn_time", pct), mouseX, mouseY);
        } else if ("solar_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 81, topPos + 45, 14, 14)) {
            context.setTooltipForNextFrame(font, Component.translatable(
                    menu.isLit() ? "tooltip.ic2port.solar_active" : "tooltip.ic2port.solar_inactive"), mouseX, mouseY);
        } else if ("wind_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 82, topPos + 45, 14, 14)) {
            context.setTooltipForNextFrame(font, Component.translatable("screen.ic2port.wind_val", menu.windStrength()), mouseX, mouseY);
        } else if ("wind_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 102, topPos + 34, 66, 12)) {
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
        } else if ("water_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 82, topPos + 36, 14, 16)) {
            int waterMb = Math.min(2000, Math.max(menu.fluidInMb(), menu.burnTicks() * 2));
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(Fluids.WATER, waterMb, 2000), mouseX, mouseY);
        } else if ("steam_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 13, topPos + 70, 7, 76)) {
            context.setTooltipForNextFrame(font, Component.literal(menu.boilerTemp() + "\u00B0C / 500\u00B0C"), mouseX, mouseY);
        } else if ("steam_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 155, topPos + 61, 7, 58)) {
            context.setTooltipForNextFrame(font, Component.translatable("screen.ic2port.steam_calcification", menu.boilerCalcificationPct()), mouseX, mouseY);
        } else if ("steam_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 10, topPos + 155, 75, 47)) {
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), menu.fluidInMb(), 8000), mouseX, mouseY);
        } else if ("steam_repressurizer".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 15, topPos + 19, 38, 47)) {
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), menu.fluidInMb(), 8000), mouseX, mouseY);
        } else if ("steam_repressurizer".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 123, topPos + 19, 38, 47)) {
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(resolveOutputFluid(key), menu.fluidOutMb(), 8000), mouseX, mouseY);
        } else if ("stirling_kinetic_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 19, topPos + 48, 12, 42)) {
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), menu.fluidInMb(), fluidCapMb), mouseX, mouseY);
        } else if ("stirling_kinetic_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 145, topPos + 48, 12, 42)) {
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(resolveOutputFluid(key), menu.fluidOutMb(), fluidCapMb), mouseX, mouseY);
        } else if ("steam_engine".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 16, topPos + 16, 20, 55)) {
            context.setTooltipForNextFrame(font, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), menu.fluidInMb(), 8000), mouseX, mouseY);
        } else if (("stirling_generator".equals(key) || "kinetic_generator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 59, topPos + 33, 58, 14)) {
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
        } else if ("rt_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 115, topPos + 39, 24, 9)) {
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
        } else if ("creative_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 110, topPos + 39, 24, 9)) {
            context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
        } else {
        //? if >=26.4 {
        /*var _hw = getHoveredSlot();
        net.minecraft.world.inventory.Slot hoveredSlot = _hw != null ? _hw.slot() : null;*///? }
        if (hoveredSlot != null && hoveredSlot.isActive() && !hoveredSlot.hasItem() && hoveredSlot.index >= 0 && hoveredSlot.index < 3) {
            String slotKey = switch (hoveredSlot.index) {
                case 0 -> (rotorKinetic || "steam_kinetic_generator".equals(key)) ? "tooltip.ic2port.gen_slot_rotor"
                        : (usesComponentSlot(key) ? "tooltip.ic2port.gen_slot_component"
                        : "tooltip.ic2port.gen_slot_fuel");
                case 1 -> "tooltip.ic2port.gen_slot_container";
                default -> isEuConsumerKey(key) ? "tooltip.ic2port.gen_slot_discharge"
                        : "tooltip.ic2port.gen_slot_charge";
            };
            context.setTooltipForNextFrame(font, Component.translatable(slotKey), mouseX, mouseY);
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
        }
    }
}
