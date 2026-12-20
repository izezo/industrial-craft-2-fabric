package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v1201.network.Ic2ClientPackets1201;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Client GUI for IC2 EU, hU, kU, Solar, Geothermal, and Steam generators with IC2 sprites & tooltips. */
public final class GeneratorStatusScreen1201 extends HandledScreen<GeneratorScreenHandler1201> {
    private static final Identifier SOLAR_SUN = OriginalGui1201.texture("overlay/solar_sun.png");

    public GeneratorStatusScreen1201(GeneratorScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    private String generatorKey() {
        if (title.getContent() instanceof TranslatableTextContent tr && tr.getKey().startsWith("block.ic2port.")) {
            return tr.getKey().substring("block.ic2port.".length());
        }
        return "";
    }

    @Override
    protected void init() {
        super.init();
        if ("steam_generator".equals(generatorKey())) {
            int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.steam_btn_p_down"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, GeneratorBlockEntity1201.ACTION_PRESSURE_DOWN, hasShiftDown() ? 5 : 1))
                    .tooltip(Tooltip.of(Text.translatable("tooltip.ic2port.steam_pressure_down")))
                    .dimensions(x + 30, y + 40, 18, 11).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.steam_btn_p_up"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, GeneratorBlockEntity1201.ACTION_PRESSURE_UP, hasShiftDown() ? 5 : 1))
                    .tooltip(Tooltip.of(Text.translatable("tooltip.ic2port.steam_pressure_up")))
                    .dimensions(x + 50, y + 40, 18, 11).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.steam_btn_r_down"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, GeneratorBlockEntity1201.ACTION_RATE_DOWN, hasShiftDown() ? 10 : 1))
                    .tooltip(Tooltip.of(Text.translatable("tooltip.ic2port.steam_rate_down")))
                    .dimensions(x + 30, y + 53, 18, 11).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.steam_btn_r_up"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, GeneratorBlockEntity1201.ACTION_RATE_UP, hasShiftDown() ? 10 : 1))
                    .tooltip(Tooltip.of(Text.translatable("tooltip.ic2port.steam_rate_up")))
                    .dimensions(x + 50, y + 53, 18, 11).build());
        }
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

    private static boolean hasContainerArrow(String key) {
        return switch (key) {
            case "generator", "geothermal_generator", "semifluid_generator", "solid_heat_generator",
                    "fluid_heat_generator", "steam_generator", "steam_kinetic_generator",
                    "steam_engine", "steam_repressurizer", "stirling_kinetic_generator",
                    "water_generator" -> true;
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

    private boolean hasFlameGauge(String key) {
        return key.equals("generator") || key.equals("geothermal_generator")
                || key.equals("semifluid_generator")
                || key.equals("solid_heat_generator") || key.equals("fluid_heat_generator");
    }

    private boolean hasFluidInput(String key) {
        return handler.fluidInMb() > 0 || key.equals("geothermal_generator")
                || key.equals("semifluid_generator") || key.equals("fluid_heat_generator")
                || key.equals("steam_generator") || key.equals("steam_kinetic_generator")
                || key.equals("steam_engine") || key.equals("steam_repressurizer")
                || key.equals("stirling_kinetic_generator");
    }

    private boolean hasFluidOutput(String key) {
        return handler.fluidOutMb() > 0 || key.equals("steam_generator")
                || key.equals("steam_kinetic_generator") || key.equals("steam_repressurizer")
                || key.equals("stirling_kinetic_generator");
    }

    private Fluid resolveInputFluid(String key) {
        int rawId = handler.inputFluidRawId();
        if (rawId > 0) {
            Fluid f = Registries.FLUID.get(rawId);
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
        int rawId = handler.outputFluidRawId();
        if (rawId > 0) {
            Fluid f = Registries.FLUID.get(rawId);
            if (f != Fluids.EMPTY) return f;
        }
        if ("steam_kinetic_generator".equals(key)) return fluidOrDefault("distilled_water", Fluids.WATER);
        if ("steam_repressurizer".equals(key)) return fluidOrDefault("superheated_steam", Fluids.WATER);
        if ("stirling_kinetic_generator".equals(key)) return fluidOrDefault("hot_coolant", Fluids.LAVA);
        return fluidOrDefault("steam", Fluids.WATER);
    }

    private static Fluid fluidOrDefault(String name, Fluid fallback) {
        Identifier id = new Identifier("ic2port", name);
        return Registries.FLUID.containsId(id) ? Registries.FLUID.get(id) : fallback;
    }

    @Override
    protected void drawBackground(DrawContext c, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        String key = generatorKey();
        OriginalGui1201.drawDefault(c, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(c, x, y, handler);
        boolean nonEu = isNonEuGenerator(key);
        if ((handler.slotMask() & 3) == 3 && hasContainerArrow(key)) {
            // Subtle arrow from FUEL_SLOT (x+80) to CONTAINER_SLOT (x+112) showing empty container/byproduct output.
            c.fill(x + 100, y + 51, x + 108, y + 53, 0xFF7A7A7A);
            c.fill(x + 105, y + 49, x + 106, y + 55, 0xFF7A7A7A);
            c.fill(x + 106, y + 50, x + 107, y + 54, 0xFF7A7A7A);
            c.fill(x + 107, y + 51, x + 109, y + 53, 0xFF7A7A7A);
        }

        if (hasFlameGauge(key)) {
            double burnRatio = handler.totalBurnTicks() == 0 ? 0.0
                    : Math.min(1.0, (double) handler.burnTicks() / (double) handler.totalBurnTicks());
            GuiWidgets1201.drawHeatFlame(c, x + 56, y + 44, burnRatio);
        } else if ("solar_generator".equals(key)) {
            boolean sunLit = handler.isLit();
            c.drawTexture(SOLAR_SUN, x + 81, y + 45, 0, sunLit ? 14.0f : 0.0f, 0.0f, 14, 14, 28, 14);
        }
        if (!nonEu) {
            GuiWidgets1201.drawEnergyBolt(c, x + 134, y + 44,
                    Math.min(1.0, Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity())));
        }

        int fluidCapMb = "stirling_kinetic_generator".equals(key) ? 2000 : 8000;
        if (hasFluidInput(key)) {
            GuiWidgets1201.drawFluidBar(c, x + 14, y + 18, 12, 48, resolveInputFluid(key),
                    Math.min(1.0, (double) handler.fluidInMb() / (double) fluidCapMb));
        }
        if (hasFluidOutput(key)) {
            GuiWidgets1201.drawFluidBar(c, x + 152, y + 18, 12, 48, resolveOutputFluid(key),
                    Math.min(1.0, (double) handler.fluidOutMb() / (double) fluidCapMb));
        }
    }

    @Override
    protected void drawForeground(DrawContext c, int mx, int my) {
        String key = generatorKey();
        OriginalGui1201.drawFittedTitle(c, textRenderer, title, 8, 6, 160, 0x404040);
        boolean rotorKinetic = isRotorKinetic(key);
        boolean nonEu = isNonEuGenerator(key);
        if (handler.energy() > 0 && !nonEu) {
            OriginalGui1201.drawFittedTitle(c, textRenderer, Text.literal(handler.energy() + " EU"), 102, 22, 66, 0x404040);
        }
        if (rotorKinetic) {
            if ("wind_kinetic_generator".equals(key)) {
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        Text.translatable("screen.ic2port.wind_val", handler.windStrength()), 8, 20, 68, 0x404040);
            }
            Text rateText = Text.literal(handler.kineticRate() + " kU/t");
            OriginalGui1201.drawFittedTitle(c, textRenderer, rateText, 8, 32, 68, 0x404040);

            int statusCode = handler.kineticStatus();
            Text statusText = switch (statusCode) {
                case 1 -> Text.translatable("screen.ic2port.wind_no_rotor");
                case 2 -> Text.translatable("screen.ic2port.wind_no_sky");
                case 3 -> Text.translatable("screen.ic2port.wind_obstructed");
                case 4 -> Text.translatable("screen.ic2port.wind_too_weak", handler.windStrength(), handler.requiredWind());
                case 5 -> Text.translatable("screen.ic2port.water_no_water");
                default -> (handler.isLit() || handler.kineticRate() > 0 || handler.kinetic() > 0)
                        ? Text.translatable("screen.ic2port.kinetic_active")
                        : null;
            };
            if (statusText != null) {
                int color = statusCode == 0 ? 0x1F6B1F : 0xA02020;
                OriginalGui1201.drawFittedTitle(c, textRenderer, statusText, 8, 46, 68, color);
            }
            if (handler.kinetic() > 0) {
                OriginalGui1201.drawFittedTitle(c, textRenderer, Text.literal(handler.kinetic() + " kU"), 102, 22, 66, 0x404040);
            }
        } else if ("steam_generator".equals(key)) {
            OriginalGui1201.drawFittedTitle(c, textRenderer, Text.literal(handler.boilerTemp() + "\u00B0C"), 30, 18, 47, 0x404040);
            if (handler.heat() > 0) {
                OriginalGui1201.drawFittedTitle(c, textRenderer, Text.translatable("screen.ic2port.hu_rate", handler.heat()), 30, 28, 47, 0x404040);
            }
            if (handler.boilerCalcificationPct() > 0) {
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        Text.translatable("screen.ic2port.steam_calcification", handler.boilerCalcificationPct()),
                        74, 46, 72, handler.boilerCalcificationPct() >= 80 ? 0xA02020 : 0x404040);
            }
            OriginalGui1201.drawFittedTitle(c, textRenderer, Text.translatable("screen.ic2port.pressure_val", handler.pressureSetting()),
                    100, 18, 49, 0x404040);
            OriginalGui1201.drawFittedTitle(c, textRenderer, Text.translatable("screen.ic2port.rate_val", handler.waterRateMb()),
                    100, 28, 49, 0x404040);
        } else {
            if ("wind_generator".equals(key)) {
                OriginalGui1201.drawFittedTitle(c, textRenderer,
                        Text.translatable("screen.ic2port.wind_val", handler.windStrength()), 8, 22, 68, 0x404040);
            }
            StringBuilder leftStatus = new StringBuilder();
            if (handler.heat() > 0) leftStatus.append(handler.heat()).append(" hU ");
            if (handler.kinetic() > 0) leftStatus.append(handler.kinetic()).append(" kU ");
            String leftLine = leftStatus.toString().trim();
            if (!leftLine.isEmpty()) {
                OriginalGui1201.drawFittedTitle(c, textRenderer, Text.literal(leftLine), 30, 22, 47, 0x404040);
            }
            if (handler.boilerTemp() > 25) {
                int ty = leftLine.isEmpty() ? 22 : 32;
                OriginalGui1201.drawFittedTitle(c, textRenderer, Text.literal(handler.boilerTemp() + "\u00B0C"), 30, ty, 47, 0x404040);
            }
        }
        c.drawText(textRenderer, playerInventoryTitle, 8, backgroundHeight - 94, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        String key = generatorKey();
        boolean rotorKinetic = isRotorKinetic(key);
        boolean nonEu = isNonEuGenerator(key);
        int fluidCapMb = "stirling_kinetic_generator".equals(key) ? 2000 : 8000;
        if (!nonEu && GuiWidgets1201.inRect(mouseX, mouseY, x + 134, y + 44, 16, 16)) {
            context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if (hasFluidInput(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 14, y + 18, 12, 48)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(
                    resolveInputFluid(key), handler.fluidInMb(), fluidCapMb), mouseX, mouseY);
        } else if (hasFluidOutput(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 152, y + 18, 12, 48)) {
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(
                    resolveOutputFluid(key), handler.fluidOutMb(), fluidCapMb), mouseX, mouseY);
        } else if (hasFlameGauge(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 56, y + 44, 16, 16)) {
            int pct = handler.totalBurnTicks() == 0 ? 0
                    : Math.min(100, handler.burnTicks() * 100 / Math.max(1, handler.totalBurnTicks()));
            context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.burn_time", pct), mouseX, mouseY);
        } else if ("solar_generator".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 81, y + 45, 14, 14)) {
            context.drawTooltip(textRenderer, Text.translatable(
                    handler.isLit() ? "tooltip.ic2port.solar_active" : "tooltip.ic2port.solar_inactive"),
                    mouseX, mouseY);
        } else if (focusedSlot != null && focusedSlot.isEnabled() && !focusedSlot.hasStack() && focusedSlot.id >= 0 && focusedSlot.id < 3) {
            String slotKey = switch (focusedSlot.id) {
                case 0 -> (rotorKinetic || "steam_kinetic_generator".equals(key)) ? "tooltip.ic2port.gen_slot_rotor"
                        : (usesComponentSlot(key) ? "tooltip.ic2port.gen_slot_component"
                        : "tooltip.ic2port.gen_slot_fuel");
                case 1 -> "tooltip.ic2port.gen_slot_container";
                default -> isEuConsumerKey(key) ? "tooltip.ic2port.gen_slot_discharge"
                        : "tooltip.ic2port.gen_slot_charge";
            };
            context.drawTooltip(textRenderer, Text.translatable(slotKey), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
