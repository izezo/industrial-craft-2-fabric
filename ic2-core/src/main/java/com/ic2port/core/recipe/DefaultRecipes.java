package com.ic2port.core.recipe;

import java.util.Arrays;
import java.util.List;

/** Portable starter recipes. Resource-backed adapters can replace these rows. */
public final class DefaultRecipes {
    private DefaultRecipes() { }

    /** The first machine loop available in every supported adapter. */
    public static RecipeBook oreProcessor() {
        return new RecipeBook(Arrays.asList(
                new MachineRecipe("minecraft:raw_iron", "minecraft:iron_ingot", 2, 40, 40),
                new MachineRecipe("minecraft:raw_copper", "minecraft:copper_ingot", 2, 40, 40),
                new MachineRecipe("minecraft:raw_gold", "minecraft:gold_ingot", 2, 40, 40)));
    }

    /** Baseline macerator rows used by future machine adapters. */
    public static RecipeBook macerator() {
        return new RecipeBook(Arrays.asList(
                new MachineRecipe("minecraft:raw_iron", "ic2port:iron_dust", 2, 20, 20),
                new MachineRecipe("minecraft:raw_copper", "ic2port:copper_dust", 2, 20, 20),
                new MachineRecipe("minecraft:raw_gold", "minecraft:gold_nugget", 18, 20, 20),
                new MachineRecipe("ic2port:tin_ore", "ic2port:tin_dust", 2, 20, 20),
                new MachineRecipe("ic2port:lead_ore", "ic2port:lead_dust", 2, 20, 20)));
    }

    public static RecipeBook compressor() {
        return new RecipeBook(Arrays.asList(
                new MachineRecipe("minecraft:clay_ball", 4, "minecraft:clay", 1, 20, 20),
                new MachineRecipe("minecraft:snowball", 4, "minecraft:snow_block", 1, 20, 20),
                new MachineRecipe("minecraft:brick", 4, "minecraft:bricks", 1, 20, 20),
                new MachineRecipe("minecraft:iron_ingot", "ic2port:plate_iron", 1, 20, 20),
                new MachineRecipe("minecraft:copper_ingot", "ic2port:plate_copper", 1, 20, 20),
                new MachineRecipe("ic2port:tin_ingot", "ic2port:plate_tin", 1, 20, 20)));
    }

    /** Local-port baseline only; these values are not reference-verified IC2 data. */
    public static RecipeBook extractor() {
        return new RecipeBook(Arrays.asList(
                new MachineRecipe("minecraft:oak_log", "ic2port:rubber", 1, 20, 20),
                new MachineRecipe("minecraft:birch_log", "ic2port:rubber", 1, 20, 20),
                new MachineRecipe("minecraft:spruce_log", "ic2port:rubber", 1, 20, 20)));
    }

    /** Ore Washing Plant: Crushed ore → Purified ore + stone dust + tiny dust */
    public static MultiOutputRecipeBook oreWashing() {
        return new MultiOutputRecipeBook(Arrays.asList(
                new MultiOutputRecipe("ic2port:crushed_iron", Arrays.asList(
                        new MachineOutput("ic2port:purified_iron", 1),
                        new MachineOutput("ic2port:stone_dust", 2),
                        new MachineOutput("ic2port:small_iron_dust", 1)
                ), 800, 200),
                new MultiOutputRecipe("ic2port:crushed_copper", Arrays.asList(
                        new MachineOutput("ic2port:purified_copper", 1),
                        new MachineOutput("ic2port:stone_dust", 2),
                        new MachineOutput("ic2port:small_copper_dust", 1)
                ), 800, 200),
                new MultiOutputRecipe("ic2port:crushed_gold", Arrays.asList(
                        new MachineOutput("ic2port:purified_gold", 1),
                        new MachineOutput("ic2port:stone_dust", 2),
                        new MachineOutput("ic2port:small_gold_dust", 1)
                ), 800, 200),
                new MultiOutputRecipe("ic2port:crushed_tin", Arrays.asList(
                        new MachineOutput("ic2port:purified_tin", 1),
                        new MachineOutput("ic2port:stone_dust", 2),
                        new MachineOutput("ic2port:small_tin_dust", 1)
                ), 800, 200)));
    }

    /** Thermal Centrifuge: Purified ore → Dust + tiny dust */
    public static MultiOutputRecipeBook thermalCentrifuge() {
        return new MultiOutputRecipeBook(Arrays.asList(
                new MultiOutputRecipe("ic2port:purified_iron", Arrays.asList(
                        new MachineOutput("ic2port:iron_dust", 1),
                        new MachineOutput("ic2port:small_iron_dust", 1)
                ), 1200, 300),
                new MultiOutputRecipe("ic2port:purified_copper", Arrays.asList(
                        new MachineOutput("ic2port:copper_dust", 1),
                        new MachineOutput("ic2port:small_gold_dust", 1)
                ), 1200, 300),
                new MultiOutputRecipe("ic2port:purified_gold", Arrays.asList(
                        new MachineOutput("ic2port:gold_dust", 1),
                        new MachineOutput("ic2port:small_copper_dust", 1)
                ), 1200, 300),
                new MultiOutputRecipe("ic2port:purified_tin", Arrays.asList(
                        new MachineOutput("ic2port:tin_dust", 1),
                        new MachineOutput("ic2port:small_iron_dust", 1)
                ), 1200, 300)));
    }
}
