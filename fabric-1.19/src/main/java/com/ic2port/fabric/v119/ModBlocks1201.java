package com.ic2port.fabric.v119;

import com.ic2port.core.content.BlockCatalog;
import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.fabric.v119.energy.CableBlock1201;
import com.ic2port.fabric.v119.energy.StorageBlock1201;
import com.ic2port.fabric.v119.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v119.energy.TransformerBlock1201;
import com.ic2port.fabric.v119.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v119.machine.GeneratorBlock1201;
import com.ic2port.fabric.v119.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v119.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v119.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v119.machine.MultiOutputMachineBlock1201;
import com.ic2port.fabric.v119.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v119.screen.GeneratorScreenHandler1201;
import com.ic2port.fabric.v119.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v119.screen.StorageScreenHandler1201;
//? if >=1.19.3 {
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
//?}
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.Material;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
//? if >=1.19.3 {
import net.minecraft.resource.featuretoggle.FeatureFlags;
//?}
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.fluid.FluidCatalog;
import com.ic2port.fabric.v119.block.ConstructionFoamBlock1201;
import com.ic2port.fabric.v119.block.Ic2SheetBlock1201;
import com.ic2port.fabric.v119.block.Ic2ThinPostBlock1201;
import com.ic2port.fabric.v119.block.LuminatorBlock1201;
import com.ic2port.fabric.v119.block.LuminatorBlockEntity1201;
import com.ic2port.fabric.v119.block.MiningPipeBlock1201;
import com.ic2port.fabric.v119.block.ScaffoldBlock1201;
import com.ic2port.fabric.v119.crop.BarrelBlock1201;
import com.ic2port.fabric.v119.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v119.crop.CropBlock1201;
import com.ic2port.fabric.v119.crop.CropBlockEntity1201;
import com.ic2port.fabric.v119.crop.CropMachineBlock1201;
import com.ic2port.fabric.v119.crop.CropMachineBlockEntity1201;
import com.ic2port.fabric.v119.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v119.fluid.FluidPipeBlock1201;
import com.ic2port.fabric.v119.fluid.FluidPipeBlockEntity1201;
import com.ic2port.fabric.v119.fluid.ModFluids1201;
import com.ic2port.fabric.v119.fluid.TankBlock1201;
import com.ic2port.fabric.v119.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v119.machine.CokeKilnHatchBlock1201;
import com.ic2port.fabric.v119.machine.IronFurnaceBlock1201;
import com.ic2port.fabric.v119.machine.IronFurnaceBlockEntity1201;
import com.ic2port.fabric.v119.machine.LogisticsBlock1201;
import com.ic2port.fabric.v119.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v119.machine.MassFabricatorBlockEntity1201;
import com.ic2port.fabric.v119.machine.MatterMachineBlock1201;
import com.ic2port.fabric.v119.machine.MinerBlock1201;
import com.ic2port.fabric.v119.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v119.machine.PatternStorageBlock1201;
import com.ic2port.fabric.v119.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v119.machine.PumpBlock1201;
import com.ic2port.fabric.v119.machine.PumpBlockEntity1201;
import com.ic2port.fabric.v119.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v119.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v119.machine.TurningTableBlock1201;
import com.ic2port.fabric.v119.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v119.reactor.CondensatorInjectorBlock1201;
import com.ic2port.fabric.v119.reactor.CondensatorInjectorBlockEntity1201;
import com.ic2port.fabric.v119.reactor.ReactorBlock1201;
import com.ic2port.fabric.v119.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v119.reactor.ReactorChamberBlock1201;
import com.ic2port.fabric.v119.reactor.ReactorChamberBlockEntity1201;
import com.ic2port.fabric.v119.reactor.ReactorPortBlock1201;
import com.ic2port.fabric.v119.reactor.ReactorPortBlockEntity1201;
import com.ic2port.fabric.v119.screen.CondensatorInjectorScreenHandler1201;
import com.ic2port.fabric.v119.screen.ContainmentBoxScreenHandler1201;
import com.ic2port.fabric.v119.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v119.screen.CropnalyzerScreenHandler1201;
import com.ic2port.fabric.v119.screen.IndustrialWorkbenchScreenHandler1201;
import com.ic2port.fabric.v119.screen.LatheScreenHandler1201;
import com.ic2port.fabric.v119.screen.LogisticsScreenHandler1201;
import com.ic2port.fabric.v119.screen.MatterScreenHandler1201;
import com.ic2port.fabric.v119.screen.MinerScreenHandler1201;
import com.ic2port.fabric.v119.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v119.screen.NukeScreenHandler1201;
import com.ic2port.fabric.v119.screen.PatternStorageScreenHandler1201;
import com.ic2port.fabric.v119.screen.PumpScreenHandler1201;
import com.ic2port.fabric.v119.screen.ReactorScreenHandler1201;
import com.ic2port.fabric.v119.screen.StorageBoxScreenHandler1201;
import com.ic2port.fabric.v119.screen.TransformerScreenHandler1201;
import com.ic2port.fabric.v119.special.CableAppearance1201;
import com.ic2port.fabric.v119.special.CfWallBlock1201;
import com.ic2port.fabric.v119.special.CfWallBlockEntity1201;
import com.ic2port.fabric.v119.special.DynamiteItem1201;
import com.ic2port.fabric.v119.special.ExplosiveBlock1201;
import com.ic2port.fabric.v119.special.ExplosiveEntity1201;
import com.ic2port.fabric.v119.special.MagnetizerBlock1201;
import com.ic2port.fabric.v119.special.NukeBlock1201;
import com.ic2port.fabric.v119.special.NukeBlockEntity1201;
import com.ic2port.fabric.v119.special.SpecialMachineBlock1201;
import com.ic2port.fabric.v119.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v119.special.SpecialScreenHandler1201;
import com.ic2port.fabric.v119.special.StorageBoxBlock1201;
import com.ic2port.fabric.v119.special.StorageBoxBlockEntity1201;
import com.ic2port.fabric.v119.special.TeslaCoilBlock1201;
import com.ic2port.fabric.v119.world.RubberLogBlock1201;
import com.ic2port.fabric.v119.world.RubberSaplingGenerator1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
//? if >=1.19.4 {
import net.minecraft.block.BlockSetType;
//?}
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.GlassBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.sound.BlockSoundGroup;
import java.util.Collections;

