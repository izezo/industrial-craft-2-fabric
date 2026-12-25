package com.ic2port.fabric.v26.recipe;

import com.ic2port.core.machine.MultiOutputRecipeBooks;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.recipe.MultiOutputRecipe;
import com.ic2port.core.recipe.MultiOutputRecipeBook;
import com.ic2port.core.recipe.RecipeBook;
import com.ic2port.core.recipe.ReplicationRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Version-gated native Minecraft 1.21+ and 26.x machine recipe integrations.
 *
 * <p>Every candidate recipe is only activated when its input and all output items
 * exist in the running Minecraft item registry and do not duplicate an existing base
 * recipe in {@link RecipeBooks} or {@link MultiOutputRecipeBooks}.</p>
 */
public final class ModernVanillaCompat26 {
    private static final Logger LOGGER = LoggerFactory.getLogger("ic2port");

    private static volatile boolean initialized;
    private static Map<String, RecipeBook> singleBooks = Collections.emptyMap();
    private static Map<String, MultiOutputRecipeBook> multiBooks = Collections.emptyMap();
    private static Map<String, List<MachineRecipe>> addedSingle = Collections.emptyMap();
    private static Map<String, List<MultiOutputRecipe>> addedMulti = Collections.emptyMap();
    private static Map<String, Integer> replicationCosts = Collections.emptyMap();
    private static Map<String, Long> replicationEnergyCosts = Collections.emptyMap();
    private static int addedSingleCount;
    private static int addedMultiCount;
    private static int addedReplicationCount;

    private ModernVanillaCompat26() { }

    public static synchronized void initialize() {
        if (initialized) return;
        Map<String, List<MachineRecipe>> singleCandidates = buildSingleCandidates();
        Map<String, List<MultiOutputRecipe>> multiCandidates = buildMultiCandidates();

        Map<String, RecipeBook> nextSingleBooks = new LinkedHashMap<>();
        Map<String, List<MachineRecipe>> nextAddedSingle = new LinkedHashMap<>();
        int totalSingle = 0;

        for (String id : RecipeBooks.ids()) {
            RecipeBook base = RecipeBooks.book(id);
            if (base == null) continue;
            if ("metal_former".equals(id)) continue; // aliases metal_former_rolling below
            List<MachineRecipe> candidates = singleCandidates.get(id);
            if (candidates == null || candidates.isEmpty()) {
                nextSingleBooks.put(id, base);
                continue;
            }
            List<MachineRecipe> merged = new ArrayList<>(base.all());
            List<MachineRecipe> extras = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (MachineRecipe r : merged) {
                seen.add(r.input() + ":" + r.inputCount());
            }
            for (MachineRecipe r : candidates) {
                if (!itemExists(r.input()) || !itemExists(r.output())) continue;
                String key = r.input() + ":" + r.inputCount();
                if (seen.add(key)) {
                    merged.add(r);
                    extras.add(r);
                    totalSingle++;
                }
            }
            if (!extras.isEmpty()) {
                nextSingleBooks.put(id, new RecipeBook(merged));
                nextAddedSingle.put(id, Collections.unmodifiableList(extras));
            } else {
                nextSingleBooks.put(id, base);
            }
        }
        RecipeBook rolling = nextSingleBooks.get("metal_former_rolling");
        if (rolling != null) {
            nextSingleBooks.put("metal_former", rolling);
        }

        Map<String, MultiOutputRecipeBook> nextMultiBooks = new LinkedHashMap<>();
        Map<String, List<MultiOutputRecipe>> nextAddedMulti = new LinkedHashMap<>();
        int totalMulti = 0;

        for (String id : MultiOutputRecipeBooks.ids()) {
            MultiOutputRecipeBook base = MultiOutputRecipeBooks.book(id);
            if (base == null) continue;
            List<MultiOutputRecipe> candidates = multiCandidates.get(id);
            if (candidates == null || candidates.isEmpty()) {
                nextMultiBooks.put(id, base);
                continue;
            }
            List<MultiOutputRecipe> merged = new ArrayList<>(base.all());
            List<MultiOutputRecipe> extras = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (MultiOutputRecipe r : merged) {
                seen.add(r.input() + ":" + r.inputCount());
            }
            for (MultiOutputRecipe r : candidates) {
                if (!itemExists(r.input())) continue;
                boolean allOutputsExist = true;
                for (MachineOutput out : r.outputs()) {
                    if (!itemExists(out.itemId())) {
                        allOutputsExist = false;
                        break;
                    }
                }
                if (!allOutputsExist) continue;
                String key = r.input() + ":" + r.inputCount();
                if (seen.add(key)) {
                    merged.add(r);
                    extras.add(r);
                    totalMulti++;
                }
            }
            if (!extras.isEmpty()) {
                nextMultiBooks.put(id, new MultiOutputRecipeBook(merged));
                nextAddedMulti.put(id, Collections.unmodifiableList(extras));
            } else {
                nextMultiBooks.put(id, base);
            }
        }

        Map<String, Integer> nextRepCosts = new LinkedHashMap<>();
        Map<String, Long> nextRepEnergy = new LinkedHashMap<>();
        for (String repId : ReplicationRecipes.allReplicatable()) {
            nextRepCosts.put(repId, ReplicationRecipes.getCost(repId));
            nextRepEnergy.put(repId, ReplicationRecipes.getEnergyCost(repId));
        }
        int totalRep = 0;
        for (Map.Entry<String, Integer> e : buildModernReplicationCandidates().entrySet()) {
            String repId = e.getKey();
            int uuMb = e.getValue();
            if (uuMb <= 0 || nextRepCosts.containsKey(repId) || !itemExists(repId)) continue;
            nextRepCosts.put(repId, uuMb);
            nextRepEnergy.put(repId, Math.max(6400L, 64L * (100L + uuMb * 10L)));
            totalRep++;
        }

        singleBooks = Collections.unmodifiableMap(nextSingleBooks);
        multiBooks = Collections.unmodifiableMap(nextMultiBooks);
        addedSingle = Collections.unmodifiableMap(nextAddedSingle);
        addedMulti = Collections.unmodifiableMap(nextAddedMulti);
        replicationCosts = Collections.unmodifiableMap(nextRepCosts);
        replicationEnergyCosts = Collections.unmodifiableMap(nextRepEnergy);
        addedSingleCount = totalSingle;
        addedMultiCount = totalMulti;
        addedReplicationCount = totalRep;
        initialized = true;
        LOGGER.info("ic2port modern compat: activated {} single + {} multi-output + {} replication native recipes",
                totalSingle, totalMulti, totalRep);
    }

