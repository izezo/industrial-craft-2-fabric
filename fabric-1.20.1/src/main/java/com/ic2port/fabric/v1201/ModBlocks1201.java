package com.ic2port.fabric.v1201;

import com.ic2port.core.content.BlockCatalog;
import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.fabric.v1201.energy.CableBlock1201;
import com.ic2port.fabric.v1201.energy.StorageBlock1201;
import com.ic2port.fabric.v1201.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v1201.energy.TransformerBlock1201;
import com.ic2port.fabric.v1201.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v1201.machine.GeneratorBlock1201;
import com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v1201.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v1201.machine.MultiOutputMachineBlock1201;
import com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v1201.screen.GeneratorScreenHandler1201;
import com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v1201.screen.StorageScreenHandler1201;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All 1.20.1 block registrations. Machine ids come from the core catalogs. */
public final class ModBlocks1201 {
    public static final List<Block> ALL_BLOCKS = new ArrayList<Block>();
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.IronFurnaceBlockEntity1201> IRON_FURNACE_ENTITY;
    private static final List<Block> SPECIAL_BLOCKS = new ArrayList<>();
    public static final BlockEntityType<com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201> SPECIAL_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.special.CableAppearance1201> CABLE_APPEARANCE_ENTITY;
    public static final net.minecraft.entity.EntityType<com.ic2port.fabric.v1201.special.ExplosiveEntity1201> EXPLOSIVE_ENTITY;
    public static final net.minecraft.entity.EntityType<com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201> IC2_BOAT_ENTITY;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.special.SpecialScreenHandler1201> SPECIAL_SCREEN;

    private static final Map<Block, String> MACHINE_IDS = new HashMap<Block, String>();
    private static final Map<Block, String> MULTI_OUTPUT_MACHINE_IDS = new HashMap<Block, String>();
    private static final Map<Block, String> MATTER_MACHINE_IDS = new HashMap<Block, String>();
    private static final Map<Block, String> MINER_IDS = new HashMap<Block, String>();
    private static final Map<Block, String> LOGISTICS_IDS = new HashMap<Block, String>();
    private static final List<Block> PUMP_BLOCKS = new ArrayList<>();
    private static final List<Block> REACTOR_CHAMBER_BLOCKS = new ArrayList<>();
    private static final List<Block> REACTOR_PORT_BLOCKS = new ArrayList<>();
    private static final List<Block> TESLA_BLOCKS = new ArrayList<>();
    private static final List<Block> MAGNETIZER_BLOCKS = new ArrayList<>();
    private static final List<Block> CROP_MACHINE_BLOCKS = new ArrayList<>();
    private static final List<Block> BARREL_BLOCKS = new ArrayList<>();
    private static final List<Block> LATHE_BLOCKS = new ArrayList<>();
    private static final List<Block> NUKE_BLOCKS = new ArrayList<>();
    private static final List<Block> STORAGE_BOX_BLOCKS = new ArrayList<>();
    private static final List<Block> RCI_BLOCKS = new ArrayList<>();
    private static final List<Block> FLUID_PIPE_BLOCKS = new ArrayList<>();
    private static final List<Block> LUMINATOR_BLOCKS = new ArrayList<>();
    private static final List<Block> CF_WALL_BLOCKS = new ArrayList<>();
    private static final Map<Block, String> GENERATOR_IDS = new HashMap<Block, String>();
    private static final Map<Block, String> STORAGE_IDS = new HashMap<Block, String>();
    private static final Map<Block, String> TRANSFORMER_IDS = new HashMap<Block, String>();
    private static final Map<Block, CableSpec> CABLE_SPECS = new HashMap<Block, CableSpec>();

    public static final Block GENERATOR;
    public static final Block CABLE;
    public static final Block STORAGE;
    public static final Block ORE_PROCESSOR;
    public static final Block MACERATOR;
    public static final Block COMPRESSOR;
    public static final Block EXTRACTOR;
    public static final Block REACTOR;
    public static final com.ic2port.fabric.v1201.crop.CropBlock1201 CROP;
    public static final BlockEntityType<com.ic2port.fabric.v1201.crop.CropBlockEntity1201> CROP_ENTITY;

    public static final BlockEntityType<ProcessingMachineBlockEntity1201> PROCESSING_ENTITY;
    public static final BlockEntityType<MultiOutputMachineBlockEntity1201> MULTI_OUTPUT_PROCESSING_ENTITY;
    public static final BlockEntityType<GeneratorBlockEntity1201> GENERATOR_ENTITY;
    public static final BlockEntityType<StorageBlockEntity1201> STORAGE_ENTITY;
    public static final BlockEntityType<TransformerBlockEntity1201> TRANSFORMER_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.fluid.TankBlockEntity1201> TANK_ENTITY;
    private static final List<Block> TANK_BLOCKS = new ArrayList<>();
    public static final BlockEntityType<com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201> REACTOR_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.reactor.ReactorChamberBlockEntity1201> REACTOR_CHAMBER_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.reactor.ReactorPortBlockEntity1201> REACTOR_PORT_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.special.TeslaCoilBlock1201.TeslaCoilBlockEntity1201> TESLA_COIL_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.special.MagnetizerBlock1201.MagnetizerBlockEntity1201> MAGNETIZER_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201> MASS_FABRICATOR_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.ScannerBlockEntity1201> SCANNER_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201> REPLICATOR_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.PatternStorageBlockEntity1201> PATTERN_STORAGE_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.MinerBlockEntity1201> MINER_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.PumpBlockEntity1201> PUMP_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201> LOGISTICS_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201> CROP_MACHINE_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201> BARREL_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201> LATHE_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.special.NukeBlockEntity1201> NUKE_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.special.StorageBoxBlockEntity1201> STORAGE_BOX_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlockEntity1201> RCI_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201> FLUID_PIPE_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.block.LuminatorBlockEntity1201> LUMINATOR_ENTITY;
    public static final BlockEntityType<com.ic2port.fabric.v1201.special.CfWallBlockEntity1201> CF_WALL_ENTITY;

