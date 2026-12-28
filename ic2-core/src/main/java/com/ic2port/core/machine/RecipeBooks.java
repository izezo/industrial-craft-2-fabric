package com.ic2port.core.machine;

import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.recipe.MultiOutputRecipe;
import com.ic2port.core.recipe.MultiOutputRecipeBook;
import com.ic2port.core.recipe.RecipeBook;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reference machine recipe books loaded from generated IC2 Experimental 2.8.222-ex112
 * TSV tables under {@code /ic2port/recipes/*.tsv}.
 */
public final class RecipeBooks {
    private static final Map<String, RecipeBook> BOOKS = new LinkedHashMap<String, RecipeBook>();
    private static final Map<String, MultiOutputRecipeBook> MULTI_BOOKS = new LinkedHashMap<String, MultiOutputRecipeBook>();

    static {
        register("macerator", loadWithExtras("macerator", extraMacerator()));
        register("compressor", loadWithExtras("compressor", extraCompressor()));
        register("extractor", loadWithExtras("extractor", extraExtractor()));
        register("electric_furnace", loadWithExtras("electric_furnace", extraElectricFurnace()));
        RecipeBook oreWasher = loadWithExtras("ore_washer", Collections.<MachineRecipe>emptyList());
        register("ore_washer", oreWasher.all().isEmpty() ? oreWasherFallback() : oreWasher);
        RecipeBook thermalCentrifuge = loadWithExtras("thermal_centrifuge", Collections.<MachineRecipe>emptyList());
        register("thermal_centrifuge", thermalCentrifuge.all().isEmpty() ? thermalCentrifugeFallback() : thermalCentrifuge);
        register("metal_former_cutting", loadWithExtras("metal_former_cutting", Collections.<MachineRecipe>emptyList()));
        register("metal_former_extruding", loadWithExtras("metal_former_extruding", Collections.<MachineRecipe>emptyList()));
        register("metal_former_rolling", loadWithExtras("metal_former_rolling", Collections.<MachineRecipe>emptyList()));
        register("metal_former", BOOKS.get("metal_former_rolling"));
        register("block_cutter", loadWithExtras("block_cutter", Collections.<MachineRecipe>emptyList()));
        register("recycler", recycler());
        register("canner", canner());
        register("blast_furnace", loadWithExtras("blast_furnace", Collections.<MachineRecipe>emptyList()));
        register("centrifuge", centrifuge());
        register("mass_fabricator", massFabricator());
        register("matter_generator", matterGenerator());
        register("replicator", replicator());
        register("ore_processor", oreProcessor());
    }

    private RecipeBooks() { }

    private static void register(String id, RecipeBook book) {
        BOOKS.put(id, book);
    }

    public static RecipeBook book(String id) { return BOOKS.get(id); }
    /** Full multi-output recipe book (including secondary outputs from TSV wildcard entries). */
    public static MultiOutputRecipeBook multiBook(String id) { return MULTI_BOOKS.get(id); }
    public static List<String> ids() {
        return Collections.unmodifiableList(new ArrayList<String>(BOOKS.keySet()));
    }

    private static RecipeBook loadWithExtras(String resourceName, List<MachineRecipe> extras) {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        List<MultiOutputRecipe> multiList = new ArrayList<MultiOutputRecipe>();
        Set<String> seen = new HashSet<String>();
        loadTsv("/ic2port/recipes/" + resourceName + ".tsv", list, multiList, seen);
        for (MachineRecipe extra : extras) {
            String key = extra.input() + ":" + extra.inputCount();
            if (seen.add(key)) {
                list.add(extra);
                multiList.add(new MultiOutputRecipe(
                        extra.input(),
                        extra.inputCount(),
                        Collections.singletonList(new MachineOutput(extra.output(), extra.outputCount())),
                        extra.energyCost(),
                        extra.duration(),
                        extra.minHeat(),
                        extra.hardness(),
                        extra.fluidRequired()));
            }
        }
        if (!multiList.isEmpty()) {
            MULTI_BOOKS.put(resourceName, new MultiOutputRecipeBook(multiList));
        }
        return new RecipeBook(list);
    }

    private static void loadTsv(String resourcePath, List<MachineRecipe> out, List<MultiOutputRecipe> multiOut, Set<String> seen) {
        InputStream stream = RecipeBooks.class.getResourceAsStream(resourcePath);
        if (stream == null) return;
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\t");
                if (parts.length < 6) continue;
                String inId = parts[0];
                int inCnt = Integer.parseInt(parts[1]);
                String rawOut = parts[2];
                String outId = rawOut;
                int outCnt;
                long energy;
                int duration;
                int heat;
                int hardness;
                int fluid;
                List<MachineOutput> parsedOutputs = new ArrayList<MachineOutput>();
                if (rawOut.indexOf('*') >= 0 || rawOut.indexOf(',') >= 0) {
                    String[] outputs = rawOut.split(",");
                    String chosen = null;
                    for (int oi = 0; oi < outputs.length; oi++) {
                        String cand = outputs[oi].trim();
                        if (cand.isEmpty()) continue;
                        int candStar = cand.indexOf('*');
                        String candId = candStar >= 0 ? cand.substring(0, candStar).trim() : cand;
                        int candCnt = candStar >= 0 ? Integer.parseInt(cand.substring(candStar + 1).trim()) : 1;
                        parsedOutputs.add(new MachineOutput(candId, candCnt));
                        if (chosen == null && !candId.contains(":small_") && !candId.contains(":tiny_") && !candId.endsWith(":stone_dust")) {
                            chosen = cand;
                        }
                    }
                    if (parsedOutputs.isEmpty()) continue;
                    MachineOutput primary = parsedOutputs.get(0);
                    if (chosen != null) {
                        int star = chosen.indexOf('*');
                        outId = star >= 0 ? chosen.substring(0, star).trim() : chosen.trim();
                        outCnt = star >= 0 ? Integer.parseInt(chosen.substring(star + 1).trim()) : 1;
                        // Place the chosen primary output first while preserving all secondary outputs.
                        for (int pi = 0; pi < parsedOutputs.size(); pi++) {
                            MachineOutput mo = parsedOutputs.get(pi);
                            if (mo.itemId().equals(outId) && mo.count() == outCnt && pi > 0) {
                                parsedOutputs.remove(pi);
                                parsedOutputs.add(0, mo);
                                break;
                            }
                        }
                    } else {
                        outId = primary.itemId();
                        outCnt = primary.count();
                    }
                    energy = Long.parseLong(parts[3]);
                    duration = Integer.parseInt(parts[4]);
                    heat = parts.length > 5 ? Integer.parseInt(parts[5]) : 0;
                    hardness = parts.length > 6 ? Integer.parseInt(parts[6]) : 0;
                    fluid = parts.length > 7 ? Integer.parseInt(parts[7]) : 0;
                } else {
                    outCnt = Integer.parseInt(parts[3]);
                    parsedOutputs.add(new MachineOutput(outId, outCnt));
                    energy = Long.parseLong(parts[4]);
                    duration = Integer.parseInt(parts[5]);
                    heat = parts.length > 6 ? Integer.parseInt(parts[6]) : 0;
                    hardness = parts.length > 7 ? Integer.parseInt(parts[7]) : 0;
                    fluid = parts.length > 8 ? Integer.parseInt(parts[8]) : 0;
                }
                String key = inId + ":" + inCnt;
                if (seen.add(key)) {
                    out.add(new MachineRecipe(inId, inCnt, outId, outCnt, energy, duration, heat, hardness, fluid));
                    multiOut.add(new MultiOutputRecipe(inId, inCnt, parsedOutputs, energy, duration, heat, hardness, fluid));
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read " + resourcePath, ex);
        } finally {
            try { reader.close(); } catch (IOException ignored) { }
        }
    }

    private static MachineRecipe recipe(String input, String output, int outputCount, long energy, int duration) {
        return new MachineRecipe(input, output, outputCount, energy, duration);
    }

    private static List<MachineRecipe> extraMacerator() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("minecraft:raw_iron", "ic2port:crushed_iron", 2, 600, 300));
        list.add(recipe("minecraft:raw_copper", "ic2port:crushed_copper", 2, 600, 300));
        list.add(recipe("minecraft:raw_gold", "ic2port:crushed_gold", 2, 600, 300));
        list.add(recipe("ic2port:raw_tin", "ic2port:crushed_tin", 2, 600, 300));
        list.add(recipe("ic2port:raw_lead", "ic2port:crushed_lead", 2, 600, 300));
        list.add(recipe("ic2port:raw_silver", "ic2port:crushed_silver", 2, 600, 300));
        list.add(recipe("ic2port:raw_uranium", "ic2port:crushed_uranium", 2, 600, 300));
        return list;
    }

    private static List<MachineRecipe> extraCompressor() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(new MachineRecipe("minecraft:raw_iron", 9, "minecraft:raw_iron_block", 1, 600, 300));
        list.add(new MachineRecipe("minecraft:raw_copper", 9, "minecraft:raw_copper_block", 1, 600, 300));
        list.add(new MachineRecipe("minecraft:raw_gold", 9, "minecraft:raw_gold_block", 1, 600, 300));
        list.add(new MachineRecipe("ic2port:raw_tin", 9, "ic2port:raw_tin_block", 1, 600, 300));
        list.add(new MachineRecipe("ic2port:raw_lead", 9, "ic2port:raw_lead_block", 1, 600, 300));
        list.add(new MachineRecipe("ic2port:raw_silver", 9, "ic2port:raw_silver_block", 1, 600, 300));
        list.add(new MachineRecipe("ic2port:raw_uranium", 9, "ic2port:raw_uranium_block", 1, 600, 300));
        return list;
    }

    private static List<MachineRecipe> extraExtractor() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("ic2port:sticky_resin", "ic2port:rubber", 3, 600, 300));
        list.add(recipe("ic2port:oil_berry", "ic2port:resin", 1, 600, 300));
        return list;
    }

    private static List<MachineRecipe> extraElectricFurnace() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("minecraft:raw_iron", "minecraft:iron_ingot", 1, 300, 100));
        list.add(recipe("minecraft:raw_copper", "minecraft:copper_ingot", 1, 300, 100));
        list.add(recipe("minecraft:copper_ore", "minecraft:copper_ingot", 1, 300, 100));
        list.add(recipe("minecraft:deepslate_copper_ore", "minecraft:copper_ingot", 1, 300, 100));
        list.add(recipe("ic2port:copper_ore", "minecraft:copper_ingot", 1, 300, 100));
        list.add(recipe("ic2port:resin", "ic2port:rubber", 1, 300, 100));
        list.add(recipe("ic2port:sticky_resin", "ic2port:rubber", 1, 300, 100));
        list.add(recipe("minecraft:raw_gold", "minecraft:gold_ingot", 1, 300, 100));
        list.add(recipe("ic2port:raw_tin", "ic2port:tin_ingot", 1, 300, 100));
        list.add(recipe("ic2port:raw_lead", "ic2port:lead_ingot", 1, 300, 100));
        list.add(recipe("ic2port:raw_silver", "ic2port:silver_ingot", 1, 300, 100));
        list.add(recipe("ic2port:raw_uranium", "ic2port:uranium_ingot", 1, 300, 100));
        list.add(recipe("ic2port:deepslate_tin_ore", "ic2port:tin_ingot", 1, 300, 100));
        list.add(recipe("ic2port:deepslate_lead_ore", "ic2port:lead_ingot", 1, 300, 100));
        list.add(recipe("ic2port:silver_ore", "ic2port:silver_ingot", 1, 300, 100));
        list.add(recipe("ic2port:uranium_ore", "ic2port:uranium_ingot", 1, 300, 100));
        list.add(recipe("ic2port:deepslate_silver_ore", "ic2port:silver_ingot", 1, 300, 100));
        list.add(recipe("ic2port:deepslate_uranium_ore", "ic2port:uranium_ingot", 1, 300, 100));
        list.add(recipe("ic2port:uranium_dust", "ic2port:uranium_ingot", 1, 300, 100));
        list.add(recipe("minecraft:sand", "minecraft:glass", 1, 300, 100));
        list.add(recipe("minecraft:cobblestone", "minecraft:stone", 1, 300, 100));
        list.add(recipe("minecraft:clay_ball", "minecraft:brick", 1, 300, 100));
        return list;
    }

    private static RecipeBook oreWasherFallback() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        String[][] washed = {
                {"ic2port:crushed_iron", "ic2port:purified_iron"},
                {"ic2port:crushed_copper", "ic2port:purified_copper"},
                {"ic2port:crushed_tin", "ic2port:purified_tin"},
                {"ic2port:crushed_lead", "ic2port:purified_lead"},
                {"ic2port:crushed_silver", "ic2port:purified_silver"},
                {"ic2port:crushed_gold", "ic2port:purified_gold"},
                {"ic2port:crushed_uranium", "ic2port:purified_uranium"},
        };
        for (String[] row : washed) list.add(recipe(row[0], row[1], 1, 400, 200));
        return new RecipeBook(list);
    }

    private static RecipeBook thermalCentrifugeFallback() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        String[][] rows = {
                {"ic2port:purified_iron", "ic2port:iron_dust"},
                {"ic2port:purified_copper", "ic2port:copper_dust"},
                {"ic2port:purified_tin", "ic2port:tin_dust"},
                {"ic2port:purified_lead", "ic2port:lead_dust"},
                {"ic2port:purified_silver", "ic2port:silver_dust"},
                {"ic2port:purified_gold", "ic2port:gold_dust"},
                {"ic2port:purified_uranium", "ic2port:uranium_dust"},
        };
        for (String[] row : rows) list.add(recipe(row[0], row[1], 1, 600, 200));
        return new RecipeBook(list);
    }

    private static RecipeBook recycler() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        String[] scraps = {"minecraft:cobblestone", "minecraft:dirt", "minecraft:gravel",
                "minecraft:sand", "minecraft:netherrack", "minecraft:oak_leaves"};
        for (String item : scraps) list.add(recipe(item, "ic2port:scrap", 1, 45, 45));
        return new RecipeBook(list);
    }

    private static RecipeBook canner() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("ic2port:empty_cell", "ic2port:water_cell", 1, 100, 50));
        list.add(recipe("ic2port:fuel_can_empty", "ic2port:fuel_can_full", 1, 200, 100));
        list.add(recipe("ic2port:tin_can", "ic2port:filled_tin_can", 1, 100, 50));
        return new RecipeBook(list);
    }

    private static RecipeBook centrifuge() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("ic2port:uranium_dust", "ic2port:uranium_238", 1, 800, 200));
        list.add(recipe("ic2port:lava_cell", "ic2port:copper_dust", 1, 600, 150));
        return new RecipeBook(list);
    }

    private static RecipeBook massFabricator() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("ic2port:scrap", "ic2port:uu_matter", 1, 10_000, 200));
        list.add(recipe("ic2port:scrap_box", "ic2port:uu_matter", 1, 2_000, 100));
        return new RecipeBook(list);
    }

    private static RecipeBook matterGenerator() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("ic2port:scrap", "ic2port:uu_matter", 1, 10_000, 200));
        return new RecipeBook(list);
    }

    private static RecipeBook replicator() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("ic2port:uu_matter", "ic2port:iridium_ore", 1, 20_000, 400));
        return new RecipeBook(list);
    }

    private static RecipeBook oreProcessor() {
        List<MachineRecipe> list = new ArrayList<MachineRecipe>();
        list.add(recipe("minecraft:raw_iron", "ic2port:crushed_iron", 2, 40, 40));
        list.add(recipe("minecraft:raw_copper", "ic2port:crushed_copper", 2, 40, 40));
        list.add(recipe("minecraft:raw_gold", "ic2port:crushed_gold", 2, 40, 40));
        list.add(recipe("ic2port:raw_tin", "ic2port:crushed_tin", 2, 40, 40));
        list.add(recipe("ic2port:raw_lead", "ic2port:crushed_lead", 2, 40, 40));
        list.add(recipe("ic2port:raw_silver", "ic2port:crushed_silver", 2, 40, 40));
        list.add(recipe("ic2port:raw_uranium", "ic2port:crushed_uranium", 2, 40, 40));
        return new RecipeBook(list);
    }
}