/** All 1.20.1 block registrations. Machine ids come from the core catalogs. */
public final class ModBlocks1201 {
    public static final List<Block> ALL_BLOCKS = new ArrayList<Block>();
    public static final BlockEntityType<IronFurnaceBlockEntity1201> IRON_FURNACE_ENTITY;
    private static final List<Block> SPECIAL_BLOCKS = new ArrayList<>();
    public static final BlockEntityType<SpecialMachineBlockEntity1201> SPECIAL_ENTITY;
    public static final BlockEntityType<CableAppearance1201> CABLE_APPEARANCE_ENTITY;
    public static final EntityType<ExplosiveEntity1201> EXPLOSIVE_ENTITY;
    public static final EntityType<Ic2BoatEntity1201> IC2_BOAT_ENTITY;
    public static final ScreenHandlerType<SpecialScreenHandler1201> SPECIAL_SCREEN;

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
    public static final CropBlock1201 CROP;
    public static final BlockEntityType<CropBlockEntity1201> CROP_ENTITY;

    public static final BlockEntityType<ProcessingMachineBlockEntity1201> PROCESSING_ENTITY;
    public static final BlockEntityType<MultiOutputMachineBlockEntity1201> MULTI_OUTPUT_PROCESSING_ENTITY;
    public static final BlockEntityType<GeneratorBlockEntity1201> GENERATOR_ENTITY;
    public static final BlockEntityType<StorageBlockEntity1201> STORAGE_ENTITY;
    public static final BlockEntityType<TransformerBlockEntity1201> TRANSFORMER_ENTITY;
    public static final BlockEntityType<TankBlockEntity1201> TANK_ENTITY;
    private static final List<Block> TANK_BLOCKS = new ArrayList<>();
    public static final BlockEntityType<ReactorBlockEntity1201> REACTOR_ENTITY;
    public static final BlockEntityType<ReactorChamberBlockEntity1201> REACTOR_CHAMBER_ENTITY;
    public static final BlockEntityType<ReactorPortBlockEntity1201> REACTOR_PORT_ENTITY;
    public static final BlockEntityType<TeslaCoilBlock1201.TeslaCoilBlockEntity1201> TESLA_COIL_ENTITY;
    public static final BlockEntityType<MagnetizerBlock1201.MagnetizerBlockEntity1201> MAGNETIZER_ENTITY;
    public static final BlockEntityType<MassFabricatorBlockEntity1201> MASS_FABRICATOR_ENTITY;
    public static final BlockEntityType<ScannerBlockEntity1201> SCANNER_ENTITY;
    public static final BlockEntityType<ReplicatorBlockEntity1201> REPLICATOR_ENTITY;
    public static final BlockEntityType<PatternStorageBlockEntity1201> PATTERN_STORAGE_ENTITY;
    public static final BlockEntityType<MinerBlockEntity1201> MINER_ENTITY;
    public static final BlockEntityType<PumpBlockEntity1201> PUMP_ENTITY;
    public static final BlockEntityType<LogisticsBlockEntity1201> LOGISTICS_ENTITY;
    public static final BlockEntityType<CropMachineBlockEntity1201> CROP_MACHINE_ENTITY;
    public static final BlockEntityType<BarrelBlockEntity1201> BARREL_ENTITY;
    public static final BlockEntityType<TurningTableBlockEntity1201> LATHE_ENTITY;
    public static final BlockEntityType<NukeBlockEntity1201> NUKE_ENTITY;
    public static final BlockEntityType<StorageBoxBlockEntity1201> STORAGE_BOX_ENTITY;
    public static final BlockEntityType<CondensatorInjectorBlockEntity1201> RCI_ENTITY;
    public static final BlockEntityType<FluidPipeBlockEntity1201> FLUID_PIPE_ENTITY;
    public static final BlockEntityType<LuminatorBlockEntity1201> LUMINATOR_ENTITY;
    public static final BlockEntityType<CfWallBlockEntity1201> CF_WALL_ENTITY;