    public static final ScreenHandlerType<OreProcessorScreenHandler1201> ORE_PROCESSOR_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.MultiOutputScreenHandler1201> MULTI_OUTPUT_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.MatterScreenHandler1201> MATTER_SCREEN;
    public static final ScreenHandlerType<StorageScreenHandler1201> STORAGE_SCREEN;
    public static final ScreenHandlerType<GeneratorScreenHandler1201> GENERATOR_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.ReactorScreenHandler1201> REACTOR_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.MinerScreenHandler1201> MINER_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.PumpScreenHandler1201> PUMP_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.CropMachineScreenHandler1201> CROP_MACHINE_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.PatternStorageScreenHandler1201> PATTERN_STORAGE_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.LogisticsScreenHandler1201> LOGISTICS_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.IndustrialWorkbenchScreenHandler1201> INDUSTRIAL_WORKBENCH_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.CropnalyzerScreenHandler1201> CROPNALYZER_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.LatheScreenHandler1201> LATHE_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.ContainmentBoxScreenHandler1201> CONTAINMENT_BOX_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.NukeScreenHandler1201> NUKE_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.StorageBoxScreenHandler1201> STORAGE_BOX_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.CondensatorInjectorScreenHandler1201> RCI_SCREEN;
    public static final ScreenHandlerType<com.ic2port.fabric.v1201.screen.TransformerScreenHandler1201> TRANSFORMER_SCREEN;
    public static final ItemGroup ITEM_GROUP;

    static {
        // Registration order matters: every block must exist before the shared
        // block entity types and the item group are built.
        GENERATOR = registerGenerator("generator");
        CABLE = registerCable("cable", CableTypes.COPPER);
        STORAGE = registerStorage("storage");
        ORE_PROCESSOR = registerMachine("ore_processor");
        MACERATOR = registerMachine("macerator");
        COMPRESSOR = registerMachine("compressor");
        EXTRACTOR = registerMachine("extractor");
        REACTOR = registerBlock("nuclear_reactor",
                new com.ic2port.fabric.v1201.reactor.ReactorBlock1201(
                        metalSettings(5.0f)));
        CROP = (com.ic2port.fabric.v1201.crop.CropBlock1201) registerBlock("crop",
                new com.ic2port.fabric.v1201.crop.CropBlock1201(AbstractBlock.Settings.create()
                        .noCollision().nonOpaque().breakInstantly()));

        registerCatalogBlocks();
        registerCatalogMachines();
        registerCatalogGenerators();
        registerCatalogStorage();
        registerCatalogTransformers();
        registerCatalogCables();
        IRON_FURNACE_ENTITY = registerEntityType("iron_furnace", com.ic2port.fabric.v1201.machine.IronFurnaceBlockEntity1201::new,
                java.util.Collections.singletonList(Registries.BLOCK.get(id("iron_furnace"))));
        Block safe = registerBlock("personal_safe", new com.ic2port.fabric.v1201.special.SpecialMachineBlock1201(
                AbstractBlock.Settings.create().strength(-1.0f, 3_600_000.0f)
                        .sounds(net.minecraft.sound.BlockSoundGroup.METAL).nonOpaque(), true));
        SPECIAL_BLOCKS.add(safe);
        SPECIAL_ENTITY = registerEntityType("special_machine", com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201::new, SPECIAL_BLOCKS);
        CABLE_APPEARANCE_ENTITY = registerEntityType("cable_appearance", com.ic2port.fabric.v1201.special.CableAppearance1201::new, new ArrayList<>(CABLE_SPECS.keySet()));
        EXPLOSIVE_ENTITY = Registry.register(Registries.ENTITY_TYPE, id("primed_explosive"),
                net.minecraft.entity.EntityType.Builder.<com.ic2port.fabric.v1201.special.ExplosiveEntity1201>create(
                        com.ic2port.fabric.v1201.special.ExplosiveEntity1201::new, net.minecraft.entity.SpawnGroup.MISC)
                        .setDimensions(.98f, .98f).maxTrackingRange(10).trackingTickInterval(10).build("ic2port:primed_explosive"));
        IC2_BOAT_ENTITY = Registry.register(Registries.ENTITY_TYPE, id("ic2_boat"),
                net.minecraft.entity.EntityType.Builder.<com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201>create(
                        com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201::new, net.minecraft.entity.SpawnGroup.MISC)
                        .setDimensions(1.375f, 0.5625f).maxTrackingRange(10).build("ic2port:ic2_boat"));
        SPECIAL_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("special_machine"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.special.SpecialScreenHandler1201::new, FeatureFlags.VANILLA_FEATURES));

