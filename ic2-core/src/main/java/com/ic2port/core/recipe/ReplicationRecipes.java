package com.ic2port.core.recipe;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Replication costs for UU-Matter system.
 * Loads IC2 Experimental 2.8.222-ex112 values from {@code /ic2port/recipes/uu_values.tsv}
 * merged over baseline defaults.
 */
public final class ReplicationRecipes {
    private static final Map<String, Integer> COSTS = new HashMap<String, Integer>();
    private static final Map<String, Long> ENERGY_COSTS = new HashMap<String, Long>();

    static {
        // Ores (authentic IC2 mB)
        add("minecraft:iron_ore", 2);
        add("minecraft:gold_ore", 4);
        add("minecraft:diamond_ore", 10);
        add("minecraft:emerald_ore", 15);
        add("minecraft:redstone_ore", 10);
        add("minecraft:lapis_ore", 12);
        add("minecraft:coal_ore", 2);

        // Raw materials
        add("minecraft:iron_ingot", 1);
        add("minecraft:gold_ingot", 2);
        add("minecraft:diamond", 5);
        add("minecraft:emerald", 6);
        add("minecraft:redstone", 1);
        add("minecraft:lapis_lazuli", 1);
        add("minecraft:coal", 1);
        add("minecraft:quartz", 1);

        // IC2 materials
        add("minecraft:copper_ingot", 1);
        add("ic2port:tin_ingot", 1);
        add("ic2port:silver_ingot", 2);
        add("ic2port:lead_ingot", 1);
        add("ic2port:iridium_ore", 120);
        add("ic2port:iridium_plate", 500);

        // Mob drops (balanced IC2-style costs)
        add("minecraft:ender_pearl", 20);
        add("minecraft:blaze_rod", 20);
        add("minecraft:ghast_tear", 30);
        add("minecraft:slime_ball", 8);
        add("minecraft:leather", 4);
        add("minecraft:bone", 1);

        // Plants (low cost)
        add("minecraft:wheat_seeds", 5);
        add("minecraft:pumpkin_seeds", 10);
        add("minecraft:melon_seeds", 10);
        add("minecraft:carrot", 15);
        add("minecraft:potato", 15);
        add("minecraft:beetroot_seeds", 10);
        loadTsv("/ic2port/recipes/uu_values.tsv");
    }

    private ReplicationRecipes() { }

    private static void add(String itemId, int uuMatterMillibuckets) {
        COSTS.put(itemId, uuMatterMillibuckets);
        ENERGY_COSTS.put(itemId, Math.max(6400L, 64L * (100L + uuMatterMillibuckets * 10L)));
    }

    private static void loadTsv(String resourcePath) {
        InputStream stream = ReplicationRecipes.class.getResourceAsStream(resourcePath);
        if (stream == null) return;
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\t");
                if (parts.length < 2) continue;
                String itemId = parts[0].trim();
                int uuMb = Integer.parseInt(parts[1].trim());
                if (uuMb > 0) {
                    long defaultEnergy = Math.max(6400L, 64L * (100L + uuMb * 10L));
                    long energy = parts.length > 2 ? Long.parseLong(parts[2].trim()) : defaultEnergy;
                    if (energy < 0L) energy = defaultEnergy;
                    COSTS.put(itemId, uuMb);
                    ENERGY_COSTS.put(itemId, energy);
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load " + resourcePath, ex);
        } finally {
            try { reader.close(); } catch (IOException ignored) { }
        }
    }

    /**
     * Get UU-Matter cost in millibuckets for an item.
     * Returns 0 if item cannot be replicated.
     */
    public static int getCost(String itemId) {
        Integer cost = COSTS.get(itemId);
        return cost == null ? 0 : cost;
    }

    /** Get total EU required to replicate this item once. */
    public static long getEnergyCost(String itemId) {
        Long cost = ENERGY_COSTS.get(itemId);
        return cost == null ? 0L : cost;
    }

    /** Check if item can be replicated. */
    public static boolean canReplicate(String itemId) {
        return COSTS.containsKey(itemId);
    }

    /** Get all replicatable item IDs. */
    public static Iterable<String> allReplicatable() {
        return Collections.unmodifiableSet(COSTS.keySet());
    }
}