    private static void ensureInitialized() {
        if (!initialized) {
            initialize();
        }
    }

    public static RecipeBook book(String bookId) {
        if (bookId == null) return null;
        ensureInitialized();
        RecipeBook book = singleBooks.get(bookId);
        return book != null ? book : RecipeBooks.book(bookId);
    }

    public static RecipeBook bookForMachine(String machineId, RecipeBook fallback) {
        if (machineId == null) return fallback;
        ensureInitialized();
        RecipeBook book = singleBooks.get(machineId);
        return book != null ? book : fallback;
    }

    public static MultiOutputRecipeBook multiBook(String bookId) {
        if (bookId == null) return null;
        ensureInitialized();
        MultiOutputRecipeBook book = multiBooks.get(bookId);
        return book != null ? book : MultiOutputRecipeBooks.book(bookId);
    }

    public static int addedSingleRecipeCount() {
        ensureInitialized();
        return addedSingleCount;
    }

    public static int addedMultiRecipeCount() {
        ensureInitialized();
        return addedMultiCount;
    }

    public static Map<String, List<MachineRecipe>> addedSingleRecipesByBook() {
        ensureInitialized();
        return addedSingle;
    }

    public static Map<String, List<MultiOutputRecipe>> addedMultiRecipesByBook() {
        ensureInitialized();
        return addedMulti;
    }

    public static boolean canReplicate(String itemId) {
        if (itemId == null) return false;
        ensureInitialized();
        return replicationCosts.containsKey(itemId);
    }

    public static int getReplicationCost(String itemId) {
        if (itemId == null) return 0;
        ensureInitialized();
        Integer cost = replicationCosts.get(itemId);
        return cost == null ? 0 : cost;
    }

    public static long getReplicationEnergyCost(String itemId) {
        if (itemId == null) return 0L;
        ensureInitialized();
        Long cost = replicationEnergyCosts.get(itemId);
        return cost == null ? 0L : cost;
    }

