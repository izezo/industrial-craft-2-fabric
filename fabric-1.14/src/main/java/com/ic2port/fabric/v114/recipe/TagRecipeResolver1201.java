package com.ic2port.fabric.v114.recipe;

import com.ic2port.core.recipe.MultiOutputRecipeBook;
import com.ic2port.core.recipe.RecipeBook;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
/* regkeys */
import net.minecraft.tag.FluidTags;
import net.minecraft.tag.Tag;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Resolves modpack items and fluids via Fabric conventional ({@code c:}) tags
 * to canonical IC2 recipe identifiers without modifying core recipe books.
 */
public final class TagRecipeResolver1201 {
    public static final class TagMapping {
    private final Tag<Item> tag;
    private final String canonicalId;
    public TagMapping(Tag<Item> tag, String canonicalId) {
        this.tag = tag;
        this.canonicalId = canonicalId;
    }
    public Tag<Item> tag() { return this.tag; }
    public String canonicalId() { return this.canonicalId; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TagMapping)) return false;
        TagMapping that = (TagMapping) o;
        return java.util.Objects.equals(this.tag, that.tag) && java.util.Objects.equals(this.canonicalId, that.canonicalId);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.tag, this.canonicalId); }
    @Override public String toString() { return "TagMapping[tag=" + this.tag + ", canonicalId=" + this.canonicalId + "]"; }
}

    // Conventional fluid tags
    public static Tag<net.minecraft.block.Block> blockTag(String namespace, String path) {
        return net.fabricmc.fabric.api.tag.TagRegistry.block(new Identifier(namespace, path));
    }

    public static final Tag<Fluid> FLUID_WATER = fluidTag("c", "water");
    public static final Tag<Fluid> FLUID_LAVA = fluidTag("c", "lava");
    public static final Tag<Fluid> FLUID_STEAM = fluidTag("c", "steam");
    public static final Tag<Fluid> FLUID_SUPERHEATED_STEAM = fluidTag("c", "superheated_steam");
    public static final Tag<Fluid> FLUID_DISTILLED_WATER = fluidTag("c", "distilled_water");
    public static final Tag<Fluid> FLUID_COOLANT = fluidTag("c", "coolant");
    public static final Tag<Fluid> FLUID_HOT_COOLANT = fluidTag("c", "hot_coolant");
    public static final Tag<Fluid> FLUID_BIOMASS = fluidTag("c", "biomass");
    public static final Tag<Fluid> FLUID_BIOGAS = fluidTag("c", "biogas");
    public static final Tag<Fluid> FLUID_CREOSOTE = fluidTag("c", "creosote");
    public static final Tag<Fluid> FLUID_UU_MATTER = fluidTag("c", "uu_matter");
    public static final Tag<Fluid> FLUID_CONSTRUCTION_FOAM = fluidTag("c", "construction_foam");
    public static final Tag<Fluid> FLUID_AIR = fluidTag("c", "air");
    public static final Tag<Fluid> FLUID_MILK = fluidTag("c", "milk");
    public static final Tag<Fluid> FLUID_BIOFUEL = fluidTag("c", "biofuel");
    public static final Tag<Fluid> FLUID_DIESEL = fluidTag("c", "diesel");
    public static final Tag<Fluid> FLUID_CRUDE_OIL = fluidTag("c", "crude_oil");

    // Common additive / reagent item tags
    public static final Tag<Item> ITEM_REDSTONE = itemTag("c", "dusts/redstone");
    public static final Tag<Item> ITEM_REDSTONE_FLAT = itemTag("c", "redstone_dusts");
    public static final Tag<Item> ITEM_LAPIS_GEM = itemTag("c", "gems/lapis");
    public static final Tag<Item> ITEM_LAPIS_DUST = itemTag("c", "dusts/lapis");
    public static final Tag<Item> ITEM_LAPIS_DUST_FLAT = itemTag("c", "lapis_dusts");
    public static final Tag<Item> ITEM_MILK_DUST = itemTag("c", "dusts/milk");
    public static final Tag<Item> ITEM_REDSTONE_BLOCK = itemTag("c", "storage_blocks/redstone");
    public static final Tag<Item> ITEM_LAPIS_BLOCK = itemTag("c", "storage_blocks/lapis");

    private static final List<TagMapping> ITEM_MAPPINGS = new ArrayList<>();
    private static final Map<String, List<Tag<Item>>> TAGS_BY_CANONICAL = new LinkedHashMap<>();

    static {
        // Ores
        addMaterial("iron_ores", "ores/iron", "minecraft:iron_ore");
        addMaterial("gold_ores", "ores/gold", "minecraft:gold_ore");
        addMaterial("tin_ores", "ores/tin", "ic2port:tin_ore");
        addMaterial("lead_ores", "ores/lead", "ic2port:lead_ore");
        addMaterial("silver_ores", "ores/silver", "ic2port:silver_ore");
        addMaterial("uranium_ores", "ores/uranium", "ic2port:uranium_ore");
        addMaterial("iridium_ores", "ores/iridium", "ic2port:iridium_ore");
        addMaterial("copper_ores", "ores/copper", "ic2port:copper_ore");
        addMaterial("copper_ores", "ores/copper", "minecraft:copper_ore");

        // Raw materials (omitted on 1.16.5 classic ore progression)

        // Ingots
        addMaterial("tin_ingots", "ingots/tin", "ic2port:tin_ingot");
        addMaterial("lead_ingots", "ingots/lead", "ic2port:lead_ingot");
        addMaterial("silver_ingots", "ingots/silver", "ic2port:silver_ingot");
        addMaterial("bronze_ingots", "ingots/bronze", "ic2port:bronze_ingot");
        addMaterial("steel_ingots", "ingots/steel", "ic2port:steel_ingot");
        addMaterial("uranium_ingots", "ingots/uranium", "ic2port:uranium_ingot");
        addMaterial("plutonium_ingots", "ingots/plutonium", "ic2port:plutonium");
        addMaterial("refined_iron_ingots", "ingots/refined_iron", "ic2port:refined_iron_ingot");
        addMaterial("iridium_ingots", "ingots/iridium", "ic2port:iridium_ingot");
        addMaterial("copper_ingots", "ingots/copper", "minecraft:copper_ingot");
        addMaterial("copper_ingots", "ingots/copper", "ic2port:copper_ingot");
        addMaterial("iron_ingots", "ingots/iron", "minecraft:iron_ingot");
        addMaterial("gold_ingots", "ingots/gold", "minecraft:gold_ingot");

        // Dusts
        for (String mat : new String[]{
                "copper", "tin", "lead", "iron", "gold", "silver", "bronze", "steel",
                "uranium", "coal", "lapis", "obsidian", "diamond", "emerald",
                "sulfur", "lithium", "silicon_dioxide", "clay", "glowstone", "stone",
                "quartz", "wood", "charcoal", "coke", "refined_iron", "hydrated_coal"
        }) {
            addMaterial(mat + "_dusts", "dusts/" + mat, "ic2port:" + mat + "_dust");
        }
        add("dusts/silicondioxide", "ic2port:silicon_dioxide_dust");
        add("dusts/hydratedcoal", "ic2port:hydrated_coal_dust");

        // Plates & Dense plates
        for (String mat : new String[]{
                "copper", "tin", "lead", "iron", "gold", "silver", "bronze", "steel",
                "lapis", "obsidian", "uranium"
        }) {
            addMaterial(mat + "_plates", "plates/" + mat, "ic2port:plate_" + mat);
            addMaterial("dense_" + mat + "_plates", "plates/dense_" + mat, "ic2port:dense_plate_" + mat);
        }
        addMaterial("iridium_plates", "plates/iridium", "ic2port:iridium_plate");
        addMaterial("iridium_alloy_plates", "plates/iridium_alloy", "ic2port:plate_iridium_alloy");

        // Storage blocks
        for (String mat : new String[]{
                "tin", "lead", "silver", "bronze", "steel", "uranium", "refined_iron"
        }) {
            addMaterial(mat + "_blocks", "storage_blocks/" + mat, "ic2port:" + mat + "_block");
        }
        addMaterial("copper_blocks", "storage_blocks/copper", "minecraft:copper_block");
        addMaterial("copper_blocks", "storage_blocks/copper", "ic2port:copper_block");

        // Casings & Nuggets & Industrial
        for (String mat : new String[]{"iron", "copper", "tin", "lead", "gold", "bronze", "steel"}) {
            addMaterial(mat + "_casings", "casings/" + mat, "ic2port:casing_" + mat);
        }
        addMaterial("uranium_nuggets", "nuggets/uranium", "ic2port:uranium_nugget");
        addMaterial("iridium_nuggets", "nuggets/iridium", "ic2port:iridium_shard");
        add("rubber", "ic2port:rubber");
        add("rubbers", "ic2port:rubber");
        add("resin", "ic2port:resin");
        add("raw_rubber", "ic2port:resin");
        add("coke", "ic2port:coke");
        add("coal_coke", "ic2port:coke");
        add("slag", "ic2port:slag");
    }

    private TagRecipeResolver1201() { }

    private static void addMaterial(String flatPath, String nestedPath, String canonicalId) {
        add(flatPath, canonicalId);
        add(nestedPath, canonicalId);
    }

    private static void add(String path, String canonicalId) {
        Tag<Item> key = itemTag("c", path);
        ITEM_MAPPINGS.add(new TagMapping(key, canonicalId));
        TAGS_BY_CANONICAL.computeIfAbsent(canonicalId, ignored -> new ArrayList<>()).add(key);
    }

    public static Tag<Item> itemTag(String namespace, String path) {
        return net.fabricmc.fabric.api.tag.TagRegistry.item(new Identifier(namespace, path));
    }

    public static Tag<Fluid> fluidTag(String namespace, String path) {
        return net.fabricmc.fabric.api.tag.TagRegistry.fluid(new Identifier(namespace, path));
    }

    /**
     * Resolves an input stack against {@code book} using its exact ID first,
     * then falling back to conventional {@code c:} tags mapped to canonical IDs.
     */
    public static String resolveMachineInputId(ItemStack stack, RecipeBook book) {
        if (stack == null || stack.isEmpty() || book == null) return null;
        String exact = Reg119.ITEM.getId(stack.getItem()).toString();
        if ("ic2port:universal_fluid_cell".equals(exact) || "ic2port:fluid_cell".equals(exact)) {
            com.ic2port.fabric.v114.fluid.compat.FluidVariant fv = com.ic2port.fabric.v114.item.FluidCellItem1201.fluid(stack);
            int mb = com.ic2port.fabric.v114.item.FluidCellItem1201.amountMb(stack);
            if (!fv.isBlank()) {
                if (mb < 1000) return null;
                String fPath = Reg119.FLUID.getId(fv.getFluid()).getPath();
                String cellId = "ic2port:" + fPath + "_cell";
                return book.find(cellId) != null ? cellId : null;
            }
        }
        if (book.find(exact) != null) return exact;
        String coreId = com.ic2port.fabric.v114.util.Misc116.toCoreItemId(exact);
        if (!coreId.equals(exact) && book.find(coreId) != null) return coreId;
        for (TagMapping mapping : ITEM_MAPPINGS) {
            if (com.ic2port.fabric.v114.util.Misc116.isIn(stack, mapping.tag()) && book.find(mapping.canonicalId()) != null) {
                return mapping.canonicalId();
            }
        }
        return null;
    }

    /**
     * Resolves an input stack against a multi-output {@code book} using its exact
     * ID first, then falling back to conventional {@code c:} tags.
     */
    public static String resolveMultiOutputInputId(ItemStack stack, MultiOutputRecipeBook book) {
        if (stack == null || stack.isEmpty() || book == null) return null;
        String exact = Reg119.ITEM.getId(stack.getItem()).toString();
        if ("ic2port:universal_fluid_cell".equals(exact) || "ic2port:fluid_cell".equals(exact)) {
            com.ic2port.fabric.v114.fluid.compat.FluidVariant fv = com.ic2port.fabric.v114.item.FluidCellItem1201.fluid(stack);
            int mb = com.ic2port.fabric.v114.item.FluidCellItem1201.amountMb(stack);
            if (!fv.isBlank()) {
                if (mb < 1000) return null;
                String fPath = Reg119.FLUID.getId(fv.getFluid()).getPath();
                String cellId = "ic2port:" + fPath + "_cell";
                return book.find(cellId) != null ? cellId : null;
            }
        }
        if (book.find(exact) != null) return exact;
        String coreId = com.ic2port.fabric.v114.util.Misc116.toCoreItemId(exact);
        if (!coreId.equals(exact) && book.find(coreId) != null) return coreId;
        for (TagMapping mapping : ITEM_MAPPINGS) {
            if (com.ic2port.fabric.v114.util.Misc116.isIn(stack, mapping.tag()) && book.find(mapping.canonicalId()) != null) {
                return mapping.canonicalId();
            }
        }
        return null;
    }

    public static List<Tag<Item>> tagsForCanonicalInput(String canonicalId) {
        List<Tag<Item>> list = TAGS_BY_CANONICAL.get(canonicalId);
        return list == null ? Collections.emptyList() : Collections.unmodifiableList(list);
    }

    public static boolean isFluid(FluidVariant variant, Tag<Fluid> tag) {
        return variant != null && !variant.isBlank() && isFluid(variant.getFluid(), tag);
    }

    public static boolean isFluid(Fluid fluid, Tag<Fluid> tag) {
        if (fluid == null || fluid == Fluids.EMPTY || tag == null) return false;
        return tag.contains(fluid);
    }

    public static boolean isWater(FluidVariant variant) {
        return variant != null && !variant.isBlank() && isWater(variant.getFluid());
    }

    public static boolean isWater(Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) return false;
        if (fluid == Fluids.WATER) return true;
        return FluidTags.WATER.contains(fluid) || FLUID_WATER.contains(fluid);
    }

    public static boolean isLava(FluidVariant variant) {
        return variant != null && !variant.isBlank() && isLava(variant.getFluid());
    }

    public static boolean isLava(Fluid fluid) {
        if (fluid == null || fluid == Fluids.EMPTY) return false;
        if (fluid == Fluids.LAVA) return true;
        return FluidTags.LAVA.contains(fluid) || FLUID_LAVA.contains(fluid);
    }

    public static boolean isRedstoneDust(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (com.ic2port.fabric.v114.util.Misc116.isOf(stack, net.minecraft.item.Items.REDSTONE)
                || com.ic2port.fabric.v114.util.Misc116.isIn(stack, ITEM_REDSTONE) || com.ic2port.fabric.v114.util.Misc116.isIn(stack, ITEM_REDSTONE_FLAT));
    }

    public static boolean isLapis(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (com.ic2port.fabric.v114.util.Misc116.isOf(stack, net.minecraft.item.Items.LAPIS_LAZULI)
                || com.ic2port.fabric.v114.util.Misc116.isIn(stack, ITEM_LAPIS_GEM) || com.ic2port.fabric.v114.util.Misc116.isIn(stack, ITEM_LAPIS_DUST) || com.ic2port.fabric.v114.util.Misc116.isIn(stack, ITEM_LAPIS_DUST_FLAT));
    }

    public static boolean isLapisDust(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (com.ic2port.fabric.v114.util.Misc116.isIn(stack, ITEM_LAPIS_DUST) || com.ic2port.fabric.v114.util.Misc116.isIn(stack, ITEM_LAPIS_DUST_FLAT));
    }
}