        PROCESSING_ENTITY = registerEntityType("processing_machine",
                ProcessingMachineBlockEntity1201::new, new ArrayList<Block>(MACHINE_IDS.keySet()));
        MULTI_OUTPUT_PROCESSING_ENTITY = registerEntityType("multi_output_processing_machine",
                MultiOutputMachineBlockEntity1201::new, new ArrayList<Block>(MULTI_OUTPUT_MACHINE_IDS.keySet()));
        MINER_ENTITY = registerEntityType("miner",
                com.ic2port.fabric.v1201.machine.MinerBlockEntity1201::new, new ArrayList<Block>(MINER_IDS.keySet()));
        PUMP_ENTITY = registerEntityType("pump",
                com.ic2port.fabric.v1201.machine.PumpBlockEntity1201::new, PUMP_BLOCKS);
        LOGISTICS_ENTITY = registerEntityType("logistics",
                com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201::new, new ArrayList<Block>(LOGISTICS_IDS.keySet()));
        GENERATOR_ENTITY = registerEntityType("generator",
                GeneratorBlockEntity1201::new, new ArrayList<Block>(GENERATOR_IDS.keySet()));
        STORAGE_ENTITY = registerEntityType("storage",
                StorageBlockEntity1201::new, new ArrayList<Block>(STORAGE_IDS.keySet()));
        TRANSFORMER_ENTITY = registerEntityType("transformer",
                TransformerBlockEntity1201::new, new ArrayList<Block>(TRANSFORMER_IDS.keySet()));
        TANK_ENTITY = registerEntityType("tank", com.ic2port.fabric.v1201.fluid.TankBlockEntity1201::new, TANK_BLOCKS);
        CROP_ENTITY = registerEntityType("crop", com.ic2port.fabric.v1201.crop.CropBlockEntity1201::new,
                java.util.Collections.singletonList(CROP));
        CROP_MACHINE_ENTITY = registerEntityType("crop_machine",
                com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201::new, CROP_MACHINE_BLOCKS);
        BARREL_ENTITY = registerEntityType("barrel",
                com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201::new, BARREL_BLOCKS);
        LATHE_ENTITY = registerEntityType("lathe",
                com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201::new, LATHE_BLOCKS);
        NUKE_ENTITY = registerEntityType("nuke",
                com.ic2port.fabric.v1201.special.NukeBlockEntity1201::new, NUKE_BLOCKS);
        STORAGE_BOX_ENTITY = registerEntityType("storage_box",
                com.ic2port.fabric.v1201.special.StorageBoxBlockEntity1201::new, STORAGE_BOX_BLOCKS);
        RCI_ENTITY = registerEntityType("condensator_injector",
                com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlockEntity1201::new, RCI_BLOCKS);
        FLUID_PIPE_ENTITY = registerEntityType("fluid_pipe",
                com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201::new, FLUID_PIPE_BLOCKS);
        LUMINATOR_ENTITY = registerEntityType("luminator",
                com.ic2port.fabric.v1201.block.LuminatorBlockEntity1201::new, LUMINATOR_BLOCKS);
        CF_WALL_ENTITY = registerEntityType("cf_wall",
                com.ic2port.fabric.v1201.special.CfWallBlockEntity1201::new, CF_WALL_BLOCKS);
        REACTOR_ENTITY = registerEntityType("nuclear_reactor",
                com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201::new,
                new ArrayList<Block>(java.util.Collections.singletonList(REACTOR)));
        REACTOR_CHAMBER_ENTITY = registerEntityType("reactor_chamber",
                com.ic2port.fabric.v1201.reactor.ReactorChamberBlockEntity1201::new, REACTOR_CHAMBER_BLOCKS);
        REACTOR_PORT_ENTITY = registerEntityType("reactor_port",
                com.ic2port.fabric.v1201.reactor.ReactorPortBlockEntity1201::new, REACTOR_PORT_BLOCKS);
        TESLA_COIL_ENTITY = registerEntityType("tesla_coil",
                com.ic2port.fabric.v1201.special.TeslaCoilBlock1201.TeslaCoilBlockEntity1201::new, TESLA_BLOCKS);
        MAGNETIZER_ENTITY = registerEntityType("magnetizer",
                com.ic2port.fabric.v1201.special.MagnetizerBlock1201.MagnetizerBlockEntity1201::new, MAGNETIZER_BLOCKS);

