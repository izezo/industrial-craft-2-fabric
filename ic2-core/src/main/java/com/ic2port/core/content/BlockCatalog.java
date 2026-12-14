package com.ic2port.core.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Non-machine block catalog: ores, metal blocks and structural blocks. */
public final class BlockCatalog {
    public enum Kind { ORE, METAL_BLOCK, STRUCTURE }

    public static final class BlockDef {
        private final String id;
        private final Kind kind;
        private final float hardness;
        private final int miningLevel;

        BlockDef(String id, Kind kind, float hardness, int miningLevel) {
            this.id = id;
            this.kind = kind;
            this.hardness = hardness;
            this.miningLevel = miningLevel;
        }

        public String id() { return id; }
        public Kind kind() { return kind; }
        public float hardness() { return hardness; }
        public int miningLevel() { return miningLevel; }
    }

    private static final List<BlockDef> BLOCKS = new ArrayList<BlockDef>();

    private static void add(String id, Kind kind, float hardness, int miningLevel) {
        BLOCKS.add(new BlockDef(id, kind, hardness, miningLevel));
    }

    static {
        add("copper_ore", Kind.ORE, 3.0f, 1);
        add("tin_ore", Kind.ORE, 3.0f, 1);
        add("lead_ore", Kind.ORE, 3.0f, 1);
        add("uranium_ore", Kind.ORE, 3.5f, 2);
        add("silver_ore", Kind.ORE, 3.0f, 2);
        add("iridium_ore", Kind.ORE, 4.0f, 3);
        add("deepslate_tin_ore", Kind.ORE, 4.5f, 1);
        add("deepslate_lead_ore", Kind.ORE, 4.5f, 1);
        add("deepslate_uranium_ore", Kind.ORE, 5.0f, 2);
        add("deepslate_silver_ore", Kind.ORE, 4.5f, 2);
        add("deepslate_iridium_ore", Kind.ORE, 5.5f, 3);

        for (String metal : new String[]{"copper", "tin", "lead", "silver", "bronze",
                "steel", "uranium", "refined_iron"}) {
            add(metal + "_block", Kind.METAL_BLOCK, 5.0f, 1);
        }
        add("raw_tin_block", Kind.METAL_BLOCK, 5.0f, 1);
        add("raw_lead_block", Kind.METAL_BLOCK, 5.0f, 1);
        add("raw_silver_block", Kind.METAL_BLOCK, 5.0f, 2);
        add("raw_uranium_block", Kind.METAL_BLOCK, 5.0f, 2);

        add("reinforced_stone", Kind.STRUCTURE, 5.0f, 1);
        add("iron_furnace", Kind.STRUCTURE, 3.5f, 1);
        add("burning_box", Kind.STRUCTURE, 3.5f, 1);
        add("lathe", Kind.STRUCTURE, 3.5f, 1);
        add("rci_rsh", Kind.STRUCTURE, 3.5f, 1);
        add("rci_lzh", Kind.STRUCTURE, 3.5f, 1);
        add("scaffold_reinforced_iron", Kind.STRUCTURE, 4.0f, 1);
        add("steam_tank", Kind.STRUCTURE, 5.0f, 1);
        add("luminator_flat", Kind.STRUCTURE, 0.5f, 0);
        add("reinforced_glass_pane", Kind.STRUCTURE, 3.0f, 1);
        for (String color : new String[]{"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
                "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"}) {
            add("construction_foam_wall_" + color, Kind.STRUCTURE, 1.5f, 0);
        }
        add("machine", Kind.STRUCTURE, 5.0f, 1);
        add("advanced_machine", Kind.STRUCTURE, 5.0f, 1);
        add("reactor_vessel", Kind.STRUCTURE, 5.0f, 1);
        add("rubber_log", Kind.STRUCTURE, 2.0f, 0);
        add("rubber_log_dry", Kind.STRUCTURE, 2.0f, 0);
        add("rubber_log_wet", Kind.STRUCTURE, 2.0f, 0);
        add("rubber_leaves", Kind.STRUCTURE, 0.2f, 0);
        add("construction_foam", Kind.STRUCTURE, 0.5f, 0);
        add("construction_foam_wall", Kind.STRUCTURE, 1.5f, 0);
        add("reinforced_construction_foam", Kind.STRUCTURE, 3.0f, 1);
        add("reinforced_glass", Kind.STRUCTURE, 3.0f, 1);
        add("reinforced_door", Kind.STRUCTURE, 3.0f, 1);
        add("bronze_fence", Kind.STRUCTURE, 5.0f, 1);
        add("scaffold_wood", Kind.STRUCTURE, 1.0f, 0);
        add("scaffold_reinforced_wood", Kind.STRUCTURE, 2.0f, 0);
        add("scaffold_iron", Kind.STRUCTURE, 3.0f, 1);
        add("sheet_resin", Kind.STRUCTURE, 0.5f, 0);
        add("sheet_rubber", Kind.STRUCTURE, 0.8f, 0);
        add("sheet_wool", Kind.STRUCTURE, 0.8f, 0);
        add("rubber_sapling", Kind.STRUCTURE, 0.0f, 0);
        add("refractory_bricks", Kind.STRUCTURE, 5.0f, 1);
        add("bronze_tank", Kind.STRUCTURE, 3.0f, 1);
        add("iron_tank", Kind.STRUCTURE, 5.0f, 1);
        add("steel_tank", Kind.STRUCTURE, 5.0f, 1);
        add("iridium_tank", Kind.STRUCTURE, 10.0f, 3);
        add("fluid_pipe", Kind.STRUCTURE, 1.0f, 0);
        add("bronze_storage_box", Kind.STRUCTURE, 3.0f, 1);
        add("wooden_storage_box", Kind.STRUCTURE, 2.0f, 0);
        add("iron_storage_box", Kind.STRUCTURE, 5.0f, 1);
        add("steel_storage_box", Kind.STRUCTURE, 5.0f, 1);
        add("iridium_storage_box", Kind.STRUCTURE, 10.0f, 3);
        add("barrel", Kind.STRUCTURE, 3.0f, 1);
        add("coke_kiln_grate", Kind.STRUCTURE, 3.0f, 1);
        add("coke_kiln_hatch", Kind.STRUCTURE, 3.0f, 1);
        add("mining_pipe", Kind.STRUCTURE, 1.0f, 0);
        add("dynamite", Kind.STRUCTURE, 0.0f, 0);
        add("fluid_dynamite", Kind.STRUCTURE, 0.0f, 0);
        add("nuke", Kind.STRUCTURE, 1.0f, 0);
        add("itnt", Kind.STRUCTURE, 0.0f, 0);
        add("industrial_tnt", Kind.STRUCTURE, 0.0f, 0);
        add("basalt", Kind.STRUCTURE, 3.0f, 1);
        add("reactor_chamber", Kind.STRUCTURE, 5.0f, 1);
        add("reactor_access_hatch", Kind.STRUCTURE, 5.0f, 1);
        add("reactor_fluid_port", Kind.STRUCTURE, 5.0f, 1);
        add("reactor_redstone_port", Kind.STRUCTURE, 5.0f, 1);
        add("teleporter", Kind.STRUCTURE, 5.0f, 1);
        add("personal_chest", Kind.STRUCTURE, 5.0f, 1);
        add("trade_o_mat", Kind.STRUCTURE, 3.0f, 1);
        add("energy_o_mat", Kind.STRUCTURE, 3.0f, 1);
        add("sorting_machine", Kind.STRUCTURE, 3.0f, 1);
        add("item_buffer", Kind.STRUCTURE, 3.0f, 1);
        add("pump", Kind.STRUCTURE, 3.0f, 1);
        add("solar_distiller", Kind.STRUCTURE, 3.0f, 1);
        add("pattern_storage", Kind.STRUCTURE, 3.0f, 1);
        add("trading_terminal", Kind.STRUCTURE, 3.0f, 1);
        add("wireless_trade_o_mat", Kind.STRUCTURE, 3.0f, 1);
        add("terraformer", Kind.STRUCTURE, 5.0f, 1);
        add("tesla_coil", Kind.STRUCTURE, 5.0f, 1);
        add("luminator", Kind.STRUCTURE, 0.5f, 0);
        add("iron_post", Kind.STRUCTURE, 5.0f, 1);
        add("magnetizer", Kind.STRUCTURE, 3.0f, 1);
        add("wooden_post", Kind.STRUCTURE, 2.0f, 0);
        add("iron_fence", Kind.STRUCTURE, 5.0f, 1);

        // Crop block.
        add("crop", Kind.STRUCTURE, 0.0f, 0);
    }

    private BlockCatalog() { }

    public static List<BlockDef> all() { return Collections.unmodifiableList(BLOCKS); }
}
