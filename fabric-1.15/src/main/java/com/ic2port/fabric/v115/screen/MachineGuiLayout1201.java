package com.ic2port.fabric.v115.screen;

import net.minecraft.util.Identifier;

import java.util.Map;

/**
 * Immutable layout table mapping each IC2 processing machine ID to its authentic
 * original PNG texture (or null for XML drawDefault panels), dimensions, slot
 * coordinates, gauge anchors, and JEI/REI recipe click area.
 */
public final class MachineGuiLayout1201 {
    public static final class Rect {
    private final int x;
    private final int y;
    private final int w;
    private final int h;
    public Rect(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }
    public int x() { return this.x; }
    public int y() { return this.y; }
    public int w() { return this.w; }
    public int h() { return this.h; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Rect)) return false;
        Rect that = (Rect) o;
        return java.util.Objects.equals(this.x, that.x) && java.util.Objects.equals(this.y, that.y) && java.util.Objects.equals(this.w, that.w) && java.util.Objects.equals(this.h, that.h);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.x, this.y, this.w, this.h); }
    @Override public String toString() { return "Rect[x=" + this.x + ", y=" + this.y + ", w=" + this.w + ", h=" + this.h + "]"; }
}
    public static final class Pos {
    private final int x;
    private final int y;
    public Pos(int x, int y) {
        this.x = x;
        this.y = y;
    }
    public int x() { return this.x; }
    public int y() { return this.y; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Pos)) return false;
        Pos that = (Pos) o;
        return java.util.Objects.equals(this.x, that.x) && java.util.Objects.equals(this.y, that.y);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.x, this.y); }
    @Override public String toString() { return "Pos[x=" + this.x + ", y=" + this.y + "]"; }
}

    public enum PanelMode {
        DEFAULT_XML,
        ORE_WASHER_PARTIAL,
        CENTRIFUGE_PARTIAL,
        INDUCTION_OVERLAY,
        FULL_PNG
    }

    public static final class Layout {
    private final String id;
    private final PanelMode mode;
    private final Identifier texture;
    private final int width;
    private final int height;
    private final int invY;
    private final Pos input;
    private final Pos[] outputs;
    private final Pos[] upgrades;
    private final Pos discharge;
    private final Pos auxInput;
    private final Pos tool;
    private final Pos auxOutput;
    private final Pos bolt;
    private final Rect progress;
    private final Pos heat;
    private final boolean bigOutput;
    private final Rect inTank;
    private final Rect outTank;
    private final int fluidCapMb;
    public Layout(String id, PanelMode mode, Identifier texture, int width, int height, int invY, Pos input, Pos[] outputs, Pos[] upgrades, Pos discharge, Pos auxInput, Pos tool, Pos auxOutput, Pos bolt, Rect progress, Pos heat, boolean bigOutput, Rect inTank, Rect outTank, int fluidCapMb) {
        this.id = id;
        this.mode = mode;
        this.texture = texture;
        this.width = width;
        this.height = height;
        this.invY = invY;
        this.input = input;
        this.outputs = outputs;
        this.upgrades = upgrades;
        this.discharge = discharge;
        this.auxInput = auxInput;
        this.tool = tool;
        this.auxOutput = auxOutput;
        this.bolt = bolt;
        this.progress = progress;
        this.heat = heat;
        this.bigOutput = bigOutput;
        this.inTank = inTank;
        this.outTank = outTank;
        this.fluidCapMb = fluidCapMb;
    }
    public String id() { return this.id; }
    public PanelMode mode() { return this.mode; }
    public Identifier texture() { return this.texture; }
    public int width() { return this.width; }
    public int height() { return this.height; }
    public int invY() { return this.invY; }
    public Pos input() { return this.input; }
    public Pos[] outputs() { return this.outputs; }
    public Pos[] upgrades() { return this.upgrades; }
    public Pos discharge() { return this.discharge; }
    public Pos auxInput() { return this.auxInput; }
    public Pos tool() { return this.tool; }
    public Pos auxOutput() { return this.auxOutput; }
    public Pos bolt() { return this.bolt; }
    public Rect progress() { return this.progress; }
    public Pos heat() { return this.heat; }
    public boolean bigOutput() { return this.bigOutput; }
    public Rect inTank() { return this.inTank; }
    public Rect outTank() { return this.outTank; }
    public int fluidCapMb() { return this.fluidCapMb; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Layout)) return false;
        Layout that = (Layout) o;
        return java.util.Objects.equals(this.id, that.id) && java.util.Objects.equals(this.mode, that.mode) && java.util.Objects.equals(this.texture, that.texture) && java.util.Objects.equals(this.width, that.width) && java.util.Objects.equals(this.height, that.height) && java.util.Objects.equals(this.invY, that.invY) && java.util.Objects.equals(this.input, that.input) && java.util.Objects.equals(this.outputs, that.outputs) && java.util.Objects.equals(this.upgrades, that.upgrades) && java.util.Objects.equals(this.discharge, that.discharge) && java.util.Objects.equals(this.auxInput, that.auxInput) && java.util.Objects.equals(this.tool, that.tool) && java.util.Objects.equals(this.auxOutput, that.auxOutput) && java.util.Objects.equals(this.bolt, that.bolt) && java.util.Objects.equals(this.progress, that.progress) && java.util.Objects.equals(this.heat, that.heat) && java.util.Objects.equals(this.bigOutput, that.bigOutput) && java.util.Objects.equals(this.inTank, that.inTank) && java.util.Objects.equals(this.outTank, that.outTank) && java.util.Objects.equals(this.fluidCapMb, that.fluidCapMb);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.id, this.mode, this.texture, this.width, this.height, this.invY, this.input, this.outputs, this.upgrades, this.discharge, this.auxInput, this.tool, this.auxOutput, this.bolt, this.progress, this.heat, this.bigOutput, this.inTank, this.outTank, this.fluidCapMb); }
    @Override public String toString() { return "Layout[id=" + this.id + ", mode=" + this.mode + ", texture=" + this.texture + ", width=" + this.width + ", height=" + this.height + ", invY=" + this.invY + ", input=" + this.input + ", outputs=" + this.outputs + ", upgrades=" + this.upgrades + ", discharge=" + this.discharge + ", auxInput=" + this.auxInput + ", tool=" + this.tool + ", auxOutput=" + this.auxOutput + ", bolt=" + this.bolt + ", progress=" + this.progress + ", heat=" + this.heat + ", bigOutput=" + this.bigOutput + ", inTank=" + this.inTank + ", outTank=" + this.outTank + ", fluidCapMb=" + this.fluidCapMb + "]"; }
    public boolean hasPanelPng() { return mode == PanelMode.FULL_PNG && texture != null; }
}

    private static final Pos[] DEF_UPGRADES = {
            new Pos(152, 8), new Pos(152, 26), new Pos(152, 44), new Pos(152, 62)
    };
    private static final Pos[] LOW_UPGRADES = {
            new Pos(152, 26), new Pos(152, 44), new Pos(152, 62), new Pos(152, 80)
    };

    private static final Layout CLASSIC_DEFAULT = classic("classic", new Rect(80, 35, 22, 15));

    private static Layout classic(String id, Rect progress) {
        return new Layout(
                id, PanelMode.DEFAULT_XML, null, 176, 166, 84,
                new Pos(56, 17), new Pos[]{new Pos(116, 35)}, DEF_UPGRADES,
                new Pos(56, 53), new Pos(35, 17), new Pos(35, 53), new Pos(116, 53),
                new Pos(55, 36), progress, null, true, null, null, 4000
        );
    }

    private static final Map<String, Layout> LAYOUTS = com.ic2port.fabric.v115.util.Col116.mapOfEntries(
            com.ic2port.fabric.v115.util.Col116.entry("macerator", classic("macerator", new Rect(80, 38, 21, 11))),
            com.ic2port.fabric.v115.util.Col116.entry("crusher", classic("crusher", new Rect(80, 38, 21, 11))),
            com.ic2port.fabric.v115.util.Col116.entry("extractor", classic("extractor", new Rect(80, 35, 22, 15))),
            com.ic2port.fabric.v115.util.Col116.entry("compressor", classic("compressor", new Rect(80, 35, 22, 15))),
            com.ic2port.fabric.v115.util.Col116.entry("electric_furnace", classic("electric_furnace", new Rect(80, 35, 22, 15))),
            com.ic2port.fabric.v115.util.Col116.entry("recycler", classic("recycler", new Rect(80, 35, 18, 15))),

            com.ic2port.fabric.v115.util.Col116.entry("ore_washer", new Layout(
                    "ore_washer", PanelMode.ORE_WASHER_PARTIAL,
                    OriginalGui1201.texture("guiorewashingplant.png"), 176, 166, 84,
                    new Pos(104, 17),
                    new Pos[]{new Pos(86, 62), new Pos(104, 62), new Pos(122, 62)},
                    DEF_UPGRADES, new Pos(11, 54), new Pos(38, 17), new Pos(38, 62), new Pos(122, 62),
                    new Pos(11, 37), new Rect(103, 39, 20, 19), null, false,
                    new Rect(60, 20, 20, 55), null, 8000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("thermal_centrifuge", new Layout(
                    "thermal_centrifuge", PanelMode.CENTRIFUGE_PARTIAL,
                    OriginalGui1201.texture("guitermalcentrifuge.png"), 176, 166, 84,
                    new Pos(11, 18),
                    new Pos[]{new Pos(124, 18), new Pos(124, 36), new Pos(124, 54)},
                    DEF_UPGRADES, new Pos(11, 54), new Pos(11, 18), new Pos(11, 54), new Pos(124, 54),
                    new Pos(11, 37), new Rect(84, 25, 5, 30), new Pos(68, 67), false,
                    null, null, 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("metal_former", new Layout(
                    "metal_former", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guimetalformer.png"), 176, 166, 84,
                    new Pos(17, 17), new Pos[]{new Pos(116, 35)}, DEF_UPGRADES,
                    new Pos(17, 53), new Pos(17, 17), new Pos(17, 53), new Pos(116, 53),
                    new Pos(16, 36), new Rect(52, 39, 46, 9), null, true,
                    null, null, 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("block_cutter", new Layout(
                    "block_cutter", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guiblockcutter.png"), 176, 166, 84,
                    new Pos(26, 17), new Pos[]{new Pos(116, 35)}, DEF_UPGRADES,
                    new Pos(26, 53), new Pos(26, 17), new Pos(70, 35), new Pos(116, 53),
                    new Pos(25, 36), new Rect(55, 33, 46, 17), null, true,
                    null, null, 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("blast_furnace", new Layout(
                    "blast_furnace", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guiblastfurnacenew.png"), 176, 166, 84,
                    new Pos(35, 33), new Pos[]{new Pos(134, 56)},
                    new Pos[]{new Pos(152, 8), new Pos(152, 26), new Pos(134, 8), new Pos(134, 26)},
                    new Pos(152, 44), new Pos(9, 63), new Pos(27, 63), new Pos(152, 56),
                    null, new Rect(71, 30, 27, 27), new Pos(67, 68), false,
                    new Rect(11, 11, 12, 47), null, 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("induction_furnace", new Layout(
                    "induction_furnace", PanelMode.INDUCTION_OVERLAY,
                    null, 176, 166, 84,
                    new Pos(43, 17), new Pos[]{new Pos(113, 35)}, DEF_UPGRADES,
                    new Pos(51, 53), new Pos(59, 17), new Pos(51, 53), new Pos(129, 35),
                    new Pos(51, 36), new Rect(81, 35, 22, 15), new Pos(10, 36), false,
                    null, null, 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("canner", new Layout(
                    "canner", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guicanner.png"), 176, 184, 102,
                    new Pos(80, 44), new Pos[]{new Pos(119, 17)}, LOW_UPGRADES,
                    new Pos(8, 80), new Pos(41, 17), new Pos(41, 17), new Pos(119, 17),
                    new Pos(8, 61), new Rect(74, 22, 22, 15), null, false,
                    new Rect(39, 42, 20, 55), new Rect(117, 42, 20, 55), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("solid_canner", new Layout(
                    "solid_canner", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guisolidcanner.png"), 176, 166, 84,
                    new Pos(37, 36), new Pos[]{new Pos(116, 36)}, DEF_UPGRADES,
                    new Pos(8, 62), new Pos(67, 36), new Pos(67, 36), new Pos(116, 36),
                    new Pos(8, 44), new Rect(89, 36, 22, 15), null, false,
                    null, null, 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("fluid_bottler", new Layout(
                    "fluid_bottler", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guibottler.png"), 176, 184, 102,
                    new Pos(44, 35), new Pos[]{new Pos(117, 53)}, LOW_UPGRADES,
                    new Pos(8, 53), new Pos(44, 72), new Pos(44, 72), new Pos(117, 53),
                    new Pos(8, 34), new Rect(99, 56, 16, 11), null, false,
                    new Rect(79, 37, 12, 47), null, 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("electrolyzer", new Layout(
                    "electrolyzer", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guielectrolyzer.png"), 176, 166, 84,
                    new Pos(53, 18), new Pos[]{new Pos(111, 18)}, DEF_UPGRADES,
                    new Pos(8, 62), new Pos(53, 18), new Pos(53, 18), new Pos(111, 18),
                    new Pos(8, 43), new Rect(74, 22, 24, 9), null, false,
                    new Rect(28, 18, 20, 55), new Rect(130, 18, 20, 55), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("fermenter", new Layout(
                    "fermenter", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guifermenter.png"), 176, 184, 102,
                    new Pos(14, 46), new Pos[]{new Pos(86, 83)}, DEF_UPGRADES,
                    new Pos(14, 64), new Pos(14, 64), new Pos(14, 64), new Pos(148, 43),
                    null, new Rect(42, 41, 40, 3), new Pos(38, 88), false,
                    new Rect(38, 49, 48, 30), new Rect(129, 26, 12, 47), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("condenser", new Layout(
                    "condenser", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guicondenser.png"), 176, 184, 102,
                    new Pos(26, 26), new Pos[]{new Pos(134, 26)},
                    new Pos[]{new Pos(26, 26), new Pos(26, 44), new Pos(134, 26), new Pos(134, 44)},
                    new Pos(8, 44), new Pos(26, 44), new Pos(152, 73), new Pos(134, 44),
                    new Pos(8, 25), new Rect(47, 63, 82, 7), null, false,
                    new Rect(46, 27, 84, 33), new Rect(46, 74, 84, 15), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("solar_distiller", new Layout(
                    "solar_distiller", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guisolardestiller.png"), 176, 184, 102,
                    new Pos(17, 27), new Pos[]{new Pos(136, 64)},
                    new Pos[]{new Pos(152, 8), new Pos(152, 26), new Pos(134, 8), new Pos(134, 26)},
                    new Pos(17, 45), new Pos(17, 45), new Pos(17, 45), new Pos(136, 82),
                    null, new Rect(64, 32, 32, 16), null, false,
                    new Rect(37, 43, 53, 18), new Rect(115, 55, 17, 43), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("liquid_heat_exchanger", new Layout(
                    "liquid_heat_exchanger", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guiheatsourcefluid.png"), 176, 204, 122,
                    new Pos(8, 103), new Pos[]{new Pos(134, 103)}, DEF_UPGRADES,
                    new Pos(26, 103), new Pos(26, 103), new Pos(46, 50), new Pos(152, 103),
                    null, new Rect(68, 30, 40, 10), new Pos(17, 28), false,
                    new Rect(19, 48, 12, 42), new Rect(145, 48, 12, 42), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("steam_repressurizer", new Layout(
                    "steam_repressurizer", PanelMode.FULL_PNG,
                    OriginalGui1201.texture("guisteamrepressurizer.png"), 176, 166, 84,
                    new Pos(80, 17), new Pos[]{new Pos(80, 35)},
                    new Pos[]{new Pos(152, 8), new Pos(152, 26), new Pos(152, 44), new Pos(152, 62)},
                    new Pos(80, 53), new Pos(62, 17), new Pos(62, 35), new Pos(62, 53),
                    null, new Rect(68, 28, 40, 30), null, false,
                    new Rect(15, 19, 38, 47), new Rect(123, 19, 38, 47), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("coke_kiln", new Layout(
                    "coke_kiln", PanelMode.DEFAULT_XML, null, 176, 166, 84,
                    new Pos(50, 36), new Pos[]{new Pos(90, 36)}, DEF_UPGRADES,
                    new Pos(50, 54), new Pos(50, 18), new Pos(50, 54), new Pos(90, 54),
                    null, new Rect(71, 36, 16, 16), new Pos(71, 36), false,
                    null, new Rect(136, 17, 20, 55), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("burning_box", new Layout(
                    "burning_box", PanelMode.DEFAULT_XML, null, 176, 166, 84,
                    new Pos(81, 46), new Pos[]{new Pos(114, 46)}, DEF_UPGRADES,
                    new Pos(81, 64), new Pos(81, 46), new Pos(81, 46), new Pos(114, 46),
                    null, new Rect(81, 29, 16, 16), new Pos(81, 29), false,
                    null, null, 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("crucible", new Layout(
                    "crucible", PanelMode.DEFAULT_XML, null, 176, 166, 84,
                    new Pos(56, 36), new Pos[]{new Pos(112, 36)}, DEF_UPGRADES,
                    new Pos(56, 54), new Pos(56, 36), new Pos(56, 36), new Pos(112, 54),
                    null, new Rect(76, 36, 16, 16), new Pos(76, 36), false,
                    null, new Rect(136, 17, 20, 55), 4000
            )),

            com.ic2port.fabric.v115.util.Col116.entry("uu_assembly_bench", new Layout(
                    "uu_assembly_bench", PanelMode.DEFAULT_XML, null, 176, 166, 84,
                    new Pos(56, 17), new Pos[]{new Pos(116, 35)}, DEF_UPGRADES,
                    new Pos(56, 53), new Pos(35, 17), new Pos(35, 53), new Pos(116, 53),
                    new Pos(55, 36), new Rect(80, 35, 22, 15), null, true,
                    new Rect(10, 17, 20, 55), null, 4000
            ))
    );

    private MachineGuiLayout1201() { }

    public static Layout forId(String id) {
        if (id == null || id.isEmpty()) return CLASSIC_DEFAULT;
        return LAYOUTS.getOrDefault(id, CLASSIC_DEFAULT);
    }
}
