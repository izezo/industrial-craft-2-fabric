package com.ic2port.core.crop;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registry of all crop specifications. */
public final class CropRegistry {
    private static final Map<String, CropSpec> CROPS = new LinkedHashMap<String, CropSpec>();

    static {
        register("wheat", 3, 3, 3, new String[]{"minecraft:wheat"}, 7, 1);
        register("reed", 2, 4, 2, new String[]{"minecraft:sugar_cane"}, 7, 2);
        register("cactus", 2, 3, 4, new String[]{"minecraft:cactus"}, 7, 3);
        register("melon", 3, 4, 2, new String[]{"minecraft:melon_slice"}, 7, 2);
        register("pumpkin", 3, 4, 2, new String[]{"minecraft:pumpkin"}, 7, 1);
        register("cocoa", 2, 3, 3, new String[]{"minecraft:cocoa_beans"}, 7, 3);
        register("ferru", 4, 4, 3, new String[]{"ic2port:small_iron_dust"}, 7, 6);
        register("aurel", 4, 4, 3, new String[]{"ic2port:small_gold_dust"}, 7, 8);
        register("cyprium", 4, 4, 3, new String[]{"ic2port:small_copper_dust"}, 7, 6);
        register("stannum", 4, 4, 3, new String[]{"ic2port:small_tin_dust"}, 7, 6);
        register("argentum", 3, 4, 3, new String[]{"ic2port:small_silver_dust"}, 7, 7);
        register("plumbum", 3, 3, 4, new String[]{"ic2port:small_lead_dust"}, 7, 6);
        register("vine", 3, 2, 4, new String[]{"minecraft:vine"}, 7, 3);
        register("carnation", 2, 3, 4, new String[]{"minecraft:pink_tulip"}, 7, 2);
        register("coffee", 3, 4, 2, new String[]{"ic2port:coffee_beans"}, 7, 7);
        register("hops", 3, 3, 3, new String[]{"ic2port:hops"}, 7, 5);
        register("tulip", 2, 3, 4, new String[]{"minecraft:orange_tulip"}, 7, 2);
        register("blackthorn", 2, 4, 4, new String[]{"minecraft:sweet_berries"}, 7, 2);
        register("venomilia", 2, 2, 5, new String[]{"ic2port:grin_powder"}, 7, 3);
        register("stickreed", 3, 4, 3, new String[]{"ic2port:resin"}, 7, 4);
        register("terra_wart", 2, 4, 4, new String[]{"ic2port:terra_wart"}, 7, 5);
        register("milk_wart", 2, 3, 4, new String[]{"ic2port:milk_wart"}, 7, 5);
        register("bobs_yer_uncle_ranks_berry", 2, 4, 3, new String[]{"ic2port:bobs_yer_uncle_ranks_berry", "minecraft:emerald"}, 7, 11);
        register("oil_berry", 2, 4, 3, new String[]{"ic2port:oil_berry"}, 7, 9);
        register("red_wheat", 3, 3, 3, new String[]{"minecraft:redstone", "minecraft:wheat"}, 7, 6);
        register("nether_wart", 2, 3, 4, new String[]{"minecraft:nether_wart"}, 7, 5);
        register("brown_mushroom", 2, 3, 4, new String[]{"minecraft:brown_mushroom"}, 7, 2);
        register("red_mushroom", 2, 3, 4, new String[]{"minecraft:red_mushroom"}, 7, 2);
        register("carrot", 3, 3, 3, new String[]{"minecraft:carrot"}, 7, 2);
        register("potato", 3, 3, 3, new String[]{"minecraft:potato"}, 7, 2);
        register("dandelion", 2, 3, 4, new String[]{"minecraft:dandelion"}, 7, 2);
        register("rose", 2, 3, 4, new String[]{"minecraft:poppy"}, 7, 2);
    }

    private CropRegistry() { }

    private static void register(String id, int growthGain, int gainGain, int resistanceGain,
                                  String[] drops, int maxGrowthStage, int tier) {
        CROPS.put(id, new CropSpec(id, growthGain, gainGain, resistanceGain, drops, maxGrowthStage, tier, new String[0]));
    }

    public static CropSpec find(String id) { return CROPS.get(id); }
    public static List<CropSpec> all() { return new ArrayList<CropSpec>(CROPS.values()); }

    public static String randomCropNearTier(int targetTier, java.util.Random random) {
        List<CropSpec> candidates = new ArrayList<CropSpec>();
        for (CropSpec spec : CROPS.values()) {
            if (Math.abs(spec.tier() - targetTier) <= 2) {
                candidates.add(spec);
            }
        }
        if (candidates.isEmpty()) return randomCrop(random);
        return candidates.get(random.nextInt(candidates.size())).id();
    }

    public static String randomCrop(java.util.Random random) {
        List<String> ids = new ArrayList<String>(CROPS.keySet());
        return ids.isEmpty() ? "wheat" : ids.get(random.nextInt(ids.size()));
    }
}
