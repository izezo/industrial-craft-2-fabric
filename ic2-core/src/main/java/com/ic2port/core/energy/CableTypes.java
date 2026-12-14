package com.ic2port.core.energy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cable specifications aligned with IC2 Experimental 2.8.222-ex112 voltage tiers,
 * insulation status, and per-block milli-EU losses.
 */
public final class CableTypes {
    private CableTypes() { }

    /** Tin cable (uninsulated): LV, 32 EU packets, 0.2 EU/block. */
    public static final CableSpec TIN = new CableSpec("tin", VoltageTier.LV, 32, 200, false);

    /** Insulated tin cable: LV, 32 EU packets, 0.2 EU/block. */
    public static final CableSpec INSULATED_TIN = new CableSpec("insulated_tin", VoltageTier.LV, 32, 200, true);

    /** Copper cable (uninsulated): MV, 128 EU packets, 0.2 EU/block. */
    public static final CableSpec COPPER = new CableSpec("copper", VoltageTier.MV, 128, 200, false);

    /** Insulated copper cable: MV, 128 EU packets, 0.2 EU/block. */
    public static final CableSpec INSULATED_COPPER =
            new CableSpec("insulated_copper", VoltageTier.MV, 128, 200, true);

    /** Gold cable (uninsulated): HV, 512 EU packets, 0.4 EU/block. */
    public static final CableSpec GOLD = new CableSpec("gold", VoltageTier.HV, 512, 400, false);

    /** 1x Insulated gold cable: HV, 512 EU packets, 0.4 EU/block (partially insulated). */
    public static final CableSpec INSULATED_GOLD =
            new CableSpec("insulated_gold", VoltageTier.HV, 512, 400, false);

    /** 2x Insulated gold cable: HV, 512 EU packets, 0.4 EU/block. */
    public static final CableSpec DOUBLE_INSULATED_GOLD =
            new CableSpec("double_insulated_gold", VoltageTier.HV, 512, 400, true);

    /** HV iron cable (uninsulated): EV, 2048 EU packets, 0.8 EU/block. */
    public static final CableSpec HV = new CableSpec("hv", VoltageTier.EV, 2048, 800, false);

    /** 1x Insulated HV cable: EV, 2048 EU packets, 0.8 EU/block. */
    public static final CableSpec INSULATED_HV =
            new CableSpec("insulated_hv", VoltageTier.EV, 2048, 800, false);

    /** 2x Insulated HV cable: EV, 2048 EU packets, 0.8 EU/block. */
    public static final CableSpec DOUBLE_INSULATED_IRON =
            new CableSpec("double_insulated_iron", VoltageTier.EV, 2048, 800, false);

    /** 3x Insulated HV cable: EV, 2048 EU packets, 0.8 EU/block. */
    public static final CableSpec TRIPLE_INSULATED_IRON =
            new CableSpec("triple_insulated_iron", VoltageTier.EV, 2048, 800, true);

    /** Glass fibre cable: IV, 8192 EU packets, 0.025 EU/block. */
    public static final CableSpec GLASS_FIBER = new CableSpec("glass_fiber", VoltageTier.IV, 8192, 25, true);

    /** Detector cable: IV, 8192 EU packets, 0.5 EU/block. */
    public static final CableSpec DETECTOR = new CableSpec("detector", VoltageTier.IV, 8192, 500, true);

    /** Splitter cable: IV, 8192 EU packets, 0.5 EU/block. */
    public static final CableSpec SPLITTER = new CableSpec("splitter", VoltageTier.IV, 8192, 500, true);

    private static final Map<String, CableSpec> ALL = new LinkedHashMap<String, CableSpec>();
    static {
        add(TIN);
        add(INSULATED_TIN);
        add(COPPER);
        add(INSULATED_COPPER);
        add(GOLD);
        add(INSULATED_GOLD);
        add(DOUBLE_INSULATED_GOLD);
        add(HV);
        add(INSULATED_HV);
        add(DOUBLE_INSULATED_IRON);
        add(TRIPLE_INSULATED_IRON);
        add(GLASS_FIBER);
        add(DETECTOR);
        add(SPLITTER);
    }

    private static void add(CableSpec spec) { ALL.put(spec.id(), spec); }

    public static CableSpec find(String id) { return id == null ? null : ALL.get(id); }
    public static List<CableSpec> all() {
        return Collections.unmodifiableList(new ArrayList<CableSpec>(ALL.values()));
    }
}
