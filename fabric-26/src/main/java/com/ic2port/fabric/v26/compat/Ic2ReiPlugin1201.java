package com.ic2port.fabric.v26.compat;

import com.ic2port.core.machine.MultiOutputRecipeBooks;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.recipe.MultiOutputRecipe;
import com.ic2port.core.recipe.MultiOutputRecipeBook;
import com.ic2port.core.recipe.RecipeBook;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.fabric.v26.CreativeTabFilter1201;
import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.recipe.ModernVanillaCompat26;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v26.screen.GuiWidgets1201;
import com.ic2port.fabric.v26.screen.LatheScreen1201;
import com.ic2port.fabric.v26.screen.MatterScreen1201;
import com.ic2port.fabric.v26.screen.OreProcessorScreen1201;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.entry.filtering.base.BasicFilteringRule;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.ClickArea;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Optional REI Client Plugin exposing all IC2 machine TSV recipe books, fluid/heat chains,
 * lathe profiles, recycling, UU-Matter replication, and screen click areas.
 */
public final class Ic2ReiPlugin1201 implements REIClientPlugin {
    private static final CategoryIdentifier<?> VANILLA_SMELTING =
            CategoryIdentifier.of("minecraft", "plugins/smelting");

    private static final String[] BOOK_SINGLE_MACHINES = {
            "macerator", "compressor", "extractor", "metal_former_rolling",
            "metal_former_extruding", "metal_former_cutting", "electric_furnace"
    };
    private static final String[] SPECIAL_CATEGORIES = {
            "block_cutter", "canner", "fermenter", "electrolyzer", "condenser",
            "solar_distiller", "coke_kiln", "lathe", "replicator", "mass_fabricator", "recycler",
            "foam_hardening", "liquid_heat_exchanger", "steam_repressurizer"
    };
    private static final String[] MULTI_MACHINES = {
            "ore_washer", "thermal_centrifuge", "blast_furnace"
    };

    private static CategoryIdentifier<Ic2MachineDisplay> cat(String path) {
        return CategoryIdentifier.of(Ic2PortFabric1201.MOD_ID, path);
    }

    @Override
    public void registerBasicEntryFiltering(BasicFilteringRule<?> rule) {
        rule.hide(() -> {
            List<me.shedaniel.rei.api.common.entry.EntryStack<?>> hidden = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                Identifier id = BuiltInRegistries.ITEM.getKey(item);
                if (Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                        && CreativeTabFilter1201.isHiddenItem(id.getPath())) {
                    hidden.add(EntryStacks.of(item));
                }
            }
            return hidden;
        });
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (String id : BOOK_SINGLE_MACHINES) {
            registerMachineCategory(registry, id);
        }
        for (String id : MULTI_MACHINES) {
            registerMachineCategory(registry, id);
        }
        for (String id : SPECIAL_CATEGORIES) {
            registerMachineCategory(registry, id);
        }

        addWorkstation(registry, "induction_furnace", cat("electric_furnace"));
        addWorkstation(registry, "solid_canner", cat("canner"));
        addWorkstation(registry, "fluid_bottler", cat("canner"));
        addWorkstation(registry, "uu_assembly_bench", cat("replicator"));
        addWorkstation(registry, "coke_kiln_hatch", cat("coke_kiln"));

