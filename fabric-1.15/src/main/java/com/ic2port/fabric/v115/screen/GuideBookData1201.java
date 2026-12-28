package com.ic2port.fabric.v115.screen;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Structured content and visual diagram specs for the 12-chapter (36-page) IC2 Engineer's Manual.
 * Every string pointing to UI text is a localization key validated by {@code verify_localization.py},
 * and every item/block ID is validated against the live registry during client self-test.
 */
public final class GuideBookData1201 {
    public static final int PAGES_PER_CHAPTER = 3;

    public enum VisualKind {
        CRAFTING_3X3,
        FLOW_CHAIN,
        SPEC_TABLE,
        REACTOR_GRID,
        MULTIBLOCK_LAYERS,
        SHOWCASE_STRIP
    }

    public static final class FlowStep {
    private final String itemId;
    private final String badgeKey;
    public FlowStep(String itemId, String badgeKey) {
        this.itemId = itemId;
        this.badgeKey = badgeKey;
    }
    public String itemId() { return this.itemId; }
    public String badgeKey() { return this.badgeKey; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FlowStep)) return false;
        FlowStep that = (FlowStep) o;
        return java.util.Objects.equals(this.itemId, that.itemId) && java.util.Objects.equals(this.badgeKey, that.badgeKey);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.itemId, this.badgeKey); }
    @Override public String toString() { return "FlowStep[itemId=" + this.itemId + ", badgeKey=" + this.badgeKey + "]"; }
}

    public static final class TableRow {
    private final String iconId;
    private final String col1Key;
    private final String col2Key;
    public TableRow(String iconId, String col1Key, String col2Key) {
        this.iconId = iconId;
        this.col1Key = col1Key;
        this.col2Key = col2Key;
    }
    public String iconId() { return this.iconId; }
    public String col1Key() { return this.col1Key; }
    public String col2Key() { return this.col2Key; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TableRow)) return false;
        TableRow that = (TableRow) o;
        return java.util.Objects.equals(this.iconId, that.iconId) && java.util.Objects.equals(this.col1Key, that.col1Key) && java.util.Objects.equals(this.col2Key, that.col2Key);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.iconId, this.col1Key, this.col2Key); }
    @Override public String toString() { return "TableRow[iconId=" + this.iconId + ", col1Key=" + this.col1Key + ", col2Key=" + this.col2Key + "]"; }
}

    public static final class LayerSpec {
    private final String labelKey;
    private final String[] grid9;
    public LayerSpec(String labelKey, String[] grid9) {
        this.labelKey = labelKey;
        this.grid9 = grid9;
    }
    public String labelKey() { return this.labelKey; }
    public String[] grid9() { return this.grid9; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LayerSpec)) return false;
        LayerSpec that = (LayerSpec) o;
        return java.util.Objects.equals(this.labelKey, that.labelKey) && java.util.Objects.equals(this.grid9, that.grid9);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.labelKey, this.grid9); }
    @Override public String toString() { return "LayerSpec[labelKey=" + this.labelKey + ", grid9=" + this.grid9 + "]"; }
}

    public static final class VisualSpec {
    private final VisualKind kind;
    private final String[] grid;
    private final String outputId;
    private final int outputCount;
    private final String captionKey;
    private final List<FlowStep> steps;
    private final List<String> headers;
    private final List<TableRow> rows;
    private final List<LayerSpec> layers;
    private final List<String> showcaseIds;
    public VisualSpec(VisualKind kind, String[] grid, String outputId, int outputCount, String captionKey, List<FlowStep> steps, List<String> headers, List<TableRow> rows, List<LayerSpec> layers, List<String> showcaseIds) {
        this.kind = kind;
        this.grid = grid;
        this.outputId = outputId;
        this.outputCount = outputCount;
        this.captionKey = captionKey;
        this.steps = steps;
        this.headers = headers;
        this.rows = rows;
        this.layers = layers;
        this.showcaseIds = showcaseIds;
    }
    public VisualKind kind() { return this.kind; }
    public String[] grid() { return this.grid; }
    public String outputId() { return this.outputId; }
    public int outputCount() { return this.outputCount; }
    public String captionKey() { return this.captionKey; }
    public List<FlowStep> steps() { return this.steps; }
    public List<String> headers() { return this.headers; }
    public List<TableRow> rows() { return this.rows; }
    public List<LayerSpec> layers() { return this.layers; }
    public List<String> showcaseIds() { return this.showcaseIds; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof VisualSpec)) return false;
        VisualSpec that = (VisualSpec) o;
        return java.util.Objects.equals(this.kind, that.kind) && java.util.Objects.equals(this.grid, that.grid) && java.util.Objects.equals(this.outputId, that.outputId) && java.util.Objects.equals(this.outputCount, that.outputCount) && java.util.Objects.equals(this.captionKey, that.captionKey) && java.util.Objects.equals(this.steps, that.steps) && java.util.Objects.equals(this.headers, that.headers) && java.util.Objects.equals(this.rows, that.rows) && java.util.Objects.equals(this.layers, that.layers) && java.util.Objects.equals(this.showcaseIds, that.showcaseIds);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.kind, this.grid, this.outputId, this.outputCount, this.captionKey, this.steps, this.headers, this.rows, this.layers, this.showcaseIds); }
    @Override public String toString() { return "VisualSpec[kind=" + this.kind + ", grid=" + this.grid + ", outputId=" + this.outputId + ", outputCount=" + this.outputCount + ", captionKey=" + this.captionKey + ", steps=" + this.steps + ", headers=" + this.headers + ", rows=" + this.rows + ", layers=" + this.layers + ", showcaseIds=" + this.showcaseIds + "]"; }
    public static VisualSpec crafting(String[] grid9, String outputId, int outputCount, String captionKey) {
            return new VisualSpec(VisualKind.CRAFTING_3X3, grid9, outputId, outputCount, captionKey,
                    com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf());
        }
    public static VisualSpec flow(FlowStep... steps) {
            return new VisualSpec(VisualKind.FLOW_CHAIN, new String[0], null, 0, null,
                    com.ic2port.fabric.v115.util.Col116.listOf(steps), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf());
        }
    public static VisualSpec table(String h0Key, String h1Key, String h2Key, TableRow... rows) {
            return new VisualSpec(VisualKind.SPEC_TABLE, new String[0], null, 0, null,
                    com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(h0Key, h1Key, h2Key), com.ic2port.fabric.v115.util.Col116.listOf(rows), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf());
        }
    public static VisualSpec reactor(String captionKey, String[] grid36) {
            return new VisualSpec(VisualKind.REACTOR_GRID, grid36, null, 0, captionKey,
                    com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf());
        }
    public static VisualSpec multiblock(String captionKey, LayerSpec... layers) {
            return new VisualSpec(VisualKind.MULTIBLOCK_LAYERS, new String[0], null, 0, captionKey,
                    com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(layers), com.ic2port.fabric.v115.util.Col116.listOf());
        }
    public static VisualSpec showcase(String captionKey, String... itemIds) {
            return new VisualSpec(VisualKind.SHOWCASE_STRIP, new String[0], null, 0, captionKey,
                    com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(), com.ic2port.fabric.v115.util.Col116.listOf(itemIds));
        }
}

    public static final class PageSpec {
    private final String titleKey;
    private final String bodyKey;
    private final VisualSpec visual;
    public PageSpec(String titleKey, String bodyKey, VisualSpec visual) {
        this.titleKey = titleKey;
        this.bodyKey = bodyKey;
        this.visual = visual;
    }
    public String titleKey() { return this.titleKey; }
    public String bodyKey() { return this.bodyKey; }
    public VisualSpec visual() { return this.visual; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PageSpec)) return false;
        PageSpec that = (PageSpec) o;
        return java.util.Objects.equals(this.titleKey, that.titleKey) && java.util.Objects.equals(this.bodyKey, that.bodyKey) && java.util.Objects.equals(this.visual, that.visual);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.titleKey, this.bodyKey, this.visual); }
    @Override public String toString() { return "PageSpec[titleKey=" + this.titleKey + ", bodyKey=" + this.bodyKey + ", visual=" + this.visual + "]"; }
}

    public static final class ChapterSpec {
    private final String id;
    private final String iconId;
    private final String nameKey;
    private final List<PageSpec> pages;
    public ChapterSpec(String id, String iconId, String nameKey, List<PageSpec> pages) {
        this.id = id;
        this.iconId = iconId;
        this.nameKey = nameKey;
        this.pages = pages;
    }
    public String id() { return this.id; }
    public String iconId() { return this.iconId; }
    public String nameKey() { return this.nameKey; }
    public List<PageSpec> pages() { return this.pages; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChapterSpec)) return false;
        ChapterSpec that = (ChapterSpec) o;
        return java.util.Objects.equals(this.id, that.id) && java.util.Objects.equals(this.iconId, that.iconId) && java.util.Objects.equals(this.nameKey, that.nameKey) && java.util.Objects.equals(this.pages, that.pages);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.id, this.iconId, this.nameKey, this.pages); }
    @Override public String toString() { return "ChapterSpec[id=" + this.id + ", iconId=" + this.iconId + ", nameKey=" + this.nameKey + ", pages=" + this.pages + "]"; }
}

    public static final List<ChapterSpec> CHAPTERS = com.ic2port.fabric.v115.util.Col116.listOf(
            // Chapter 0: Getting Started & Rubber
            new ChapterSpec("ch0", "rubber_sapling", "guide.ic2port.ch0.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch0.p0.title", "guide.ic2port.ch0.p0.body",
                            VisualSpec.crafting(new String[]{
                                    null, "minecraft:oak_planks", null,
                                    "minecraft:oak_planks", "minecraft:oak_planks", "minecraft:oak_planks",
                                    "minecraft:oak_planks", null, null
                            }, "treetap", 1, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch0.p1.title", "guide.ic2port.ch0.p1.body",
                            VisualSpec.flow(
                                    new FlowStep("resin", "guide.ic2port.badge.tap"),
                                    new FlowStep("rubber", "guide.ic2port.badge.smelt_ext"),
                                    new FlowStep("insulated_copper_cable", "guide.ic2port.badge.insulate"),
                                    new FlowStep("electronic_circuit", "guide.ic2port.badge.wire")
                            )),
                    new PageSpec("guide.ic2port.ch0.p2.title", "guide.ic2port.ch0.p2.body",
                            VisualSpec.showcase("guide.ic2port.vis.starter_tools",
                                    "wrench", "electric_wrench", "forge_hammer", "cutter", "coil", "electric_motor"))
            )),

            // Chapter 1: EU Power Grid & Cables
            new ChapterSpec("ch1", "copper_cable", "guide.ic2port.ch1.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch1.p0.title", "guide.ic2port.ch1.p0.body",
                            VisualSpec.table("guide.ic2port.tbl.cable", "guide.ic2port.tbl.limit", "guide.ic2port.tbl.loss",
                                    new TableRow("tin_cable", "guide.ic2port.tbl.lv32", "guide.ic2port.tbl.loss02"),
                                    new TableRow("copper_cable", "guide.ic2port.tbl.mv128", "guide.ic2port.tbl.loss02"),
                                    new TableRow("double_insulated_gold_cable", "guide.ic2port.tbl.hv512", "guide.ic2port.tbl.loss04"),
                                    new TableRow("triple_insulated_iron_cable", "guide.ic2port.tbl.ev2048", "guide.ic2port.tbl.loss08"),
                                    new TableRow("glass_fiber_cable", "guide.ic2port.tbl.iv8192", "guide.ic2port.tbl.loss0025")
                            )),
                    new PageSpec("guide.ic2port.ch1.p1.title", "guide.ic2port.ch1.p1.body",
                            VisualSpec.showcase("guide.ic2port.vis.cables",
                                    "tin_cable", "insulated_tin_cable", "double_insulated_gold_cable",
                                    "detector_cable", "splitter_cable", "eu_reader")),
                    new PageSpec("guide.ic2port.ch1.p2.title", "guide.ic2port.ch1.p2.body",
                            VisualSpec.crafting(new String[]{
                                    "minecraft:oak_planks", "insulated_tin_cable", "minecraft:oak_planks",
                                    "battery", "battery", "battery",
                                    "minecraft:oak_planks", "minecraft:oak_planks", "minecraft:oak_planks"
                            }, "batbox", 1, "guide.ic2port.vis.crafting"))
            )),

            // Chapter 2: Generators
            new ChapterSpec("ch2", "generator", "guide.ic2port.ch2.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch2.p0.title", "guide.ic2port.ch2.p0.body",
                            VisualSpec.crafting(new String[]{
                                    null, "battery", null,
                                    "plate_iron", "plate_iron", "plate_iron",
                                    null, "iron_furnace", null
                            }, "generator", 1, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch2.p1.title", "guide.ic2port.ch2.p1.body",
                            VisualSpec.crafting(new String[]{
                                    "coal_dust", "minecraft:glass", "coal_dust",
                                    "minecraft:glass", "coal_dust", "minecraft:glass",
                                    "electronic_circuit", "generator", "electronic_circuit"
                            }, "solar_generator", 1, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch2.p2.title", "guide.ic2port.ch2.p2.body",
                            VisualSpec.flow(
                                    new FlowStep("solid_heat_generator", "guide.ic2port.badge.hu"),
                                    new FlowStep("steam_generator", "guide.ic2port.badge.steam"),
                                    new FlowStep("steam_kinetic_generator", "guide.ic2port.badge.ku"),
                                    new FlowStep("kinetic_generator", "guide.ic2port.badge.eu")
                            ))
            )),

            // Chapter 3: Basic Processing Machines
            new ChapterSpec("ch3", "macerator", "guide.ic2port.ch3.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch3.p0.title", "guide.ic2port.ch3.p0.body",
                            VisualSpec.crafting(new String[]{
                                    null, "plate_iron", null,
                                    "plate_iron", null, "plate_iron",
                                    "plate_iron", "minecraft:furnace", "plate_iron"
                            }, "iron_furnace", 1, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch3.p1.title", "guide.ic2port.ch3.p1.body",
                            VisualSpec.crafting(new String[]{
                                    "minecraft:flint", "minecraft:flint", "minecraft:flint",
                                    "minecraft:cobblestone", "machine", "minecraft:cobblestone",
                                    null, "electronic_circuit", null
                            }, "macerator", 1, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch3.p2.title", "guide.ic2port.ch3.p2.body",
                            VisualSpec.flow(
                                    new FlowStep("minecraft:cobblestone", "guide.ic2port.badge.feed"),
                                    new FlowStep("recycler", "guide.ic2port.badge.scrap12"),
                                    new FlowStep("scrap", "guide.ic2port.badge.pack9"),
                                    new FlowStep("scrap_box", "guide.ic2port.badge.loot")
                            ))
            )),

            // Chapter 4: Raw Ores & Ore Processing
            new ChapterSpec("ch4", "crushed_tin", "guide.ic2port.ch4.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch4.p0.title", "guide.ic2port.ch4.p0.body",
                            VisualSpec.showcase("guide.ic2port.vis.raw_ores",
                                    "copper_ore", "tin_ore", "lead_ore", "silver_ore", "uranium_ore", "iridium_ore")),
                    new PageSpec("guide.ic2port.ch4.p1.title", "guide.ic2port.ch4.p1.body",
                            VisualSpec.flow(
                                    new FlowStep("tin_ore", "guide.ic2port.badge.mine"),
                                    new FlowStep("crushed_tin", "guide.ic2port.badge.macerate2x"),
                                    new FlowStep("purified_tin", "guide.ic2port.badge.wash"),
                                    new FlowStep("tin_dust", "guide.ic2port.badge.centrifuge")
                            )),
                    new PageSpec("guide.ic2port.ch4.p2.title", "guide.ic2port.ch4.p2.body",
                            VisualSpec.table("guide.ic2port.tbl.machine", "guide.ic2port.tbl.stage", "guide.ic2port.tbl.bonus",
                                    new TableRow("macerator", "guide.ic2port.tbl.ore_raw", "guide.ic2port.tbl.2x_crushed"),
                                    new TableRow("ore_washer", "guide.ic2port.tbl.water_wash", "guide.ic2port.tbl.tiny_stone"),
                                    new TableRow("thermal_centrifuge", "guide.ic2port.tbl.heat_sep", "guide.ic2port.tbl.byproduct")
                            ))
            )),

            // Chapter 5: Metalworking, Fluids & Multiblocks
            new ChapterSpec("ch5", "coke_kiln", "guide.ic2port.ch5.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch5.p0.title", "guide.ic2port.ch5.p0.body",
                            VisualSpec.showcase("guide.ic2port.vis.metalworking",
                                    "metal_former", "block_cutter", "industrial_workbench",
                                    "plate_copper", "copper_cable", "casing_iron")),
                    new PageSpec("guide.ic2port.ch5.p1.title", "guide.ic2port.ch5.p1.body",
                            VisualSpec.multiblock("guide.ic2port.vis.coke_layers",
                                    new LayerSpec("guide.ic2port.layer.bot", new String[]{
                                            "refractory_bricks", "refractory_bricks", "refractory_bricks",
                                            "refractory_bricks", "refractory_bricks", "refractory_bricks",
                                            "refractory_bricks", "coke_kiln_grate", "refractory_bricks"
                                    }),
                                    new LayerSpec("guide.ic2port.layer.mid", new String[]{
                                            "refractory_bricks", "refractory_bricks", "refractory_bricks",
                                            "refractory_bricks", null, "coke_kiln_hatch",
                                            "refractory_bricks", "coke_kiln", "refractory_bricks"
                                    }),
                                    new LayerSpec("guide.ic2port.layer.top", new String[]{
                                            "refractory_bricks", "refractory_bricks", "refractory_bricks",
                                            "refractory_bricks", "refractory_bricks", "refractory_bricks",
                                            "refractory_bricks", "refractory_bricks", "refractory_bricks"
                                    })
                            )),
                    new PageSpec("guide.ic2port.ch5.p2.title", "guide.ic2port.ch5.p2.body",
                            VisualSpec.flow(
                                    new FlowStep("minecraft:iron_ingot", "guide.ic2port.badge.air"),
                                    new FlowStep("blast_furnace", "guide.ic2port.badge.heat"),
                                    new FlowStep("steel_ingot", "guide.ic2port.badge.steel"),
                                    new FlowStep("slag", "guide.ic2port.badge.slag")
                            ))
            )),

            // Chapter 6: Machine Upgrades & Automation
            new ChapterSpec("ch6", "overclocker_upgrade", "guide.ic2port.ch6.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch6.p0.title", "guide.ic2port.ch6.p0.body",
                            VisualSpec.crafting(new String[]{
                                    "heat_storage", "heat_storage", "heat_storage",
                                    "insulated_copper_cable", "electronic_circuit", "insulated_copper_cable",
                                    null, null, null
                            }, "overclocker_upgrade", 2, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch6.p1.title", "guide.ic2port.ch6.p1.body",
                            VisualSpec.showcase("guide.ic2port.vis.upgrades",
                                    "ejector_upgrade", "pulling_upgrade", "fluid_ejector_upgrade",
                                    "fluid_pulling_upgrade", "redstone_inverter", "fluid_regulator")),
                    new PageSpec("guide.ic2port.ch6.p2.title", "guide.ic2port.ch6.p2.body",
                            VisualSpec.table("guide.ic2port.tbl.upgrade", "guide.ic2port.tbl.effect", "guide.ic2port.tbl.stack",
                                    new TableRow("overclocker_upgrade", "guide.ic2port.tbl.upg_oc", "guide.ic2port.tbl.eu_16x"),
                                    new TableRow("transformer_upgrade", "guide.ic2port.tbl.upg_tr", "guide.ic2port.tbl.tier_plus1"),
                                    new TableRow("energy_storage_upgrade", "guide.ic2port.tbl.upg_st", "guide.ic2port.tbl.cap_10k"),
                                    new TableRow("ejector_upgrade", "guide.ic2port.tbl.upg_ej", "guide.ic2port.tbl.side_cfg"),
                                    new TableRow("pulling_upgrade", "guide.ic2port.tbl.upg_pl", "guide.ic2port.tbl.side_cfg")
                            ))
            )),

            // Chapter 7: Nuclear Reactors
            new ChapterSpec("ch7", "nuclear_reactor", "guide.ic2port.ch7.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch7.p0.title", "guide.ic2port.ch7.p0.body",
                            VisualSpec.crafting(new String[]{
                                    "dense_plate_lead", "advanced_circuit", "dense_plate_lead",
                                    "reactor_chamber", "reactor_chamber", "reactor_chamber",
                                    "dense_plate_lead", "generator", "dense_plate_lead"
                            }, "nuclear_reactor", 1, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch7.p1.title", "guide.ic2port.ch7.p1.body",
                            VisualSpec.reactor("guide.ic2port.vis.reactor_mk1", new String[]{
                                    "heat_vent", "uranium_fuel_rod", "heat_vent", "advanced_heat_vent", "dual_uranium_fuel_rod", "advanced_heat_vent", "heat_vent", "uranium_fuel_rod", "heat_vent",
                                    "uranium_fuel_rod", "heat_vent", "component_heat_vent", "overclocked_heat_vent", "component_heat_vent", "overclocked_heat_vent", "component_heat_vent", "heat_vent", "uranium_fuel_rod",
                                    "heat_vent", "uranium_fuel_rod", "heat_vent", "advanced_heat_vent", "dual_uranium_fuel_rod", "advanced_heat_vent", "heat_vent", "uranium_fuel_rod", "heat_vent",
                                    "containment_plating", "heat_vent", "reactor_heat_vent", "component_heat_vent", "advanced_heat_vent", "component_heat_vent", "reactor_heat_vent", "heat_vent", "containment_plating"
                            })),
                    new PageSpec("guide.ic2port.ch7.p2.title", "guide.ic2port.ch7.p2.body",
                            VisualSpec.flow(
                                    new FlowStep("uranium_fuel_rod", "guide.ic2port.badge.burn"),
                                    new FlowStep("depleted_uranium_fuel_rod", "guide.ic2port.badge.depleted"),
                                    new FlowStep("small_plutonium", "guide.ic2port.badge.centrifuge"),
                                    new FlowStep("mox_fuel_rod", "guide.ic2port.badge.mox")
                            ))
            )),

            // Chapter 8: UU-Matter & Replication
            new ChapterSpec("ch8", "mass_fabricator", "guide.ic2port.ch8.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch8.p0.title", "guide.ic2port.ch8.p0.body",
                            VisualSpec.crafting(new String[]{
                                    "minecraft:glowstone_dust", "advanced_circuit", "minecraft:glowstone_dust",
                                    "advanced_machine", "lapotron_crystal", "advanced_machine",
                                    "minecraft:glowstone_dust", "advanced_circuit", "minecraft:glowstone_dust"
                            }, "mass_fabricator", 1, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch8.p1.title", "guide.ic2port.ch8.p1.body",
                            VisualSpec.flow(
                                    new FlowStep("iridium_ore", "guide.ic2port.badge.sample"),
                                    new FlowStep("scanner", "guide.ic2port.badge.scan"),
                                    new FlowStep("crystal_memory", "guide.ic2port.badge.save"),
                                    new FlowStep("pattern_storage", "guide.ic2port.badge.store")
                            )),
                    new PageSpec("guide.ic2port.ch8.p2.title", "guide.ic2port.ch8.p2.body",
                            VisualSpec.crafting(new String[]{
                                    "reinforced_stone", "reinforced_glass", "reinforced_stone",
                                    "teleporter", "teleporter", "teleporter",
                                    "hv_transformer", "mfe", "hv_transformer"
                            }, "replicator", 1, "guide.ic2port.vis.crafting"))
            )),

            // Chapter 9: Electric Tools, Armor & Keybinds
            new ChapterSpec("ch9", "quantum_chestplate", "guide.ic2port.ch9.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch9.p0.title", "guide.ic2port.ch9.p0.body",
                            VisualSpec.crafting(new String[]{
                                    null, "iridium_plate", null,
                                    "iridium_plate", "diamond_drill", "iridium_plate",
                                    null, "energy_crystal", null
                            }, "iridium_drill", 1, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch9.p1.title", "guide.ic2port.ch9.p1.body",
                            VisualSpec.showcase("guide.ic2port.vis.armor",
                                    "electric_jetpack", "jetpack", "lappack",
                                    "nano_helmet", "quantum_chestplate", "quantum_boots")),
                    new PageSpec("guide.ic2port.ch9.p2.title", "guide.ic2port.ch9.p2.body",
                            VisualSpec.table("guide.ic2port.tbl.gear", "guide.ic2port.tbl.keybind", "guide.ic2port.tbl.action",
                                    new TableRow("iridium_drill", "guide.ic2port.key.m", "guide.ic2port.act.tool_mode"),
                                    new TableRow("electric_jetpack", "guide.ic2port.key.alt_m", "guide.ic2port.act.hover"),
                                    new TableRow("nano_helmet", "guide.ic2port.key.shift_alt_m", "guide.ic2port.act.nv"),
                                    new TableRow("quantum_boots", "guide.ic2port.key.b_alt_m", "guide.ic2port.act.boots"),
                                    new TableRow("electric_wrench", "guide.ic2port.key.shift_rmb", "guide.ic2port.act.dismantle")
                            ))
            )),

            // Chapter 10: Agriculture, Fermenting & Brewing
            new ChapterSpec("ch10", "crop_sticks", "guide.ic2port.ch10.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch10.p0.title", "guide.ic2port.ch10.p0.body",
                            VisualSpec.crafting(new String[]{
                                    "minecraft:stick", null, "minecraft:stick",
                                    "minecraft:stick", null, "minecraft:stick",
                                    null, null, null
                            }, "crop_sticks", 2, "guide.ic2port.vis.crafting")),
                    new PageSpec("guide.ic2port.ch10.p1.title", "guide.ic2port.ch10.p1.body",
                            VisualSpec.showcase("guide.ic2port.vis.crops",
                                    "cropnalyzer", "cropmatron", "crop_seed_bag",
                                    "weeding_trowel", "fertilizer", "hydration_cell")),
                    new PageSpec("guide.ic2port.ch10.p2.title", "guide.ic2port.ch10.p2.body",
                            VisualSpec.flow(
                                    new FlowStep("bio_chaff", "guide.ic2port.badge.macerate"),
                                    new FlowStep("canner", "guide.ic2port.badge.water"),
                                    new FlowStep("fermenter", "guide.ic2port.badge.ferment"),
                                    new FlowStep("semifluid_generator", "guide.ic2port.badge.eu")
                            ))
            )),

            // Chapter 11: World Machines, Utilities & Explosives
            new ChapterSpec("ch11", "teleporter", "guide.ic2port.ch11.name", com.ic2port.fabric.v115.util.Col116.listOf(
                    new PageSpec("guide.ic2port.ch11.p0.title", "guide.ic2port.ch11.p0.body",
                            VisualSpec.showcase("guide.ic2port.vis.world_machines",
                                    "pump", "miner", "advanced_miner", "teleporter", "magnetizer", "chunk_loader")),
                    new PageSpec("guide.ic2port.ch11.p1.title", "guide.ic2port.ch11.p1.body",
                            VisualSpec.showcase("guide.ic2port.vis.utility_blocks",
                                    "personal_chest", "trade_o_mat", "energy_o_mat", "tesla_coil", "scaffold_wood", "foam_sprayer")),
                    new PageSpec("guide.ic2port.ch11.p2.title", "guide.ic2port.ch11.p2.body",
                            VisualSpec.showcase("guide.ic2port.vis.explosives",
                                    "itnt", "dynamite", "sticky_dynamite", "nuke", "reinforced_stone", "containment_box"))
            ))
    );

    private GuideBookData1201() {}

    /** Collects every item/block ID referenced anywhere in the guide for automated validation. */
    public static List<String> allReferencedItemIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (ChapterSpec ch : CHAPTERS) {
            ids.add(ch.iconId());
            for (PageSpec pg : ch.pages()) {
                VisualSpec v = pg.visual();
                for (String g : v.grid()) {
                    if (g != null) ids.add(g);
                }
                if (v.outputId() != null) ids.add(v.outputId());
                for (FlowStep s : v.steps()) {
                    if (s.itemId() != null) ids.add(s.itemId());
                }
                for (TableRow r : v.rows()) {
                    if (r.iconId() != null) ids.add(r.iconId());
                }
                for (LayerSpec l : v.layers()) {
                    for (String g : l.grid9()) {
                        if (g != null) ids.add(g);
                    }
                }
                for (String s : v.showcaseIds()) {
                    if (s != null) ids.add(s);
                }
            }
        }
        return new ArrayList<>(ids);
    }
}