    public static Map<String, Integer> allReplicationCosts() {
        ensureInitialized();
        return replicationCosts;
    }

    public static int addedReplicationCount() {
        ensureInitialized();
        return addedReplicationCount;
    }

    private static boolean itemExists(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed != null && BuiltInRegistries.ITEM.containsKey(parsed);
    }

    private static void add(Map<String, List<MachineRecipe>> map, String bookId, MachineRecipe recipe) {
        map.computeIfAbsent(bookId, k -> new ArrayList<>()).add(recipe);
    }

    private static void addMulti(Map<String, List<MultiOutputRecipe>> map, String bookId, MultiOutputRecipe recipe) {
        map.computeIfAbsent(bookId, k -> new ArrayList<>()).add(recipe);
    }

    private static Map<String, List<MachineRecipe>> buildSingleCandidates() {
        Map<String, List<MachineRecipe>> map = new LinkedHashMap<>();

        // 1.21 Tricky Trials
        add(map, "macerator", new MachineRecipe("minecraft:breeze_rod", 1, "minecraft:wind_charge", 6, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:polished_tuff", 1, "minecraft:gravel", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:tuff_bricks", 1, "minecraft:gravel", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:chiseled_tuff", 1, "minecraft:gravel", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:chiseled_tuff_bricks", 1, "minecraft:gravel", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:copper_grate", 1, "ic2port:copper_dust", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:chiseled_copper", 1, "ic2port:copper_dust", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:copper_bulb", 1, "ic2port:copper_dust", 6, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:copper_door", 1, "ic2port:copper_dust", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:copper_trapdoor", 1, "ic2port:copper_dust", 3, 600, 300));
        add(map, "compressor", new MachineRecipe("minecraft:wind_charge", 6, "minecraft:breeze_rod", 1, 600, 300));

        // 1.21.4 The Garden Awakens (Pale Garden)
        add(map, "extractor", new MachineRecipe("minecraft:resin_clump", 1, "ic2port:rubber", 1, 600, 300));
        add(map, "extractor", new MachineRecipe("minecraft:resin_block", 1, "ic2port:rubber", 9, 600, 300));
        add(map, "extractor", new MachineRecipe("minecraft:resin_bricks", 1, "minecraft:resin_brick", 4, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:resin_block", 1, "minecraft:resin_clump", 9, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:pale_oak_leaves", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:pale_oak_sapling", 4, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:pale_moss_block", 4, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:pale_moss_carpet", 16, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:pale_hanging_moss", 16, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:open_eyeblossom", 1, "minecraft:orange_dye", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:closed_eyeblossom", 1, "minecraft:gray_dye", 2, 600, 300));
        add(map, "compressor", new MachineRecipe("minecraft:resin_clump", 9, "minecraft:resin_block", 1, 600, 300));
        add(map, "compressor", new MachineRecipe("minecraft:resin_brick", 4, "minecraft:resin_bricks", 1, 600, 300));
        add(map, "block_cutter", new MachineRecipe("minecraft:pale_oak_log", 1, "minecraft:pale_oak_planks", 6, 21600, 450, 0, 1, 0));
        add(map, "block_cutter", new MachineRecipe("minecraft:stripped_pale_oak_log", 1, "minecraft:pale_oak_planks", 6, 21600, 450, 0, 1, 0));
        add(map, "block_cutter", new MachineRecipe("minecraft:pale_oak_planks", 2, "minecraft:stick", 6, 21600, 450, 0, 1, 0));

        // 1.21.5 Spring to Life
        add(map, "macerator", new MachineRecipe("minecraft:leaf_litter", 16, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:wildflowers", 16, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:bush", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:firefly_bush", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:short_dry_grass", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:tall_dry_grass", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:cactus_flower", 1, "minecraft:pink_dye", 2, 600, 300));

        // 1.21.9-1.21.11 The Copper Age
        add(map, "macerator", new MachineRecipe("minecraft:copper_nugget", 1, "ic2port:small_copper_dust", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:copper_bars", 1, "ic2port:small_copper_dust", 3, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:copper_chain", 1, "ic2port:copper_dust", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:copper_lantern", 1, "ic2port:small_copper_dust", 8, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:copper_chest", 1, "ic2port:copper_dust", 8, 600, 300));
        add(map, "compressor", new MachineRecipe("minecraft:copper_nugget", 9, "minecraft:copper_ingot", 1, 600, 300));

        // 26.2 Sulfur & Cinnabar
        add(map, "macerator", new MachineRecipe("minecraft:sulfur", 1, "ic2port:sulfur_dust", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:potent_sulfur", 1, "ic2port:sulfur_dust", 4, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:sulfur_spike", 1, "ic2port:sulfur_dust", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:polished_sulfur", 1, "ic2port:sulfur_dust", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:sulfur_bricks", 1, "ic2port:sulfur_dust", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:chiseled_sulfur", 1, "ic2port:sulfur_dust", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:cinnabar", 1, "minecraft:redstone", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:polished_cinnabar", 1, "minecraft:redstone", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:cinnabar_bricks", 1, "minecraft:redstone", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:chiseled_cinnabar", 1, "minecraft:redstone", 2, 600, 300));
        add(map, "compressor", new MachineRecipe("ic2port:sulfur_dust", 4, "minecraft:sulfur", 1, 600, 300));

        // 26.3 Poplar Forest
        add(map, "block_cutter", new MachineRecipe("minecraft:poplar_log", 1, "minecraft:poplar_planks", 6, 21600, 450, 0, 1, 0));
        add(map, "block_cutter", new MachineRecipe("minecraft:stripped_poplar_log", 1, "minecraft:poplar_planks", 6, 21600, 450, 0, 1, 0));
        add(map, "block_cutter", new MachineRecipe("minecraft:poplar_planks", 2, "minecraft:stick", 6, 21600, 450, 0, 1, 0));
        add(map, "macerator", new MachineRecipe("minecraft:orange_poplar_leaves", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:red_poplar_leaves", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:yellow_poplar_leaves", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:poplar_sapling", 4, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:red_shrub", 8, "ic2port:bio_chaff", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:shelf_mushroom", 8, "ic2port:bio_chaff", 1, 600, 300));

        // 26.4.1 Frostbite / Ice & Calcite
        add(map, "macerator", new MachineRecipe("minecraft:ice_crystal", 1, "minecraft:snowball", 4, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:brittle_ice", 1, "minecraft:snowball", 1, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:icicle", 1, "minecraft:snowball", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:packed_ice_bricks", 1, "minecraft:snowball", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:chiseled_packed_ice", 1, "minecraft:snowball", 2, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:polished_calcite", 1, "minecraft:bone_meal", 4, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:calcite_pillar", 1, "minecraft:bone_meal", 4, 600, 300));
        add(map, "macerator", new MachineRecipe("minecraft:polished_calcite_bricks", 1, "minecraft:bone_meal", 4, 600, 300));
        add(map, "extractor", new MachineRecipe("minecraft:snow_bricks", 1, "minecraft:snowball", 4, 600, 300));
        add(map, "compressor", new MachineRecipe("minecraft:ice_crystal", 4, "minecraft:packed_ice", 1, 600, 300));
        add(map, "compressor", new MachineRecipe("minecraft:brittle_ice", 2, "minecraft:ice", 1, 600, 300));
        add(map, "compressor", new MachineRecipe("minecraft:icicle", 4, "minecraft:ice", 1, 600, 300));

        return map;
    }

    private static Map<String, List<MultiOutputRecipe>> buildMultiCandidates() {
        Map<String, List<MultiOutputRecipe>> map = new LinkedHashMap<>();

        // 26.2 Cinnabar thermal processing (HgS -> redstone + small sulfur dust)
        addMulti(map, "thermal_centrifuge", new MultiOutputRecipe(
                "minecraft:cinnabar", 1,
                List.of(
                        new MachineOutput("minecraft:redstone", 2),
                        new MachineOutput("ic2port:small_sulfur_dust", 3)
                ),
                24000, 500, 1000, 0, 0));

        return map;
    }

    private static Map<String, Integer> buildModernReplicationCandidates() {
        Map<String, Integer> map = new LinkedHashMap<>();

        // 1.16-1.20.1 modern vanilla & IC2 raw/deepslate items
        map.put("minecraft:ancient_debris", 45);
        map.put("minecraft:netherite_scrap", 40);
        map.put("minecraft:netherite_ingot", 180);
        map.put("minecraft:raw_iron", 1);
        map.put("minecraft:raw_copper", 1);
        map.put("minecraft:raw_gold", 2);
        map.put("ic2port:raw_tin", 1);
        map.put("ic2port:raw_lead", 1);
        map.put("ic2port:raw_silver", 2);
        map.put("ic2port:raw_uranium", 25);
        map.put("minecraft:deepslate", 1);
        map.put("minecraft:cobbled_deepslate", 1);
        map.put("minecraft:tuff", 1);
        map.put("minecraft:calcite", 1);
        map.put("minecraft:blackstone", 1);
        map.put("minecraft:basalt", 1);
        map.put("minecraft:crying_obsidian", 6);
        map.put("minecraft:amethyst_shard", 3);
        map.put("minecraft:amethyst_block", 12);
        map.put("minecraft:honeycomb", 2);
        map.put("minecraft:phantom_membrane", 12);
        map.put("minecraft:nautilus_shell", 25);
        map.put("minecraft:heart_of_the_sea", 80);
        map.put("minecraft:shulker_shell", 30);
        map.put("minecraft:turtle_scute", 10);
        map.put("minecraft:armadillo_scute", 10);
        map.put("minecraft:echo_shard", 40);
        map.put("minecraft:crimson_stem", 2);
        map.put("minecraft:warped_stem", 2);
        map.put("minecraft:mangrove_log", 2);
        map.put("minecraft:cherry_log", 2);
        map.put("minecraft:cherry_sapling", 2);
        map.put("minecraft:mangrove_propagule", 2);
        map.put("minecraft:bamboo", 1);
        map.put("minecraft:moss_block", 1);
        map.put("minecraft:glow_ink_sac", 4);
        map.put("minecraft:dripstone_block", 1);
        map.put("minecraft:pointed_dripstone", 1);
        map.put("minecraft:deepslate_iron_ore", 1);
        map.put("minecraft:deepslate_copper_ore", 1);
        map.put("minecraft:deepslate_gold_ore", 3);
        map.put("minecraft:deepslate_diamond_ore", 10);
        map.put("minecraft:deepslate_emerald_ore", 15);
        map.put("minecraft:deepslate_redstone_ore", 2);
        map.put("minecraft:deepslate_lapis_ore", 2);
        map.put("minecraft:deepslate_coal_ore", 1);
        map.put("ic2port:deepslate_tin_ore", 2);
        map.put("ic2port:deepslate_lead_ore", 2);
        map.put("ic2port:deepslate_silver_ore", 3);
        map.put("ic2port:deepslate_uranium_ore", 25);
        map.put("ic2port:deepslate_iridium_ore", 120);

        // 1.21 Tricky Trials
        map.put("minecraft:breeze_rod", 200);
        map.put("minecraft:wind_charge", 35);
        map.put("minecraft:heavy_core", 350);
        map.put("minecraft:trial_key", 60);
        map.put("minecraft:ominous_trial_key", 120);

        // 1.21.4 Pale Garden
        map.put("minecraft:resin_clump", 2);
        map.put("minecraft:resin_block", 18);
        map.put("minecraft:pale_oak_log", 2);
        map.put("minecraft:pale_oak_sapling", 2);
        map.put("minecraft:pale_moss_block", 1);
        map.put("minecraft:open_eyeblossom", 2);
        map.put("minecraft:closed_eyeblossom", 2);

        // 1.21.5 Spring to Life
        map.put("minecraft:leaf_litter", 1);
        map.put("minecraft:wildflowers", 2);
        map.put("minecraft:firefly_bush", 2);
        map.put("minecraft:cactus_flower", 2);

        // 1.21.6-1.21.11 Happy Ghast & Copper Age
        map.put("minecraft:dried_ghast", 150);
        map.put("minecraft:copper_nugget", 1);

        // 26.2-26.4.1
        map.put("minecraft:sulfur", 3);
        map.put("minecraft:potent_sulfur", 6);
        map.put("minecraft:sulfur_spike", 2);
        map.put("minecraft:cinnabar", 4);
        map.put("minecraft:poplar_log", 2);
        map.put("minecraft:poplar_sapling", 2);
        map.put("minecraft:shelf_mushroom", 3);
        map.put("minecraft:ice_crystal", 4);
        map.put("minecraft:brittle_ice", 1);
        map.put("minecraft:icicle", 2);
        map.put("minecraft:ice_ball", 2);

        return map;
    }
}
