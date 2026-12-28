package com.ic2port.fabric.v114.world;

import com.ic2port.core.config.PortConfig;
import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.minecraft.block.Block;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.decorator.CountExtraChanceDecoratorConfig;
import net.minecraft.world.gen.decorator.Decorator;
import net.minecraft.world.gen.decorator.RangeDecoratorConfig;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FeatureConfig;
import net.minecraft.world.gen.feature.OreFeatureConfig;

/** Adds classic IC2 ores (including copper_ore) and rubber trees to MC 1.14.4 overworld biomes. */
public final class OreGeneration1201 {
    public static final Feature<DefaultFeatureConfig> RUBBER_TREE_FEATURE = new RubberTreeFeature1201();

    private OreGeneration1201() { }

    public static void registerFeatures() {
        Registry.register(Registry.FEATURE, new Identifier(Ic2PortFabric1201.MOD_ID, "rubber_tree"), RUBBER_TREE_FEATURE);
    }

    public static void initialize() {
        final PortConfig cfg = Ic2Config1201.get();
        for (Biome biome : Registry.BIOME) {
            handleBiome(biome, cfg);
        }
        RegistryEntryAddedCallback.event(Registry.BIOME).register((rawId, id, biome) -> handleBiome(biome, cfg));
    }

    private static void handleBiome(Biome biome, PortConfig cfg) {
        if (biome == null) return;
        Biome.Category cat = biome.getCategory();
        if (cat == Biome.Category.NETHER || cat == Biome.Category.THEEND || cat == Biome.Category.NONE) {
            return;
        }
        if (!cfg.enableWorldGeneration()) return;

        addOre(biome, ModBlocks1201.blockById("copper_ore"), 10, 14, 0, 0, 70);
        if (cfg.generateTinOre()) addOre(biome, ModBlocks1201.blockById("tin_ore"), 6, 12, 0, 0, 48);
        if (cfg.generateLeadOre()) addOre(biome, ModBlocks1201.blockById("lead_ore"), 6, 8, 0, 0, 64);
        if (cfg.generateSilverOre()) addOre(biome, ModBlocks1201.blockById("silver_ore"), 5, 4, 0, 0, 40);
        if (cfg.generateUraniumOre()) addOre(biome, ModBlocks1201.blockById("uranium_ore"), 4, 4, 0, 0, 48);

        if (cfg.generateRubberTrees()
                && (cat == Biome.Category.FOREST || cat == Biome.Category.JUNGLE || cat == Biome.Category.SWAMP)) {
            ConfiguredFeature<?> rubber = Biome.configureFeature(
                    RUBBER_TREE_FEATURE, new DefaultFeatureConfig(),
                    Decorator.COUNT_EXTRA_HEIGHTMAP, new CountExtraChanceDecoratorConfig(0, 0.2f, 1));
            biome.addFeature(GenerationStep.Feature.VEGETAL_DECORATION, rubber);
        }
    }

    private static void addOre(Biome biome, Block block, int veinSize, int perChunk, int bottomOffset, int topOffset, int maximum) {
        if (block == null) return;
        ConfiguredFeature<?> cf = Biome.configureFeature(
                Feature.ORE,
                new OreFeatureConfig(OreFeatureConfig.Target.NATURAL_STONE, block.getDefaultState(), veinSize),
                Decorator.COUNT_RANGE,
                new RangeDecoratorConfig(perChunk, bottomOffset, topOffset, maximum));
        biome.addFeature(GenerationStep.Feature.UNDERGROUND_ORES, cf);
    }
}