    public static final ScreenHandlerType<OreProcessorScreenHandler1201> ORE_PROCESSOR_SCREEN;
    public static final ScreenHandlerType<MultiOutputScreenHandler1201> MULTI_OUTPUT_SCREEN;
    public static final ScreenHandlerType<MatterScreenHandler1201> MATTER_SCREEN;
    public static final ScreenHandlerType<StorageScreenHandler1201> STORAGE_SCREEN;
    public static final ScreenHandlerType<GeneratorScreenHandler1201> GENERATOR_SCREEN;
    public static final ScreenHandlerType<ReactorScreenHandler1201> REACTOR_SCREEN;
    public static final ScreenHandlerType<MinerScreenHandler1201> MINER_SCREEN;
    public static final ScreenHandlerType<PumpScreenHandler1201> PUMP_SCREEN;
    public static final ScreenHandlerType<CropMachineScreenHandler1201> CROP_MACHINE_SCREEN;
    public static final ScreenHandlerType<PatternStorageScreenHandler1201> PATTERN_STORAGE_SCREEN;
    public static final ScreenHandlerType<LogisticsScreenHandler1201> LOGISTICS_SCREEN;
    public static final ScreenHandlerType<IndustrialWorkbenchScreenHandler1201> INDUSTRIAL_WORKBENCH_SCREEN;
    public static final ScreenHandlerType<CropnalyzerScreenHandler1201> CROPNALYZER_SCREEN;
    public static final ScreenHandlerType<LatheScreenHandler1201> LATHE_SCREEN;
    public static final ScreenHandlerType<ContainmentBoxScreenHandler1201> CONTAINMENT_BOX_SCREEN;
    public static final ScreenHandlerType<NukeScreenHandler1201> NUKE_SCREEN;
    public static final ScreenHandlerType<StorageBoxScreenHandler1201> STORAGE_BOX_SCREEN;
    public static final ScreenHandlerType<CondensatorInjectorScreenHandler1201> RCI_SCREEN;
    public static final ScreenHandlerType<TransformerScreenHandler1201> TRANSFORMER_SCREEN;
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
                new ReactorBlock1201(
                        metalSettings(5.0f)));
        CROP = (CropBlock1201) registerBlock("crop",
                new CropBlock1201(AbstractBlock.Settings.of(Material.PLANT)
                        .noCollision().nonOpaque().breakInstantly()));

        registerCatalogBlocks();
        registerCatalogMachines();
        registerCatalogGenerators();
        registerCatalogStorage();
        registerCatalogTransformers();
        registerCatalogCables();
        IRON_FURNACE_ENTITY = registerEntityType("iron_furnace", IronFurnaceBlockEntity1201::new,
                Collections.singletonList(Registries.BLOCK.get(id("iron_furnace"))));
        Block safe = registerBlock("personal_safe", new SpecialMachineBlock1201(
                AbstractBlock.Settings.of(Material.METAL).strength(-1.0f, 3_600_000.0f)
                        .sounds(BlockSoundGroup.METAL).nonOpaque(), true));
        SPECIAL_BLOCKS.add(safe);
        SPECIAL_ENTITY = registerEntityType("special_machine", SpecialMachineBlockEntity1201::new, SPECIAL_BLOCKS);
        CABLE_APPEARANCE_ENTITY = registerEntityType("cable_appearance", CableAppearance1201::new, new ArrayList<>(CABLE_SPECS.keySet()));
        EXPLOSIVE_ENTITY = Registry.register(Registries.ENTITY_TYPE, id("primed_explosive"),
                FabricEntityTypeBuilder.<ExplosiveEntity1201>create(
                        SpawnGroup.MISC, ExplosiveEntity1201::new)
                        .dimensions(EntityDimensions.fixed(0.98f, 0.98f))
                        .trackRangeChunks(10)
                        .trackedUpdateRate(10)
                        .build());
        IC2_BOAT_ENTITY = Registry.register(Registries.ENTITY_TYPE, id("ic2_boat"),
                FabricEntityTypeBuilder.<Ic2BoatEntity1201>create(
                        SpawnGroup.MISC, Ic2BoatEntity1201::new)
                        .dimensions(EntityDimensions.fixed(1.375f, 0.5625f))
                        .trackRangeChunks(10)
                        .build());
        SPECIAL_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("special_machine"),
                new ExtendedScreenHandlerType<>(SpecialScreenHandler1201::new));

        PROCESSING_ENTITY = registerEntityType("processing_machine",
                ProcessingMachineBlockEntity1201::new, new ArrayList<Block>(MACHINE_IDS.keySet()));
        MULTI_OUTPUT_PROCESSING_ENTITY = registerEntityType("multi_output_processing_machine",
                MultiOutputMachineBlockEntity1201::new, new ArrayList<Block>(MULTI_OUTPUT_MACHINE_IDS.keySet()));
        MINER_ENTITY = registerEntityType("miner",
                MinerBlockEntity1201::new, new ArrayList<Block>(MINER_IDS.keySet()));
        PUMP_ENTITY = registerEntityType("pump",
                PumpBlockEntity1201::new, PUMP_BLOCKS);
        LOGISTICS_ENTITY = registerEntityType("logistics",
                LogisticsBlockEntity1201::new, new ArrayList<Block>(LOGISTICS_IDS.keySet()));
        GENERATOR_ENTITY = registerEntityType("generator",
                GeneratorBlockEntity1201::new, new ArrayList<Block>(GENERATOR_IDS.keySet()));
        STORAGE_ENTITY = registerEntityType("storage",
                StorageBlockEntity1201::new, new ArrayList<Block>(STORAGE_IDS.keySet()));
        TRANSFORMER_ENTITY = registerEntityType("transformer",
                TransformerBlockEntity1201::new, new ArrayList<Block>(TRANSFORMER_IDS.keySet()));
        TANK_ENTITY = registerEntityType("tank", TankBlockEntity1201::new, TANK_BLOCKS);
        CROP_ENTITY = registerEntityType("crop", CropBlockEntity1201::new,
                Collections.singletonList(CROP));
        CROP_MACHINE_ENTITY = registerEntityType("crop_machine",
                CropMachineBlockEntity1201::new, CROP_MACHINE_BLOCKS);
        BARREL_ENTITY = registerEntityType("barrel",
                BarrelBlockEntity1201::new, BARREL_BLOCKS);
        LATHE_ENTITY = registerEntityType("lathe",
                TurningTableBlockEntity1201::new, LATHE_BLOCKS);
        NUKE_ENTITY = registerEntityType("nuke",
                NukeBlockEntity1201::new, NUKE_BLOCKS);
        STORAGE_BOX_ENTITY = registerEntityType("storage_box",
                StorageBoxBlockEntity1201::new, STORAGE_BOX_BLOCKS);
        RCI_ENTITY = registerEntityType("condensator_injector",
                CondensatorInjectorBlockEntity1201::new, RCI_BLOCKS);
        FLUID_PIPE_ENTITY = registerEntityType("fluid_pipe",
                FluidPipeBlockEntity1201::new, FLUID_PIPE_BLOCKS);
        LUMINATOR_ENTITY = registerEntityType("luminator",
                LuminatorBlockEntity1201::new, LUMINATOR_BLOCKS);
        CF_WALL_ENTITY = registerEntityType("cf_wall",
                CfWallBlockEntity1201::new, CF_WALL_BLOCKS);
        REACTOR_ENTITY = registerEntityType("nuclear_reactor",
                ReactorBlockEntity1201::new,
                new ArrayList<Block>(Collections.singletonList(REACTOR)));
        REACTOR_CHAMBER_ENTITY = registerEntityType("reactor_chamber",
                ReactorChamberBlockEntity1201::new, REACTOR_CHAMBER_BLOCKS);
        REACTOR_PORT_ENTITY = registerEntityType("reactor_port",
                ReactorPortBlockEntity1201::new, REACTOR_PORT_BLOCKS);
        TESLA_COIL_ENTITY = registerEntityType("tesla_coil",
                TeslaCoilBlock1201.TeslaCoilBlockEntity1201::new, TESLA_BLOCKS);
        MAGNETIZER_ENTITY = registerEntityType("magnetizer",
                MagnetizerBlock1201.MagnetizerBlockEntity1201::new, MAGNETIZER_BLOCKS);

        // Each specialized entity must be bound to the block that creates it.
        MASS_FABRICATOR_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "mass_fabricator"),
                FabricBlockEntityTypeBuilder.create(
                        MassFabricatorBlockEntity1201::new,
                        Registries.BLOCK.get(id("mass_fabricator")))
                        .build());
        SCANNER_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "scanner"),
                FabricBlockEntityTypeBuilder.create(
                        ScannerBlockEntity1201::new,
                        Registries.BLOCK.get(id("scanner")))
                        .build());
        REPLICATOR_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "replicator"),
                FabricBlockEntityTypeBuilder.create(
                        ReplicatorBlockEntity1201::new,
                        Registries.BLOCK.get(id("replicator")))
                        .build());
        PATTERN_STORAGE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "pattern_storage"),
                FabricBlockEntityTypeBuilder.create(
                        PatternStorageBlockEntity1201::new,
                        Registries.BLOCK.get(id("pattern_storage")))
                        .build());

        ORE_PROCESSOR_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("machine"),
                new ExtendedScreenHandlerType<>(OreProcessorScreenHandler1201::new));
        MULTI_OUTPUT_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("multi_output_machine"),
                new ExtendedScreenHandlerType<>(MultiOutputScreenHandler1201::new));
        MATTER_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("matter_machine"),
                new ExtendedScreenHandlerType<>(MatterScreenHandler1201::new));
        STORAGE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("storage"),
                screenType(StorageScreenHandler1201::new));
        GENERATOR_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("generator"),
                new ExtendedScreenHandlerType<>(GeneratorScreenHandler1201::new));
        REACTOR_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("nuclear_reactor"),
                screenType(ReactorScreenHandler1201::new));
        MINER_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("miner"),
                new ExtendedScreenHandlerType<>(MinerScreenHandler1201::new));
        PUMP_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("pump"),
                screenType(PumpScreenHandler1201::new));
        CROP_MACHINE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("crop_machine"),
                new ExtendedScreenHandlerType<>(CropMachineScreenHandler1201::new));
        PATTERN_STORAGE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("pattern_storage"),
                screenType(PatternStorageScreenHandler1201::new));
        LOGISTICS_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("logistics"),
                new ExtendedScreenHandlerType<>(LogisticsScreenHandler1201::new));
        INDUSTRIAL_WORKBENCH_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("industrial_workbench"),
                screenType(IndustrialWorkbenchScreenHandler1201::new));
        CROPNALYZER_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("cropnalyzer"),
                screenType(CropnalyzerScreenHandler1201::new));
        LATHE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("lathe"),
                screenType(LatheScreenHandler1201::new));
        CONTAINMENT_BOX_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("containment_box"),
                screenType(ContainmentBoxScreenHandler1201::new));
        NUKE_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("nuke"),
                screenType(NukeScreenHandler1201::new));
        STORAGE_BOX_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("storage_box"),
                screenType(StorageBoxScreenHandler1201::new));
        RCI_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("condensator_injector"),
                screenType(CondensatorInjectorScreenHandler1201::new));
        TRANSFORMER_SCREEN = Registry.register(Registries.SCREEN_HANDLER, id("transformer"),
                screenType(TransformerScreenHandler1201::new));

        //? if >=1.19.3 {
        ITEM_GROUP = FabricItemGroup.builder(id("main"))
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
                .build();
        //?} else {
        /*ITEM_GROUP = net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder.create(id("main"))
                .icon(() -> new ItemStack(GENERATOR))
                .appendItems(ModBlocks1201::populateItemGroupLegacy)
                .build();*/
        //?}
    }

    //? if <1.19.3 {
    /*public static void populateItemGroupLegacy(java.util.List<ItemStack> stacks) {
        for (Block block : ALL_BLOCKS) {
            String path = com.ic2port.fabric.v119.util.Reg119.BLOCK.getId(block).getPath();
            if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
            stacks.add(new ItemStack(block));
        }
        ModItems1201.addToGroupLegacy(stacks);
    }*/
    //?}

    private ModBlocks1201() { }

    private static <T extends net.minecraft.screen.ScreenHandler> ScreenHandlerType<T> screenType(
            ScreenHandlerType.Factory<T> factory) {
        //? if >=1.19.3 {
        return new ScreenHandlerType<>(factory, FeatureFlags.VANILLA_FEATURES);
        //?} else {
        /*return new ScreenHandlerType<>(factory);*/
        //?}
    }

    private static AbstractBlock.Settings metalSettings(float hardness) {
        return AbstractBlock.Settings.of(Material.METAL).strength(hardness).sounds(BlockSoundGroup.METAL).requiresTool();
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
        Block block = new CableBlock1201(spec, AbstractBlock.Settings.of(Material.METAL).strength(2.0f).sounds(BlockSoundGroup.METAL).nonOpaque());
        registerBlock(cableId, block);
        CABLE_SPECS.put(block, spec);
        return block;
    }

    private static Block registerBlock(String path, Block block) {
        Registry.register(Registries.BLOCK, id(path), block);
        Item.Settings itemSettings = new Item.Settings().maxCount(ItemCatalog.find(path) == null ? 64
                : ItemCatalog.find(path).maxStack());
        Item blockItem;
        if (path.equals("dynamite") || path.equals("fluid_dynamite")) {
            blockItem = new DynamiteItem1201.Placeable(block);
        } else if (path.equals("personal_safe") || path.equals("personal_chest")) {
            blockItem = new BlockItem(block, itemSettings) {
                @Override public boolean canBeNested() { return false; }
            };
        } else {
            blockItem = new BlockItem(block, itemSettings);
        }
        Registry.register(Registries.ITEM, id(path), blockItem);
        ALL_BLOCKS.add(block);
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> registerEntityType(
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
        ModFluids1201.initialize();
        ModItems1201.initialize();
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.tank, TANK_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.fluidStorage(side), PROCESSING_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.waterStorage(), MULTI_OUTPUT_PROCESSING_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> FilteringStorage.extractOnlyOf(entity.tank()), PUMP_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.fluidStorage(side), LOGISTICS_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.uuStorage(), MASS_FABRICATOR_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.uuStorage(), REPLICATOR_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.fluidStorage(), REACTOR_PORT_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.fluidStorage(side), GENERATOR_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.isCropMatron() ? entity.waterFluidStorage() : null, CROP_MACHINE_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.waterFluidStorage(), BARREL_ENTITY);
        FluidStorage.SIDED.registerForBlockEntity(
                (entity, side) -> entity.sideStorage(side), FLUID_PIPE_ENTITY);

        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), PROCESSING_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), MULTI_OUTPUT_PROCESSING_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), GENERATOR_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), STORAGE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), MINER_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), PUMP_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), CROP_MACHINE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), IRON_FURNACE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), MASS_FABRICATOR_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), REPLICATOR_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), SCANNER_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), PATTERN_STORAGE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), LATHE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), RCI_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), STORAGE_BOX_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), NUKE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : InventoryStorage.of(entity, side), REACTOR_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> {
            if (side == null) return Storage.empty();
            ReactorBlockEntity1201 rx = ReactorChamberBlock1201.findAdjacentReactor(entity.getWorld(), entity.getPos());
            return rx != null ? InventoryStorage.of(rx, side) : Storage.empty();
        }, REACTOR_CHAMBER_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> {
            if (side == null || !(entity.getCachedState().getBlock() instanceof ReactorPortBlock1201 port)
                    || !"reactor_access_hatch".equals(port.portId())) {
                return Storage.empty();
            }
            ReactorBlockEntity1201 rx = ReactorPortBlock1201.findCoreReactor(entity.getWorld(), entity.getPos());
            return rx != null ? InventoryStorage.of(rx, side) : Storage.empty();
        }, REACTOR_PORT_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity(
                (entity, side) -> (side == null || "energy_o_mat".equals(entity.machineId()))
                        ? Storage.empty() : InventoryStorage.of(entity, side),
                LOGISTICS_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity(
                (entity, side) -> (side == null || entity.isSafe() || entity.isWirelessTrade() || "teleporter".equals(entity.kind()))
                        ? Storage.empty() : InventoryStorage.of(entity, side),
                SPECIAL_ENTITY);
        Block cokeHatch = Registries.BLOCK.get(id("coke_kiln_hatch"));
        if (cokeHatch != Blocks.AIR) {
            ItemStorage.SIDED.registerForBlocks((world, pos, state, be, side) -> {
                if (side == null) return Storage.empty();
                ProcessingMachineBlockEntity1201 ctrl = CokeKilnHatchBlock1201.findController(world, pos);
                return ctrl != null ? InventoryStorage.of(ctrl, side) : Storage.empty();
            }, cokeHatch);
            FluidStorage.SIDED.registerForBlocks((world, pos, state, be, side) -> {
                ProcessingMachineBlockEntity1201 ctrl = CokeKilnHatchBlock1201.findController(world, pos);
                return ctrl != null ? ctrl.fluidStorage(side) : null;
            }, cokeHatch);
        }
    }

    private static void registerCatalogBlocks() {
        for (BlockCatalog.BlockDef def : BlockCatalog.all()) {
            if (def.id().equals("crop")) continue;
            FluidCatalog.FluidDef fluidDef =
                    FluidCatalog.find(def.id());
            if (fluidDef != null && fluidDef.source() && !def.id().equals("construction_foam")) continue;
            // Some catalog entries also describe machines. Their functional
            // registration owns that id; a structural cube must not shadow it.
            if (MachineCatalog.find(def.id()) != null || GeneratorCatalog.find(def.id()) != null
                    || StorageCatalog.find(def.id()) != null || TransformerCatalog.find(def.id()) != null) continue;
            Block block;
            if (def.id().equals("iron_furnace")) {
                block = new IronFurnaceBlock1201(AbstractBlock.Settings.copy(Blocks.FURNACE));
            } else if (def.id().equals("reinforced_glass")) {
                block = new GlassBlock(AbstractBlock.Settings.copy(Blocks.GLASS).strength(3.0f, 1200.0f).requiresTool()) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                };
            } else if (def.id().equals("reinforced_glass_pane")) {
                block = new PaneBlock(AbstractBlock.Settings.copy(Blocks.GLASS_PANE).strength(3.0f, 1200.0f).requiresTool()) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                };
            } else if (def.id().equals("reinforced_door")) {
                //? if >=1.19.4 {
                block = new DoorBlock(AbstractBlock.Settings.copy(Blocks.IRON_DOOR).strength(50.0f, 1200.0f), BlockSetType.IRON) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                };
                //?} else {
                /*block = new DoorBlock(AbstractBlock.Settings.copy(Blocks.IRON_DOOR).strength(50.0f, 1200.0f)) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                };*/
                //?}
            } else if (def.id().equals("luminator")) {
                block = LuminatorBlock1201.create(false, AbstractBlock.Settings.of(Material.GLASS).strength(.5f).sounds(BlockSoundGroup.GLASS));
                LUMINATOR_BLOCKS.add(block);
            } else if (def.id().equals("luminator_flat")) {
                block = LuminatorBlock1201.create(true, AbstractBlock.Settings.of(Material.GLASS).strength(.5f).sounds(BlockSoundGroup.GLASS).nonOpaque());
                LUMINATOR_BLOCKS.add(block);
            } else if (def.id().equals("mining_pipe")) {
                block = new MiningPipeBlock1201(metalSettings(def.hardness()).nonOpaque());
            } else if (def.id().equals("coke_kiln_hatch")) {
                block = new CokeKilnHatchBlock1201(metalSettings(def.hardness()).requiresTool());
            } else if (def.id().equals("teleporter") || def.id().equals("terraformer") || def.id().equals("personal_chest")
                    || def.id().equals("wireless_trade_o_mat") || def.id().equals("trading_terminal")) {
                boolean isSafe = def.id().equals("personal_chest");
                AbstractBlock.Settings settings = isSafe
                        ? AbstractBlock.Settings.of(Material.METAL).strength(-1.0f, 3_600_000.0f).sounds(BlockSoundGroup.METAL).nonOpaque()
                        : (def.id().equals("wireless_trade_o_mat") || def.id().equals("trading_terminal"))
                        ? AbstractBlock.Settings.of(Material.METAL).strength(-1.0f, 3_600_000.0f).sounds(BlockSoundGroup.METAL)
                        : metalSettings(def.hardness());
                block = new SpecialMachineBlock1201(settings, isSafe);
                SPECIAL_BLOCKS.add(block);
            } else if (def.id().endsWith("_storage_box")) {
                var boxSettings = def.id().startsWith("wooden_")
                        ? AbstractBlock.Settings.of(Material.WOOD).strength(def.hardness()).sounds(BlockSoundGroup.WOOD)
                        : metalSettings(def.hardness()).requiresTool();
                block = new StorageBoxBlock1201(boxSettings);
                STORAGE_BOX_BLOCKS.add(block);
            } else if (def.id().equals("rci_rsh") || def.id().equals("rci_lzh")) {
                block = new CondensatorInjectorBlock1201(metalSettings(def.hardness()));
                RCI_BLOCKS.add(block);
            } else if (def.id().equals("sheet_rubber") || def.id().equals("sheet_resin") || def.id().equals("sheet_wool")) {
                block = new Ic2SheetBlock1201(def.id(),
                        AbstractBlock.Settings.of(Material.WOOL).strength(def.hardness()).sounds(BlockSoundGroup.WOOL).nonOpaque());
            } else if (def.id().equals("iron_fence") || def.id().equals("bronze_fence")
                    || def.id().equals("iron_post") || def.id().equals("wooden_post")) {
                var postSettings = def.id().equals("wooden_post")
                        ? AbstractBlock.Settings.of(Material.WOOD).strength(def.hardness()).sounds(BlockSoundGroup.WOOD).nonOpaque()
                        : metalSettings(def.hardness()).requiresTool().nonOpaque();
                block = new Ic2ThinPostBlock1201(postSettings);
            } else if (def.id().equals("fluid_pipe")) {
                block = new FluidPipeBlock1201(metalSettings(def.hardness()).nonOpaque());
                FLUID_PIPE_BLOCKS.add(block);
            } else if (def.id().equals("reinforced_stone")) {
                block = new Block(AbstractBlock.Settings.of(Material.STONE).strength(50.0f, 1200.0f).requiresTool()) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                };
            } else if (def.id().equals("reinforced_construction_foam")) {
                block = new ConstructionFoamBlock1201(
                        AbstractBlock.Settings.of(Material.WOOL).strength(0.01f, 0.5f).sounds(BlockSoundGroup.WOOL).nonOpaque().noCollision());
            } else if (def.id().equals("nuke")) {
                block = new NukeBlock1201(metalSettings(def.hardness()));
                NUKE_BLOCKS.add(block);
            } else if (ExplosiveBlock1201.supports(def.id())) {
                boolean isDynamite = def.id().contains("dynamite");
                float power = isDynamite ? 2.0f : 5.5f;
                int fuseTicks = isDynamite ? 80 : 60;
                AbstractBlock.Settings settings = AbstractBlock.Settings.of(Material.STONE).strength(def.hardness());
                if (isDynamite) settings = settings.nonOpaque().noCollision();
                block = new ExplosiveBlock1201(settings, power, fuseTicks);
            } else if (def.id().equals("lathe")) {
                block = new TurningTableBlock1201(metalSettings(def.hardness()));
                LATHE_BLOCKS.add(block);
            } else if (def.id().equals("rubber_log") || def.id().equals("rubber_log_dry") || def.id().equals("rubber_log_wet")) {
                block = new RubberLogBlock1201(
                        AbstractBlock.Settings.copy(Blocks.OAK_LOG).ticksRandomly());
            } else if (def.id().equals("rubber_leaves")) {
                block = new LeavesBlock(AbstractBlock.Settings.copy(Blocks.OAK_LEAVES));
            } else if (def.id().equals("rubber_sapling")) {
                block = new SaplingBlock(new RubberSaplingGenerator1201(),
                        AbstractBlock.Settings.copy(Blocks.OAK_SAPLING));
            } else if (def.id().equals("bronze_tank") || def.id().equals("iron_tank")
                    || def.id().equals("steel_tank") || def.id().equals("iridium_tank") || def.id().equals("steam_tank")) {
                long buckets = def.id().startsWith("bronze") ? 32 : def.id().startsWith("iron") ? 64
                        : def.id().startsWith("steel") ? 128 : def.id().startsWith("iridium") ? 1024 : 128;
                block = new TankBlock1201(
                        metalSettings(def.hardness()).requiresTool().nonOpaque().suffocates((s, w, p) -> false), buckets);
                TANK_BLOCKS.add(block);
            } else if (def.id().equals("reactor_chamber")) {
                block = new ReactorChamberBlock1201(metalSettings(def.hardness()).requiresTool());
                REACTOR_CHAMBER_BLOCKS.add(block);
            } else if (def.id().equals("reactor_fluid_port")
                    || def.id().equals("reactor_redstone_port")
                    || def.id().equals("reactor_access_hatch")) {
                block = new ReactorPortBlock1201(
                        def.id(), metalSettings(def.hardness()).requiresTool());
                REACTOR_PORT_BLOCKS.add(block);
            } else if (def.id().equals("scaffold_wood") || def.id().equals("scaffold_iron")
                    || def.id().equals("scaffold_reinforced_wood") || def.id().equals("scaffold_reinforced_iron")) {
                var scafSettings = def.id().contains("iron")
                        ? metalSettings(def.hardness()).requiresTool().nonOpaque()
                        : AbstractBlock.Settings.of(Material.WOOD).strength(def.hardness()).sounds(BlockSoundGroup.WOOD).nonOpaque();
                block = new ScaffoldBlock1201(scafSettings);
            } else if (def.id().equals("tesla_coil")) {
                block = new TeslaCoilBlock1201(metalSettings(def.hardness()));
                TESLA_BLOCKS.add(block);
            } else if (def.id().equals("magnetizer")) {
                block = new MagnetizerBlock1201(metalSettings(def.hardness()));
                MAGNETIZER_BLOCKS.add(block);
            } else if (def.id().equals("construction_foam")) {
                block = new ConstructionFoamBlock1201(
                        AbstractBlock.Settings.of(Material.WOOL).strength(0.2f).sounds(BlockSoundGroup.WOOL).nonOpaque().noCollision());
            } else if (def.id().equals("construction_foam_wall") || def.id().startsWith("construction_foam_wall_")) {
                block = new CfWallBlock1201(
                        AbstractBlock.Settings.of(Material.STONE).strength(3.0f, 10.0f).sounds(BlockSoundGroup.STONE).requiresTool());
                CF_WALL_BLOCKS.add(block);
            } else if (def.id().equals("barrel")) {
                block = new BarrelBlock1201(
                        AbstractBlock.Settings.of(Material.WOOD).strength(def.hardness()).sounds(BlockSoundGroup.WOOD));
                BARREL_BLOCKS.add(block);
            } else {
                var settings = AbstractBlock.Settings.of(Material.STONE).strength(def.hardness());
                if (def.kind() == BlockCatalog.Kind.ORE || def.kind() == BlockCatalog.Kind.METAL_BLOCK) {
                    settings.requiresTool();
                }
                if (def.kind() == BlockCatalog.Kind.ORE && def.id().startsWith("deepslate_")) {
                    settings.sounds(BlockSoundGroup.DEEPSLATE);
                } else if (def.id().startsWith("raw_") && def.id().endsWith("_block")) {
                    settings.sounds(BlockSoundGroup.STONE);
                } else if (def.kind() == BlockCatalog.Kind.METAL_BLOCK || def.id().equals("machine")
                        || def.id().equals("advanced_machine") || def.id().equals("reactor_vessel")) {
                    settings.sounds(BlockSoundGroup.METAL);
                }
                if (def.id().equals("reactor_vessel")) {
                    settings.strength(40.0f, 150.0f);
                }
                if (def.id().equals("machine") || def.id().equals("advanced_machine")
                        || def.id().equals("reactor_vessel") || def.id().equals("refractory_bricks")
                        || def.id().equals("coke_kiln_grate") || def.id().equals("basalt")) {
                    settings.requiresTool();
                }
                block = def.id().equals("reactor_vessel")
                        ? new Block(settings) {
                            @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                                return net.minecraft.block.piston.PistonBehavior.BLOCK;
                            }
                        }
                        : new Block(settings);
            }
            registerBlock(def.id(), block);
        }
    }

    private static void registerCatalogMachines() {
        for (MachineSpec spec : MachineCatalog.all()) {
            String id = spec.id();
            if (id.equals("trade_o_mat")) {
                SPECIAL_BLOCKS.add(registerBlock(id, new SpecialMachineBlock1201(
                        AbstractBlock.Settings.of(Material.METAL).strength(-1.0f, 3_600_000.0f).sounds(BlockSoundGroup.METAL))));
                continue;
            }
            if (id.equals("mass_fabricator") || id.equals("scanner") || id.equals("replicator")) {
                Block block = registerBlock(id, new MatterMachineBlock1201(
                        id, metalSettings(3.5f)));
                MATTER_MACHINE_IDS.put(block, id);
                continue;
            }
            if (id.equals("pattern_storage")) {
                registerBlock(id, new PatternStorageBlock1201(
                        metalSettings(3.5f)));
                continue;
            }
            if (id.equals("miner") || id.equals("advanced_miner")) {
                Block block = registerBlock(id, new MinerBlock1201(
                        id, metalSettings(3.5f)));
                MINER_IDS.put(block, id);
                continue;
            }
            if (id.equals("pump")) {
                PUMP_BLOCKS.add(registerBlock(id, new PumpBlock1201(
                        metalSettings(3.5f))));
                continue;
            }
            if (id.equals("sorting_machine") || id.equals("item_buffer") || id.equals("batch_crafter")
                    || id.equals("industrial_workbench") || id.equals("fluid_distributor")
                    || id.equals("fluid_regulator") || id.equals("weighted_item_distributor")
                    || id.equals("weighted_fluid_distributor") || id.equals("energy_o_mat")
                    || id.equals("chunk_loader")) {
                AbstractBlock.Settings logSettings = id.equals("energy_o_mat")
                        ? AbstractBlock.Settings.of(Material.METAL).strength(-1.0f, 3_600_000.0f)
                                .sounds(BlockSoundGroup.METAL)
                        : metalSettings(3.5f);
                Block block = registerBlock(id, new LogisticsBlock1201(
                        id, logSettings));
                LOGISTICS_IDS.put(block, id);
                continue;
            }
            if (id.equals("crop_harvester") || id.equals("cropmatron")) {
                CROP_MACHINE_BLOCKS.add(registerBlock(id, new CropMachineBlock1201(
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
