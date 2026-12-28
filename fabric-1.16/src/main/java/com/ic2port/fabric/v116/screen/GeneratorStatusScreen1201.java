package com.ic2port.fabric.v116.screen;

import com.ic2port.fabric.v116.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v116.network.Ic2ClientPackets1201;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
/* tooltip */
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import com.ic2port.fabric.v116.util.Reg119;
import com.ic2port.fabric.v116.util.Text119;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for all IC2 EU, hU, kU, Solar, Geothermal, and Steam generators backed by original IC2 assets. */
public final class GeneratorStatusScreen1201 extends HandledScreen<GeneratorScreenHandler1201> {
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

    public GeneratorStatusScreen1201(GeneratorScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = handler.panelWidth();
        backgroundHeight = handler.panelHeight();
    }

    private String generatorKey() {
        String id = handler.generatorId();
        if (id != null && !id.isEmpty()) return id;
        String trKey = Text119.translationKey(title);
        if (trKey.startsWith("block.ic2port.")) {
            return trKey.substring("block.ic2port.".length());
        }
        return "generator";
    }

    @Override
    protected void init() {
        super.init();
        if ("steam_generator".equals(generatorKey())) {
            int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.steam_btn_p_up"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, GeneratorBlockEntity1201.ACTION_PRESSURE_UP, hasShiftDown() ? 5 : 1))
                    .tooltip(com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.steam_pressure_up")))
                    .dimensions(x + 21, y + 20, 34, 13).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.steam_btn_p_down"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, GeneratorBlockEntity1201.ACTION_PRESSURE_DOWN, hasShiftDown() ? 5 : 1))
                    .tooltip(com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.steam_pressure_down")))
                    .dimensions(x + 21, y + 48, 34, 13).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.steam_btn_r_up"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, GeneratorBlockEntity1201.ACTION_RATE_UP, hasShiftDown() ? 10 : 1))
                    .tooltip(com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.steam_rate_up")))
                    .dimensions(x + 90, y + 158, 44, 13).build());
            addButton(com.ic2port.fabric.v116.util.Btn119.builder(com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.steam_btn_r_down"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, GeneratorBlockEntity1201.ACTION_RATE_DOWN, hasShiftDown() ? 10 : 1))
                    .tooltip(com.ic2port.fabric.v116.util.Btn119.tooltipOf(com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.steam_rate_down")))
                    .dimensions(x + 90, y + 185, 44, 13).build());
        }
    }

    private Identifier panelTexture(String key) {
        switch (key) {
    case "semifluid_generator":
return FLUID_GEN_TEX;
    case "solid_heat_generator":
return SOLID_HEAT_TEX;
    case "fluid_heat_generator":
return FLUID_HEAT_TEX;
    case "electric_heat_generator":
return ELECTRIC_HEAT_TEX;
    case "rt_heat_generator":
return RT_HEAT_TEX;
    case "stirling_generator":
return STIRLING_TEX;
    case "kinetic_generator":
return KINETIC_TEX;
    case "electric_kinetic_generator":
return ELECTRIC_KINETIC_TEX;
    case "wind_kinetic_generator":
return WIND_KINETIC_TEX;
    case "water_kinetic_generator":
return WATER_KINETIC_TEX;
    case "steam_kinetic_generator":
return STEAM_KINETIC_TEX;
    case "stirling_kinetic_generator":
return STIRLING_KINETIC_TEX;
    case "steam_generator":
return STEAM_GEN_TEX;
    case "steam_repressurizer":
return STEAM_REPRESS_TEX;
    default:
return null;
}
    }

    private static boolean isRotorKinetic(String key) {
        return "wind_kinetic_generator".equals(key) || "water_kinetic_generator".equals(key);
    }

    private static boolean isNonEuGenerator(String key) {
        switch (key) {
    case "solid_heat_generator":
    case "fluid_heat_generator":
    case "rt_heat_generator":
    case "wind_kinetic_generator":
    case "water_kinetic_generator":
    case "steam_kinetic_generator":
    case "stirling_kinetic_generator":
    case "manual_kinetic_generator":
    case "steam_generator":
    case "steam_engine":
    case "steam_repressurizer":
return true;
    default:
return false;
}
    }

    private static boolean usesComponentSlot(String key) {
        return key.equals("electric_heat_generator") || key.equals("electric_kinetic_generator")
                || key.equals("rt_generator") || key.equals("rt_heat_generator");
    }

    private static boolean isEuConsumerKey(String key) {
        return key.equals("electric_heat_generator") || key.equals("electric_kinetic_generator");
    }

    private Fluid resolveInputFluid(String key) {
        int rawId = handler.inputFluidRawId();
        if (rawId > 0) {
            Fluid f = Reg119.FLUID.get(rawId);
            if (f != Fluids.EMPTY) return f;
        }
        switch (key) {
    case "geothermal_generator":
    case "fluid_heat_generator":
return Fluids.LAVA;
    case "semifluid_generator":
return fluidOrDefault("biogas", Fluids.WATER);
    case "steam_kinetic_generator":
    case "steam_engine":
    case "steam_repressurizer":
return fluidOrDefault("steam", Fluids.WATER);
    case "stirling_kinetic_generator":
return fluidOrDefault("coolant", Fluids.WATER);
    default:
return Fluids.WATER;
}
    }

    private Fluid resolveOutputFluid(String key) {
        int rawId = handler.outputFluidRawId();
        if (rawId > 0) {
            Fluid f = Reg119.FLUID.get(rawId);
            if (f != Fluids.EMPTY) return f;
        }
        if ("steam_kinetic_generator".equals(key)) return fluidOrDefault("distilled_water", Fluids.WATER);
        if ("steam_repressurizer".equals(key)) return fluidOrDefault("superheated_steam", Fluids.WATER);
        if ("stirling_kinetic_generator".equals(key)) return fluidOrDefault("hot_coolant", Fluids.LAVA);
        return fluidOrDefault("steam", Fluids.WATER);
    }

    private static Fluid fluidOrDefault(String name, Fluid fallback) {
        Identifier id = new Identifier("ic2port", name);
        return com.ic2port.fabric.v116.util.Reg119.containsId(Reg119.FLUID, id) ? Reg119.FLUID.get(id) : fallback;
    }

    private double energyRatio() {
        return Math.min(1.0, Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity()));
    }

    private double burnRatio() {
        return handler.totalBurnTicks() == 0 ? 0.0
                : Math.min(1.0, (double) handler.burnTicks() / (double) handler.totalBurnTicks());
    }

    @Override
    protected void drawBackground(MatrixStack matrices, float delta, int mouseX, int mouseY) {
        Draw119 c = Draw119.of(matrices);
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        String key = generatorKey();
        Identifier tex = panelTexture(key);
        if (tex != null) {
            c.drawTexture(tex, x, y, 0, 0.0f, 0.0f, backgroundWidth, backgroundHeight, 256, 256);
        } else {
            OriginalGui1201.drawDefault(c, x, y, backgroundWidth, backgroundHeight);
            OriginalGui1201.drawSlotFrames(c, x, y, handler);
        }

        double eRatio = energyRatio();
        double bRatio = burnRatio();
        switch (key) {
    case "generator":
        {
            GuiWidgets1201.drawHeatFlame(c, x + 57, y + 36, bRatio);
                GuiWidgets1201.drawEnergyBar(c, x + 100, y + 39, eRatio);
        }
        break;
    case "geothermal_generator":
        {
            GuiWidgets1201.drawFluidTank(c, x + 56, y + 16, resolveInputFluid(key),
                        Math.min(1.0, handler.fluidInMb() / 8000.0));
                GuiWidgets1201.drawEnergyBar(c, x + 110, y + 30, eRatio);
        }
        break;
    case "semifluid_generator":
        {
            c.drawTexture(FLUID_GEN_TEX, x + 70, y + 20, 0, 176.0f, 17.0f, 20, 55, 256, 256);
                GuiWidgets1201.drawFluidSpriteFill(c, x + 74, y + 24, 12, 47, resolveInputFluid(key),
                        Math.min(1.0, handler.fluidInMb() / 8000.0));
                GuiWidgets1201.drawEnergyBar(c, x + 112, y + 29, eRatio);
        }
        break;
    case "solar_generator":
        c.drawTexture(SOLAR_SUN, x + 81, y + 45, 0, handler.isLit() ? 14.0f : 0.0f, 0.0f, 14, 14, 28, 14);
        break;
    case "wind_generator":
        GuiWidgets1201.drawWindGauge(c, x + 82, y + 45,
                    Math.min(1.0, handler.windStrength() / 300.0));
        break;
    case "water_generator":
        GuiWidgets1201.drawWaterBucket(c, x + 82, y + 36,
                    Math.min(1.0, Math.max(bRatio, handler.fluidInMb() / 2000.0)));
        break;
    case "rt_generator":
    case "creative_generator":
        GuiWidgets1201.drawEnergyBar(c, x + ("rt_generator".equals(key) ? 115 : 110), y + 39, eRatio);
        break;
    case "solid_heat_generator":
        {
            int fh = (int) Math.round(bRatio * 14.0);
                if (fh > 0) c.drawTexture(SOLID_HEAT_TEX, x + 81, y + 29 + (14 - fh), 0, 176.0f, 14.0f - fh, 14, fh, 256, 256);
        }
        break;
    case "fluid_heat_generator":
        {
            c.drawTexture(FLUID_HEAT_TEX, x + 70, y + 20, 0, 176.0f, 17.0f, 20, 55, 256, 256);
                GuiWidgets1201.drawFluidSpriteFill(c, x + 74, y + 24, 12, 47, resolveInputFluid(key),
                        Math.min(1.0, handler.fluidInMb() / 8000.0));
        }
        break;
    case "electric_heat_generator":
    case "electric_kinetic_generator":
        GuiWidgets1201.drawEnergyBolt(c, x + 8, y + 43, eRatio);
        break;
    case "stirling_generator":
        {
            OriginalGui1201.drawSlotFrame(c, x + 151, y + 34);
                int w = (int) Math.round(eRatio * 58.0);
                if (w > 0) c.drawTexture(STIRLING_TEX, x + 59, y + 33, 0, 176.0f, 15.0f, w, 14, 256, 256);
        }
        break;
    case "kinetic_generator":
        {
            OriginalGui1201.drawSlotFrame(c, x + 151, y + 34);
                c.drawTexture(KINETIC_TEX, x + 59, y + 33, 0, 176.0f, 30.0f, 58, 14, 256, 256);
                int w = (int) Math.round(eRatio * 58.0);
                if (w > 0) c.drawTexture(KINETIC_TEX, x + 59, y + 33, 0, 176.0f, 15.0f, w, 14, 256, 256);
        }
        break;
    case "wind_kinetic_generator":
        {
            if (handler.kineticStatus() != 0) {
                    c.drawTexture(WIND_KINETIC_TEX, x + 132, y + 20, 0, 176.0f, 0.0f, 30, 26, 256, 256);
                }
        }
        break;
    case "stirling_kinetic_generator":
        {
            GuiWidgets1201.drawFluidSpriteFill(c, x + 19, y + 48, 12, 42, resolveInputFluid(key),
                        Math.min(1.0, handler.fluidInMb() / 2000.0));
                GuiWidgets1201.drawFluidSpriteFill(c, x + 145, y + 48, 12, 42, resolveOutputFluid(key),
                        Math.min(1.0, handler.fluidOutMb() / 2000.0));
        }
        break;
    case "steam_generator":
        {
            // Paint over baked legacy micro-button pixels directly above/below the pressure LCD strip
                c.fill(x + 21, y + 20, x + 55, y + 34, 0xFFC6C6C6);
                c.fill(x + 21, y + 48, x + 55, y + 61, 0xFFC6C6C6);
                c.fill(x + 90, y + 158, x + 134, y + 171, 0xFFC6C6C6);
                c.fill(x + 90, y + 185, x + 134, y + 198, 0xFFC6C6C6);
                int th = (int) Math.round(Math.min(1.0, Math.max(0.0, handler.boilerTemp() / 500.0)) * 76.0);
                if (th > 0) c.drawTexture(STEAM_GEN_TEX, x + 13, y + 70 + (76 - th), 0, 177.0f, 1.0f + (76 - th), 7, th, 256, 256);
                int ch = (int) Math.round(Math.min(1.0, Math.max(0.0, handler.boilerCalcificationPct() / 100.0)) * 58.0);
                if (ch > 0) c.drawTexture(STEAM_GEN_TEX, x + 155, y + 61 + (58 - ch), 0, 187.0f, 1.0f + (58 - ch), 7, ch, 256, 256);
                GuiWidgets1201.drawFluidSpriteFill(c, x + 10, y + 155, 75, 47, resolveInputFluid(key),
                        Math.min(1.0, handler.fluidInMb() / 8000.0));
        }
        break;
    case "steam_repressurizer":
        {
            GuiWidgets1201.drawFluidSpriteFill(c, x + 15, y + 19, 38, 47, resolveInputFluid(key),
                        Math.min(1.0, handler.fluidInMb() / 8000.0));
                GuiWidgets1201.drawFluidSpriteFill(c, x + 123, y + 19, 38, 47, resolveOutputFluid(key),
                        Math.min(1.0, handler.fluidOutMb() / 8000.0));
        }
        break;
    default:
        {
            // manual_kinetic_generator & steam_engine fallback on OriginalGui1201.drawDefault
                if ("steam_engine".equals(key)) {
                    GuiWidgets1201.drawFluidTank(c, x + 16, y + 16, resolveInputFluid(key),
                            Math.min(1.0, handler.fluidInMb() / 8000.0));
                }
        }
        break;
}
    }

    @Override
    protected void drawForeground(MatrixStack matrices, int mx, int my) {
        Draw119 c = Draw119.of(matrices);
        String key = generatorKey();
        OriginalGui1201.drawCenteredTitle(c, textRenderer, title, backgroundWidth, 6, 0x404040);
        switch (key) {
    case "solid_heat_generator":
    case "rt_heat_generator":
        OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.hu_buffer", handler.heat()), 51, 69, 75, 0x60FF60);
        break;
    case "fluid_heat_generator":
        {
            OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.hu_buffer", handler.heat()), 97, 33, 69, 0x60FF60);
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.fluidInMb() + " mB"), 97, 52, 69, 0x60FF60);
        }
        break;
    case "electric_heat_generator":
        OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.hu_buffer", handler.heat()), 37, 69, 102, 0x60FF60);
        break;
    case "electric_kinetic_generator":
        OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.kinetic() + " kU"), 32, 69, 113, 0x60FF60);
        break;
    case "stirling_generator":
        {
            OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.energy() + " EU | " + handler.heat() + " hU"), 44, 52, 90, 0x60FF60);
                c.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
        }
        break;
    case "kinetic_generator":
        {
            OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.energy() + " EU | " + handler.kinetic() + " kU"), 44, 52, 90, 0x60FF60);
                c.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
        }
        break;
    case "wind_kinetic_generator":
    case "water_kinetic_generator":
        {
            Text line1 = "wind_kinetic_generator".equals(key)
                        ? com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.wind_val", handler.windStrength())
                                .append(com.ic2port.fabric.v116.util.Text119.literal(" | " + handler.kineticRate() + " kU/t"))
                        : com.ic2port.fabric.v116.util.Text119.literal(handler.kineticRate() + " kU/t | " + handler.kinetic() + " kU");
                OriginalGui1201.drawFittedTitle(c, textRenderer, line1, 20, 51, 137, 0x60FF60);
                int statusCode = handler.kineticStatus();
                Text statusText = ((java.util.function.Supplier<net.minecraft.text.Text>) (() -> { switch (statusCode) {
            case 1:
                return com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.wind_no_rotor");
            case 2:
                return com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.wind_no_sky");
            case 3:
                return com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.wind_obstructed");
            case 4:
                return com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.wind_too_weak", handler.windStrength(), handler.requiredWind());
            case 5:
                return com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.water_no_water");
            case 6:
                return com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.water_needs_biome");
            default:
                return com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.kinetic_active");
        } })).get();
                OriginalGui1201.drawFittedTitle(c, textRenderer, statusText, 20, 69, 137, statusCode == 0 ? 0x60FF60 : 0xFF6060);
        }
        break;
    case "steam_kinetic_generator":
        {
            OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.kineticRate() + " kU/t | " + handler.kinetic() + " kU"), 11, 54, 154, 0x60FF60);
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.fluidInMb() + " -> " + handler.fluidOutMb() + " mB"), 11, 71, 154, 0x60FF60);
        }
        break;
    case "steam_generator":
        {
            OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.pressure_val", handler.pressureSetting()), 24, 36, 40, 0x60FF60);
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.boilerTemp() + "\u00B0C"), 69, 28, 75, 0x60FF60);
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.hu_buffer", handler.heat()), 69, 48, 94, 0x60FF60);
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.steam_calcification", handler.boilerCalcificationPct()), 34, 136, 105,
                        handler.boilerCalcificationPct() >= 80 ? 0xFF6060 : 0x60FF60);
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.rate_val", handler.waterRateMb()), 94, 175, 55, 0x60FF60);
        }
        break;
    case "stirling_kinetic_generator":
        OriginalGui1201.drawFittedTitle(c, textRenderer, com.ic2port.fabric.v116.util.Text119.literal(handler.kinetic() + " kU"), 42, 60, 92, 0x404040);
        break;
    case "wind_generator":
        {
            OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.wind_val", handler.windStrength()), 8, 36, 68, 0x404040);
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        com.ic2port.fabric.v116.util.Text119.literal(handler.energy() + " EU"), 102, 36, 66, 0x404040);
                c.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
        }
        break;
    case "manual_kinetic_generator":
    case "steam_engine":
        {
            OriginalGui1201.drawFittedTitle(c, textRenderer, com.ic2port.fabric.v116.util.Text119.literal(handler.kinetic() + " kU"), 44, 30, 120, 0x404040);
                c.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
        }
        break;
    default:
        {
            if (handler.energy() > 0 && !isNonEuGenerator(key)) {
                    int ey = "geothermal_generator".equals(key) || "semifluid_generator".equals(key) ? 16 : 20;
                    OriginalGui1201.drawFittedTitle(c, textRenderer, com.ic2port.fabric.v116.util.Text119.literal(handler.energy() + " EU"), 102, ey, 66, 0x404040);
                }
                c.drawText(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("container.inventory"), 8, 72, 0x404040, false);
        }
        break;
}
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        Draw119 context = Draw119.of(matrices);
        renderBackground(context.getMatrices());
        super.render(context.getMatrices(), mouseX, mouseY, delta);
        String key = generatorKey();
        boolean rotorKinetic = isRotorKinetic(key);
        int fluidCapMb = "stirling_kinetic_generator".equals(key) ? 2000 : 8000;
        if (!playerInventory.getCursorStack().isEmpty()) {
            return;
        }
        if ("generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 100, y + 39, 24, 9)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if ("generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 57, y + 36, 16, 16)) {
            int pct = handler.totalBurnTicks() == 0 ? 0 : Math.min(100, handler.burnTicks() * 100 / Math.max(1, handler.totalBurnTicks()));
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.burn_time", pct), mouseX, mouseY);
        } else if (("geothermal_generator".equals(key) || "semifluid_generator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, x + (key.equals("geothermal_generator") ? 56 : 70), y + (key.equals("geothermal_generator") ? 16 : 20), 20, 55)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), handler.fluidInMb(), 8000), mouseX, mouseY);
        } else if (("geothermal_generator".equals(key) || "semifluid_generator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, x + (key.equals("geothermal_generator") ? 110 : 112), y + (key.equals("geothermal_generator") ? 30 : 29), 24, 9)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if (("electric_heat_generator".equals(key) || "electric_kinetic_generator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, x + 8, y + 43, 16, 16)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if ("fluid_heat_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 70, y + 20, 20, 55)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), handler.fluidInMb(), 8000), mouseX, mouseY);
        } else if ("solid_heat_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 81, y + 29, 14, 14)) {
            int pct = handler.totalBurnTicks() == 0 ? 0 : Math.min(100, handler.burnTicks() * 100 / Math.max(1, handler.totalBurnTicks()));
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.burn_time", pct), mouseX, mouseY);
        } else if ("solar_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 81, y + 45, 14, 14)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable(
                    handler.isLit() ? "tooltip.ic2port.solar_active" : "tooltip.ic2port.solar_inactive"), mouseX, mouseY);
        } else if ("wind_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 82, y + 45, 14, 14)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.wind_val", handler.windStrength()), mouseX, mouseY);
        } else if ("wind_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 102, y + 34, 66, 12)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if ("water_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 82, y + 36, 14, 16)) {
            int waterMb = Math.min(2000, Math.max(handler.fluidInMb(), handler.burnTicks() * 2));
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(Fluids.WATER, waterMb, 2000), mouseX, mouseY);
        } else if ("steam_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 13, y + 70, 7, 76)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.literal(handler.boilerTemp() + "\u00B0C / 500\u00B0C"), mouseX, mouseY);
        } else if ("steam_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 155, y + 61, 7, 58)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("screen.ic2port.steam_calcification", handler.boilerCalcificationPct()), mouseX, mouseY);
        } else if ("steam_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 10, y + 155, 75, 47)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), handler.fluidInMb(), 8000), mouseX, mouseY);
        } else if ("steam_repressurizer".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 15, y + 19, 38, 47)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), handler.fluidInMb(), 8000), mouseX, mouseY);
        } else if ("steam_repressurizer".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 123, y + 19, 38, 47)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(resolveOutputFluid(key), handler.fluidOutMb(), 8000), mouseX, mouseY);
        } else if ("stirling_kinetic_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 19, y + 48, 12, 42)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), handler.fluidInMb(), fluidCapMb), mouseX, mouseY);
        } else if ("stirling_kinetic_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 145, y + 48, 12, 42)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(resolveOutputFluid(key), handler.fluidOutMb(), fluidCapMb), mouseX, mouseY);
        } else if ("steam_engine".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 16, y + 16, 20, 55)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(resolveInputFluid(key), handler.fluidInMb(), 8000), mouseX, mouseY);
        } else if (("stirling_generator".equals(key) || "kinetic_generator".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, x + 59, y + 33, 58, 14)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if ("rt_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 115, y + 39, 24, 9)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if ("creative_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 110, y + 39, 24, 9)) {
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if (focusedSlot != null && com.ic2port.fabric.v116.util.Misc116.slotEnabled(focusedSlot) && !focusedSlot.hasStack() && focusedSlot.id >= 0 && focusedSlot.id < 3) {
            String slotKey = ((java.util.function.Supplier<String>) (() -> { switch (focusedSlot.id) {
            case 0:
                return (rotorKinetic || "steam_kinetic_generator".equals(key)) ? "tooltip.ic2port.gen_slot_rotor"
                        : (usesComponentSlot(key) ? "tooltip.ic2port.gen_slot_component"
                        : "tooltip.ic2port.gen_slot_fuel");
            case 1:
                return "tooltip.ic2port.gen_slot_container";
            default:
                return isEuConsumerKey(key) ? "tooltip.ic2port.gen_slot_discharge"
                        : "tooltip.ic2port.gen_slot_charge";
        } })).get();
            context.drawTooltip(textRenderer, com.ic2port.fabric.v116.util.Text119.translatable(slotKey), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context.getMatrices(), mouseX, mouseY);
        }
    }
}
