package com.ic2port.fabric.v1201.world;

import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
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
        add("tin_ore");
        add("lead_ore");
        add("uranium_ore");
        BiomeModifications.addFeature(
                BiomeSelectors.tag(BiomeTags.IS_FOREST)
                        .or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE))
                        .or(BiomeSelectors.includeByKey(BiomeKeys.SWAMP, BiomeKeys.MANGROVE_SWAMP)),
                GenerationStep.Feature.VEGETAL_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE, new Identifier(Ic2PortFabric1201.MOD_ID, "rubber_tree")));
    }

    private static void add(String name) {
        RegistryKey<PlacedFeature> key = RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                new Identifier(Ic2PortFabric1201.MOD_ID, name));
        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(),
                GenerationStep.Feature.UNDERGROUND_ORES, key);
    }
}
