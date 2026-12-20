package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.network.Ic2ClientPackets1201;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Processing machine GUI with authentic IC2 bolt, flame, gear/arrow sprites, fluid bars, and tooltips. */
public final class OreProcessorScreen1201<T extends OreProcessorScreenHandler1201> extends HandledScreen<T> {
    private static final Identifier SOLAR_SUN = OriginalGui1201.texture("overlay/solar_sun.png");
    private ButtonWidget modeBtn;

    public OreProcessorScreen1201(T handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    public String machineKey() {
        if (title.getContent() instanceof TranslatableTextContent tr && tr.getKey().startsWith("block.ic2port.")) {
            return tr.getKey().substring("block.ic2port.".length());
        }
        return "";
    }

    private Text currentModeLabel(String id) {
        if (id.equals("metal_former")) {
            String[] keys = {"screen.ic2port.former.roll", "screen.ic2port.former.extrude", "screen.ic2port.former.cut"};
            return Text.translatable(keys[Math.abs(handler.machineMode()) % keys.length]);
        }
        if (id.equals("canner") || id.equals("fluid_bottler")) {
            String[] keys = {"screen.ic2port.canner.fill", "screen.ic2port.canner.drain",
                    "screen.ic2port.canner.bottle", "screen.ic2port.canner.enrich"};
            return Text.translatable(keys[Math.abs(handler.machineMode()) % keys.length]);
        }
        return Text.translatable("screen.ic2port.mode_button");
    }

    @Override protected void init() {
        super.init();
        String id = machineKey();
        if (id.equals("metal_former") || id.equals("canner") || id.equals("fluid_bottler")) {
            int x = (width - backgroundWidth) / 2;
            int y = (height - backgroundHeight) / 2;
            modeBtn = addDrawableChild(ButtonWidget.builder(currentModeLabel(id), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, 1, -1))
                    .dimensions(x + 74, y + 54, 60, 14).build());
        }
    }

    @Override protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        String key = machineKey();
        OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
        OriginalGui1201.drawSlotFrames(context, x, y, handler);

        int duration = Math.max(1, handler.duration());
        double progressRatio = (double) Math.max(0, handler.progress()) / (double) duration;
        GuiWidgets1201.drawProgressArrow(context, x + 80, y + 35, progressRatio, key);

