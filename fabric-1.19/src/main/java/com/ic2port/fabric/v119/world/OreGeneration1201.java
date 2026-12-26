package com.ic2port.fabric.v119.world;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v119.Ic2PortFabric1201;
import com.ic2port.fabric.v119.config.Ic2Config1201;
import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.PlacedFeature;

import java.util.function.Predicate;

/**
 * Adds the mod ores and rubber trees to overworld biomes.
 */
public final class OreGeneration1201 {
    public static final Feature<DefaultFeatureConfig> RUBBER_TREE_FEATURE = new RubberTreeFeature1201();

    private OreGeneration1201() { }

    public static void registerFeatures() {
        Registry.register(Registries.FEATURE, new Identifier(Ic2PortFabric1201.MOD_ID, "rubber_tree"), RUBBER_TREE_FEATURE);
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
        //? if >=1.19 {
        Predicate<BiomeSelectionContext> rubberBiomes = BiomeSelectors.tag(BiomeTags.IS_FOREST)
                .or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE))
                .or(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP));
        //?} else {
        /*Predicate<BiomeSelectionContext> rubberBiomes = BiomeSelectors.categories(
                net.minecraft.world.biome.Biome.Category.FOREST,
                net.minecraft.world.biome.Biome.Category.JUNGLE,
                net.minecraft.world.biome.Biome.Category.SWAMP);*/
        //?}
        BiomeModifications.addFeature(
                ctx -> {
                    PortConfig cfg = Ic2Config1201.get();
                    return cfg.enableWorldGeneration() && cfg.generateRubberTrees() && rubberBiomes.test(ctx);
                },
                GenerationStep.Feature.VEGETAL_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, new Identifier(Ic2PortFabric1201.MOD_ID, "rubber_tree")));
    }

    private static void add(String name, Predicate<BiomeSelectionContext> selector) {
        RegistryKey<PlacedFeature> key = RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                new Identifier(Ic2PortFabric1201.MOD_ID, name));
        BiomeModifications.addFeature(selector, GenerationStep.Feature.UNDERGROUND_ORES, key);
    }
}
