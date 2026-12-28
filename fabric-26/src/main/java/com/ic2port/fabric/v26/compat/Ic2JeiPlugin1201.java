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
import com.ic2port.fabric.v26.screen.OriginalGui1201;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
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
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Optional JEI Mod Plugin exposing all IC2 Experimental machine TSV recipe books,
 * fluid/heat chains, lathe profiles, and UU-Matter replication recipes.
 * EMI on Fabric also loads JEI plugins automatically via its JEI compatibility bridge.
 */
@JeiPlugin
public final class Ic2JeiPlugin1201 implements IModPlugin {
    private static final Identifier PLUGIN_UID = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "jei_plugin");
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;
    private static final int CATEGORY_WIDTH = 144;
    private static final int CATEGORY_HEIGHT = 54;

    private static final RecipeType<JeiMachineRecipe> MACERATOR = type("macerator");
    private static final RecipeType<JeiMachineRecipe> COMPRESSOR = type("compressor");
    private static final RecipeType<JeiMachineRecipe> EXTRACTOR = type("extractor");
    private static final RecipeType<JeiMachineRecipe> METAL_FORMER_ROLLING = type("metal_former_rolling");
    private static final RecipeType<JeiMachineRecipe> METAL_FORMER_EXTRUDING = type("metal_former_extruding");
    private static final RecipeType<JeiMachineRecipe> METAL_FORMER_CUTTING = type("metal_former_cutting");
    private static final RecipeType<JeiMachineRecipe> BLOCK_CUTTER = type("block_cutter");
    private static final RecipeType<JeiMachineRecipe> ELECTRIC_FURNACE = type("electric_furnace");
    private static final RecipeType<JeiMachineRecipe> ORE_WASHER = type("ore_washer");
    private static final RecipeType<JeiMachineRecipe> THERMAL_CENTRIFUGE = type("thermal_centrifuge");
    private static final RecipeType<JeiMachineRecipe> BLAST_FURNACE = type("blast_furnace");
    private static final RecipeType<JeiMachineRecipe> CANNER = type("canner");
    private static final RecipeType<JeiMachineRecipe> FERMENTER = type("fermenter");
    private static final RecipeType<JeiMachineRecipe> ELECTROLYZER = type("electrolyzer");
    private static final RecipeType<JeiMachineRecipe> CONDENSER = type("condenser");
    private static final RecipeType<JeiMachineRecipe> SOLAR_DISTILLER = type("solar_distiller");
    private static final RecipeType<JeiMachineRecipe> COKE_KILN = type("coke_kiln");
    private static final RecipeType<JeiMachineRecipe> LATHE = type("lathe");
    private static final RecipeType<JeiMachineRecipe> REPLICATOR = type("replicator");
    private static final RecipeType<JeiMachineRecipe> MASS_FABRICATOR = type("mass_fabricator");
    private static final RecipeType<JeiMachineRecipe> RECYCLER = type("recycler");
    private static final RecipeType<JeiMachineRecipe> FOAM_HARDENING = type("foam_hardening");
    private static final RecipeType<JeiMachineRecipe> LIQUID_HEAT_EXCHANGER = type("liquid_heat_exchanger");
    private static final RecipeType<JeiMachineRecipe> STEAM_REPRESSURIZER = type("steam_repressurizer");

    private static RecipeType<JeiMachineRecipe> type(String path) {
        return RecipeType.create(Ic2PortFabric1201.MOD_ID, path, JeiMachineRecipe.class);
    }

    @Override
    public Identifier getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        List<ItemStack> hidden = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                    && CreativeTabFilter1201.isHiddenItem(id.getPath())) {
                hidden.add(new ItemStack(item));
            }
        }
        if (!hidden.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, hidden);
        }
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                cat(guiHelper, MACERATOR, "macerator", "block.ic2port.macerator"),
                cat(guiHelper, COMPRESSOR, "compressor", "block.ic2port.compressor"),
                cat(guiHelper, EXTRACTOR, "extractor", "block.ic2port.extractor"),
                cat(guiHelper, METAL_FORMER_ROLLING, "metal_former", "jei.ic2port.metal_former_rolling"),
                cat(guiHelper, METAL_FORMER_EXTRUDING, "metal_former", "jei.ic2port.metal_former_extruding"),
                cat(guiHelper, METAL_FORMER_CUTTING, "metal_former", "jei.ic2port.metal_former_cutting"),
                cat(guiHelper, BLOCK_CUTTER, "block_cutter", "block.ic2port.block_cutter"),
                cat(guiHelper, ELECTRIC_FURNACE, "electric_furnace", "block.ic2port.electric_furnace"),
                cat(guiHelper, ORE_WASHER, "ore_washer", "block.ic2port.ore_washer"),
                cat(guiHelper, THERMAL_CENTRIFUGE, "thermal_centrifuge", "block.ic2port.thermal_centrifuge"),
                cat(guiHelper, BLAST_FURNACE, "blast_furnace", "block.ic2port.blast_furnace"),
                cat(guiHelper, CANNER, "canner", "block.ic2port.canner"),
                cat(guiHelper, FERMENTER, "fermenter", "block.ic2port.fermenter"),
                cat(guiHelper, ELECTROLYZER, "electrolyzer", "block.ic2port.electrolyzer"),
                cat(guiHelper, CONDENSER, "condenser", "block.ic2port.condenser"),
                cat(guiHelper, SOLAR_DISTILLER, "solar_distiller", "block.ic2port.solar_distiller"),
                cat(guiHelper, COKE_KILN, "coke_kiln", "block.ic2port.coke_kiln"),
                cat(guiHelper, LATHE, "lathe", "block.ic2port.lathe"),
                cat(guiHelper, REPLICATOR, "replicator", "block.ic2port.replicator"),
                cat(guiHelper, MASS_FABRICATOR, "mass_fabricator", "block.ic2port.mass_fabricator"),
                cat(guiHelper, RECYCLER, "recycler", "block.ic2port.recycler"),
                cat(guiHelper, FOAM_HARDENING, "foam_sprayer", "jei.ic2port.foam_hardening"),
                cat(guiHelper, LIQUID_HEAT_EXCHANGER, "liquid_heat_exchanger", "block.ic2port.liquid_heat_exchanger"),
                cat(guiHelper, STEAM_REPRESSURIZER, "steam_repressurizer", "block.ic2port.steam_repressurizer")
        );
    }

    private static Ic2JeiCategory cat(IGuiHelper guiHelper, RecipeType<JeiMachineRecipe> type,
            String iconBlockId, String titleKey) {
        return new Ic2JeiCategory(guiHelper, type, iconBlockId, titleKey);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registerSingleBook(registration, MACERATOR, "macerator");
        registerSingleBook(registration, COMPRESSOR, "compressor");
        registerSingleBook(registration, EXTRACTOR, "extractor");
        registerSingleBook(registration, METAL_FORMER_ROLLING, "metal_former_rolling");
        registerSingleBook(registration, METAL_FORMER_EXTRUDING, "metal_former_extruding");
        registerSingleBook(registration, METAL_FORMER_CUTTING, "metal_former_cutting");
        registerSingleBook(registration, ELECTRIC_FURNACE, "electric_furnace");
        registerBlockCutterRecipes(registration);
        registerOreWasherRecipes(registration);
        registerCentrifugeRecipes(registration);
        registerBlastFurnaceRecipes(registration);
        registerCannerRecipes(registration);
        registerFluidChainRecipes(registration);
        registerLatheRecipes(registration);
        registerReplicatorRecipes(registration);
        registerMassFabricatorRecipes(registration);
        registerRecyclerRecipes(registration);
        registerFoamHardeningRecipes(registration);
    }

    private static void registerSingleBook(IRecipeRegistration reg, RecipeType<JeiMachineRecipe> type, String bookId) {
        RecipeBook book = ModernVanillaCompat26.book(bookId);
        if (book == null) return;
        List<JeiMachineRecipe> list = new ArrayList<>();
        for (MachineRecipe recipe : book.all()) {
            if (isHiddenRecipeItem(recipe.input()) || isHiddenRecipeItem(recipe.output())) continue;
            List<ItemStack> inVariants = inputVariants(recipe.input(), recipe.inputCount());
            Item out = findItem(recipe.output());
            if (inVariants.isEmpty() || out == Items.AIR) continue;
            list.add(new JeiMachineRecipe(
                    List.of(inVariants),
                    Collections.emptyList(),
                    List.of(new ItemStack(out, recipe.outputCount())),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_eu_ticks", recipe.energyCost(), recipe.duration())
            ));
        }
        reg.addRecipes(type, list);
    }

    private static void registerBlockCutterRecipes(IRecipeRegistration reg) {
        RecipeBook book = ModernVanillaCompat26.book("block_cutter");
        if (book == null) return;
        List<JeiMachineRecipe> list = new ArrayList<>();
        for (MachineRecipe recipe : book.all()) {
            if (isHiddenRecipeItem(recipe.input()) || isHiddenRecipeItem(recipe.output())) continue;
            List<ItemStack> inVariants = inputVariants(recipe.input(), recipe.inputCount());
            Item out = findItem(recipe.output());
            if (inVariants.isEmpty() || out == Items.AIR) continue;
            int reqHardness = recipe.hardness() > 0 ? recipe.hardness() : 2;
            List<ItemStack> blades = validBlades(reqHardness);
            List<List<ItemStack>> inputs = blades.isEmpty()
                    ? List.of(inVariants)
                    : List.of(inVariants, blades);
            list.add(new JeiMachineRecipe(
                    inputs,
                    Collections.emptyList(),
                    List.of(new ItemStack(out, recipe.outputCount())),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_cutter", recipe.energyCost(), reqHardness)
            ));
        }
        reg.addRecipes(BLOCK_CUTTER, list);
    }

    private static List<ItemStack> validBlades(int reqHardness) {
        List<ItemStack> blades = new ArrayList<>();
        if (reqHardness <= 3) addIfPresent(blades, "ic2port:cutting_blade_iron");
        if (reqHardness <= 6) {
            addIfPresent(blades, "ic2port:cutting_blade_steel");
        }
        if (reqHardness <= 9) {
            addIfPresent(blades, "ic2port:cutting_blade_diamond");
        }
        return blades;
    }

    private static void registerOreWasherRecipes(IRecipeRegistration reg) {
        MultiOutputRecipeBook book = ModernVanillaCompat26.multiBook("ore_washer");
        if (book == null) return;
        List<JeiMachineRecipe> list = new ArrayList<>();
        for (MultiOutputRecipe recipe : book.all()) {
            if (isHiddenRecipeItem(recipe.input())) continue;
            List<ItemStack> inVariants = inputVariants(recipe.input(), recipe.inputCount());
            if (inVariants.isEmpty()) continue;
            List<ItemStack> outs = toOutputStacks(recipe.outputs());
            if (outs.isEmpty()) continue;
            list.add(new JeiMachineRecipe(
                    List.of(inVariants),
                    List.of(new FluidSpec(Fluids.WATER, FluidConstants.BUCKET)),
                    outs,
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_eu_ticks", recipe.energyCost(), recipe.duration())
            ));
        }
        reg.addRecipes(ORE_WASHER, list);
    }

    private static void registerCentrifugeRecipes(IRecipeRegistration reg) {
        MultiOutputRecipeBook book = ModernVanillaCompat26.multiBook("thermal_centrifuge");
        if (book == null) return;
        List<JeiMachineRecipe> list = new ArrayList<>();
        for (MultiOutputRecipe recipe : book.all()) {
            if (isHiddenRecipeItem(recipe.input())) continue;
            List<ItemStack> inVariants = inputVariants(recipe.input(), recipe.inputCount());
            if (inVariants.isEmpty()) continue;
            List<ItemStack> outs = toOutputStacks(recipe.outputs());
            if (outs.isEmpty()) continue;
            list.add(new JeiMachineRecipe(
                    List.of(inVariants),
                    Collections.emptyList(),
                    outs,
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_centrifuge", recipe.energyCost(), recipe.minHeat())
            ));
        }
        reg.addRecipes(THERMAL_CENTRIFUGE, list);
    }

    private static void registerBlastFurnaceRecipes(IRecipeRegistration reg) {
        MultiOutputRecipeBook book = ModernVanillaCompat26.multiBook("blast_furnace");
        if (book == null) return;
        Item airCell = findItem("ic2port:air_cell");
        List<JeiMachineRecipe> list = new ArrayList<>();
        for (MultiOutputRecipe recipe : book.all()) {
            if (isHiddenRecipeItem(recipe.input())) continue;
            List<ItemStack> inVariants = inputVariants(recipe.input(), recipe.inputCount());
            if (inVariants.isEmpty()) continue;
            List<ItemStack> outs = toOutputStacks(recipe.outputs());
            if (outs.isEmpty()) continue;
            List<List<ItemStack>> inputs = new ArrayList<>();
            inputs.add(inVariants);
            if (airCell != Items.AIR) inputs.add(List.of(new ItemStack(airCell)));
            list.add(new JeiMachineRecipe(
                    inputs,
                    Collections.emptyList(),
                    outs,
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_heat_ticks", 6000, recipe.duration())
            ));
        }
        reg.addRecipes(BLAST_FURNACE, list);
    }

    private static void registerCannerRecipes(IRecipeRegistration reg) {
        List<JeiMachineRecipe> list = new ArrayList<>();
        List<ItemStack> emptyRods = new ArrayList<>();
        addIfPresent(emptyRods, "ic2port:fuel_rod");
        List<ItemStack> uraniumFuels = new ArrayList<>();
        addIfPresent(uraniumFuels, "ic2port:uranium_fuel_ingot");
        List<ItemStack> moxFuels = new ArrayList<>();
        addIfPresent(moxFuels, "ic2port:mox_nuclear_fuel");
        addIfPresent(moxFuels, "ic2port:mox_fuel_ingot");

        Item uRod = findItem("ic2port:uranium_fuel_rod");
        if (!emptyRods.isEmpty() && !uraniumFuels.isEmpty() && uRod != Items.AIR) {
            list.add(new JeiMachineRecipe(List.of(emptyRods, uraniumFuels), Collections.emptyList(),
                    List.of(new ItemStack(uRod)), Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        Item mRod = findItem("ic2port:mox_fuel_rod");
        if (!emptyRods.isEmpty() && !moxFuels.isEmpty() && mRod != Items.AIR) {
            list.add(new JeiMachineRecipe(List.of(emptyRods, moxFuels), Collections.emptyList(),
                    List.of(new ItemStack(mRod)), Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }

        Item tinCan = findItem("ic2port:tin_can");
        Item filledCan = findItem("ic2port:filled_tin_can");
        if (tinCan != Items.AIR && filledCan != Items.AIR) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(tinCan, 4)), List.of(new ItemStack(Items.COOKED_BEEF))),
                    Collections.emptyList(),
                    List.of(new ItemStack(filledCan, 4)),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }

        Item emptyFuelCan = findItem("ic2port:fuel_can_empty");
        Item fullFuelCan = findItem("ic2port:fuel_can_full");
        if (emptyFuelCan != Items.AIR && fullFuelCan != Items.AIR) {
            List<ItemStack> fuels = new ArrayList<>();
            fuels.add(new ItemStack(Items.COAL));
            fuels.add(new ItemStack(Items.CHARCOAL));
            addIfPresent(fuels, "ic2port:biofuel_cell");
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(emptyFuelCan)), fuels),
                    Collections.emptyList(),
                    List.of(new ItemStack(fullFuelCan)),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }

        Fluid coolant = findFluid("ic2port:coolant");

        Item bioChaff = findItem("ic2port:bio_chaff");
        Fluid biomass = findFluid("ic2port:biomass");
        if (bioChaff != Items.AIR && biomass != Fluids.EMPTY) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(bioChaff))),
                    List.of(new FluidSpec(Fluids.WATER, FluidConstants.BUCKET)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(biomass, FluidConstants.BUCKET)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        List<ItemStack> cfPowders = new ArrayList<>();
        addIfPresent(cfPowders, "ic2port:cf_powder");
        Fluid cfFluid = findFluid("ic2port:construction_foam");
        if (!cfPowders.isEmpty() && cfFluid != Fluids.EMPTY) {
            list.add(new JeiMachineRecipe(
                    List.of(cfPowders),
                    List.of(new FluidSpec(Fluids.WATER, FluidConstants.BUCKET)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(cfFluid, FluidConstants.BUCKET)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        Fluid distilledWater = findFluid("ic2port:distilled_water");
        if (distilledWater != Fluids.EMPTY && coolant != Fluids.EMPTY) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(Items.LAPIS_LAZULI))),
                    List.of(new FluidSpec(distilledWater, FluidConstants.BUCKET)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(coolant, FluidConstants.BUCKET)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }
        if (coolant != Fluids.EMPTY) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(Items.LAPIS_LAZULI, 8))),
                    List.of(new FluidSpec(Fluids.WATER, FluidConstants.BUCKET)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(coolant, FluidConstants.BUCKET)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 100, 50)));
        }

        Item emptyCell = findItem("ic2port:empty_cell");
        Item waterCell = findItem("ic2port:water_cell");
        if (emptyCell != Items.AIR && waterCell != Items.AIR) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(emptyCell))),
                    List.of(new FluidSpec(Fluids.WATER, FluidConstants.BUCKET)),
                    List.of(new ItemStack(waterCell)),
                    Collections.emptyList(),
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
                list.add(new JeiMachineRecipe(
                        List.of(List.of(new ItemStack(in, recipe.inputCount()))),
                        Collections.emptyList(),
                        List.of(new ItemStack(out, recipe.outputCount())),
                        Collections.emptyList(),
                        Component.translatable("jei.ic2port.info_eu_ticks", recipe.energyCost(), recipe.duration())));
            }
        }
        reg.addRecipes(CANNER, list);
    }

    private static void registerFluidChainRecipes(IRecipeRegistration reg) {
        Fluid biomass = findFluid("ic2port:biomass");
        Fluid biogas = findFluid("ic2port:biogas");
        Item fertilizer = findItem("ic2port:fertilizer");
        if (biomass != Fluids.EMPTY && biogas != Fluids.EMPTY) {
            List<ItemStack> outs = fertilizer != Items.AIR ? List.of(new ItemStack(fertilizer)) : Collections.emptyList();
            reg.addRecipes(FERMENTER, List.of(new JeiMachineRecipe(
                    Collections.emptyList(),
                    List.of(new FluidSpec(biomass, 20L * FluidConstants.BUCKET / 1000L)),
                    outs,
                    List.of(new FluidSpec(biogas, 400L * FluidConstants.BUCKET / 1000L)),
                    Component.translatable("jei.ic2port.info_heat_ticks", 4000, 200).copy().append(Component.translatable("jei.ic2port.fert_chance")))));
        }

        Fluid distilled = findFluid("ic2port:distilled_water");
        Fluid hydrogen = findFluid("ic2port:hydrogen");
        Fluid oxygen = findFluid("ic2port:oxygen");
        if (distilled != Fluids.EMPTY && hydrogen != Fluids.EMPTY && oxygen != Fluids.EMPTY) {
            reg.addRecipes(ELECTROLYZER, List.of(
                    new JeiMachineRecipe(
                            Collections.emptyList(),
                            List.of(new FluidSpec(distilled, FluidConstants.BUCKET)),
                            Collections.emptyList(),
                            List.of(new FluidSpec(hydrogen, FluidConstants.BUCKET / 2),
                                    new FluidSpec(oxygen, FluidConstants.BUCKET / 2)),
                            Component.translatable("jei.ic2port.info_eu_ticks", 1600, 100)),
                    new JeiMachineRecipe(
                            Collections.emptyList(),
                            List.of(new FluidSpec(Fluids.WATER, FluidConstants.BUCKET)),
                            Collections.emptyList(),
                            List.of(new FluidSpec(hydrogen, FluidConstants.BUCKET / 2),
                                    new FluidSpec(oxygen, FluidConstants.BUCKET / 2)),
                            Component.translatable("jei.ic2port.info_eu_ticks", 1600, 100))));
        }

        Fluid steam = findFluid("ic2port:steam");
        Fluid superheatedSteam = findFluid("ic2port:superheated_steam");
        if (steam != Fluids.EMPTY && distilled != Fluids.EMPTY) {
            List<JeiMachineRecipe> condList = new ArrayList<>();
            condList.add(new JeiMachineRecipe(
                    Collections.emptyList(),
                    List.of(new FluidSpec(steam, FluidConstants.BUCKET)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(distilled, 10L * FluidConstants.BUCKET / 1000L)),
                    Component.translatable("jei.ic2port.info_eu_ticks", 200, 25)));
            if (superheatedSteam != Fluids.EMPTY) {
                condList.add(new JeiMachineRecipe(
                        Collections.emptyList(),
                        List.of(new FluidSpec(superheatedSteam, FluidConstants.BUCKET)),
                        Collections.emptyList(),
                        List.of(new FluidSpec(distilled, 10L * FluidConstants.BUCKET / 1000L)),
                        Component.translatable("jei.ic2port.info_eu_ticks", 200, 25)));
            }
            reg.addRecipes(CONDENSER, condList);
        }

        if (distilled != Fluids.EMPTY) {
            reg.addRecipes(SOLAR_DISTILLER, List.of(new JeiMachineRecipe(
                    Collections.emptyList(),
                    List.of(new FluidSpec(Fluids.WATER, DROPLETS_PER_MB)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(distilled, DROPLETS_PER_MB)),
                    Component.translatable("jei.ic2port.info_sunlight", 72))));
        }

        if (steam != Fluids.EMPTY && superheatedSteam != Fluids.EMPTY) {
            reg.addRecipes(STEAM_REPRESSURIZER, List.of(new JeiMachineRecipe(
                    Collections.emptyList(),
                    List.of(new FluidSpec(steam, FluidConstants.BUCKET)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(superheatedSteam, FluidConstants.BUCKET)),
                    Component.literal("1000 hU (1 hU/mB)"))));
        }
        Fluid hotCoolant = findFluid("ic2port:hot_coolant");
        Fluid coolant = findFluid("ic2port:coolant");
        Fluid pahoehoe = findFluid("ic2port:pahoehoe_lava");
        List<JeiMachineRecipe> lhxList = new ArrayList<>();
        if (hotCoolant != Fluids.EMPTY && coolant != Fluids.EMPTY) {
            lhxList.add(new JeiMachineRecipe(
                    Collections.emptyList(),
                    List.of(new FluidSpec(hotCoolant, FluidConstants.BUCKET)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(coolant, FluidConstants.BUCKET)),
                    Component.literal("Output: +10000 hU (10 hU/mB)")));
        }
        if (pahoehoe != Fluids.EMPTY) {
            lhxList.add(new JeiMachineRecipe(
                    Collections.emptyList(),
                    List.of(new FluidSpec(Fluids.LAVA, FluidConstants.BUCKET)),
                    Collections.emptyList(),
                    List.of(new FluidSpec(pahoehoe, FluidConstants.BUCKET)),
                    Component.literal("Output: +10000 hU (10 hU/mB)")));
        }
        if (!lhxList.isEmpty()) reg.addRecipes(LIQUID_HEAT_EXCHANGER, lhxList);

        Item coke = findItem("ic2port:coke");
        Fluid creosote = findFluid("ic2port:creosote");
        if (coke != Items.AIR && creosote != Fluids.EMPTY) {
            List<ItemStack> logs = new ArrayList<>();
            for (Holder<Item> entry : BuiltInRegistries.ITEM.getTagOrEmpty(net.minecraft.tags.ItemTags.LOGS_THAT_BURN)) {
                Item logItem = entry.value();
                if (logItem != Items.AIR && !isHiddenRecipeItem(BuiltInRegistries.ITEM.getKey(logItem).toString())) {
                    logs.add(new ItemStack(logItem));
                }
            }
            reg.addRecipes(COKE_KILN, List.of(
                    new JeiMachineRecipe(
                            List.of(List.of(new ItemStack(Items.COAL))),
                            Collections.emptyList(),
                            List.of(new ItemStack(coke)),
                            List.of(new FluidSpec(creosote, FluidConstants.BUCKET / 2)),
                            Component.translatable("jei.ic2port.info_heat_ticks", 2000, 100)),
                    new JeiMachineRecipe(
                            List.of(logs),
                            Collections.emptyList(),
                            List.of(new ItemStack(Items.CHARCOAL)),
                            List.of(new FluidSpec(creosote, FluidConstants.BUCKET / 4)),
                            Component.translatable("jei.ic2port.info_heat_ticks", 2000, 100))));
        }
    }

    private static void registerLatheRecipes(IRecipeRegistration reg) {
        List<ItemStack> blanks = new ArrayList<>();
        addIfPresent(blanks, "ic2port:turning_blank");
        addIfPresent(blanks, "ic2port:iron_turning_blank");
        List<ItemStack> tools = new ArrayList<>();
        addIfPresent(tools, "ic2port:forge_hammer");
        addIfPresent(tools, "ic2port:cutter");
        addIfPresent(tools, "ic2port:lathing_tool");
        addIfPresent(tools, "ic2port:lathe_tool");
        if (blanks.isEmpty()) return;

        List<JeiMachineRecipe> list = new ArrayList<>();
        Item ironShaft = findItem("ic2port:iron_shaft");
        if (ironShaft == Items.AIR) ironShaft = findItem("ic2port:lathe_iron_shaft");
        if (ironShaft != Items.AIR) {
            list.add(new JeiMachineRecipe(
                    tools.isEmpty() ? List.of(blanks) : List.of(blanks, tools),
                    Collections.emptyList(),
                    List.of(new ItemStack(ironShaft)),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_lathe", "5-4-3-4-5", 400)));
        }
        Item bronzeShaft = findItem("ic2port:bronze_shaft");
        if (bronzeShaft == Items.AIR) bronzeShaft = findItem("ic2port:lathe_bronze_shaft");
        List<ItemStack> bronzeBlanks = new ArrayList<>();
        addIfPresent(bronzeBlanks, "ic2port:turning_blank");
        if (bronzeShaft != Items.AIR && !bronzeBlanks.isEmpty()) {
            list.add(new JeiMachineRecipe(
                    tools.isEmpty() ? List.of(bronzeBlanks) : List.of(bronzeBlanks, tools),
                    Collections.emptyList(),
                    List.of(new ItemStack(bronzeShaft)),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_lathe", "4-3-2-3-4", 900)));
        }
        reg.addRecipes(LATHE, list);
    }

    private static void registerReplicatorRecipes(IRecipeRegistration reg) {
        Fluid uuFluid = findFluid("ic2port:uu_matter");
        Item uuCell = findItem("ic2port:uu_matter_cell");
        List<JeiMachineRecipe> list = new ArrayList<>();
        for (String itemId : ModernVanillaCompat26.allReplicationCosts().keySet()) {
            if (isHiddenRecipeItem(itemId)) continue;
            Item out = findItem(itemId);
            if (out == Items.AIR) continue;
            int mb = ModernVanillaCompat26.getReplicationCost(itemId);
            long eu = ModernVanillaCompat26.getReplicationEnergyCost(itemId);
            List<FluidSpec> fluidIns = uuFluid != Fluids.EMPTY
                    ? List.of(new FluidSpec(uuFluid, Math.max(1L, mb) * DROPLETS_PER_MB))
                    : Collections.emptyList();
            List<List<ItemStack>> itemIns = (uuFluid == Fluids.EMPTY && uuCell != Items.AIR)
                    ? List.of(List.of(new ItemStack(uuCell)))
                    : Collections.emptyList();
            String kEu = (eu % 1000L == 0L) ? String.valueOf(eu / 1000L)
                    : String.format(java.util.Locale.ROOT, "%.1f", eu / 1000.0);
            list.add(new JeiMachineRecipe(
                    itemIns,
                    fluidIns,
                    List.of(new ItemStack(out)),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_replicator", mb, kEu)));
        }
        reg.addRecipes(REPLICATOR, list);
    }

    private static void registerMassFabricatorRecipes(IRecipeRegistration reg) {
        Fluid uuFluid = findFluid("ic2port:uu_matter");
        Item uuCell = findItem("ic2port:uu_matter_cell");
        if (uuFluid == Fluids.EMPTY && uuCell == Items.AIR) return;
        List<FluidSpec> fluidOuts = uuFluid != Fluids.EMPTY
                ? List.of(new FluidSpec(uuFluid, DROPLETS_PER_MB))
                : Collections.emptyList();
        List<ItemStack> itemOuts = (uuFluid == Fluids.EMPTY && uuCell != Items.AIR)
                ? List.of(new ItemStack(uuCell))
                : Collections.emptyList();
        List<JeiMachineRecipe> list = new ArrayList<>();
        Item scrap = findItem("ic2port:scrap");
        if (scrap != Items.AIR) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(scrap))),
                    Collections.emptyList(),
                    itemOuts,
                    fluidOuts,
                    Component.translatable("jei.ic2port.info_amplifier", 5000)));
        }
        Item scrapBox = findItem("ic2port:scrap_box");
        if (scrapBox != Items.AIR) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(scrapBox))),
                    Collections.emptyList(),
                    itemOuts,
                    fluidOuts,
                    Component.translatable("jei.ic2port.info_amplifier", 45000)));
        }
        reg.addRecipes(MASS_FABRICATOR, list);
    }

    private static void registerRecyclerRecipes(IRecipeRegistration reg) {
        Item scrap = findItem("ic2port:scrap");
        if (scrap == Items.AIR) return;
        int denom = Math.max(1, Ic2Config1201.get().recyclerChanceDenominator());
        List<ItemStack> sampleInputs = List.of(
                new ItemStack(Items.COBBLESTONE),
                new ItemStack(Items.DIRT),
                new ItemStack(Items.NETHERRACK),
                new ItemStack(Items.GRAVEL),
                new ItemStack(Items.SAND)
        );
        reg.addRecipes(RECYCLER, List.of(new JeiMachineRecipe(
                List.of(sampleInputs),
                Collections.emptyList(),
                List.of(new ItemStack(scrap)),
                Collections.emptyList(),
                Component.translatable("jei.ic2port.info_recycler", 45, denom))));
    }

    private static void registerFoamHardeningRecipes(IRecipeRegistration reg) {
        Item sprayer = findItem("ic2port:foam_sprayer");
        Item ironScaffold = findItem("ic2port:scaffold_iron");
        Item woodScaffold = findItem("ic2port:scaffold_wood");
        Item reinforcedStone = findItem("ic2port:reinforced_stone");
        Item foamWall = findItem("ic2port:construction_foam_wall");
        if (sprayer == Items.AIR) return;
        List<JeiMachineRecipe> list = new ArrayList<>();
        if (ironScaffold != Items.AIR && reinforcedStone != Items.AIR) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(sprayer)), List.of(new ItemStack(ironScaffold))),
                    Collections.emptyList(),
                    List.of(new ItemStack(reinforcedStone)),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_foam_harden")));
        }
        if (woodScaffold != Items.AIR && foamWall != Items.AIR) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(sprayer)), List.of(new ItemStack(woodScaffold))),
                    Collections.emptyList(),
                    List.of(new ItemStack(foamWall)),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_foam_harden")));
        }
        if (foamWall != Items.AIR) {
            list.add(new JeiMachineRecipe(
                    List.of(List.of(new ItemStack(sprayer)), List.of(new ItemStack(Items.SAND))),
                    Collections.emptyList(),
                    List.of(new ItemStack(foamWall)),
                    Collections.emptyList(),
                    Component.translatable("jei.ic2port.info_foam_harden_bare")));
        }
        if (!list.isEmpty()) reg.addRecipes(FOAM_HARDENING, list);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        addCatalyst(registration, "macerator", MACERATOR);
        addCatalyst(registration, "compressor", COMPRESSOR);
        addCatalyst(registration, "extractor", EXTRACTOR);
        addCatalyst(registration, "metal_former",
                METAL_FORMER_ROLLING, METAL_FORMER_EXTRUDING, METAL_FORMER_CUTTING);
        addCatalyst(registration, "block_cutter", BLOCK_CUTTER);
        addCatalyst(registration, "electric_furnace", ELECTRIC_FURNACE);
        addCatalyst(registration, "induction_furnace", ELECTRIC_FURNACE);
        addCatalyst(registration, "ore_washer", ORE_WASHER);
        addCatalyst(registration, "thermal_centrifuge", THERMAL_CENTRIFUGE);
        addCatalyst(registration, "blast_furnace", BLAST_FURNACE);
        addCatalyst(registration, "canner", CANNER);
        addCatalyst(registration, "solid_canner", CANNER);
        addCatalyst(registration, "fluid_bottler", CANNER);
        addCatalyst(registration, "fermenter", FERMENTER);
        addCatalyst(registration, "electrolyzer", ELECTROLYZER);
        addCatalyst(registration, "condenser", CONDENSER);
        addCatalyst(registration, "solar_distiller", SOLAR_DISTILLER);
        addCatalyst(registration, "coke_kiln", COKE_KILN);
        addCatalyst(registration, "coke_kiln_hatch", COKE_KILN);
        addCatalyst(registration, "steam_repressurizer", STEAM_REPRESSURIZER);
        addCatalyst(registration, "lathe", LATHE);
        addCatalyst(registration, "replicator", REPLICATOR);
        addCatalyst(registration, "uu_assembly_bench", REPLICATOR);
        addCatalyst(registration, "liquid_heat_exchanger", LIQUID_HEAT_EXCHANGER);
        addCatalyst(registration, "mass_fabricator", MASS_FABRICATOR);
        addCatalyst(registration, "recycler", RECYCLER);
        addCatalyst(registration, "foam_sprayer", FOAM_HARDENING);

        // Allow vanilla Furnace recipes lookup via IC2 electric/induction/iron furnaces
        addCatalyst(registration, "iron_furnace", RecipeTypes.SMELTING);
        addCatalyst(registration, "electric_furnace", RecipeTypes.SMELTING);
        addCatalyst(registration, "induction_furnace", RecipeTypes.SMELTING);
    }

    @SafeVarargs
    private static void addCatalyst(IRecipeCatalystRegistration registration, String blockId,
            mezz.jei.api.recipe.types.IRecipeType<?>... recipeTypes) {
        Item item = findItem(Ic2PortFabric1201.MOD_ID + ":" + blockId);
        if (item != Items.AIR) {
            registration.addRecipeCatalyst(new ItemStack(item), recipeTypes);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        Map<String, List<mezz.jei.api.recipe.types.IRecipeType<?>>> machineMap = new LinkedHashMap<>();
        machineMap.put("macerator", List.of(MACERATOR));
        machineMap.put("compressor", List.of(COMPRESSOR));
        machineMap.put("extractor", List.of(EXTRACTOR));
        machineMap.put("metal_former", List.of(METAL_FORMER_ROLLING, METAL_FORMER_EXTRUDING, METAL_FORMER_CUTTING));
        machineMap.put("block_cutter", List.of(BLOCK_CUTTER));
        machineMap.put("electric_furnace", List.of(ELECTRIC_FURNACE, RecipeTypes.SMELTING));
        machineMap.put("induction_furnace", List.of(ELECTRIC_FURNACE, RecipeTypes.SMELTING));
        machineMap.put("steam_repressurizer", List.of(STEAM_REPRESSURIZER));
        machineMap.put("ore_washer", List.of(ORE_WASHER));
        machineMap.put("thermal_centrifuge", List.of(THERMAL_CENTRIFUGE));
        machineMap.put("blast_furnace", List.of(BLAST_FURNACE));
        machineMap.put("canner", List.of(CANNER));
        machineMap.put("solid_canner", List.of(CANNER));
        machineMap.put("fluid_bottler", List.of(CANNER));
        machineMap.put("fermenter", List.of(FERMENTER));
        machineMap.put("electrolyzer", List.of(ELECTROLYZER));
        machineMap.put("condenser", List.of(CONDENSER));
        machineMap.put("solar_distiller", List.of(SOLAR_DISTILLER));
        machineMap.put("coke_kiln", List.of(COKE_KILN));
        machineMap.put("liquid_heat_exchanger", List.of(LIQUID_HEAT_EXCHANGER));
        machineMap.put("uu_assembly_bench", List.of(REPLICATOR));
        machineMap.put("recycler", List.of(RECYCLER));

        registration.addGenericGuiContainerHandler(OreProcessorScreen1201.class,
                new IGuiContainerHandler<OreProcessorScreen1201<?>>() {
                    @Override
                    public Collection<IGuiClickableArea> getGuiClickableAreas(
                            OreProcessorScreen1201<?> screen, double guiMouseX, double guiMouseY) {
                        List<mezz.jei.api.recipe.types.IRecipeType<?>> types = machineMap.get(screen.machineKey());
                        if (types == null || types.isEmpty()) return Collections.emptyList();
                        var h = screen.getMenu();
                        int pct = h.duration() <= 0 ? 0
                                : Math.min(100, h.progress() * 100 / Math.max(1, h.duration()));
                        var p = screen.getMenu().layout().progress();
                        return List.of(clickableAreaWithInfo(p.x(), p.y(), p.w(), p.h(),
                                Component.translatable("tooltip.ic2port.progress", pct),
                                types.toArray(mezz.jei.api.recipe.types.IRecipeType<?>[]::new)));
                    }
                });

        registration.addGenericGuiContainerHandler(MatterScreen1201.class,
                new IGuiContainerHandler<MatterScreen1201>() {
                    @Override
                    public Collection<IGuiClickableArea> getGuiClickableAreas(
                            MatterScreen1201 screen, double guiMouseX, double guiMouseY) {
                        if (screen.isScanner()) return Collections.emptyList();
                        Fluid uuFluid = findFluid("ic2port:uu_matter");
                        if (uuFluid == Fluids.EMPTY) uuFluid = Fluids.WATER;
                        int mb = screen.getMenu().matter();
                        if (screen.isReplicator()) {
                            return List.of(clickableAreaWithInfo(28, 26, 20, 55,
                                    GuiWidgets1201.fluidAmountTooltip(uuFluid, mb, 16000), REPLICATOR));
                        }
                        return List.of(clickableAreaWithInfo(100, 26, 12, 47,
                                GuiWidgets1201.fluidAmountTooltip(uuFluid, mb, 8000), MASS_FABRICATOR));
                    }
                });

        registration.addRecipeClickArea(LatheScreen1201.class, 44, 15, 88, 24, LATHE);
    }

    private static IGuiClickableArea clickableAreaWithInfo(
            int xPos, int yPos, int width, int height, Component infoLine, mezz.jei.api.recipe.types.IRecipeType<?>... recipeTypes) {
        IGuiClickableArea base = IGuiClickableArea.createBasic(xPos, yPos, width, height, recipeTypes);
        return new IGuiClickableArea() {
            @Override public Rect2i getArea() { return base.getArea(); }
            @Override public boolean isTooltipEnabled() { return base.isTooltipEnabled(); }
            @Override public void onClick(IFocusFactory focusFactory, IRecipesGui recipesGui) {
                base.onClick(focusFactory, recipesGui);
            }
            @Override public void getTooltip(mezz.jei.api.gui.builder.ITooltipBuilder tooltip) {
                tooltip.add(infoLine);
                tooltip.add(Component.translatable("tooltip.ic2port.view_recipes").withStyle(ChatFormatting.GRAY));
            }
        };
    }

    private static List<ItemStack> inputVariants(String canonicalId, int count) {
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
        List<ItemStack> variants = new ArrayList<>(seen.size());
        for (Item item : seen) {
            variants.add(new ItemStack(item, count));
        }
        return variants;
    }

    private static List<ItemStack> toOutputStacks(List<MachineOutput> outputs) {
        List<ItemStack> stacks = new ArrayList<>();
        for (MachineOutput entry : outputs) {
            if (isHiddenRecipeItem(entry.itemId())) continue;
            Item out = findItem(entry.itemId());
            if (out != Items.AIR) stacks.add(new ItemStack(out, entry.count()));
        }
        return stacks;
    }

    private static void addIfPresent(List<ItemStack> list, String id) {
        Item item = findItem(id);
        if (item != Items.AIR) list.add(new ItemStack(item));
    }

    private static boolean isHiddenRecipeItem(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed != null && Ic2PortFabric1201.MOD_ID.equals(parsed.getNamespace())
                && CreativeTabFilter1201.isHiddenItem(parsed.getPath());
    }

    private static Item findItem(String id) {
        if ("minecraft:grass".equals(id)) id = "minecraft:short_grass";
        Identifier parsed = Identifier.tryParse(id);
        if (parsed == null) return Items.AIR;
        return BuiltInRegistries.ITEM.getValue(parsed);
    }

    private static Fluid findFluid(String id) {
        Identifier parsed = Identifier.tryParse(id);
        if (parsed == null) return Fluids.EMPTY;
        return BuiltInRegistries.FLUID.getValue(parsed);
    }

    public record FluidSpec(Fluid fluid, long droplets) { }

    public record JeiMachineRecipe(
            List<List<ItemStack>> itemInputs,
            List<FluidSpec> fluidInputs,
            List<ItemStack> itemOutputs,
            List<FluidSpec> fluidOutputs,
            Component info
    ) { }

    private static final class Ic2JeiCategory implements IRecipeCategory<JeiMachineRecipe> {
        private final RecipeType<JeiMachineRecipe> recipeType;
        private final String arrowKey;
        private final Component title;
        private final IDrawable background;
        private final IDrawable slotDrawable;
        private final IDrawable icon;

        private Ic2JeiCategory(IGuiHelper guiHelper, RecipeType<JeiMachineRecipe> recipeType,
                String iconBlockId, String titleKey) {
            this.recipeType = recipeType;
            this.arrowKey = iconBlockId;
            this.title = Component.translatable(titleKey);
            this.background = guiHelper.createBlankDrawable(CATEGORY_WIDTH, CATEGORY_HEIGHT);
            this.slotDrawable = guiHelper.getSlotDrawable();
            Item iconItem = findItem(Ic2PortFabric1201.MOD_ID + ":" + iconBlockId);
            this.icon = guiHelper.createDrawableItemStack(
                    new ItemStack(iconItem != Items.AIR ? iconItem : Items.IRON_INGOT));
        }

        @Override public RecipeType<JeiMachineRecipe> getRecipeType() { return recipeType; }
        @Override public Component getTitle() { return title; }
        public IDrawable getBackground() { return background; }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return CATEGORY_WIDTH; }
        @Override public int getHeight() { return CATEGORY_HEIGHT; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, JeiMachineRecipe recipe, IFocusGroup focuses) {
            int inSlot = 0;
            for (FluidSpec f : recipe.fluidInputs()) {
                int sx = 6 + (inSlot % 2) * 20;
                int sy = 10 + (inSlot / 2) * 18;
                builder.addSlot(RecipeIngredientRole.INPUT, sx, sy)
                        .addFluidStack(f.fluid(), f.droplets())
                        .setFluidRenderer(Math.max(FluidConstants.BUCKET, f.droplets()), false, 16, 16);
                inSlot++;
            }
            for (List<ItemStack> variants : recipe.itemInputs()) {
                int sx = 6 + (inSlot % 2) * 20;
                int sy = 10 + (inSlot / 2) * 18;
                builder.addSlot(RecipeIngredientRole.INPUT, sx, sy).addItemStacks(variants);
                inSlot++;
            }

            int outSlot = 0;
            for (ItemStack out : recipe.itemOutputs()) {
                int sx = 86 + (outSlot % 3) * 18;
                int sy = 10 + (outSlot / 3) * 18;
                builder.addSlot(RecipeIngredientRole.OUTPUT, sx, sy).addItemStack(out);
                outSlot++;
            }
            for (FluidSpec f : recipe.fluidOutputs()) {
                int sx = 86 + (outSlot % 3) * 18;
                int sy = 10 + (outSlot / 3) * 18;
                builder.addSlot(RecipeIngredientRole.OUTPUT, sx, sy)
                        .addFluidStack(f.fluid(), f.droplets())
                        .setFluidRenderer(Math.max(FluidConstants.BUCKET, f.droplets()), false, 16, 16);
                outSlot++;
            }
        }

        @Override
        public void draw(JeiMachineRecipe recipe, IRecipeSlotsView recipeSlotsView,
                GuiGraphicsExtractor drawContext, double mouseX, double mouseY) {
            int totalIn = recipe.fluidInputs().size() + recipe.itemInputs().size();
            for (int i = 0; i < totalIn; i++) {
                slotDrawable.draw(drawContext, 5 + (i % 2) * 20, 9 + (i / 2) * 18);
            }
            int totalOut = recipe.itemOutputs().size() + recipe.fluidOutputs().size();
            for (int i = 0; i < totalOut; i++) {
                slotDrawable.draw(drawContext, 85 + (i % 3) * 18, 9 + (i / 3) * 18);
            }
            double cycle = ((System.currentTimeMillis() % 2000L) / 2000.0);
            GuiWidgets1201.drawProgressArrow(drawContext, 53, 10, cycle, arrowKey);
            Font tr = Minecraft.getInstance().font;
            int w = tr.width(recipe.info());
            if (w <= CATEGORY_WIDTH - 8) {
                drawContext.text(tr, recipe.info(), (CATEGORY_WIDTH - w) / 2, 40, 0xFF404040, false);
            } else {
                OriginalGui1201.drawFittedTitle(drawContext, tr, recipe.info(), 4, 40, CATEGORY_WIDTH - 8, 0xFF404040);
            }
        }
    }
}