        addWorkstation(registry, "iron_furnace", VANILLA_SMELTING);
        addWorkstation(registry, "electric_furnace", VANILLA_SMELTING);
        addWorkstation(registry, "induction_furnace", VANILLA_SMELTING);
    }

    private static void addWorkstation(CategoryRegistry registry, String blockId, CategoryIdentifier<?>... categories) {
        Item item = findItem(Ic2PortFabric1201.MOD_ID + ":" + blockId);
        if (item != Items.AIR) {
            for (CategoryIdentifier<?> catId : categories) {
                registry.addWorkstations(catId, EntryStacks.of(item));
            }
        }
    }

    private static void registerMachineCategory(CategoryRegistry registry, String machineId) {
        CategoryIdentifier<Ic2MachineDisplay> catId = cat(machineId);
        String blockId = machineId.startsWith("metal_former_")
                ? "metal_former"
                : ("foam_hardening".equals(machineId) ? "foam_sprayer" : machineId);
        String titleKey = machineId.startsWith("metal_former_") || "foam_hardening".equals(machineId)
                ? "jei.ic2port." + machineId : "block.ic2port." + machineId;
        Item icon = findItem(Ic2PortFabric1201.MOD_ID + ":" + blockId);
        registry.add(new Ic2MachineCategory(catId, titleKey, icon));
        if (icon != Items.AIR) {
            registry.addWorkstations(catId, EntryStacks.of(icon));
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (String machineId : BOOK_SINGLE_MACHINES) {
            CategoryIdentifier<Ic2MachineDisplay> catId = cat(machineId);
            RecipeBook book = ModernVanillaCompat26.book(machineId);
            if (book == null) continue;
            for (MachineRecipe recipe : book.all()) {
                if (isHiddenRecipeItem(recipe.input()) || isHiddenRecipeItem(recipe.output())) continue;
                EntryIngredient in = inputIngredient(recipe.input(), recipe.inputCount());
                Item out = findItem(recipe.output());
                if (in.isEmpty() || out == Items.AIR) continue;
                registry.add(new Ic2MachineDisplay(catId,
                        List.of(in),
                        List.of(EntryIngredients.of(new ItemStack(out, recipe.outputCount()))),
                        Component.translatable("jei.ic2port.info_eu_ticks", recipe.energyCost(), recipe.duration())));
            }
        }

        registerBlockCutterDisplays(registry);
        registerMultiOutputDisplays(registry);
        registerCannerDisplays(registry);
        registerFluidChainDisplays(registry);
        registerLatheDisplays(registry);
        registerReplicatorDisplays(registry);
        registerMassFabricatorDisplays(registry);
        registerRecyclerDisplays(registry);
        registerFoamHardeningDisplays(registry);
    }

    private static void registerBlockCutterDisplays(DisplayRegistry registry) {
        CategoryIdentifier<Ic2MachineDisplay> catId = cat("block_cutter");
        RecipeBook book = ModernVanillaCompat26.book("block_cutter");
        if (book == null) return;
        for (MachineRecipe recipe : book.all()) {
            if (isHiddenRecipeItem(recipe.input()) || isHiddenRecipeItem(recipe.output())) continue;
            EntryIngredient in = inputIngredient(recipe.input(), recipe.inputCount());
            Item out = findItem(recipe.output());
            if (in.isEmpty() || out == Items.AIR) continue;
            int reqHardness = recipe.hardness() > 0 ? recipe.hardness() : 2;
            EntryIngredient blades = validBladesIngredient(reqHardness);
            List<EntryIngredient> inputs = blades.isEmpty() ? List.of(in) : List.of(in, blades);
            registry.add(new Ic2MachineDisplay(catId, inputs,
                    List.of(EntryIngredients.of(new ItemStack(out, recipe.outputCount()))),
                    Component.translatable("jei.ic2port.info_cutter", recipe.energyCost(), reqHardness)));
        }
    }

    private static void registerMultiOutputDisplays(DisplayRegistry registry) {
        Item airCell = findItem("ic2port:air_cell");
        for (String machineId : MULTI_MACHINES) {
            CategoryIdentifier<Ic2MachineDisplay> catId = cat(machineId);
            MultiOutputRecipeBook book = ModernVanillaCompat26.multiBook(machineId);
            if (book == null) continue;
            for (MultiOutputRecipe recipe : book.all()) {
                if (isHiddenRecipeItem(recipe.input())) continue;
                EntryIngredient in = inputIngredient(recipe.input(), recipe.inputCount());
                if (in.isEmpty()) continue;
                List<EntryIngredient> outputs = new ArrayList<>();
                for (MachineOutput entry : recipe.outputs()) {
                    if (isHiddenRecipeItem(entry.itemId())) continue;
                    Item out = findItem(entry.itemId());
                    if (out != Items.AIR) outputs.add(EntryIngredients.of(new ItemStack(out, entry.count())));
                }
                if (outputs.isEmpty()) continue;
                List<EntryIngredient> inputs = new ArrayList<>();
                inputs.add(in);
                if ("ore_washer".equals(machineId)) {
                    inputs.add(EntryIngredients.of(Fluids.WATER, FluidConstants.BUCKET));
                } else if ("blast_furnace".equals(machineId) && airCell != Items.AIR) {
                    inputs.add(EntryIngredients.of(new ItemStack(airCell)));
                }
                Component info = switch (machineId) {
                    case "blast_furnace" -> Component.translatable("jei.ic2port.info_heat_ticks",
                            6000, recipe.duration());
                    case "thermal_centrifuge" -> Component.translatable("jei.ic2port.info_centrifuge",
                            recipe.energyCost(), recipe.minHeat());
                    default -> Component.translatable("jei.ic2port.info_eu_ticks",
                            recipe.energyCost(), recipe.duration());
                };
                registry.add(new Ic2MachineDisplay(catId, inputs, outputs, info));
            }
        }
    }

    private static void registerCannerDisplays(DisplayRegistry registry) {
        CategoryIdentifier<Ic2MachineDisplay> catId = cat("canner");
        EntryIngredient emptyRods = firstMatchingIngredient(1, "ic2port:fuel_rod");
        EntryIngredient uFuels = firstMatchingIngredient(1, "ic2port:uranium_fuel_ingot");
        EntryIngredient mFuels = firstMatchingIngredient(1, "ic2port:mox_nuclear_fuel", "ic2port:mox_fuel_ingot");

        Item uRod = findItem("ic2port:uranium_fuel_rod");
        if (!emptyRods.isEmpty() && !uFuels.isEmpty() && uRod != Items.AIR) {
            registry.add(new Ic2MachineDisplay(catId, List.of(emptyRods, uFuels),
                    List.of(EntryIngredients.of(new ItemStack(uRod))),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        Item mRod = findItem("ic2port:mox_fuel_rod");
        if (!emptyRods.isEmpty() && !mFuels.isEmpty() && mRod != Items.AIR) {
            registry.add(new Ic2MachineDisplay(catId, List.of(emptyRods, mFuels),
                    List.of(EntryIngredients.of(new ItemStack(mRod))),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        Item tinCan = findItem("ic2port:tin_can");
        Item filledCan = findItem("ic2port:filled_tin_can");
        if (tinCan != Items.AIR && filledCan != Items.AIR) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(tinCan, 4)), EntryIngredients.of(new ItemStack(Items.COOKED_BEEF))),
                    List.of(EntryIngredients.of(new ItemStack(filledCan, 4))),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        Item emptyFuelCan = findItem("ic2port:fuel_can_empty");
        Item fullFuelCan = findItem("ic2port:fuel_can_full");
        if (emptyFuelCan != Items.AIR && fullFuelCan != Items.AIR) {
            EntryIngredient.Builder fuelBuilder = EntryIngredient.builder();
            fuelBuilder.add(EntryStacks.of(Items.COAL));
            fuelBuilder.add(EntryStacks.of(Items.CHARCOAL));
            Item bioCell = findItem("ic2port:biofuel_cell");
            if (bioCell != Items.AIR) fuelBuilder.add(EntryStacks.of(bioCell));
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(emptyFuelCan)), fuelBuilder.build()),
                    List.of(EntryIngredients.of(new ItemStack(fullFuelCan))),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        Fluid coolant = findFluid("ic2port:coolant");
        Item bioChaff = findItem("ic2port:bio_chaff");
        Fluid biomass = findFluid("ic2port:biomass");
        if (bioChaff != Items.AIR && biomass != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(bioChaff)), EntryIngredients.of(Fluids.WATER, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(biomass, FluidConstants.BUCKET)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        EntryIngredient cfPowders = firstMatchingIngredient(1, "ic2port:cf_powder");
        Fluid cfFluid = findFluid("ic2port:construction_foam");
        if (!cfPowders.isEmpty() && cfFluid != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(cfPowders, EntryIngredients.of(Fluids.WATER, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(cfFluid, FluidConstants.BUCKET)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        Fluid distilled = findFluid("ic2port:distilled_water");
        if (distilled != Fluids.EMPTY && coolant != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(Items.LAPIS_LAZULI)), EntryIngredients.of(distilled, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(coolant, FluidConstants.BUCKET)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        if (coolant != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(Items.LAPIS_LAZULI, 8)), EntryIngredients.of(Fluids.WATER, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(coolant, FluidConstants.BUCKET)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        Item emptyCell = findItem("ic2port:empty_cell");
        Item waterCell = findItem("ic2port:water_cell");
        if (emptyCell != Items.AIR && waterCell != Items.AIR) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(emptyCell)), EntryIngredients.of(Fluids.WATER, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(new ItemStack(waterCell))),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        RecipeBook book = ModernVanillaCompat26.book("canner");
        if (book != null) {
            for (MachineRecipe recipe : book.all()) {
                if (isHiddenRecipeItem(recipe.input()) || isHiddenRecipeItem(recipe.output())) continue;
                if ("ic2port:fuel_can_empty".equals(recipe.input()) || "ic2port:tin_can".equals(recipe.input())) continue;
                Item in = findItem(recipe.input());
                Item out = findItem(recipe.output());
                if (in == Items.AIR || out == Items.AIR) continue;
                if (in == emptyCell && out == waterCell) continue;
                registry.add(new Ic2MachineDisplay(catId,
                        List.of(inputIngredient(recipe.input(), recipe.inputCount())),
                        List.of(EntryIngredients.of(new ItemStack(out, recipe.outputCount()))),
                        Component.translatable("jei.ic2port.info_eu_ticks", recipe.energyCost(), recipe.duration())));
            }
        }
    }

    private static void registerFluidChainDisplays(DisplayRegistry registry) {
        Fluid biomass = findFluid("ic2port:biomass");
        Fluid biogas = findFluid("ic2port:biogas");
        Item fertilizer = findItem("ic2port:fertilizer");
        if (biomass != Fluids.EMPTY && biogas != Fluids.EMPTY) {
            List<EntryIngredient> outs = new ArrayList<>();
            outs.add(EntryIngredients.of(biogas, 400L * FluidConstants.BUCKET / 1000L));
            if (fertilizer != Items.AIR) outs.add(EntryIngredients.of(new ItemStack(fertilizer)));
            registry.add(new Ic2MachineDisplay(cat("fermenter"),
                    List.of(EntryIngredients.of(biomass, 20L * FluidConstants.BUCKET / 1000L)),
                    outs,
                    Component.translatable("jei.ic2port.info_heat_ticks", 4000, 200).copy().append(Component.translatable("jei.ic2port.fert_chance"))));
        }
        Fluid distilled = findFluid("ic2port:distilled_water");
        Fluid hydrogen = findFluid("ic2port:hydrogen");
        Fluid oxygen = findFluid("ic2port:oxygen");
        if (distilled != Fluids.EMPTY && hydrogen != Fluids.EMPTY && oxygen != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(cat("electrolyzer"),
                    List.of(EntryIngredients.of(distilled, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(hydrogen, FluidConstants.BUCKET / 2),
                            EntryIngredients.of(oxygen, FluidConstants.BUCKET / 2)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 1600, 100)));
            registry.add(new Ic2MachineDisplay(cat("electrolyzer"),
                    List.of(EntryIngredients.of(Fluids.WATER, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(hydrogen, FluidConstants.BUCKET / 2),
                            EntryIngredients.of(oxygen, FluidConstants.BUCKET / 2)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 1600, 100)));
        }
        Fluid steam = findFluid("ic2port:steam");
        Fluid superheatedSteam = findFluid("ic2port:superheated_steam");
        if (steam != Fluids.EMPTY && distilled != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(cat("condenser"),
                    List.of(EntryIngredients.of(steam, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(distilled, 10L * FluidConstants.BUCKET / 1000L)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 200, 25)));
            if (superheatedSteam != Fluids.EMPTY) {
                registry.add(new Ic2MachineDisplay(cat("condenser"),
                        List.of(EntryIngredients.of(superheatedSteam, FluidConstants.BUCKET)),
                        List.of(EntryIngredients.of(distilled, 10L * FluidConstants.BUCKET / 1000L)),
                        Component.translatable("jei.ic2port.info_eu_ticks", 200, 25)));
            }
        }
        if (distilled != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(cat("solar_distiller"),
                    List.of(EntryIngredients.of(Fluids.WATER, FluidConstants.BUCKET / 1000L)),
                    List.of(EntryIngredients.of(distilled, FluidConstants.BUCKET / 1000L)),
                    Component.translatable("jei.ic2port.info_sunlight", 72)));
        }
        Fluid hotCoolant = findFluid("ic2port:hot_coolant");
        Fluid coolant = findFluid("ic2port:coolant");
        Fluid pahoehoe = findFluid("ic2port:pahoehoe_lava");
        if (steam != Fluids.EMPTY && superheatedSteam != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(cat("steam_repressurizer"),
                    List.of(EntryIngredients.of(steam, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(superheatedSteam, FluidConstants.BUCKET)),
                    Component.literal("1000 hU (1 hU/mB)")));
        }
        if (hotCoolant != Fluids.EMPTY && coolant != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(cat("liquid_heat_exchanger"),
                    List.of(EntryIngredients.of(hotCoolant, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(coolant, FluidConstants.BUCKET)),
                    Component.literal("Output: +10000 hU (10 hU/mB)")));
        }
        if (pahoehoe != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(cat("liquid_heat_exchanger"),
                    List.of(EntryIngredients.of(Fluids.LAVA, FluidConstants.BUCKET)),
                    List.of(EntryIngredients.of(pahoehoe, FluidConstants.BUCKET)),
                    Component.literal("Output: +10000 hU (10 hU/mB)")));
        }
        Item coke = findItem("ic2port:coke");
        Fluid creosote = findFluid("ic2port:creosote");
        if (coke != Items.AIR && creosote != Fluids.EMPTY) {
            registry.add(new Ic2MachineDisplay(cat("coke_kiln"),
                    List.of(EntryIngredients.of(new ItemStack(Items.COAL))),
                    List.of(EntryIngredients.of(new ItemStack(coke)),
                            EntryIngredients.of(creosote, FluidConstants.BUCKET / 2)),
                    Component.translatable("jei.ic2port.info_heat_ticks", 2000, 100)));
            EntryIngredient.Builder logBuilder = EntryIngredient.builder();
            for (Holder<Item> entry : BuiltInRegistries.ITEM.getTagOrEmpty(net.minecraft.tags.ItemTags.LOGS_THAT_BURN)) {
                Item logItem = entry.value();
                if (logItem != Items.AIR && !isHiddenRecipeItem(BuiltInRegistries.ITEM.getKey(logItem).toString())) {
                    logBuilder.add(EntryStacks.of(logItem));
                }
            }
            registry.add(new Ic2MachineDisplay(cat("coke_kiln"),
                    List.of(logBuilder.build()),
                    List.of(EntryIngredients.of(new ItemStack(Items.CHARCOAL)),
                            EntryIngredients.of(creosote, FluidConstants.BUCKET / 4)),
                    Component.translatable("jei.ic2port.info_heat_ticks", 2000, 100)));
        }
    }

    private static void registerLatheDisplays(DisplayRegistry registry) {
        EntryIngredient blanks = firstMatchingIngredient(1, "ic2port:turning_blank", "ic2port:iron_turning_blank");
        if (blanks.isEmpty()) return;
        EntryIngredient tools = firstMatchingIngredient(1, "ic2port:forge_hammer", "ic2port:cutter", "ic2port:lathing_tool", "ic2port:lathe_tool");
        List<EntryIngredient> inputs = tools.isEmpty() ? List.of(blanks) : List.of(blanks, tools);
        CategoryIdentifier<Ic2MachineDisplay> catId = cat("lathe");
        Item ironShaft = findItem("ic2port:iron_shaft");
        if (ironShaft == Items.AIR) ironShaft = findItem("ic2port:lathe_iron_shaft");
        if (ironShaft != Items.AIR) {
            registry.add(new Ic2MachineDisplay(catId, inputs, List.of(EntryIngredients.of(ironShaft)),
                    Component.translatable("jei.ic2port.info_lathe", "5-4-3-4-5", 400)));
        }
        Item bronzeShaft = findItem("ic2port:bronze_shaft");
        if (bronzeShaft == Items.AIR) bronzeShaft = findItem("ic2port:lathe_bronze_shaft");
        EntryIngredient bronzeBlanks = firstMatchingIngredient(1, "ic2port:turning_blank");
        if (bronzeShaft != Items.AIR && !bronzeBlanks.isEmpty()) {
            List<EntryIngredient> bronzeInputs = tools.isEmpty() ? List.of(bronzeBlanks) : List.of(bronzeBlanks, tools);
            registry.add(new Ic2MachineDisplay(catId, bronzeInputs, List.of(EntryIngredients.of(bronzeShaft)),
                    Component.translatable("jei.ic2port.info_lathe", "4-3-2-3-4", 900)));
        }
    }

    private static void registerReplicatorDisplays(DisplayRegistry registry) {
        CategoryIdentifier<Ic2MachineDisplay> repCat = cat("replicator");
        Fluid uuFluid = findFluid("ic2port:uu_matter");
        Item uuCell = findItem("ic2port:uu_matter_cell");
        long dropletsPerMb = FluidConstants.BUCKET / 1000L;
        for (String itemId : ModernVanillaCompat26.allReplicationCosts().keySet()) {
            if (isHiddenRecipeItem(itemId)) continue;
            Item out = findItem(itemId);
            if (out == Items.AIR) continue;
            int mb = ModernVanillaCompat26.getReplicationCost(itemId);
            long eu = ModernVanillaCompat26.getReplicationEnergyCost(itemId);
            EntryIngredient in = uuFluid != Fluids.EMPTY
                    ? EntryIngredients.of(uuFluid, Math.max(1L, mb) * dropletsPerMb)
                    : EntryIngredients.of(new ItemStack(uuCell != Items.AIR ? uuCell : Items.BUCKET));
            String kEu = (eu % 1000L == 0L) ? String.valueOf(eu / 1000L)
                    : String.format(java.util.Locale.ROOT, "%.1f", eu / 1000.0);
            registry.add(new Ic2MachineDisplay(repCat,
                    List.of(in),
                    List.of(EntryIngredients.of(new ItemStack(out))),
                    Component.translatable("jei.ic2port.info_replicator", mb, kEu)));
        }
    }

    private static void registerMassFabricatorDisplays(DisplayRegistry registry) {
        CategoryIdentifier<Ic2MachineDisplay> mfCat = cat("mass_fabricator");
        Fluid uuFluid = findFluid("ic2port:uu_matter");
        Item uuCell = findItem("ic2port:uu_matter_cell");
        if (uuFluid == Fluids.EMPTY && uuCell == Items.AIR) return;
        EntryIngredient out = uuFluid != Fluids.EMPTY
                ? EntryIngredients.of(uuFluid, FluidConstants.BUCKET / 1000L)
                : EntryIngredients.of(new ItemStack(uuCell));
        Item scrap = findItem("ic2port:scrap");
        if (scrap != Items.AIR) {
            registry.add(new Ic2MachineDisplay(mfCat,
                    List.of(EntryIngredients.of(new ItemStack(scrap))), List.of(out),
                    Component.translatable("jei.ic2port.info_amplifier", 5000)));
        }
        Item scrapBox = findItem("ic2port:scrap_box");
        if (scrapBox != Items.AIR) {
            registry.add(new Ic2MachineDisplay(mfCat,
                    List.of(EntryIngredients.of(new ItemStack(scrapBox))), List.of(out),
                    Component.translatable("jei.ic2port.info_amplifier", 45000)));
        }
    }

    private static void registerRecyclerDisplays(DisplayRegistry registry) {
        Item scrap = findItem("ic2port:scrap");
        if (scrap == Items.AIR) return;
        int denom = Math.max(1, Ic2Config1201.get().recyclerChanceDenominator());
        EntryIngredient.Builder sampleInputs = EntryIngredient.builder();
        sampleInputs.add(EntryStacks.of(Items.COBBLESTONE));
        sampleInputs.add(EntryStacks.of(Items.DIRT));
        sampleInputs.add(EntryStacks.of(Items.NETHERRACK));
        sampleInputs.add(EntryStacks.of(Items.GRAVEL));
        sampleInputs.add(EntryStacks.of(Items.SAND));
        registry.add(new Ic2MachineDisplay(cat("recycler"),
                List.of(sampleInputs.build()),
                List.of(EntryIngredients.of(new ItemStack(scrap))),
                Component.translatable("jei.ic2port.info_recycler", 45, denom)));
    }

    private static void registerFoamHardeningDisplays(DisplayRegistry registry) {
        Item sprayer = findItem("ic2port:foam_sprayer");
        Item ironScaffold = findItem("ic2port:scaffold_iron");
        Item woodScaffold = findItem("ic2port:scaffold_wood");
        Item reinforcedStone = findItem("ic2port:reinforced_stone");
        Item foamWall = findItem("ic2port:construction_foam_wall");
        if (sprayer == Items.AIR) return;
        CategoryIdentifier<Ic2MachineDisplay> catId = cat("foam_hardening");
        if (ironScaffold != Items.AIR && reinforcedStone != Items.AIR) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(sprayer)),
                            EntryIngredients.of(new ItemStack(ironScaffold))),
                    List.of(EntryIngredients.of(new ItemStack(reinforcedStone))),
                    Component.translatable("jei.ic2port.info_foam_harden")));
        }
        if (woodScaffold != Items.AIR && foamWall != Items.AIR) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(sprayer)),
                            EntryIngredients.of(new ItemStack(woodScaffold))),
                    List.of(EntryIngredients.of(new ItemStack(foamWall))),
                    Component.translatable("jei.ic2port.info_foam_harden")));
        }
        if (foamWall != Items.AIR) {
            registry.add(new Ic2MachineDisplay(catId,
                    List.of(EntryIngredients.of(new ItemStack(sprayer)),
                            EntryIngredients.of(new ItemStack(Items.SAND))),
                    List.of(EntryIngredients.of(new ItemStack(foamWall))),
                    Component.translatable("jei.ic2port.info_foam_harden_bare")));
        }
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        Map<String, List<CategoryIdentifier<?>>> machineMap = new LinkedHashMap<>();
        machineMap.put("macerator", List.of(cat("macerator")));
        machineMap.put("compressor", List.of(cat("compressor")));
        machineMap.put("extractor", List.of(cat("extractor")));
        machineMap.put("metal_former", List.of(cat("metal_former_rolling"), cat("metal_former_extruding"), cat("metal_former_cutting")));
        machineMap.put("block_cutter", List.of(cat("block_cutter")));
        machineMap.put("electric_furnace", List.of(cat("electric_furnace"), VANILLA_SMELTING));
        machineMap.put("induction_furnace", List.of(cat("electric_furnace"), VANILLA_SMELTING));
        machineMap.put("steam_repressurizer", List.of(cat("steam_repressurizer")));
        machineMap.put("ore_washer", List.of(cat("ore_washer")));
        machineMap.put("thermal_centrifuge", List.of(cat("thermal_centrifuge")));
        machineMap.put("blast_furnace", List.of(cat("blast_furnace")));
        machineMap.put("canner", List.of(cat("canner")));
        machineMap.put("solid_canner", List.of(cat("canner")));
        machineMap.put("fluid_bottler", List.of(cat("canner")));
        machineMap.put("fermenter", List.of(cat("fermenter")));
        machineMap.put("electrolyzer", List.of(cat("electrolyzer")));
        machineMap.put("condenser", List.of(cat("condenser")));
        machineMap.put("solar_distiller", List.of(cat("solar_distiller")));
        machineMap.put("coke_kiln", List.of(cat("coke_kiln")));
        machineMap.put("liquid_heat_exchanger", List.of(cat("liquid_heat_exchanger")));
        machineMap.put("uu_assembly_bench", List.of(cat("replicator")));
        machineMap.put("recycler", List.of(cat("recycler")));

        registry.registerClickArea(OreProcessorScreen1201.class, context -> {
            OreProcessorScreen1201<?> screen = context.getScreen();
            var layout = screen.getMenu().layout();
            var pr = layout.progress();
            int guiX = (screen.width - layout.width()) / 2;
            int guiY = (screen.height - layout.height()) / 2;
            Point mouse = context.getMousePosition();
            if (mouse.x < guiX + pr.x() || mouse.x >= guiX + pr.x() + pr.w() || mouse.y < guiY + pr.y() || mouse.y >= guiY + pr.y() + pr.h()) {
                return ClickArea.Result.fail();
            }
            List<CategoryIdentifier<?>> cats = machineMap.get(screen.machineKey());
            if (cats == null || cats.isEmpty()) return ClickArea.Result.fail();
            var h = screen.getMenu();
            int pct = h.duration() <= 0 ? 0 : Math.min(100, h.progress() * 100 / Math.max(1, h.duration()));
            return ClickArea.Result.success().categories(cats).tooltip(() -> new Component[]{
                    Component.translatable("tooltip.ic2port.progress", pct),
                    Component.translatable("tooltip.ic2port.view_recipes").withStyle(ChatFormatting.GRAY)
            });
        });

        registry.registerClickArea(MatterScreen1201.class, context -> {
            MatterScreen1201 screen = context.getScreen();
            if (screen.isScanner()) return ClickArea.Result.fail();
            int guiX = (screen.width - 176) / 2;
            int guiY = (screen.height - 166) / 2;
            Point mouse = context.getMousePosition();
            Fluid uuFluid = findFluid("ic2port:uu_matter");
            if (uuFluid == Fluids.EMPTY) uuFluid = Fluids.WATER;
            int mb = screen.getMenu().matter();
            if (screen.isReplicator()) {
                int repY = (screen.height - 184) / 2;
                if (mouse.x >= guiX + 28 && mouse.x < guiX + 48 && mouse.y >= repY + 26 && mouse.y < repY + 81) {
                    Component line = GuiWidgets1201.fluidAmountTooltip(uuFluid, mb, 16000);
                    return ClickArea.Result.success().category(cat("replicator")).tooltip(() -> new Component[]{
                            line, Component.translatable("tooltip.ic2port.view_recipes").withStyle(ChatFormatting.GRAY)
                    });
                }
            } else {
                if (mouse.x >= guiX + 100 && mouse.x < guiX + 112 && mouse.y >= guiY + 26 && mouse.y < guiY + 73) {
                    Component line = GuiWidgets1201.fluidAmountTooltip(uuFluid, mb, 8000);
                    return ClickArea.Result.success().category(cat("mass_fabricator")).tooltip(() -> new Component[]{
                            line, Component.translatable("tooltip.ic2port.view_recipes").withStyle(ChatFormatting.GRAY)
                    });
                }
            }
            return ClickArea.Result.fail();
        });

        registry.registerContainerClickArea(new Rectangle(44, 15, 88, 24), LatheScreen1201.class, cat("lathe"));
    }

    private static EntryIngredient inputIngredient(String canonicalId, int count) {
        Item primary = findItem(canonicalId);
        Set<Item> seen = new LinkedHashSet<>();
        if (primary != Items.AIR && !isHiddenRecipeItem(canonicalId)) {
            seen.add(primary);
        }
        for (TagKey<Item> tag : TagRecipeResolver1201.tagsForCanonicalInput(canonicalId)) {
            for (Holder<Item> entry : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                Item item = entry.value();
                if (item != Items.AIR && !isHiddenRecipeItem(BuiltInRegistries.ITEM.getKey(item).toString())) {
                    seen.add(item);
                }
            }
        }
        if (seen.isEmpty()) return EntryIngredient.empty();
        EntryIngredient.Builder builder = EntryIngredient.builder(seen.size());
        for (Item item : seen) {
            builder.add(EntryStacks.of(new ItemStack(item, count)));
        }
        return builder.build();
    }

    private static EntryIngredient validBladesIngredient(int reqHardness) {
        EntryIngredient.Builder builder = EntryIngredient.builder();
        if (reqHardness <= 3) addIfPresent(builder, "ic2port:cutting_blade_iron");
        if (reqHardness <= 6) {
            addIfPresent(builder, "ic2port:cutting_blade_steel");
        }
        if (reqHardness <= 9) {
            addIfPresent(builder, "ic2port:cutting_blade_diamond");
        }
        return builder.build();
    }

    private static EntryIngredient firstMatchingIngredient(int count, String... ids) {
        EntryIngredient.Builder builder = EntryIngredient.builder();
        for (String id : ids) {
            Item item = findItem(id);
            if (item != Items.AIR) builder.add(EntryStacks.of(new ItemStack(item, count)));
        }
        return builder.build();
    }

    private static void addIfPresent(EntryIngredient.Builder builder, String id) {
        Item item = findItem(id);
        if (item != Items.AIR) builder.add(EntryStacks.of(item));
    }

    private static boolean isHiddenRecipeItem(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed != null && Ic2PortFabric1201.MOD_ID.equals(parsed.getNamespace())
                && CreativeTabFilter1201.isHiddenItem(parsed.getPath());
    }

    private static Item findItem(String id) {
        if ("minecraft:grass".equals(id)) id = "minecraft:short_grass";
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(parsed);
    }

    private static Fluid findFluid(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.getValue(parsed);
    }

    public static final class Ic2MachineDisplay extends BasicDisplay {
        private final CategoryIdentifier<Ic2MachineDisplay> categoryId;
        private final Component info;

        public Ic2MachineDisplay(CategoryIdentifier<Ic2MachineDisplay> categoryId,
                List<EntryIngredient> inputs, List<EntryIngredient> outputs, Component info) {
            super(inputs, outputs);
            this.categoryId = categoryId;
            this.info = info;
        }

        public Component info() { return info; }

        @Override public CategoryIdentifier<?> getCategoryIdentifier() { return categoryId; }

        @Override public me.shedaniel.rei.api.common.display.DisplaySerializer<? extends me.shedaniel.rei.api.common.display.Display> getSerializer() {
            return null;
        }
    }

    private static final class Ic2MachineCategory implements DisplayCategory<Ic2MachineDisplay> {
        private final CategoryIdentifier<Ic2MachineDisplay> id;
        private final String titleKey;
        private final Item icon;

        private Ic2MachineCategory(CategoryIdentifier<Ic2MachineDisplay> id, String titleKey, Item icon) {
            this.id = id;
            this.titleKey = titleKey;
            this.icon = icon;
        }

        @Override public CategoryIdentifier<? extends Ic2MachineDisplay> getCategoryIdentifier() { return id; }
        @Override public Component getTitle() { return Component.translatable(titleKey); }
        @Override public Renderer getIcon() { return EntryStacks.of(icon != Items.AIR ? icon : Items.IRON_INGOT); }
        @Override public int getDisplayHeight() { return 54; }

        @Override
        public List<Widget> setupDisplay(Ic2MachineDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            Point start = new Point(bounds.getCenterX() - 58, bounds.getCenterY() - 12);
            List<EntryIngredient> ins = display.getInputEntries();
            int inCount = Math.min(2, ins.size());
            for (int i = 0; i < inCount; i++) {
                widgets.add(Widgets.createSlot(new Point(start.x + i * 18, start.y))
                        .entries(ins.get(i)).markInput());
            }
            if (inCount == 0) {
                widgets.add(Widgets.createSlot(new Point(start.x, start.y)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(start.x + (inCount > 1 ? 38 : 22), start.y)));
            List<EntryIngredient> outs = display.getOutputEntries();
            int outStartX = start.x + (inCount > 1 ? 66 : 52);
            for (int i = 0; i < Math.min(3, outs.size()); i++) {
                widgets.add(Widgets.createSlot(new Point(outStartX + i * 20, start.y))
                        .entries(outs.get(i)).markOutput());
            }
            widgets.add(Widgets.createLabel(new Point(bounds.getCenterX(), bounds.getMaxY() - 14),
                    display.info()).color(0xFF404040, 0xFFBBBBBB).noShadow());
            return widgets;
        }
    }
}
