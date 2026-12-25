package com.ic2port.fabric.v26.world;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
//? if <26.3 {
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
//? }
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import java.util.function.Predicate;

/**
 * Adds the mod ores and rubber trees to overworld biomes.
 */
public final class OreGeneration1201 {
    //? if <26.3 {
    public static final Feature<NoneFeatureConfiguration> RUBBER_TREE_FEATURE = new RubberTreeFeature1201();
    //? } else {
    /*public static final RubberTreeFeature1201 RUBBER_TREE_FEATURE = new RubberTreeFeature1201();*///? }

    private OreGeneration1201() { }

    public static void registerFeatures() {
        //? if <26.3 {
        Registry.register(BuiltInRegistries.FEATURE, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "rubber_tree"), RUBBER_TREE_FEATURE);
        //? } else {
        /*Registry.register(BuiltInRegistries.FEATURE_TYPE, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "rubber_tree"), RubberTreeFeature1201.CODEC);*///? }
    }

    public static void initialize() {
        Predicate<BiomeSelectionContext> overworld = BiomeSelectors.foundInOverworld();
        add("tin_ore", ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && cfg.generateTinOre() && overworld.test(ctx);
        });
        add("lead_ore", ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && cfg.generateLeadOre() && overworld.test(ctx);
        });
        add("silver_ore", ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && cfg.generateSilverOre() && overworld.test(ctx);
        });
        add("uranium_ore", ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && cfg.generateUraniumOre() && overworld.test(ctx);
        });
        Predicate<BiomeSelectionContext> rubberBiomes = BiomeSelectors.tag(BiomeTags.IS_FOREST)
                .or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE))
                .or(BiomeSelectors.includeByKey(Biomes.SWAMP, Biomes.MANGROVE_SWAMP));
        BiomeModifications.addFeature(
                ctx -> {
                    PortConfig cfg = Ic2Config1201.get();
                    return cfg.enableWorldGeneration() && cfg.generateRubberTrees() && rubberBiomes.test(ctx);
                },
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "rubber_tree")));
    }

    private static void add(String name, Predicate<BiomeSelectionContext> selector) {
        ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, name));
        BiomeModifications.addFeature(selector, GenerationStep.Decoration.UNDERGROUND_ORES, key);
    }
}