        double energyRatio = Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity());
        if (!isNonEuKey(key)) {
            GuiWidgets1201.drawEnergyBolt(context, x + 56, y + 36, energyRatio);
        } else if ("solar_distiller".equals(key)) {
            boolean sunLit = handler.progress() > 0;
            context.drawTexture(SOLAR_SUN, x + 57, y + 37, 0, sunLit ? 14.0f : 0.0f, 0.0f, 14, 14, 28, 14);
        }

        int maxHeat = Math.max(1, handler.maxHeat());
        if (hasHeatBar(key)) {
            GuiWidgets1201.drawHeatFlame(context, x + heatGaugeX(key), y + 36, Math.max(0.0, (double) handler.heat() / (double) maxHeat));
        }
        if (handler.inputFluidMb() > 0 || "ore_washer".equals(key) || "fermenter".equals(key)
                || "electrolyzer".equals(key) || "condenser".equals(key) || "canner".equals(key)
                || "fluid_bottler".equals(key) || "liquid_heat_exchanger".equals(key)
                || "solar_distiller".equals(key) || "blast_furnace".equals(key)
                || "uu_assembly_bench".equals(key)) {
            int maxMb = handler.outputCount() == 3 ? 8000 : 4000;
            Fluid inFluid = resolveInputFluid(key, handler.inputFluidRawId());
            GuiWidgets1201.drawFluidBar(context, x + 10, y + 17, 12, 50, inFluid,
                    (double) Math.max(0, handler.inputFluidMb()) / (double) maxMb);
        }
        if ("electrolyzer".equals(key)) {
            Fluid outFluid = resolveOutputFluid(key, handler.outputFluidRawId());
            GuiWidgets1201.drawFluidBar(context, x + 135, y + 17, 7, 50, outFluid,
                    (double) Math.max(0, handler.outputFluidMb()) / 4000.0);
            Fluid byFluid = resolveByproductFluid(handler.byproductFluidRawId());
            GuiWidgets1201.drawFluidBar(context, x + 143, y + 17, 7, 50, byFluid,
                    (double) Math.max(0, handler.byproductFluidMb()) / 4000.0);
        } else if (handler.outputFluidMb() > 0 || "coke_kiln".equals(key) || "fermenter".equals(key)
                || "solar_distiller".equals(key) || "liquid_heat_exchanger".equals(key)
                || "condenser".equals(key) || "canner".equals(key)
                || "fluid_bottler".equals(key)) {
            Fluid outFluid = resolveOutputFluid(key, handler.outputFluidRawId());
            GuiWidgets1201.drawFluidBar(context, x + outputTankX(key), y + 17, outputTankW(key), 50, outFluid,
                    (double) Math.max(0, handler.outputFluidMb()) / 4000.0);
        }
    }

    private static boolean isNonEuKey(String key) {
        return "blast_furnace".equals(key) || "fermenter".equals(key) || "coke_kiln".equals(key)
                || "crucible".equals(key) || "burning_box".equals(key)
                || "liquid_heat_exchanger".equals(key) || "solar_distiller".equals(key);
    }

    private static int heatGaugeX(String key) {
        return isNonEuKey(key) ? 56 : 34;
    }

    private static int outputTankX(String key) {
        return isNonEuKey(key) ? 142 : 136;
    }

    private static int outputTankW(String key) {
        return isNonEuKey(key) ? 14 : 10;
    }

    private boolean hasHeatBar(String key) {
        return handler.heat() > 0 || "induction_furnace".equals(key) || "blast_furnace".equals(key)
                || "thermal_centrifuge".equals(key) || "coke_kiln".equals(key) || "crucible".equals(key)
                || "burning_box".equals(key) || "fermenter".equals(key) || "liquid_heat_exchanger".equals(key);
    }

    private static Fluid resolveInputFluid(String key, int rawId) {
        if (rawId > 0) {
            Fluid f = Registries.FLUID.get(rawId);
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

    private static Fluid resolveByproductFluid(int rawId) {
        if (rawId > 0) {
            Fluid f = Registries.FLUID.get(rawId);
            if (f != Fluids.EMPTY) return f;
        }
        return fluidOrWater("oxygen");
    }

    private static Fluid resolveOutputFluid(String key, int rawId) {
        if (rawId > 0) {
            Fluid f = Registries.FLUID.get(rawId);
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
        return Registries.FLUID.containsId(id) ? Registries.FLUID.get(id) : Fluids.WATER;
    }

    @Override protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 142, 0x404040);
        String id = machineKey();
        if (hasHeatBar(id)) {
            int heatPct = Math.min(100, Math.max(0, handler.heat() * 100 / Math.max(1, handler.maxHeat())));
            int hx = isNonEuKey(id) ? 52 : 30;
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.literal(heatPct + "%"), hx, 56, 24, heatPct >= 50 ? 0xA03010 : 0x404040);
        }
        context.drawText(textRenderer, playerInventoryTitle, 8, backgroundHeight - 94, 0x404040, false);
    }

    private static boolean hasRecipeViewerOverlay() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("jei") || loader.isModLoaded("roughlyenoughitems") || loader.isModLoaded("emi");
    }

    private static boolean hasRecipeClickArea(String key) {
        return switch (key) {
            case "macerator", "compressor", "extractor", "metal_former", "block_cutter",
                    "electric_furnace", "induction_furnace", "ore_washer", "thermal_centrifuge",
                    "blast_furnace", "canner", "solid_canner", "fluid_bottler", "fermenter",
                    "electrolyzer", "condenser", "solar_distiller", "coke_kiln", "recycler" -> true;
            default -> false;
        };
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        if (modeBtn != null) {
            modeBtn.setMessage(currentModeLabel(machineKey()));
        }
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        String key = machineKey();
        if (!isNonEuKey(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 56, y + 36, 16, 16)) {
            context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if (!(hasRecipeViewerOverlay() && hasRecipeClickArea(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, x + 80, y + 35, 24, 17)) {
            int pct = handler.duration() <= 0 ? 0 : Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.progress", pct), mouseX, mouseY);
        } else if (hasHeatBar(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + heatGaugeX(key), y + 36, 16, 16)) {
            context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.heat", handler.heat(), Math.max(1, handler.maxHeat())), mouseX, mouseY);
        } else if ((handler.inputFluidMb() > 0 || "ore_washer".equals(key) || "fermenter".equals(key)
                || "liquid_heat_exchanger".equals(key) || "solar_distiller".equals(key)
                || "condenser".equals(key) || "electrolyzer".equals(key)
                || "canner".equals(key) || "fluid_bottler".equals(key)
                || "blast_furnace".equals(key) || "uu_assembly_bench".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, x + 10, y + 17, 12, 50)) {
            int maxMb = handler.outputCount() == 3 ? 8000 : 4000;
            Fluid inFluid = resolveInputFluid(key, handler.inputFluidRawId());
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(inFluid, handler.inputFluidMb(), maxMb), mouseX, mouseY);
        } else if ("electrolyzer".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 135, y + 17, 7, 50)) {
            Fluid outFluid = resolveOutputFluid(key, handler.outputFluidRawId());
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(outFluid, handler.outputFluidMb(), 4000), mouseX, mouseY);
        } else if ("electrolyzer".equals(key) && GuiWidgets1201.inRect(mouseX, mouseY, x + 143, y + 17, 7, 50)) {
            Fluid byFluid = resolveByproductFluid(handler.byproductFluidRawId());
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(byFluid, handler.byproductFluidMb(), 4000), mouseX, mouseY);
        } else if (!"electrolyzer".equals(key) && (handler.outputFluidMb() > 0 || "coke_kiln".equals(key) || "fermenter".equals(key)
                || "solar_distiller".equals(key) || "liquid_heat_exchanger".equals(key)
                || "condenser".equals(key) || "canner".equals(key) || "fluid_bottler".equals(key))
                && GuiWidgets1201.inRect(mouseX, mouseY, x + outputTankX(key), y + 17, outputTankW(key), 50)) {
            Fluid outFluid = resolveOutputFluid(key, handler.outputFluidRawId());
            context.drawTooltip(textRenderer, GuiWidgets1201.fluidAmountTooltip(outFluid, handler.outputFluidMb(), 4000), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
