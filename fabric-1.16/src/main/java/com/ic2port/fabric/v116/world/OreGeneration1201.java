package com.ic2port.fabric.v116.world;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v116.Ic2PortFabric1201;
import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.config.Ic2Config1201;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.Block;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.BuiltinRegistries;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.RegistryKey;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.decorator.Decorator;
import net.minecraft.world.gen.decorator.RangeDecoratorConfig;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.OreFeatureConfig;

import java.util.function.Predicate;

/** Adds classic IC2 ores (including copper_ore) and rubber trees to MC 1.16.5 overworld biomes. */
public final class OreGeneration1201 {
    public static final Feature<DefaultFeatureConfig> RUBBER_TREE_FEATURE = new RubberTreeFeature1201();

    private OreGeneration1201() { }

    public static void registerFeatures() {
        Registry.register(Registry.FEATURE, new Identifier(Ic2PortFabric1201.MOD_ID, "rubber_tree"), RUBBER_TREE_FEATURE);
    }

    public static void initialize() {
        Predicate<BiomeSelectionContext> overworld = BiomeSelectors.foundInOverworld();
        registerOre("copper_ore", ModBlocks1201.blockById("copper_ore"), 10, 0, 0, 70, 14, ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && overworld.test(ctx);
        });
        registerOre("tin_ore", ModBlocks1201.blockById("tin_ore"), 6, 0, 0, 48, 12, ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && cfg.generateTinOre() && overworld.test(ctx);
        });
        registerOre("lead_ore", ModBlocks1201.blockById("lead_ore"), 6, 0, 0, 64, 8, ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && cfg.generateLeadOre() && overworld.test(ctx);
        });
        registerOre("silver_ore", ModBlocks1201.blockById("silver_ore"), 5, 0, 0, 40, 4, ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && cfg.generateSilverOre() && overworld.test(ctx);
        });
        registerOre("uranium_ore", ModBlocks1201.blockById("uranium_ore"), 4, 0, 0, 48, 4, ctx -> {
            PortConfig cfg = Ic2Config1201.get();
            return cfg.enableWorldGeneration() && cfg.generateUraniumOre() && overworld.test(ctx);
        });

        Identifier rubberId = new Identifier(Ic2PortFabric1201.MOD_ID, "rubber_tree");
        ConfiguredFeature<?, ?> rubberCfg = RUBBER_TREE_FEATURE
                .configure(DefaultFeatureConfig.INSTANCE)
                .decorate(net.minecraft.world.gen.feature.ConfiguredFeatures.Decorators.SQUARE_HEIGHTMAP)
                .applyChance(5);
        Registry.register(BuiltinRegistries.CONFIGURED_FEATURE, rubberId, rubberCfg);
        RegistryKey<ConfiguredFeature<?, ?>> rubberKey = RegistryKey.of(Registry.CONFIGURED_FEATURE_WORLDGEN, rubberId);

        Predicate<BiomeSelectionContext> rubberBiomes = BiomeSelectors.categories(
                Biome.Category.FOREST, Biome.Category.JUNGLE, Biome.Category.SWAMP);
        BiomeModifications.addFeature(
                ctx -> {
                    PortConfig cfg = Ic2Config1201.get();
                    return cfg.enableWorldGeneration() && cfg.generateRubberTrees() && rubberBiomes.test(ctx);
                },
                GenerationStep.Feature.VEGETAL_DECORATION,
                rubberKey);
    }

    private static void registerOre(String name, Block block, int veinSize, int bottomOffset, int topOffset, int maximum,
                                    int perChunk, Predicate<BiomeSelectionContext> selector) {
        if (block == null) return;
        Identifier id = new Identifier(Ic2PortFabric1201.MOD_ID, name);
        ConfiguredFeature<?, ?> cf = Feature.ORE
                .configure(new OreFeatureConfig(OreFeatureConfig.Rules.BASE_STONE_OVERWORLD, block.getDefaultState(), veinSize))
                .decorate(Decorator.RANGE.configure(new RangeDecoratorConfig(bottomOffset, topOffset, maximum)))
                .spreadHorizontally()
                .repeat(perChunk);
        Registry.register(BuiltinRegistries.CONFIGURED_FEATURE, id, cf);
        RegistryKey<ConfiguredFeature<?, ?>> key = RegistryKey.of(Registry.CONFIGURED_FEATURE_WORLDGEN, id);
        BiomeModifications.addFeature(selector, GenerationStep.Feature.UNDERGROUND_ORES, key);
    }
}