        // Each specialized entity must be bound to the block that creates it.
        MASS_FABRICATOR_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "mass_fabricator"),
                FabricBlockEntityTypeBuilder.create(
                        com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201::new,
                        Registries.BLOCK.get(id("mass_fabricator")))
                        .build());
        SCANNER_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "scanner"),
                FabricBlockEntityTypeBuilder.create(
                        com.ic2port.fabric.v1201.machine.ScannerBlockEntity1201::new,
                        Registries.BLOCK.get(id("scanner")))
                        .build());
        REPLICATOR_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "replicator"),
                FabricBlockEntityTypeBuilder.create(
                        com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201::new,
                        Registries.BLOCK.get(id("replicator")))
                        .build());
        PATTERN_STORAGE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "pattern_storage"),
                FabricBlockEntityTypeBuilder.create(
                        com.ic2port.fabric.v1201.machine.PatternStorageBlockEntity1201::new,
                        Registries.BLOCK.get(id("pattern_storage")))
                        .build());

        ORE_PROCESSOR_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("machine"),
                new ScreenHandlerType<>(OreProcessorScreenHandler1201::new, FeatureFlags.VANILLA_FEATURES));
        MULTI_OUTPUT_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("multi_output_machine"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.MultiOutputScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        MATTER_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("matter_machine"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.MatterScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        STORAGE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("storage"),
                new ScreenHandlerType<>(StorageScreenHandler1201::new, FeatureFlags.VANILLA_FEATURES));
        GENERATOR_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("generator"),
                new ScreenHandlerType<>(GeneratorScreenHandler1201::new, FeatureFlags.VANILLA_FEATURES));
        REACTOR_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("nuclear_reactor"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.ReactorScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        MINER_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("miner"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.MinerScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        PUMP_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("pump"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.PumpScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        CROP_MACHINE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("crop_machine"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.CropMachineScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        PATTERN_STORAGE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("pattern_storage"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.PatternStorageScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        LOGISTICS_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("logistics"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.LogisticsScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        INDUSTRIAL_WORKBENCH_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("industrial_workbench"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.IndustrialWorkbenchScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        CROPNALYZER_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("cropnalyzer"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.CropnalyzerScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        LATHE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("lathe"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.LatheScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        CONTAINMENT_BOX_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("containment_box"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.ContainmentBoxScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        NUKE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("nuke"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.NukeScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        STORAGE_BOX_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("storage_box"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.StorageBoxScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        RCI_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("condensator_injector"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.CondensatorInjectorScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));
        TRANSFORMER_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("transformer"),
                new ScreenHandlerType<>(com.ic2port.fabric.v1201.screen.TransformerScreenHandler1201::new,
                        FeatureFlags.VANILLA_FEATURES));

        ITEM_GROUP = Registry.register(Registries.ITEM_GROUP, id("main"),
                FabricItemGroup.builder()
                        .displayName(Text.translatable("itemGroup.ic2port.main"))
                        .icon(() -> new ItemStack(GENERATOR))
                        .entries((context, entries) -> {
                            for (Block block : ALL_BLOCKS) {
                                String path = Registries.BLOCK.getId(block).getPath();
                                if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
                                entries.add(block);
                            }
                            ModItems1201.addToGroup(entries);
                        })
                        .build());
    }

    private ModBlocks1201() { }

    private static AbstractBlock.Settings metalSettings(float hardness) {
        return AbstractBlock.Settings.create().strength(hardness).sounds(net.minecraft.sound.BlockSoundGroup.METAL).requiresTool();
    }

    private static Block registerMachine(String machineId) {
        MachineSpec spec = MachineCatalog.find(machineId);
        if (spec == null) throw new IllegalStateException("missing machine spec: " + machineId);
        Block block = new ProcessingMachineBlock1201(machineId, metalSettings(3.5f));
        registerBlock(machineId, block);
        MACHINE_IDS.put(block, machineId);
        return block;
    }

    private static Block registerMultiOutputMachine(String machineId) {
        MachineSpec spec = MachineCatalog.find(machineId);
        if (spec == null) throw new IllegalStateException("missing machine spec: " + machineId);
        Block block = new MultiOutputMachineBlock1201(machineId, metalSettings(3.5f));
        registerBlock(machineId, block);
        MULTI_OUTPUT_MACHINE_IDS.put(block, machineId);
        return block;
    }

    private static Block registerGenerator(String generatorId) {
        Block block = new GeneratorBlock1201(generatorId, metalSettings(3.5f));
        registerBlock(generatorId, block);
        GENERATOR_IDS.put(block, generatorId);
        return block;
    }

    private static Block registerStorage(String storageId) {
        AbstractBlock.Settings settings = metalSettings(3.5f);
        if (storageId.startsWith("chargepad_")) settings = settings.nonOpaque();
        Block block = new StorageBlock1201(storageId, settings);
        registerBlock(storageId, block);
        STORAGE_IDS.put(block, storageId);
        return block;
    }

    private static Block registerTransformer(String transformerId) {
        Block block = new TransformerBlock1201(transformerId, metalSettings(3.5f));
        registerBlock(transformerId, block);
        TRANSFORMER_IDS.put(block, transformerId);
        return block;
    }

    private static Block registerCable(String cableId, CableSpec spec) {
        Block block = new CableBlock1201(spec, AbstractBlock.Settings.create().strength(2.0f).sounds(net.minecraft.sound.BlockSoundGroup.METAL).nonOpaque());
        registerBlock(cableId, block);
        CABLE_SPECS.put(block, spec);
        return block;
    }

    private static Block registerBlock(String path, Block block) {
        Registry.register(Registries.BLOCK, id(path), block);
        Registry.register(Registries.ITEM, id(path), (path.equals("dynamite") || path.equals("fluid_dynamite"))
                ? new com.ic2port.fabric.v1201.special.DynamiteItem1201.Placeable(block) : new BlockItem(block,
                        new Item.Settings().maxCount(com.ic2port.core.content.ItemCatalog.find(path) == null ? 64
                                : com.ic2port.core.content.ItemCatalog.find(path).maxStack())));
        ALL_BLOCKS.add(block);
        return block;
    }

    private static <T extends net.minecraft.block.entity.BlockEntity> BlockEntityType<T> registerEntityType(
            String path, FabricBlockEntityTypeBuilder.Factory<T> factory, List<Block> blocks) {
        return Registry.register(Registries.BLOCK_ENTITY_TYPE, id(path),
                FabricBlockEntityTypeBuilder.create(factory, blocks.toArray(new Block[0])).build());
    }

    public static String machineId(BlockState state) {
        String id = MACHINE_IDS.get(state.getBlock());
        if (id != null) return id;
        id = MULTI_OUTPUT_MACHINE_IDS.get(state.getBlock());
        return id != null ? id : MATTER_MACHINE_IDS.get(state.getBlock());
    }
    public static String minerId(BlockState state) { return MINER_IDS.get(state.getBlock()); }
    public static String logisticsId(BlockState state) { return LOGISTICS_IDS.get(state.getBlock()); }
    public static String generatorId(BlockState state) { return GENERATOR_IDS.get(state.getBlock()); }
    public static String storageId(BlockState state) { return STORAGE_IDS.get(state.getBlock()); }
    public static String transformerId(BlockState state) { return TRANSFORMER_IDS.get(state.getBlock()); }
    public static CableSpec cableSpec(BlockState state) { return CABLE_SPECS.get(state.getBlock()); }

    private static Identifier id(String path) { return new Identifier(Ic2PortFabric1201.MOD_ID, path); }

    public static void initialize() {
        com.ic2port.fabric.v1201.fluid.ModFluids1201.initialize();
        ModItems1201.initialize();
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.tank, TANK_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.fluidStorage(side), PROCESSING_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.waterStorage(), MULTI_OUTPUT_PROCESSING_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.tank(), PUMP_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.fluidStorage(side), LOGISTICS_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.uuStorage(), MASS_FABRICATOR_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.uuStorage(), REPLICATOR_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.fluidStorage(), REACTOR_PORT_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.fluidStorage(side), GENERATOR_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.isCropMatron() ? entity.waterFluidStorage() : null, CROP_MACHINE_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.waterFluidStorage(), BARREL_ENTITY);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.buffer, FLUID_PIPE_ENTITY);
    }

    private static void registerCatalogBlocks() {
        for (BlockCatalog.BlockDef def : BlockCatalog.all()) {
            if (def.id().equals("crop")) continue;
            com.ic2port.core.fluid.FluidCatalog.FluidDef fluidDef =
                    com.ic2port.core.fluid.FluidCatalog.find(def.id());
            if (fluidDef != null && fluidDef.source() && !def.id().equals("construction_foam")) continue;
            // Some catalog entries also describe machines. Their functional
            // registration owns that id; a structural cube must not shadow it.
            if (MachineCatalog.find(def.id()) != null || GeneratorCatalog.find(def.id()) != null
                    || StorageCatalog.find(def.id()) != null || TransformerCatalog.find(def.id()) != null) continue;
            Block block;
            if (def.id().equals("iron_furnace")) {
                block = new com.ic2port.fabric.v1201.machine.IronFurnaceBlock1201(AbstractBlock.Settings.copy(net.minecraft.block.Blocks.FURNACE));
            } else if (def.id().equals("reinforced_glass")) {
                block = new net.minecraft.block.GlassBlock(AbstractBlock.Settings.copy(net.minecraft.block.Blocks.GLASS).strength(3.0f, 600.0f).requiresTool());
            } else if (def.id().equals("reinforced_glass_pane")) {
                block = new net.minecraft.block.PaneBlock(AbstractBlock.Settings.copy(net.minecraft.block.Blocks.GLASS_PANE).strength(3.0f, 600.0f).requiresTool());
            } else if (def.id().equals("reinforced_door")) {
                block = new net.minecraft.block.DoorBlock(AbstractBlock.Settings.copy(net.minecraft.block.Blocks.IRON_DOOR).strength(3.0f, 1200.0f), net.minecraft.block.BlockSetType.IRON);
            } else if (def.id().equals("luminator")) {
                block = com.ic2port.fabric.v1201.block.LuminatorBlock1201.create(false, AbstractBlock.Settings.create().strength(.5f).sounds(net.minecraft.sound.BlockSoundGroup.GLASS));
                LUMINATOR_BLOCKS.add(block);
            } else if (def.id().equals("luminator_flat")) {
                block = com.ic2port.fabric.v1201.block.LuminatorBlock1201.create(true, AbstractBlock.Settings.create().strength(.5f).sounds(net.minecraft.sound.BlockSoundGroup.GLASS).nonOpaque());
                LUMINATOR_BLOCKS.add(block);
            } else if (def.id().equals("mining_pipe")) {
                block = new com.ic2port.fabric.v1201.block.MiningPipeBlock1201(metalSettings(def.hardness()).nonOpaque());
            } else if (def.id().equals("coke_kiln_hatch")) {
                block = new com.ic2port.fabric.v1201.machine.CokeKilnHatchBlock1201(metalSettings(def.hardness()).requiresTool());
            } else if (def.id().equals("teleporter") || def.id().equals("terraformer") || def.id().equals("personal_chest")
                    || def.id().equals("wireless_trade_o_mat") || def.id().equals("trading_terminal")) {
                boolean isSafe = def.id().equals("personal_chest");
                AbstractBlock.Settings settings = isSafe
                        ? AbstractBlock.Settings.create().strength(-1.0f, 3_600_000.0f).sounds(net.minecraft.sound.BlockSoundGroup.METAL).nonOpaque()
                        : (def.id().equals("wireless_trade_o_mat") || def.id().equals("trading_terminal"))
                        ? AbstractBlock.Settings.create().strength(-1.0f, 3_600_000.0f).sounds(net.minecraft.sound.BlockSoundGroup.METAL)
                        : metalSettings(def.hardness());
                block = new com.ic2port.fabric.v1201.special.SpecialMachineBlock1201(settings, isSafe);
                SPECIAL_BLOCKS.add(block);
            } else if (def.id().endsWith("_storage_box")) {
                var boxSettings = def.id().startsWith("wooden_")
                        ? AbstractBlock.Settings.create().strength(def.hardness()).sounds(net.minecraft.sound.BlockSoundGroup.WOOD)
                        : metalSettings(def.hardness()).requiresTool();
                block = new com.ic2port.fabric.v1201.special.StorageBoxBlock1201(boxSettings);
                STORAGE_BOX_BLOCKS.add(block);
            } else if (def.id().equals("rci_rsh") || def.id().equals("rci_lzh")) {
                block = new com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlock1201(metalSettings(def.hardness()));
                RCI_BLOCKS.add(block);
            } else if (def.id().equals("sheet_rubber") || def.id().equals("sheet_resin") || def.id().equals("sheet_wool")) {
                block = new com.ic2port.fabric.v1201.block.Ic2SheetBlock1201(def.id(),
                        AbstractBlock.Settings.create().strength(def.hardness()).sounds(net.minecraft.sound.BlockSoundGroup.WOOL).nonOpaque());
            } else if (def.id().equals("iron_fence") || def.id().equals("bronze_fence")
                    || def.id().equals("iron_post") || def.id().equals("wooden_post")) {
                var postSettings = def.id().equals("wooden_post")
                        ? AbstractBlock.Settings.create().strength(def.hardness()).sounds(net.minecraft.sound.BlockSoundGroup.WOOD).nonOpaque()
                        : metalSettings(def.hardness()).requiresTool().nonOpaque();
                block = new com.ic2port.fabric.v1201.block.Ic2ThinPostBlock1201(postSettings);
            } else if (def.id().equals("fluid_pipe")) {
                block = new com.ic2port.fabric.v1201.fluid.FluidPipeBlock1201(metalSettings(def.hardness()).nonOpaque());
                FLUID_PIPE_BLOCKS.add(block);
            } else if (def.id().equals("reinforced_stone")) {
                block = new Block(AbstractBlock.Settings.create().strength(50.0f, 1200.0f).requiresTool());
            } else if (def.id().equals("reinforced_construction_foam")) {
                block = new com.ic2port.fabric.v1201.block.ConstructionFoamBlock1201(
                        AbstractBlock.Settings.create().strength(0.01f, 0.5f).sounds(net.minecraft.sound.BlockSoundGroup.WOOL).nonOpaque().noCollision());
            } else if (def.id().equals("nuke")) {
                block = new com.ic2port.fabric.v1201.special.NukeBlock1201(metalSettings(def.hardness()));
                NUKE_BLOCKS.add(block);
            } else if (com.ic2port.fabric.v1201.special.ExplosiveBlock1201.supports(def.id())) {
                boolean isDynamite = def.id().contains("dynamite");
                float power = isDynamite ? 2.0f : 5.5f;
                int fuseTicks = isDynamite ? 80 : 60;
                AbstractBlock.Settings settings = AbstractBlock.Settings.create().strength(def.hardness());
                if (isDynamite) settings = settings.nonOpaque().noCollision();
                block = new com.ic2port.fabric.v1201.special.ExplosiveBlock1201(settings, power, fuseTicks);
            } else if (def.id().equals("lathe")) {
                block = new com.ic2port.fabric.v1201.machine.TurningTableBlock1201(metalSettings(def.hardness()));
                LATHE_BLOCKS.add(block);
            } else if (def.id().equals("rubber_log") || def.id().equals("rubber_log_dry") || def.id().equals("rubber_log_wet")) {
                block = new com.ic2port.fabric.v1201.world.RubberLogBlock1201(
                        AbstractBlock.Settings.copy(net.minecraft.block.Blocks.OAK_LOG).ticksRandomly());
            } else if (def.id().equals("rubber_leaves")) {
                block = new net.minecraft.block.LeavesBlock(AbstractBlock.Settings.copy(net.minecraft.block.Blocks.OAK_LEAVES));
            } else if (def.id().equals("rubber_sapling")) {
                block = new net.minecraft.block.SaplingBlock(new com.ic2port.fabric.v1201.world.RubberSaplingGenerator1201(),
                        AbstractBlock.Settings.copy(net.minecraft.block.Blocks.OAK_SAPLING));
            } else if (def.id().equals("bronze_tank") || def.id().equals("iron_tank")
                    || def.id().equals("steel_tank") || def.id().equals("iridium_tank") || def.id().equals("steam_tank")) {
                long buckets = def.id().startsWith("bronze") ? 32 : def.id().startsWith("iron") ? 32
                        : def.id().startsWith("steel") ? 128 : def.id().startsWith("iridium") ? 1024 : 128;
                block = new com.ic2port.fabric.v1201.fluid.TankBlock1201(
                        metalSettings(def.hardness()).requiresTool().nonOpaque(), buckets);
                TANK_BLOCKS.add(block);
            } else if (def.id().equals("reactor_chamber")) {
                block = new com.ic2port.fabric.v1201.reactor.ReactorChamberBlock1201(metalSettings(def.hardness()).requiresTool());
                REACTOR_CHAMBER_BLOCKS.add(block);
            } else if (def.id().equals("reactor_fluid_port")
                    || def.id().equals("reactor_redstone_port")
                    || def.id().equals("reactor_access_hatch")) {
                block = new com.ic2port.fabric.v1201.reactor.ReactorPortBlock1201(
                        def.id(), metalSettings(def.hardness()).requiresTool());
                REACTOR_PORT_BLOCKS.add(block);
            } else if (def.id().equals("scaffold_wood") || def.id().equals("scaffold_iron")
                    || def.id().equals("scaffold_reinforced_wood") || def.id().equals("scaffold_reinforced_iron")) {
                var scafSettings = def.id().contains("iron")
                        ? metalSettings(def.hardness()).requiresTool().nonOpaque()
                        : AbstractBlock.Settings.create().strength(def.hardness()).sounds(net.minecraft.sound.BlockSoundGroup.WOOD).nonOpaque();
                block = new com.ic2port.fabric.v1201.block.ScaffoldBlock1201(scafSettings);
            } else if (def.id().equals("tesla_coil")) {
                block = new com.ic2port.fabric.v1201.special.TeslaCoilBlock1201(metalSettings(def.hardness()));
                TESLA_BLOCKS.add(block);
            } else if (def.id().equals("magnetizer")) {
                block = new com.ic2port.fabric.v1201.special.MagnetizerBlock1201(metalSettings(def.hardness()));
                MAGNETIZER_BLOCKS.add(block);
            } else if (def.id().equals("construction_foam")) {
                block = new com.ic2port.fabric.v1201.block.ConstructionFoamBlock1201(
                        AbstractBlock.Settings.create().strength(0.2f).sounds(net.minecraft.sound.BlockSoundGroup.WOOL).nonOpaque().noCollision());
            } else if (def.id().equals("construction_foam_wall") || def.id().startsWith("construction_foam_wall_")) {
                block = new com.ic2port.fabric.v1201.special.CfWallBlock1201(
                        AbstractBlock.Settings.create().strength(def.hardness()).sounds(net.minecraft.sound.BlockSoundGroup.STONE));
                CF_WALL_BLOCKS.add(block);
            } else if (def.id().equals("barrel")) {
                block = new com.ic2port.fabric.v1201.crop.BarrelBlock1201(
                        AbstractBlock.Settings.create().strength(def.hardness()).sounds(net.minecraft.sound.BlockSoundGroup.WOOD));
                BARREL_BLOCKS.add(block);
            } else {
                var settings = AbstractBlock.Settings.create().strength(def.hardness());
                if (def.kind() == BlockCatalog.Kind.ORE || def.kind() == BlockCatalog.Kind.METAL_BLOCK) {
                    settings.requiresTool();
                }
                if (def.kind() == BlockCatalog.Kind.ORE && def.id().startsWith("deepslate_")) {
                    settings.sounds(net.minecraft.sound.BlockSoundGroup.DEEPSLATE);
                } else if (def.id().startsWith("raw_") && def.id().endsWith("_block")) {
                    settings.sounds(net.minecraft.sound.BlockSoundGroup.STONE);
                } else if (def.kind() == BlockCatalog.Kind.METAL_BLOCK || def.id().equals("machine")
                        || def.id().equals("advanced_machine") || def.id().equals("reactor_vessel")) {
                    settings.sounds(net.minecraft.sound.BlockSoundGroup.METAL);
                }
                if (def.id().equals("machine") || def.id().equals("advanced_machine")
                        || def.id().equals("reactor_vessel") || def.id().equals("refractory_bricks")
                        || def.id().equals("coke_kiln_grate") || def.id().equals("basalt")) {
                    settings.requiresTool();
                }
                block = new Block(settings);
            }
            registerBlock(def.id(), block);
        }
    }

    private static void registerCatalogMachines() {
        for (MachineSpec spec : MachineCatalog.all()) {
            String id = spec.id();
            if (id.equals("trade_o_mat")) {
                SPECIAL_BLOCKS.add(registerBlock(id, new com.ic2port.fabric.v1201.special.SpecialMachineBlock1201(
                        AbstractBlock.Settings.create().strength(-1.0f, 3_600_000.0f).sounds(net.minecraft.sound.BlockSoundGroup.METAL))));
                continue;
            }
            if (id.equals("mass_fabricator") || id.equals("scanner") || id.equals("replicator")) {
                Block block = registerBlock(id, new com.ic2port.fabric.v1201.machine.MatterMachineBlock1201(
                        id, metalSettings(3.5f)));
                MATTER_MACHINE_IDS.put(block, id);
                continue;
            }
            if (id.equals("pattern_storage")) {
                registerBlock(id, new com.ic2port.fabric.v1201.machine.PatternStorageBlock1201(
                        metalSettings(3.5f)));
                continue;
            }
            if (id.equals("miner") || id.equals("advanced_miner")) {
                Block block = registerBlock(id, new com.ic2port.fabric.v1201.machine.MinerBlock1201(
                        id, metalSettings(3.5f)));
                MINER_IDS.put(block, id);
                continue;
            }
            if (id.equals("pump")) {
                PUMP_BLOCKS.add(registerBlock(id, new com.ic2port.fabric.v1201.machine.PumpBlock1201(
                        metalSettings(3.5f))));
                continue;
            }
            if (id.equals("sorting_machine") || id.equals("item_buffer") || id.equals("batch_crafter")
                    || id.equals("industrial_workbench") || id.equals("fluid_distributor")
                    || id.equals("fluid_regulator") || id.equals("weighted_item_distributor")
                    || id.equals("weighted_fluid_distributor") || id.equals("energy_o_mat")
                    || id.equals("chunk_loader")) {
                AbstractBlock.Settings logSettings = id.equals("energy_o_mat")
                        ? AbstractBlock.Settings.create().strength(-1.0f, 3_600_000.0f)
                                .sounds(net.minecraft.sound.BlockSoundGroup.METAL)
                        : metalSettings(3.5f);
                Block block = registerBlock(id, new com.ic2port.fabric.v1201.machine.LogisticsBlock1201(
                        id, logSettings));
                LOGISTICS_IDS.put(block, id);
                continue;
            }
            if (id.equals("crop_harvester") || id.equals("cropmatron")) {
                CROP_MACHINE_BLOCKS.add(registerBlock(id, new com.ic2port.fabric.v1201.crop.CropMachineBlock1201(
                        id, metalSettings(3.5f))));
                continue;
            }
            // Multi-output machines
            if (id.equals("ore_washer") || id.equals("thermal_centrifuge")) {
                if (!MULTI_OUTPUT_MACHINE_IDS.containsValue(id)) registerMultiOutputMachine(id);
            } else {
                // Single-output machines
                if (!MACHINE_IDS.containsValue(id)) registerMachine(id);
            }
        }
    }

    private static void registerCatalogGenerators() {
        for (GeneratorCatalog.GeneratorSpec spec : GeneratorCatalog.all()) {
            if (!GENERATOR_IDS.containsValue(spec.id())) registerGenerator(spec.id());
        }
    }

    private static void registerCatalogStorage() {
        for (StorageCatalog.StorageSpec spec : StorageCatalog.all()) {
            if (!STORAGE_IDS.containsValue(spec.id())) registerStorage(spec.id());
        }
    }

    private static void registerCatalogTransformers() {
        for (TransformerCatalog.TransformerSpec spec : TransformerCatalog.all()) {
            if (!TRANSFORMER_IDS.containsValue(spec.id())) registerTransformer(spec.id());
        }
    }

    private static void registerCatalogCables() {
        String[][] cables = {
                {"tin_cable", "tin"},
                {"insulated_tin_cable", "insulated_tin"},
                {"copper_cable", "copper"},
                {"insulated_copper_cable", "insulated_copper"},
                {"gold_cable", "gold"},
                {"insulated_gold_cable", "insulated_gold"},
                {"double_insulated_gold_cable", "double_insulated_gold"},
                {"hv_cable", "hv"},
                {"insulated_hv_cable", "insulated_hv"},
                {"double_insulated_iron_cable", "double_insulated_iron"},
                {"triple_insulated_iron_cable", "triple_insulated_iron"},
                {"glass_fiber_cable", "glass_fiber"},
                {"detector_cable", "detector"},
                {"splitter_cable", "splitter"},
        };
        for (String[] cable : cables) {
            CableSpec spec = CableTypes.find(cable[1]);
            if (spec == null) throw new IllegalStateException("missing cable spec: " + cable[1]);
            registerCable(cable[0], spec);
        }
    }
}
