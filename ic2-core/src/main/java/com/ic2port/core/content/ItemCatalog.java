package com.ic2port.core.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The expanded item catalog. Ids are stable and namespace-neutral; adapters
 * register them under their own namespace and own all Minecraft details.
 *
 * <p>This is the inventory of the port, not a measured IC2 registry: the list is
 * derived from public behavior descriptions, and every number here is a local
 * baseline.</p>
 */
public final class ItemCatalog {
    /** A plain item with a stack size. */
    public static final class ItemDef {
        private final String id;
        private final int maxStack;

        ItemDef(String id, int maxStack) {
            this.id = id;
            this.maxStack = maxStack;
        }

        public String id() { return id; }
        public int maxStack() { return maxStack; }
    }

    private static final List<ItemDef> ITEMS = new ArrayList<ItemDef>();

    private static void add(String id, int maxStack) {
        // Several material families share an id. Keep one canonical definition
        // so adapters never try to register the same item twice.
        if (find(id) == null) ITEMS.add(new ItemDef(id, maxStack));
    }
    private static void add(String id) { add(id, 64); }

    static {
        // Dusts.
        for (String material : new String[]{
                "copper", "tin", "lead", "iron", "gold", "silver", "bronze", "steel",
                "uranium", "coal", "lapis", "obsidian", "diamond", "emerald",
                "netherrack", "ender_pearl", "ender_eye", "stone", "clay", "glowstone", "sulfur",
                "lithium", "silicon_dioxide", "milk", "energium", "wood", "charcoal", "deepslate",
                "quartz", "saltpeter", "calcite", "magnesium"}) {
            add(material + "_dust");
        }
        // Small dusts.
        for (String material : new String[]{
                "copper", "tin", "lead", "iron", "gold", "silver", "bronze", "lapis",
                "obsidian", "diamond", "emerald", "sulfur", "lithium", "uranium_235",
                "uranium_238", "plutonium", "steel"}) {
            add("small_" + material + "_dust");
        }
        // Ingots.
        for (String material : new String[]{
                "copper", "tin", "lead", "silver", "bronze", "steel", "refined_iron",
                "uranium", "alloy", "mixed_metal", "iridium"}) {
            add(material + "_ingot");
        }
        // Plates and dense plates.
        for (String material : new String[]{
                "copper", "tin", "lead", "iron", "gold", "silver", "bronze", "steel",
                "lapis", "obsidian", "iridium_alloy"}) {
            add("plate_" + material);
            add("dense_" + material);
            add("dense_plate_" + material);
        }
        // Crushed and purified ore stages.
        for (String material : new String[]{
                "iron", "copper", "tin", "lead", "silver", "gold", "uranium", "deepslate_iron",
                "deepslate_copper", "deepslate_tin", "deepslate_lead", "deepslate_silver",
                "deepslate_gold", "deepslate_uranium"}) {
            add("crushed_" + material);
            add("purified_" + material);
        }
        // Rubber chain and plant matter.
        add("rubber");
        add("rubber_wood");
        add("rubber_sapling");
        add("rubber_leaves");
        add("resin");
        add("sticky_resin");
        add("plant_ball");
        add("compressed_plant_ball");
        add("compressed_plants");
        add("plant_clump");
        add("bio_chaff");
        add("coal_ball");
        add("compressed_coal_ball");
        add("coal_chunk");
        add("compressed_coal_chunk");
        add("industrial_diamond");
        add("hydrated_tin_dust");
        add("carbon_fiber");
        add("carbon_fibre");
        add("carbon_mesh");
        add("carbon_plate");
        add("combined_carbon_fibers");
        add("raw_carbon_fibers");
        add("raw_carbon_mesh");
        add("advanced_alloy");
        add("alloy");
        add("mixed_metal_ingot");
        add("iridium_shard");
        add("iridium_plate");
        add("iridium_ore");
        add("iridium_ore_shard");
        add("iridium_chunk");
        add("dense_copper_plate");
        add("dense_gold_plate");
        add("dense_iron_plate");
        add("dense_tin_plate");
        add("dense_silver_plate");
        add("dense_lead_plate");
        add("matter");
        add("uu_matter");
        add("scrap");
        add("scrap_box");
        add("scrap_metal");
        add("tin_can");
        add("filled_tin_can");
        add("fuel_can_full", 1);
        add("fuel_can_empty", 1);
        add("ashes");
        add("slag");
        add("blank");
        add("barrel", 1);
        add("broken_rubber_boat", 1);
        add("wood_scaffold");
        add("iron_scaffold");
        add("pipe");
        add("pipe_large");
        add("pipe_medium");
        add("pipe_small");
        add("pipe_tiny");
        add("booze_mug_ale", 1);
        add("booze_mug_beer", 1);
        add("booze_mug_black_stuff", 1);
        add("booze_mug_brew", 1);
        add("booze_mug_dragon_blood", 1);
        add("booze_mug_youngster", 1);
        add("booze_mug_rum", 1);
        add("booze_mug_beer_ale", 1);
        add("booze_mug_beer_beer", 1);
        add("booze_mug_beer_black_stuff", 1);
        add("booze_mug_beer_brew", 1);
        add("booze_mug_beer_dragon_blood", 1);
        add("booze_mug_beer_youngster", 1);
        add("fluid_cell");
        add("universal_fluid_cell");
        add("empty_cell");
        add("water_cell");
        add("lava_cell");
        add("coolant_cell");
        add("hot_coolant_cell");
        add("air_cell");
        add("compressed_air_cell");
        add("bio_cell");
        add("biochaff");
        add("biomass_cell");
        add("biogas_cell");
        add("biofuel_cell");
        add("steam_cell");
        add("superheated_steam_cell");
        add("pahoehoe_lava_cell");
        add("construction_foam_cell");
        add("cf_cell");
        add("distilled_water_cell");
        add("heavy_water_cell");
        add("deuterium_cell");
        add("tritium_cell");
        add("helium_cell");
        add("helium_3_cell");
        add("calcium_carbonate_cell");
        add("calcium_cell");
        add("sodium_persulfate_cell");
        add("sodium_sulfide_cell");
        add("sodium_cell");
        add("lithium_cell");
        add("beryllium_cell");
        add("calcium_carbide_cell");
        add("nitrocoal_cell");
        add("nitroglycerin_cell");
        add("nitro_diesel_cell");
        add("glyceryl_cell");
        add("methane_cell");
        add("hydrogen_cell");
        add("oxygen_cell");
        add("weed_ex_cell");
        // Components.
        add("machine_casing");
        add("advanced_machine_casing");
        add("circuit");
        add("electric_motor");
        add("coil");
        add("power_unit");
        add("heat_vent", 1);
        add("advanced_heat_vent", 1);
        add("reactor_heat_vent", 1);
        add("overclocked_heat_vent", 1);
        add("component_heat_vent", 1);
        add("heat_exchanger", 1);
        add("advanced_heat_exchanger", 1);
        add("reactor_heat_exchanger", 1);
        add("component_heat_exchanger", 1);
        add("heat_conductor");
        add("heat_plating");
        add("plating");
        add("containment_plating");
        add("component_reactor_plating");
        add("component_containment_plating");
        add("containment_reactor_plating");
        add("heat_storage", 1);
        add("hex_heat_storage", 1);
        add("tri_heat_storage", 1);
        add("quad_heat_storage", 1);
        add("rssh_condensator", 1);
        add("rsh_condensator", 1);
        add("lzh_condensator", 1);
        add("neutron_reflector", 1);
        add("thick_neutron_reflector", 1);
        add("iridium_reflector");
        add("iridium_neutron_reflector");
        add("electronic_circuit");
        add("advanced_circuit");
        add("processing_circuit");
        add("iridium_circuit");
        // Cables are registered as thin blocks by the adapter, not as plain items.
        add("detector_cable");
        // Reactor fuel items.
        add("uranium_235");
        add("small_uranium_235");
        add("tiny_uranium_235");
        add("uranium_238");
        add("small_uranium_238");
        add("tiny_uranium_238");
        add("uranium_pellet");
        add("enriched_uranium_nuclear_fuel");
        add("thorium");
        add("plutonium");
        add("small_plutonium");
        add("tiny_plutonium");
        add("thorium_232");
        add("small_thorium_232");
        add("tiny_thorium_232");
        add("uranium_drop");
        add("plutonium_drop");
        add("mox_fuel");
        add("mox_pellet");
        add("fuel_rod");
        add("empty_fuel_rod");
        add("uranium_fuel_rod", 1);
        add("dual_uranium_fuel_rod", 1);
        add("dual_uranium", 1);
        add("quad_uranium_fuel_rod", 1);
        add("quad_uranium", 1);
        add("mox_fuel_rod", 1);
        add("dual_mox_fuel_rod", 1);
        add("dual_mox", 1);
        add("quad_mox_fuel_rod", 1);
        add("quad_mox", 1);
        add("depleted_uranium_fuel_rod");
        add("depleted_uranium");
        add("depleted_dual_uranium_fuel_rod");
        add("depleted_dual_uranium");
        add("depleted_quad_uranium_fuel_rod");
        add("depleted_quad_uranium");
        add("depleted_mox_fuel_rod");
        add("depleted_mox");
        add("depleted_dual_mox_fuel_rod");
        add("depleted_dual_mox");
        add("depleted_quad_mox_fuel_rod");
        add("depleted_quad_mox");
        add("near_depleted_uranium_fuel_rod");
        add("near_depleted_mox_fuel_rod");
        add("re_enriched_uranium_fuel_rod");
        add("thorium_fuel_rod", 1);
        add("dual_thorium_fuel_rod", 1);
        add("quad_thorium_fuel_rod", 1);
        add("depleted_thorium_fuel_rod");
        add("depleted_dual_thorium_fuel_rod");
        add("depleted_quad_thorium_fuel_rod");
        // Electric tools and wrenches.
        add("wrench", 1);
        add("battery", 1);
        add("charging_re_battery", 1);
        add("advanced_battery", 1);
        add("advanced_charging_re_battery", 1);
        add("advanced_re_battery", 1);
        add("energy_crystal", 1);
        add("lapotron_crystal", 1);
        add("sunnarium", 1);
        add("sunnarium_part", 1);
        add("batpack", 1);
        add("advanced_batpack", 1);
        add("energy_pack", 1);
        add("lappack", 1);
        add("electric_wrench", 1);
        add("drill", 1);
        add("diamond_drill", 1);
        add("iridium_drill", 1);
        add("chainsaw", 1);
        add("diamond_chainsaw", 1);
        add("iridium_chainsaw", 1);
        add("mining_laser", 1);
        add("advanced_mining_laser", 1);
        add("laser", 1);
        add("laser_rifle", 1);
        add("advanced_laser_rifle", 1);
        add("electric_hoe", 1);
        add("treetap", 1);
        add("electric_treetap", 1);
        add("cutter", 1);
        add("diamond_block_cutting_blade", 1);
        add("cropnalyzer", 1);
        add("multi_tool", 1);
        add("obscurator", 1);
        add("solar_helmet", 1);
        add("static_boots", 1);
        add("bronze_sword", 1);
        add("bronze_pickaxe", 1);
        add("bronze_axe", 1);
        add("bronze_shovel", 1);
        add("bronze_hoe", 1);
        add("wood_rotor_blade");
        add("iron_rotor_blade");
        add("bronze_rotor_blade");
        add("steel_rotor_blade");
        add("carbon_rotor_blade");
        add("rotor_wood", 1);
        add("rotor_iron", 1);
        add("rotor_bronze", 1);
        add("rotor_steel", 1);
        add("rotor_carbon", 1);
        add("iron_shaft");
        add("bronze_shaft");
        add("steel_shaft");
        add("refined_iron_shaft");
        add("nano_saber", 1);
        add("nano_saber_off", 1);
        add("nano_saber_active", 1);
        add("quantum_saber", 1);
        add("quantum_saber_off", 1);
        add("jetpack", 1);
        add("electric_jetpack", 1);
        add("advanced_electric_jetpack", 1);
        add("jetpack_attachment_plate");
        add("electric_jetpack_attachment_plate");
        add("nightvision_goggles", 1);
        add("night_vision_goggles", 1);
        add("rubber_boots", 1);
        add("composite_vest", 1);
        // Armor.
        add("bronze_helmet", 1);
        add("bronze_chestplate", 1);
        add("bronze_leggings", 1);
        add("bronze_boots", 1);
        add("alloy_chestplate", 1);
        add("hazmat_helmet", 1);
        add("hazmat_chestplate", 1);
        add("hazmat_leggings", 1);
        add("hazmat_boots", 1);
        add("nano_helmet", 1);
        add("nano_chestplate", 1);
        add("nano_leggings", 1);
        add("nano_boots", 1);
        add("quantum_helmet", 1);
        add("quantum_chestplate", 1);
        add("quantum_leggings", 1);
        add("quantum_boots", 1);
        // Machine upgrades.
        add("overclocker_upgrade");
        add("transformer_upgrade");
        add("energy_storage_upgrade");
        add("energy_storage");
        add("redstone_signal_inverter_upgrade");
        add("redstone_inverter");
        add("ejector_upgrade");
        add("ejector");
        add("pulling_upgrade");
        add("pulling");
        add("fluid_ejector_upgrade");
        add("fluid_ejector");
        add("fluid_pulling_upgrade");
        add("fluid_pulling");
        add("advanced_ejector_upgrade");
        add("advanced_ejector");
        add("advanced_pulling_upgrade");
        add("advanced_pulling");
        add("advanced_fluid_ejector");
        add("advanced_fluid_pulling");
        add("range_upgrade");
        add("solar_panel_upgrade");
        // Fluid containers.
        add("coolant_bucket", 1);
        add("hot_coolant_bucket", 1);
        add("pahoehoe_lava_bucket", 1);
        add("construction_foam_bucket", 1);
        add("uu_matter_bucket", 1);
        add("biogas_bucket", 1);
        add("biomass_bucket", 1);
        add("distilled_water_bucket", 1);
        add("heavy_water_bucket", 1);
        add("superheated_steam_bucket", 1);
        add("steam_bucket", 1);
        add("weed_ex_bucket", 1);
        add("air_bucket", 1);
        add("compressed_air_bucket", 1);
        add("deuterium_bucket", 1);
        add("tritium_bucket", 1);
        add("helium_bucket", 1);
        add("helium_3_bucket", 1);
        add("cryotheum_bucket", 1);

        // Crop system.
        add("crop_stick", 64);
        add("crop_analyzer", 1);
        add("scanner", 1);
        add("advanced_scanner", 1);
        add("crop_seed_bag", 64);
        add("terra_wart", 64);
        add("weed", 64);
        add("weed_ex", 64);
        add("weeding_trowel", 1);
        add("wheat_seed_bag", 64);
        add("reed_seed_bag", 64);
        add("cactus_seed_bag", 64);
        add("melon_seed_bag", 64);
        add("pumpkin_seed_bag", 64);
        add("cocoa_seed_bag", 64);
        add("ferru_seed_bag", 64);
        add("aurel_seed_bag", 64);
        add("cyprium_seed_bag", 64);
        add("stannum_seed_bag", 64);
        add("argentum_seed_bag", 64);
        add("plumbum_seed_bag", 64);
        add("vine_seed_bag", 64);
        add("carnation_seed_bag", 64);
        add("coffee_seed_bag", 64);
        add("hops_seed_bag", 64);
        add("tulip_seed_bag", 64);
        add("blackthorn_seed_bag", 64);
        add("venomilia_seed_bag", 64);
        add("stickreed_seed_bag", 64);
        add("terra_wart_seed_bag", 64);
        add("milk_wart_seed_bag", 64);
        add("bobs_yer_uncle_ranks_berry_seed_bag", 64);
        add("oil_berry_seed_bag", 64);
        add("red_wheat_seed_bag", 64);
        add("nether_wart_seed_bag", 64);
        add("brown_mushroom_seed_bag", 64);
        add("red_mushroom_seed_bag", 64);
        add("carrot_seed_bag", 64);
        add("potato_seed_bag", 64);
        add("dandelion_seed_bag", 64);
        add("rose_seed_bag", 64);
        add("coffee", 64);
        add("hops", 64);
        add("black_tea_leaf", 64);

        // Electric tools and equipment.
        add("eu_reader", 1);
        add("od_scanner", 1);
        add("crowbar", 1);
        add("tool_box", 1);
        add("meter", 1);
        add("wind_meter", 1);
        add("thermometer", 1);
        add("fluid_regulator", 1);
        add("debug_item", 1);
        add("frequency_transmitter", 1);
        add("te_frequency_transmitter", 1);
        add("remote", 1);
        add("painter", 1);
        add("painter_white", 1);
        add("painter_orange", 1);
        add("painter_magenta", 1);
        add("painter_light_blue", 1);
        add("painter_yellow", 1);
        add("painter_lime", 1);
        add("painter_pink", 1);
        add("painter_gray", 1);
        add("painter_light_gray", 1);
        add("painter_cyan", 1);
        add("painter_purple", 1);
        add("painter_blue", 1);
        add("painter_brown", 1);
        add("painter_green", 1);
        add("painter_red", 1);
        add("painter_black", 1);
        add("foam_sprayer", 1);
        add("cf_pack", 1);
        add("cf_powder");
        add("construction_foam_powder");
        add("forge_hammer", 1);
        add("wire_cutter", 1);
        add("bronze_wrench", 1);
        add("wrench_maintenance", 1);
        add("universal_wrench", 1);
        add("electric_cutter", 1);

        // Boats.
        add("rubber_boat", 1);
        add("electric_boat", 1);
        add("carbon_boat", 1);

        // Advanced batteries and crystals.
        add("single_use_battery", 16);

        // Reactor heat management and fuel processing.
        add("heat_pack", 1);
        add("containment_box", 1);
        add("super_heat_conductor", 1);
        add("tritium", 1);
        add("hydration_cell");
        add("electrolyzed_water_cell");
        add("compressed_hydrated_coal");
        add("hydrated_coal_cell");
        add("hydrated_coal_dust");
        add("coin");
        add("credit", 1);
        add("trade_o_mat_card", 1);
        add("personal_safe_card", 1);

        // Terraformer programs.
        add("cultivation", 1);
        add("irrigation", 1);
        add("chilling", 1);
        add("desertification", 1);
        add("flatification", 1);
        add("mushroom", 1);
        add("tfbp_cultivation", 1);
        add("tfbp_irrigation", 1);
        add("tfbp_chilling", 1);
        add("tfbp_desertification", 1);
        add("tfbp_flatification", 1);
        add("tfbp_mushroom", 1);
        add("tfbp_freezing", 1);
        add("tfbp_heating", 1);

        // Additional fluids.
        add("oil_cell");
        add("coalfuel_cell");
        add("biofuel_bucket", 1);
        add("filled_fuel_can", 1);
        add("empty_fuel_can", 1);
        add("fuel_can", 1);
        add("fuel_rod_can", 1);
        add("stone_dust");
        add("gravel_dust");
        add("sand_dust");
        add("dirt_dust");

        // Crop berries and products.
        add("coffee_beans");
        add("coffee_powder");
        add("hops");
        add("oil_berry");
        add("bobs_yer_uncle_ranks_berry");
        add("grin_powder");
        add("terra_wart");
        add("speckled_melon");
        add("golden_carrot");
        add("nether_wart");
        add("stickreed_item");
        // Legacy crop-ore stub items (kept for registry ID compatibility)
        add("ferru");
        add("aurel");
        add("cyprium");
        add("stannum");
        add("plumbum");
        add("argentum");

        // Coffee mugs.
        add("mug_empty", 1);
        add("mug_coffee", 1);
        add("mug_cold_coffee", 1);
        add("mug_dark_coffee", 1);
        add("filled_mug", 1);

        // Steam turbine components.
        add("steam_turbine", 1);
        add("steam_turbine_blade");

        // Mining and pump components.
        add("mining_pipe_section");
        add("mining_pipe");
        add("pump_component");

        // UU matter and replication.
        add("crystal_memory", 1);
        add("raw_crystal_memory");
        add("encoded_crystal_memory", 1);
        add("uu_assembly_bench_schematic", 1);
        add("pattern_storage", 1);
        add("pattern_drive", 1);
        add("remote_interface", 1);

        // Plasma launcher.
        add("plasma_launcher", 1);
        add("plasma_cell");

        // Fertilizer variants.
        add("fertilizer");
        add("weed_killer");
        add("iodine_tablet");
        add("iodine");
        add("anti_radiation_pill");
        add("anti_radiation_tablet");
        add("hydration_cell_coolant");
        add("coolant_simple");
        add("coolant_10k");
        add("coolant_30k");
        add("coolant_60k");
        add("radiation_protection_tablet");

        // Additional components and misc.
        add("cutting_blade_iron", 1);
        add("cutting_blade_diamond", 1);
        add("cutting_blade_steel", 1);
        add("cutting_blade_refined_iron", 1);
        add("copper_boiler");
        add("coke");
        add("coke_dust");
        add("coal_fuel");
        add("energium_dust");
        add("cover");
        add("meter_reading");
        add("crop_res_ticket");
        add("crop_seed_bag_generic");
        add("upgrade_kit");
        add("component_heat_capacity");
        add("component_heat_conductivity");
        add("component_heat_switch");
        add("energy_flow_circuit");
        add("neutron_pulse_circuit");

        // Explosives and block reinforcement (blocks, not items).
        add("industrial_tnt");
        add("dynamite");
        add("sticky_dynamite");
        add("itnt");
        add("nuke");
        add("foam");
        add("reinforced_foam");
        add("reinforced_stone");
        add("reinforced_glass");
        add("reinforced_door", 1);

        // Audio and redstone.
        add("te_redstone_receiver");
        add("magnetizer");
        add("block_cutting_blade");
        add("music_disc");
        add("music_disc_13", 1);
        add("music_disc_cat", 1);
        add("music_disc_blocks", 1);
        add("music_disc_chirp", 1);
        add("music_disc_far", 1);
        add("music_disc_mall", 1);
        add("music_disc_mellohi", 1);
        add("music_disc_stal", 1);
        add("music_disc_strad", 1);
        add("music_disc_ward", 1);
        add("music_disc_11", 1);
        add("music_disc_wait", 1);
        add("coin_credits");

        // Scrap box drops.
        add("scrap_box_drop_dirt");
        add("scrap_box_drop_grass_block");
        add("scrap_box_drop_gravel");
        add("scrap_box_drop_sand");
        add("scrap_box_drop_stone");
        add("scrap_box_drop_wooden_hoe");
        add("scrap_box_drop_wooden_pickaxe");
        add("scrap_box_drop_wooden_shovel");
        add("scrap_box_drop_wooden_axe");
        add("scrap_box_drop_wooden_sword");
        add("scrap_box_drop_stone_hoe");
        add("scrap_box_drop_stone_pickaxe");
        add("scrap_box_drop_stone_shovel");
        add("scrap_box_drop_stone_axe");
        add("scrap_box_drop_stone_sword");
        add("scrap_box_drop_iron_hoe");
        add("scrap_box_drop_iron_pickaxe");
        add("scrap_box_drop_iron_shovel");
        add("scrap_box_drop_iron_axe");
        add("scrap_box_drop_iron_sword");
        add("scrap_box_drop_gold_hoe");
        add("scrap_box_drop_gold_pickaxe");
        add("scrap_box_drop_gold_shovel");
        add("scrap_box_drop_gold_axe");
        add("scrap_box_drop_gold_sword");
        add("scrap_box_drop_diamond_hoe");
        add("scrap_box_drop_diamond_pickaxe");
        add("scrap_box_drop_diamond_shovel");
        add("scrap_box_drop_diamond_axe");
        add("scrap_box_drop_diamond_sword");
        add("scrap_box_drop_sign");
        add("scrap_box_drop_oak_sign");
        add("scrap_box_drop_cake");
        add("scrap_box_drop_bread");
        add("scrap_box_drop_leather_helmet");
        add("scrap_box_drop_leather_chestplate");
        add("scrap_box_drop_leather_leggings");
        add("scrap_box_drop_leather_boots");
        add("scrap_box_drop_chainmail_helmet");
        add("scrap_box_drop_chainmail_chestplate");
        add("scrap_box_drop_chainmail_leggings");
        add("scrap_box_drop_chainmail_boots");
        add("scrap_box_drop_iron_helmet");
        add("scrap_box_drop_iron_chestplate");
        add("scrap_box_drop_iron_leggings");
        add("scrap_box_drop_iron_boots");
        add("scrap_box_drop_gold_helmet");
        add("scrap_box_drop_gold_chestplate");
        add("scrap_box_drop_gold_leggings");
        add("scrap_box_drop_gold_boots");
        add("scrap_box_drop_diamond_helmet");
        add("scrap_box_drop_diamond_chestplate");
        add("scrap_box_drop_diamond_leggings");
        add("scrap_box_drop_diamond_boots");
        add("scrap_box_drop_iron_ore");
        add("scrap_box_drop_gold_ore");
        add("scrap_box_drop_coal_ore");
        add("scrap_box_drop_lapis_ore");
        add("scrap_box_drop_redstone_ore");
        add("scrap_box_drop_diamond_ore");
        add("scrap_box_drop_emerald_ore");
        add("scrap_box_drop_diamond");
        add("scrap_box_drop_emerald");
        add("scrap_box_drop_apple");
        add("scrap_box_drop_bow");
        add("scrap_box_drop_arrow");
        add("scrap_box_drop_feather");
        add("scrap_box_drop_rotten_flesh");

        // Misc missing items.
        add("te");
        add("glass_fibre_cable");
        add("luminator");
        add("luminator_active");
        add("luminator_active_flat");
        add("luminator_flat");
        add("luminator_normal");
        add("luminator_thick");
        add("personal_safe", 1);
        add("iron_fence");
        add("iron_scaffolding");
        add("iron_bars");
        add("glass_pane");
        add("resin_sheet");
        add("raw_rubber");
        add("wall_anchor");
        add("scaffold");
        add("construction_foam_wall");
        add("construction_foam_wall_white");
        add("construction_foam_wall_orange");
        add("construction_foam_wall_magenta");
        add("construction_foam_wall_light_blue");
        add("construction_foam_wall_yellow");
        add("construction_foam_wall_lime");
        add("construction_foam_wall_pink");
        add("construction_foam_wall_gray");
        add("construction_foam_wall_light_gray");
        add("construction_foam_wall_cyan");
        add("construction_foam_wall_purple");
        add("construction_foam_wall_blue");
        add("construction_foam_wall_brown");
        add("construction_foam_wall_green");
        add("construction_foam_wall_red");
        add("construction_foam_wall_black");
        add("mining_drill", 1);
        add("diamond_mining_drill", 1);
        add("iridium_mining_drill", 1);
        add("terra_former", 1);
        add("kinetic_generator");
        add("stirling_generator");
        add("radioisotope_generator");
        add("fluid_reactor");
        add("pressure_plate_weighted");
        add("battery_buffer");
        add("reactor_access_hatch");
        add("reactor_chamber");
        add("reactor_fluid_port");
        add("reactor_heat_switch");
        add("reactor_redstone_port");
        add("sorting_machine");
        add("item_buffer");
        add("crop_matron");
        add("crop_harvester");
        add("chunk_loader");
        add("world_anchor");
        add("teleporter");
        add("tesla_coil");
        add("metal_former");
        add("ore_washing_plant");
        add("thermal_centrifuge");
        add("block_cutter");
        add("fluid_heat_generator");
        add("steam_generator");
        add("fermenter");
        add("fluid_bottler");
        add("fluid_canner");
        add("fluid_solidifier");
        add("semi_fluid_generator");
        add("blast_furnace");
        add("electric_furnace");
        add("iron_furnace");
        add("pattern_terminal");
        add("matter_fabricator");
        add("uu_matter_assembler");
        add("recycler");
        add("compressor");
        add("extractor");
        add("macerator");
        add("induction_furnace");
        add("mass_fabricator");
        add("solar_panel");
        add("advanced_solar_panel");
        add("hybrid_solar_panel");
        add("quantum_solar_panel");
        add("water_mill");
        add("wind_mill");
        add("geothermal_generator");
        add("nuclear_reactor");
        add("radioisotope_heat_generator");
        add("lv_transformer");
        add("mv_transformer");
        add("hv_transformer");
        add("ev_transformer");
        add("batbox");
        add("cesu");
        add("mfe");
        add("mfsu");
        add("lv_charging_pad");
        add("mv_charging_pad");
        add("hv_charging_pad");
        add("ev_charging_pad");
        add("trade_o_mat");
        add("energy_o_mat");
        add("adjustable_transformer");
        add("low_voltage_upgrade");
        add("medium_voltage_upgrade");
        add("high_voltage_upgrade");
        add("extreme_voltage_upgrade");
        add("solid_heat_generator");
        add("electric_heat_generator");
        add("radioisotope_heat_generator_pellet");

        // Additional missing machines and blocks.
        add("canning_machine");
        add("electric_sorting_machine");
        add("advanced_miner");
        add("pump");
        add("advanced_pump");
        add("condenser");
        add("replicator");
        add("scanner_machine");
        add("pattern_storage_machine");
        add("electrolyzer");
        add("liquid_heat_exchanger");
        add("solid_canning_machine");
        add("bottling_plant");
        add("crop_analyzer_machine");

        // Additional cables and wiring.
        add("copper_cable");
        add("insulated_copper_cable");
        add("gold_cable");
        add("insulated_gold_cable");
        add("double_insulated_gold_cable");
        add("iron_cable");
        add("insulated_iron_cable");
        add("double_insulated_iron_cable");
        add("triple_insulated_iron_cable");
        add("tin_cable");
        add("glass_fibre_cable_item");
        add("detector_cable_item");
        add("splitter_cable");

        // Additional reactor components.
        add("uranium_ore_purified");
        add("uranium_ore_chunk");
        add("reactor_coolant_simple");
        add("reactor_coolant_six");
        add("reactor_vent");
        add("heat_capacity_reactor_plating");

        // Additional batteries and energy storage.
        add("re_battery");
        add("charging_battery");
        add("charged_re_battery");
        add("charging_energy_crystal");
        add("charging_lapotron_crystal");

        // Additional tools and equipment.
        add("basic_drill");
        add("geothermal_fluid_cell");
        add("wind_kinetic_generator_rotor");
        add("water_kinetic_generator_rotor");
        add("manual_kinetic_generator");
        add("wind_kinetic_generator");
        add("water_kinetic_generator");
        add("electric_kinetic_generator");

        // Additional upgrades.
        add("speed_upgrade");
        add("stack_upgrade");
        add("inventory_manager_upgrade");
        add("filter_upgrade");
        add("fuzzy_upgrade");

        // Additional construction materials.
        add("construction_foam_pellet");
        add("construction_foam_sprayer_full", 1);
        add("construction_foam_sprayer_empty", 1);
        add("reinforced_glass_pane");
        add("reinforced_door_item", 1);

        // Additional crop-related items.
        add("generic_crop_seed");
        add("crop_seed_wheat");
        add("crop_seed_reed");
        add("crop_seed_cactus");
        add("crop_seed_nether_wart");
        add("crop_seed_pumpkin");
        add("crop_seed_melon");
        add("crop_seed_cocoa");

        // Additional armor and clothing.
        add("jetpack_electric_advanced", 1);
        add("batpack_advanced", 1);
        add("lappack_advanced", 1);

        // Additional food and consumables.
        add("filled_tin_can_food");
        add("super_fertilizer");
        add("weed_ex_spray");

        // Additional reactor fuel.
        add("uranium_fuel_ingot");
        add("mox_fuel_ingot");
        add("thorium_fuel_ingot");
        add("reactor_uranium_simple");
        add("reactor_uranium_dual");
        add("reactor_uranium_quad");

        // Additional fluid handling.
        add("fluid_distributor");
        add("fluid_regulator_item");
        add("pump_module");
        add("ejector_fluid_upgrade");
        add("import_fluid_upgrade");

        // Additional decorative and utility.
        add("luminator_item");
        add("luminator_panel");
        add("wall");
        add("fence");
        add("iron_fence_item");
        add("personal_chest", 1);
        add("trade_station");
        add("energy_storage_block");

        // Additional circuits and components.
        add("basic_circuit_board");
        add("advanced_circuit_board");
        add("printed_circuit_board");
        add("electronic_circuit_components");

        // Additional terraformer items.
        add("terraformer_blueprint");
        add("tfbp_base");

        // Additional misc items from IC2 Experimental.
        add("nuclear_reactor_core");
        add("reactor_plating_heat");
        add("reactor_plating_explosive");
        add("mining_laser_focus", 1);
        add("nano_helmet_night_vision", 1);
        add("quantum_helmet_solar", 1);
        add("hazmat_suit_piece");
        add("scuba_helmet", 1);
        add("solar_panel_part");
        add("generator_part");
        add("machine_block_basic");
        add("machine_block_advanced");
        add("turning_blank");
        add("lathe_iron_shaft");
        add("lathe_bronze_shaft");
        add("wooden_mug", 1);
        add("ceramic_mug", 1);
        // Components used by the crafting and ore-processing chains.
        for (String metal : new String[]{"iron", "copper", "tin", "lead", "gold", "bronze", "steel"}) {
            add("casing_" + metal);
        }
        add("small_power_unit");
        add("upgrade_kit_mfsu");
        add("small_iron_dust");
        add("small_gold_dust");
        add("uranium_nugget");
        add("plate_uranium");
        add("dense_plate_uranium");
        add("insulated_tin_cable");
        add("cover_pump_lv");
        add("cover_pump_mv");
        add("cover_pump_hv");
        add("cover_pump_ev");
        add("steam_tank");
        add("water_sheet");
        add("lava_sheet");
        add("refined_iron_dust");
        add("small_uranium_dust");
        // Reference identities not present in the original port catalog.
        add("advanced_fluid_ejector_upgrade", 16);
        add("advanced_fluid_pulling_upgrade", 16);
        add("remote_interface_upgrade", 16);
        add("depleted_isotope_fuel_rod", 1);
        add("lithium_fuel_rod", 1);
        add("tritium_fuel_rod", 1);
        add("near_depleted_uranium");
        add("re_enriched_uranium");
        add("heatpack", 1);
        add("milk_wart");
        add("uu_matter_cell", 64);
        for (String metal : new String[]{"bronze", "steel"}) {
            for (String size : new String[]{"tiny", "small", "medium", "large"}) {
                add(metal + "_pipe_" + size);
            }
        }
        add("raw_tin");
        add("raw_lead");
        add("raw_silver");
        add("raw_uranium");
        add("guide_book", 1);
    }

    private ItemCatalog() { }

    public static List<ItemDef> all() { return Collections.unmodifiableList(ITEMS); }
    public static ItemDef find(String id) {
        for (ItemDef item : ITEMS) if (item.id().equals(id)) return item;
        return null;
    }
}
