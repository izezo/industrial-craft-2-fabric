package com.ic2port.core.machine;

import com.ic2port.core.energy.VoltageTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Machine specifications for the expanded catalog. Tiers and buffers are local
 * baselines; the recipe books they point at live in {@link RecipeBooks}.
 */
public final class MachineCatalog {
    private static final Map<String, MachineSpec> MACHINES = new LinkedHashMap<String, MachineSpec>();

    static {
        add(new MachineSpec("macerator", VoltageTier.LV, 1_200, "macerator"));
        add(new MachineSpec("compressor", VoltageTier.LV, 1_200, "compressor"));
        add(new MachineSpec("extractor", VoltageTier.LV, 1_200, "extractor"));
        add(new MachineSpec("electric_furnace", VoltageTier.LV, 1_200, "electric_furnace"));
        add(new MachineSpec("ore_washer", VoltageTier.LV, 1_600, "ore_washer"));
        add(new MachineSpec("thermal_centrifuge", VoltageTier.MV, 24_000, "thermal_centrifuge"));
        add(new MachineSpec("metal_former", VoltageTier.LV, 4_000, "metal_former"));
        add(new MachineSpec("recycler", VoltageTier.LV, 1_200, "recycler"));
        add(new MachineSpec("canner", VoltageTier.LV, 1_200, "canner"));
        add(new MachineSpec("blast_furnace", VoltageTier.LV, 1_600, "blast_furnace"));
        add(new MachineSpec("block_cutter", VoltageTier.MV, 24_000, "block_cutter"));
        add(new MachineSpec("centrifuge", VoltageTier.MV, 4_000, "centrifuge"));
        add(new MachineSpec("mass_fabricator", VoltageTier.EV, 1_000_000, "mass_fabricator"));
        add(new MachineSpec("matter_generator", VoltageTier.HV, 1_000_000, "matter_generator"));
        add(new MachineSpec("replicator", VoltageTier.EV, 2_000_000, "replicator"));
        add(new MachineSpec("ore_processor", VoltageTier.LV, 4_000, "ore_processor"));
        add(new MachineSpec("induction_furnace", VoltageTier.MV, 10_000, "electric_furnace"));
        add(new MachineSpec("batch_crafter", VoltageTier.LV, 800, null));
        add(new MachineSpec("industrial_workbench", VoltageTier.LV, 800, null));
        add(new MachineSpec("fermenter", VoltageTier.LV, 1_600, null));
        add(new MachineSpec("fluid_bottler", VoltageTier.LV, 800, "canner"));
        add(new MachineSpec("fluid_distributor", VoltageTier.LV, 800, null));
        add(new MachineSpec("fluid_regulator", VoltageTier.LV, 10_000, null));
        add(new MachineSpec("electrolyzer", VoltageTier.MV, 32_000, null));
        add(new MachineSpec("condenser", VoltageTier.HV, 100_000, null));
        add(new MachineSpec("crusher", VoltageTier.LV, 800, "macerator"));
        add(new MachineSpec("crop_harvester", VoltageTier.LV, 800, null));
        add(new MachineSpec("cropmatron", VoltageTier.LV, 800, null));
        add(new MachineSpec("advanced_miner", VoltageTier.HV, 4_000_000, null));
        add(new MachineSpec("chunk_loader", VoltageTier.LV, 800, null));
        add(new MachineSpec("item_buffer", VoltageTier.LV, 800, null));
        add(new MachineSpec("energy_o_mat", VoltageTier.LV, 800, null));
        add(new MachineSpec("coke_kiln", VoltageTier.LV, 1_600, null));
        add(new MachineSpec("crucible", VoltageTier.LV, 1_600, null));
        add(new MachineSpec("liquid_heat_exchanger", VoltageTier.LV, 1_600, null));
        add(new MachineSpec("miner", VoltageTier.LV, 800, null));
        add(new MachineSpec("pump", VoltageTier.LV, 800, null));
        add(new MachineSpec("scanner", VoltageTier.HV, 512_000, null));
        add(new MachineSpec("pattern_storage", VoltageTier.LV, 800, null));
        add(new MachineSpec("solid_canner", VoltageTier.LV, 800, null));
        add(new MachineSpec("trade_o_mat", VoltageTier.LV, 800, null));
        add(new MachineSpec("sorting_machine", VoltageTier.LV, 800, null));
        add(new MachineSpec("weighted_item_distributor", VoltageTier.LV, 800, null));
        add(new MachineSpec("weighted_fluid_distributor", VoltageTier.LV, 800, null));
        add(new MachineSpec("solar_distiller", VoltageTier.LV, 800, null));
        add(new MachineSpec("burning_box", VoltageTier.LV, 800, null));
        add(new MachineSpec("uu_assembly_bench", VoltageTier.HV, 100_000, null));
    }

    private MachineCatalog() { }

    private static void add(MachineSpec spec) { MACHINES.put(spec.id(), spec); }

    public static MachineSpec find(String id) { return id == null ? null : MACHINES.get(id); }
    public static List<MachineSpec> all() {
        return Collections.unmodifiableList(new ArrayList<MachineSpec>(MACHINES.values()));
    }
}
