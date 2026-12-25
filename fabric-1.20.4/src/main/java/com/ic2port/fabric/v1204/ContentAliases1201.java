package com.ic2port.fabric.v1204;

import java.util.*;

/** Legacy port IDs retain their registry identity but place the canonical block. */
public final class ContentAliases1201 {
    private static final Map<String, String> BLOCKS;
    static {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("ore_washing_plant", "ore_washer");
        map.put("terra_former", "terraformer");
        map.put("semi_fluid_generator", "semifluid_generator");
        map.put("solar_panel", "solar_generator");
        map.put("water_mill", "water_generator");
        map.put("wind_mill", "wind_generator");
        map.put("radioisotope_generator", "rt_generator");
        map.put("radioisotope_heat_generator", "rt_heat_generator");
        map.put("crop_matron", "cropmatron");
        map.put("scanner_machine", "scanner");
        map.put("pattern_storage_machine", "pattern_storage");
        map.put("matter_fabricator", "mass_fabricator");
        map.put("canning_machine", "canner");
        map.put("solid_canning_machine", "solid_canner");
        map.put("fluid_canner", "fluid_bottler");
        map.put("bottling_plant", "fluid_bottler");
        map.put("electric_sorting_machine", "sorting_machine");
        map.put("iron_cable", "hv_cable");
        map.put("insulated_iron_cable", "insulated_hv_cable");
        map.put("glass_fibre_cable", "glass_fiber_cable");
        map.put("glass_fibre_cable_item", "glass_fiber_cable");
        map.put("detector_cable_item", "detector_cable");
        map.put("lv_charging_pad", "chargepad_batbox");
        map.put("mv_charging_pad", "chargepad_cesu");
        map.put("hv_charging_pad", "chargepad_mfe");
        map.put("ev_charging_pad", "chargepad_mfsu");
        map.put("machine_block_basic", "machine");
        map.put("machine_casing", "machine");
        map.put("advanced_machine_casing", "advanced_machine");
        map.put("machine_block_advanced", "advanced_machine");
        map.put("wood_scaffold", "scaffold_wood");
        map.put("iron_scaffold", "scaffold_iron");
        map.put("iron_scaffolding", "scaffold_iron");
        map.put("iron_fence_item", "iron_fence");
        map.put("reinforced_door_item", "reinforced_door");
        BLOCKS = Collections.unmodifiableMap(map);
    }
    public static Map<String, String> blocks() { return BLOCKS; }
    private ContentAliases1201() { }
}
