package com.ic2port.fabric.v114;

import com.ic2port.core.content.BlockCatalog;
import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.fabric.v114.energy.CableBlock1201;
import com.ic2port.fabric.v114.energy.StorageBlock1201;
import com.ic2port.fabric.v114.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v114.energy.TransformerBlock1201;
import com.ic2port.fabric.v114.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v114.machine.GeneratorBlock1201;
import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v114.machine.MultiOutputMachineBlock1201;
import com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v114.screen.GeneratorScreenHandler1201;
import com.ic2port.fabric.v114.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v114.screen.StorageScreenHandler1201;
//? if >=1.19.3 {
/*import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
*///?}
import net.minecraft.block.entity.BlockEntityType;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import com.ic2port.fabric.v114.util.ScreenCompat115;
import net.fabricmc.fabric.api.tools.FabricToolTags;
import net.minecraft.block.Block;
import net.minecraft.block.Block;
import net.minecraft.block.Material;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.registry.Registry;
//? if >=1.19.3 {
/*import net.minecraft.resource.featuretoggle.FeatureFlags;
*///?}
import net.minecraft.container.ContainerType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.fluid.FluidCatalog;
import com.ic2port.fabric.v114.block.ConstructionFoamBlock1201;
import com.ic2port.fabric.v114.block.Ic2SheetBlock1201;
import com.ic2port.fabric.v114.block.Ic2ThinPostBlock1201;
import com.ic2port.fabric.v114.block.LuminatorBlock1201;
import com.ic2port.fabric.v114.block.LuminatorBlockEntity1201;
import com.ic2port.fabric.v114.block.MiningPipeBlock1201;
import com.ic2port.fabric.v114.block.ScaffoldBlock1201;
import com.ic2port.fabric.v114.crop.BarrelBlock1201;
import com.ic2port.fabric.v114.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v114.crop.CropBlock1201;
import com.ic2port.fabric.v114.crop.CropBlockEntity1201;
import com.ic2port.fabric.v114.crop.CropMachineBlock1201;
import com.ic2port.fabric.v114.crop.CropMachineBlockEntity1201;
import com.ic2port.fabric.v114.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v114.fluid.FluidPipeBlock1201;
import com.ic2port.fabric.v114.fluid.FluidPipeBlockEntity1201;
import com.ic2port.fabric.v114.fluid.ModFluids1201;
import com.ic2port.fabric.v114.fluid.TankBlock1201;
import com.ic2port.fabric.v114.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v114.machine.CokeKilnHatchBlock1201;
import com.ic2port.fabric.v114.machine.IronFurnaceBlock1201;
import com.ic2port.fabric.v114.machine.IronFurnaceBlockEntity1201;
import com.ic2port.fabric.v114.machine.LogisticsBlock1201;
import com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v114.machine.MassFabricatorBlockEntity1201;
import com.ic2port.fabric.v114.machine.MatterMachineBlock1201;
import com.ic2port.fabric.v114.machine.MinerBlock1201;
import com.ic2port.fabric.v114.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v114.machine.PatternStorageBlock1201;
import com.ic2port.fabric.v114.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v114.machine.PumpBlock1201;
import com.ic2port.fabric.v114.machine.PumpBlockEntity1201;
import com.ic2port.fabric.v114.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v114.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v114.machine.TurningTableBlock1201;
import com.ic2port.fabric.v114.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v114.reactor.CondensatorInjectorBlock1201;
import com.ic2port.fabric.v114.reactor.CondensatorInjectorBlockEntity1201;
import com.ic2port.fabric.v114.reactor.ReactorBlock1201;
import com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v114.reactor.ReactorChamberBlock1201;
import com.ic2port.fabric.v114.reactor.ReactorChamberBlockEntity1201;
import com.ic2port.fabric.v114.reactor.ReactorPortBlock1201;
import com.ic2port.fabric.v114.reactor.ReactorPortBlockEntity1201;
import com.ic2port.fabric.v114.screen.CondensatorInjectorScreenHandler1201;
import com.ic2port.fabric.v114.screen.ContainmentBoxScreenHandler1201;
import com.ic2port.fabric.v114.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v114.screen.CropnalyzerScreenHandler1201;
import com.ic2port.fabric.v114.screen.IndustrialWorkbenchScreenHandler1201;
import com.ic2port.fabric.v114.screen.LatheScreenHandler1201;
import com.ic2port.fabric.v114.screen.LogisticsScreenHandler1201;
import com.ic2port.fabric.v114.screen.MatterScreenHandler1201;
import com.ic2port.fabric.v114.screen.MinerScreenHandler1201;
import com.ic2port.fabric.v114.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v114.screen.NukeScreenHandler1201;
import com.ic2port.fabric.v114.screen.PatternStorageScreenHandler1201;
import com.ic2port.fabric.v114.screen.PumpScreenHandler1201;
import com.ic2port.fabric.v114.screen.ReactorScreenHandler1201;
import com.ic2port.fabric.v114.screen.StorageBoxScreenHandler1201;
import com.ic2port.fabric.v114.screen.TransformerScreenHandler1201;
import com.ic2port.fabric.v114.special.CableAppearance1201;
import com.ic2port.fabric.v114.special.CfWallBlock1201;
import com.ic2port.fabric.v114.special.CfWallBlockEntity1201;
import com.ic2port.fabric.v114.special.DynamiteItem1201;
import com.ic2port.fabric.v114.special.ExplosiveBlock1201;
import com.ic2port.fabric.v114.special.ExplosiveEntity1201;
import com.ic2port.fabric.v114.special.MagnetizerBlock1201;
import com.ic2port.fabric.v114.special.NukeBlock1201;
import com.ic2port.fabric.v114.special.NukeBlockEntity1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlock1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v114.special.SpecialScreenHandler1201;
import com.ic2port.fabric.v114.special.StorageBoxBlock1201;
import com.ic2port.fabric.v114.special.StorageBoxBlockEntity1201;
import com.ic2port.fabric.v114.special.TeslaCoilBlock1201;
import com.ic2port.fabric.v114.world.RubberLogBlock1201;
import com.ic2port.fabric.v114.world.RubberSaplingGenerator1201;
import com.ic2port.fabric.v114.fluid.compat.FluidStorage;
import com.ic2port.fabric.v114.fluid.compat.Storage;
//? if >=1.19.4 {
/*import net.minecraft.block.BlockSetType;
*///?}
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.GlassBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.PaneBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EntityCategory;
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
    public static final ContainerType<SpecialScreenHandler1201> SPECIAL_SCREEN;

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

    public static final ContainerType<OreProcessorScreenHandler1201> ORE_PROCESSOR_SCREEN;
    public static final ContainerType<MultiOutputScreenHandler1201> MULTI_OUTPUT_SCREEN;
    public static final ContainerType<MatterScreenHandler1201> MATTER_SCREEN;
    public static final ContainerType<StorageScreenHandler1201> STORAGE_SCREEN;
    public static final ContainerType<GeneratorScreenHandler1201> GENERATOR_SCREEN;
    public static final ContainerType<ReactorScreenHandler1201> REACTOR_SCREEN;
    public static final ContainerType<MinerScreenHandler1201> MINER_SCREEN;
    public static final ContainerType<PumpScreenHandler1201> PUMP_SCREEN;
    public static final ContainerType<CropMachineScreenHandler1201> CROP_MACHINE_SCREEN;
    public static final ContainerType<PatternStorageScreenHandler1201> PATTERN_STORAGE_SCREEN;
    public static final ContainerType<LogisticsScreenHandler1201> LOGISTICS_SCREEN;
    public static final ContainerType<IndustrialWorkbenchScreenHandler1201> INDUSTRIAL_WORKBENCH_SCREEN;
    public static final ContainerType<CropnalyzerScreenHandler1201> CROPNALYZER_SCREEN;
    public static final ContainerType<LatheScreenHandler1201> LATHE_SCREEN;
    public static final ContainerType<ContainmentBoxScreenHandler1201> CONTAINMENT_BOX_SCREEN;
    public static final ContainerType<NukeScreenHandler1201> NUKE_SCREEN;
    public static final ContainerType<StorageBoxScreenHandler1201> STORAGE_BOX_SCREEN;
    public static final ContainerType<CondensatorInjectorScreenHandler1201> RCI_SCREEN;
    public static final ContainerType<TransformerScreenHandler1201> TRANSFORMER_SCREEN;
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
                new CropBlock1201(net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.PLANT)
                        .noCollision().breakInstantly()));

        registerCatalogBlocks();
        registerCatalogMachines();
        registerCatalogGenerators();
        registerCatalogStorage();
        registerCatalogTransformers();
        registerCatalogCables();
        IRON_FURNACE_ENTITY = registerEntityType("iron_furnace", IronFurnaceBlockEntity1201::new,
                Collections.singletonList(Reg119.BLOCK.get(id("iron_furnace"))));
        Block safe = registerBlock("personal_safe", new SpecialMachineBlock1201(
                net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.METAL).strength(-1.0f, 3_600_000.0f)
                        .sounds(BlockSoundGroup.METAL), true));
        SPECIAL_BLOCKS.add(safe);
        SPECIAL_ENTITY = registerEntityType("special_machine", SpecialMachineBlockEntity1201::new, SPECIAL_BLOCKS);
        CABLE_APPEARANCE_ENTITY = registerEntityType("cable_appearance", CableAppearance1201::new, new ArrayList<>(CABLE_SPECS.keySet()));
        EXPLOSIVE_ENTITY = Registry.register(Reg119.ENTITY_TYPE, id("primed_explosive"),
                FabricEntityTypeBuilder.<ExplosiveEntity1201>create(
                        EntityCategory.MISC, ExplosiveEntity1201::new)
                        .dimensions(EntityDimensions.fixed(0.98f, 0.98f))
                        .trackable(160, 10)
                        .build());
        IC2_BOAT_ENTITY = Registry.register(Reg119.ENTITY_TYPE, id("ic2_boat"),
                FabricEntityTypeBuilder.<Ic2BoatEntity1201>create(
                        EntityCategory.MISC, Ic2BoatEntity1201::new)
                        .dimensions(EntityDimensions.fixed(1.375f, 0.5625f))
                        .trackable(160, 3)
                        .build());
        SPECIAL_SCREEN = ScreenCompat115.registerExtended(id("special_machine"), SpecialScreenHandler1201::new);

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
        MASS_FABRICATOR_ENTITY = Registry.register(Reg119.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "mass_fabricator"),
                BlockEntityType.Builder.create(
                        MassFabricatorBlockEntity1201::new,
                        Reg119.BLOCK.get(id("mass_fabricator")))
                        .build(null));
        SCANNER_ENTITY = Registry.register(Reg119.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "scanner"),
                BlockEntityType.Builder.create(
                        ScannerBlockEntity1201::new,
                        Reg119.BLOCK.get(id("scanner")))
                        .build(null));
        REPLICATOR_ENTITY = Registry.register(Reg119.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "replicator"),
                BlockEntityType.Builder.create(
                        ReplicatorBlockEntity1201::new,
                        Reg119.BLOCK.get(id("replicator")))
                        .build(null));
        PATTERN_STORAGE_ENTITY = Registry.register(Reg119.BLOCK_ENTITY_TYPE,
                new Identifier(Ic2PortFabric1201.MOD_ID, "pattern_storage"),
                BlockEntityType.Builder.create(
                        PatternStorageBlockEntity1201::new,
                        Reg119.BLOCK.get(id("pattern_storage")))
                        .build(null));

        ORE_PROCESSOR_SCREEN = ScreenCompat115.registerExtended(id("machine"), OreProcessorScreenHandler1201::new);
        MULTI_OUTPUT_SCREEN = ScreenCompat115.registerExtended(id("multi_output_machine"), MultiOutputScreenHandler1201::new);
        MATTER_SCREEN = ScreenCompat115.registerExtended(id("matter_machine"), MatterScreenHandler1201::new);
        STORAGE_SCREEN = ScreenCompat115.registerSimple(id("storage"), StorageScreenHandler1201::new);
        GENERATOR_SCREEN = ScreenCompat115.registerExtended(id("generator"), GeneratorScreenHandler1201::new);
        REACTOR_SCREEN = ScreenCompat115.registerSimple(id("nuclear_reactor"), ReactorScreenHandler1201::new);
        MINER_SCREEN = ScreenCompat115.registerExtended(id("miner"), MinerScreenHandler1201::new);
        PUMP_SCREEN = ScreenCompat115.registerSimple(id("pump"), PumpScreenHandler1201::new);
        CROP_MACHINE_SCREEN = ScreenCompat115.registerExtended(id("crop_machine"), CropMachineScreenHandler1201::new);
        PATTERN_STORAGE_SCREEN = ScreenCompat115.registerSimple(id("pattern_storage"), PatternStorageScreenHandler1201::new);
        LOGISTICS_SCREEN = ScreenCompat115.registerExtended(id("logistics"), LogisticsScreenHandler1201::new);
        INDUSTRIAL_WORKBENCH_SCREEN = ScreenCompat115.registerSimple(id("industrial_workbench"), IndustrialWorkbenchScreenHandler1201::new);
        CROPNALYZER_SCREEN = ScreenCompat115.registerSimple(id("cropnalyzer"), CropnalyzerScreenHandler1201::new);
        LATHE_SCREEN = ScreenCompat115.registerSimple(id("lathe"), LatheScreenHandler1201::new);
        CONTAINMENT_BOX_SCREEN = ScreenCompat115.registerSimple(id("containment_box"), ContainmentBoxScreenHandler1201::new);
        NUKE_SCREEN = ScreenCompat115.registerSimple(id("nuke"), NukeScreenHandler1201::new);
        STORAGE_BOX_SCREEN = ScreenCompat115.registerSimple(id("storage_box"), StorageBoxScreenHandler1201::new);
        RCI_SCREEN = ScreenCompat115.registerSimple(id("condensator_injector"), CondensatorInjectorScreenHandler1201::new);
        TRANSFORMER_SCREEN = ScreenCompat115.registerSimple(id("transformer"), TransformerScreenHandler1201::new);

        //? if >=1.19.3 {
        /*ITEM_GROUP = FabricItemGroup.builder(id("main"))
                .displayName(com.ic2port.fabric.v114.util.Text119.translatable("itemGroup.ic2port.main"))
                .icon(() -> new ItemStack(GENERATOR))
                .entries((context, entries) -> {
                    for (Block block : ALL_BLOCKS) {
                        String path = Reg119.BLOCK.getId(block).getPath();
                        if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
                        entries.add(block);
                    }
                    ModItems1201.addToGroup(entries);
                })
                .build();
        *///?} else {
        ITEM_GROUP = net.fabricmc.fabric.api.client.itemgroup.FabricItemGroupBuilder.create(id("main"))
                .icon(() -> new ItemStack(GENERATOR))
                .appendItems(ModBlocks1201::populateItemGroupLegacy)
                .build();
        //?}
    }

    public static void populateItemGroupLegacy(List<ItemStack> stacks) {
        for (Block block : ALL_BLOCKS) {
            String path = com.ic2port.fabric.v114.util.Reg119.BLOCK.getId(block).getPath();
            if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
            stacks.add(new ItemStack(block));
        }
        ModItems1201.addToGroupLegacy(stacks);
    }

    private ModBlocks1201() { }

    private static net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings metalSettings(float hardness) {
        return FabricBlockSettings.of(Material.METAL).strength(hardness).sounds(BlockSoundGroup.METAL)
                .breakByTool(FabricToolTags.PICKAXES, 0).breakByHand(false);
    }

    private static int pickaxeLevelFor(String id) {
        if ("reinforced_stone".equals(id) || "reinforced_door".equals(id)
                || "iridium_storage_box".equals(id) || "iridium_tank".equals(id)) return 3;
        if ("silver_ore".equals(id) || "silver_block".equals(id)
                || "uranium_ore".equals(id) || "uranium_block".equals(id)) return 2;
        if ("copper_ore".equals(id) || "copper_block".equals(id)
                || "tin_ore".equals(id) || "tin_block".equals(id)
                || "lead_ore".equals(id) || "lead_block".equals(id)
                || "bronze_block".equals(id) || "steel_block".equals(id)
                || "refined_iron_block".equals(id)
                || "reinforced_glass".equals(id) || "reinforced_glass_pane".equals(id)) return 1;
        return 0;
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
        Block.Settings settings = metalSettings(3.5f);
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
        Block block = new CableBlock1201(spec, net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.METAL).strength(2.0f).sounds(BlockSoundGroup.METAL));
        registerBlock(cableId, block);
        CABLE_SPECS.put(block, spec);
        return block;
    }

    private static void registerCustomRenderLayer(String path, Block block) {
        if ("rubber_leaves".equals(path)) {
            com.ic2port.fabric.v114.util.BlockRenderLayers114.CUSTOM_RENDER_LAYERS.put(block, net.minecraft.client.render.RenderLayer.CUTOUT_MIPPED);
            return;
        }
        if ("reinforced_glass".equals(path) || "reinforced_glass_pane".equals(path)
                || "construction_foam".equals(path)) {
            com.ic2port.fabric.v114.util.BlockRenderLayers114.CUSTOM_RENDER_LAYERS.put(block, net.minecraft.client.render.RenderLayer.TRANSLUCENT);
            return;
        }
        if (block instanceof CableBlock1201
                || "rubber_sapling".equals(path) || "crop".equals(path) || "reinforced_door".equals(path)
                || "personal_chest".equals(path) || "personal_safe".equals(path)
                || "chargepad_batbox".equals(path) || "chargepad_cesu".equals(path)
                || "chargepad_mfe".equals(path) || "chargepad_mfsu".equals(path)
                || "scaffold_wood".equals(path) || "scaffold_iron".equals(path)
                || "scaffold_reinforced_wood".equals(path) || "scaffold_reinforced_iron".equals(path)
                || "iron_fence".equals(path) || "bronze_fence".equals(path)
                || "iron_post".equals(path) || "wooden_post".equals(path)
                || "mining_pipe".equals(path) || "fluid_pipe".equals(path)
                || "sheet_rubber".equals(path) || "sheet_resin".equals(path) || "sheet_wool".equals(path)
                || "luminator_flat".equals(path) || "dynamite".equals(path) || "fluid_dynamite".equals(path)
                || "bronze_tank".equals(path) || "iron_tank".equals(path) || "steel_tank".equals(path)
                || "iridium_tank".equals(path) || "steam_tank".equals(path)
                || "reinforced_construction_foam".equals(path)) {
            com.ic2port.fabric.v114.util.BlockRenderLayers114.CUSTOM_RENDER_LAYERS.put(block, net.minecraft.client.render.RenderLayer.CUTOUT);
        }
    }

    private static Block registerBlock(String path, Block block) {
        if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
            registerCustomRenderLayer(path, block);
        }
        Registry.register(Reg119.BLOCK, id(path), block);
        Item.Settings itemSettings = new Item.Settings().maxCount(ItemCatalog.find(path) == null ? 64
                : ItemCatalog.find(path).maxStack());
        Item blockItem;
        if (path.equals("dynamite") || path.equals("fluid_dynamite")) {
            blockItem = new DynamiteItem1201.Placeable(block);
        } else if (path.equals("personal_safe") || path.equals("personal_chest")) {
            blockItem = new BlockItem(block, itemSettings) {
                public boolean canBeNested() { return false; }
            };
        } else {
            blockItem = new BlockItem(block, itemSettings);
        }
        Registry.register(Reg119.ITEM, id(path), blockItem);
        ALL_BLOCKS.add(block);
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> registerEntityType(
            String path, java.util.function.Supplier<T> factory, List<Block> blocks) {
        return Registry.register(Reg119.BLOCK_ENTITY_TYPE, id(path),
                BlockEntityType.Builder.create(factory, blocks.toArray(new Block[0])).build(null));
    }

    public static Block blockById(String path) { return Reg119.BLOCK.get(id(path)); }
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
                (entity, side) -> com.ic2port.fabric.v114.fluid.compat.FilteringStorage.extractOnlyOf(entity.tank()), PUMP_ENTITY);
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

        Block cokeHatch = Reg119.BLOCK.get(id("coke_kiln_hatch"));
        if (cokeHatch != Blocks.AIR) {
            com.ic2port.fabric.v114.fluid.compat.ItemStorage.SIDED.registerForBlocks((world, pos, state, be, side) -> {
                if (side == null) return com.ic2port.fabric.v114.fluid.compat.Storage.empty();
                ProcessingMachineBlockEntity1201 ctrl = CokeKilnHatchBlock1201.findController(world, pos);
                return ctrl != null ? com.ic2port.fabric.v114.fluid.compat.ItemStorage.of(ctrl, side)
                        : com.ic2port.fabric.v114.fluid.compat.Storage.empty();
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
            if (def.id().contains("deepslate_") || com.ic2port.fabric.v114.util.Misc116.is117RawMetal(def.id())) continue;
            FluidCatalog.FluidDef fluidDef =
                    FluidCatalog.find(def.id());
            if (fluidDef != null && fluidDef.source() && !def.id().equals("construction_foam")) continue;
            // Some catalog entries also describe machines. Their functional
            // registration owns that id; a structural cube must not shadow it.
            if (MachineCatalog.find(def.id()) != null || GeneratorCatalog.find(def.id()) != null
                    || StorageCatalog.find(def.id()) != null || TransformerCatalog.find(def.id()) != null) continue;
            Block block;
            if (def.id().equals("iron_furnace")) {
                block = new IronFurnaceBlock1201(FabricBlockSettings.copyOf(Blocks.FURNACE).breakByTool(FabricToolTags.PICKAXES, 0).breakByHand(false));
            } else if (def.id().equals("reinforced_glass")) {
                block = new GlassBlock(FabricBlockSettings.copyOf(Blocks.GLASS).strength(3.0f, 1200.0f).breakByTool(FabricToolTags.PICKAXES, 1).breakByHand(false)) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                    @Override public net.minecraft.client.render.RenderLayer getRenderLayer() {
                        return net.minecraft.client.render.RenderLayer.TRANSLUCENT;
                    }
                };
            } else if (def.id().equals("reinforced_glass_pane")) {
                block = new PaneBlock(FabricBlockSettings.copyOf(Blocks.GLASS_PANE).strength(3.0f, 1200.0f).breakByTool(FabricToolTags.PICKAXES, 1).breakByHand(false)) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                    @Override public net.minecraft.client.render.RenderLayer getRenderLayer() {
                        return net.minecraft.client.render.RenderLayer.TRANSLUCENT;
                    }
                };
            } else if (def.id().equals("reinforced_door")) {
                //? if >=1.19.4 {
                /*block = new DoorBlock(net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.copyOf(Blocks.IRON_DOOR).strength(50.0f, 1200.0f), BlockSetType.IRON) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                };
                *///?} else {
                block = new DoorBlock(FabricBlockSettings.copyOf(Blocks.IRON_DOOR).strength(50.0f, 1200.0f).breakByTool(FabricToolTags.PICKAXES, 3).breakByHand(false)) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                };
                //?}
            } else if (def.id().equals("luminator")) {
                block = LuminatorBlock1201.create(false, net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.GLASS).strength(.5f).sounds(BlockSoundGroup.GLASS));
                LUMINATOR_BLOCKS.add(block);
            } else if (def.id().equals("luminator_flat")) {
                block = LuminatorBlock1201.create(true, net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.GLASS).strength(.5f).sounds(BlockSoundGroup.GLASS));
                LUMINATOR_BLOCKS.add(block);
            } else if (def.id().equals("mining_pipe")) {
                block = new MiningPipeBlock1201(metalSettings(def.hardness()));
            } else if (def.id().equals("coke_kiln_hatch")) {
                block = new CokeKilnHatchBlock1201(metalSettings(def.hardness()).breakByHand(false));
            } else if (def.id().equals("teleporter") || def.id().equals("terraformer") || def.id().equals("personal_chest")
                    || def.id().equals("wireless_trade_o_mat") || def.id().equals("trading_terminal")) {
                boolean isSafe = def.id().equals("personal_chest");
                Block.Settings settings = isSafe
                        ? net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.METAL).strength(-1.0f, 3_600_000.0f).sounds(BlockSoundGroup.METAL)
                        : (def.id().equals("wireless_trade_o_mat") || def.id().equals("trading_terminal"))
                        ? net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.METAL).strength(-1.0f, 3_600_000.0f).sounds(BlockSoundGroup.METAL)
                        : metalSettings(def.hardness());
                block = new SpecialMachineBlock1201(settings, isSafe);
                SPECIAL_BLOCKS.add(block);
            } else if (def.id().endsWith("_storage_box")) {
                net.minecraft.block.Block.Settings boxSettings = def.id().startsWith("wooden_")
                        ? FabricBlockSettings.of(Material.WOOD).strength(def.hardness()).sounds(BlockSoundGroup.WOOD).breakByTool(FabricToolTags.AXES, 0)
                        : FabricBlockSettings.of(Material.METAL).strength(def.hardness()).sounds(BlockSoundGroup.METAL).breakByTool(FabricToolTags.PICKAXES, pickaxeLevelFor(def.id())).breakByHand(false);
                block = new StorageBoxBlock1201(boxSettings);
                STORAGE_BOX_BLOCKS.add(block);
            } else if (def.id().equals("rci_rsh") || def.id().equals("rci_lzh")) {
                block = new CondensatorInjectorBlock1201(metalSettings(def.hardness()));
                RCI_BLOCKS.add(block);
            } else if (def.id().equals("sheet_rubber") || def.id().equals("sheet_resin") || def.id().equals("sheet_wool")) {
                block = new Ic2SheetBlock1201(def.id(),
                        net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.WOOL).strength(def.hardness()).sounds(BlockSoundGroup.WOOL));
            } else if (def.id().equals("iron_fence") || def.id().equals("bronze_fence")
                    || def.id().equals("iron_post") || def.id().equals("wooden_post")) {
                net.minecraft.block.Block.Settings postSettings = def.id().equals("wooden_post")
                        ? FabricBlockSettings.of(Material.WOOD).strength(def.hardness()).sounds(BlockSoundGroup.WOOD).breakByTool(FabricToolTags.AXES, 0)
                        : metalSettings(def.hardness()).breakByHand(false);
                block = new Ic2ThinPostBlock1201(postSettings);
            } else if (def.id().equals("fluid_pipe")) {
                block = new FluidPipeBlock1201(metalSettings(def.hardness()));
                FLUID_PIPE_BLOCKS.add(block);
            } else if (def.id().equals("reinforced_stone")) {
                block = new Block(FabricBlockSettings.of(Material.STONE).strength(50.0f, 1200.0f).breakByTool(FabricToolTags.PICKAXES, 3).breakByHand(false)) {
                    @Override public net.minecraft.block.piston.PistonBehavior getPistonBehavior(BlockState state) {
                        return net.minecraft.block.piston.PistonBehavior.BLOCK;
                    }
                };
            } else if (def.id().equals("reinforced_construction_foam")) {
                block = new ConstructionFoamBlock1201(
                        net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.WOOL).strength(0.01f, 0.5f).sounds(BlockSoundGroup.WOOL).noCollision());
            } else if (def.id().equals("nuke")) {
                block = new NukeBlock1201(metalSettings(def.hardness()));
                NUKE_BLOCKS.add(block);
            } else if (ExplosiveBlock1201.supports(def.id())) {
                boolean isDynamite = def.id().contains("dynamite");
                float power = isDynamite ? 2.0f : 5.5f;
                int fuseTicks = isDynamite ? 80 : 60;
                Block.Settings settings = net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.STONE).strength(def.hardness());
                if (isDynamite) settings = settings.noCollision();
                block = new ExplosiveBlock1201(settings, power, fuseTicks);
            } else if (def.id().equals("lathe")) {
                block = new TurningTableBlock1201(metalSettings(def.hardness()));
                LATHE_BLOCKS.add(block);
            } else if (def.id().equals("rubber_log") || def.id().equals("rubber_log_dry") || def.id().equals("rubber_log_wet")) {
                block = new RubberLogBlock1201(
                        FabricBlockSettings.copyOf(Blocks.OAK_LOG).breakByTool(FabricToolTags.AXES, 0).ticksRandomly());
            } else if (def.id().equals("rubber_leaves")) {
                block = new LeavesBlock(net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.copyOf(Blocks.OAK_LEAVES)) {
                    @Override public net.minecraft.client.render.RenderLayer getRenderLayer() {
                        return net.minecraft.client.render.RenderLayer.CUTOUT_MIPPED;
                    }
                };
            } else if (def.id().equals("rubber_sapling")) {
                block = new SaplingBlock(new RubberSaplingGenerator1201(),
                        net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.copyOf(Blocks.OAK_SAPLING)) {};
            } else if (def.id().equals("bronze_tank") || def.id().equals("iron_tank")
                    || def.id().equals("steel_tank") || def.id().equals("iridium_tank") || def.id().equals("steam_tank")) {
                long buckets = def.id().startsWith("bronze") ? 32 : def.id().startsWith("iron") ? 64
                        : def.id().startsWith("steel") ? 128 : def.id().startsWith("iridium") ? 1024 : 128;
                block = new TankBlock1201(
                        FabricBlockSettings.of(Material.METAL).strength(def.hardness()).sounds(BlockSoundGroup.METAL)
                                .breakByTool(FabricToolTags.PICKAXES, pickaxeLevelFor(def.id())).breakByHand(false), buckets);
                TANK_BLOCKS.add(block);
            } else if (def.id().equals("reactor_chamber")) {
                block = new ReactorChamberBlock1201(metalSettings(def.hardness()).breakByHand(false));
                REACTOR_CHAMBER_BLOCKS.add(block);
            } else if (def.id().equals("reactor_fluid_port")
                    || def.id().equals("reactor_redstone_port")
                    || def.id().equals("reactor_access_hatch")) {
                block = new ReactorPortBlock1201(
                        def.id(), metalSettings(def.hardness()).breakByHand(false));
                REACTOR_PORT_BLOCKS.add(block);
            } else if (def.id().equals("scaffold_wood") || def.id().equals("scaffold_iron")
                    || def.id().equals("scaffold_reinforced_wood") || def.id().equals("scaffold_reinforced_iron")) {
                net.minecraft.block.Block.Settings scafSettings = def.id().contains("iron")
                        ? metalSettings(def.hardness()).breakByHand(false)
                        : FabricBlockSettings.of(Material.WOOD).strength(def.hardness()).sounds(BlockSoundGroup.WOOD).breakByTool(FabricToolTags.AXES, 0);
                block = new ScaffoldBlock1201(scafSettings);
            } else if (def.id().equals("tesla_coil")) {
                block = new TeslaCoilBlock1201(metalSettings(def.hardness()));
                TESLA_BLOCKS.add(block);
            } else if (def.id().equals("magnetizer")) {
                block = new MagnetizerBlock1201(metalSettings(def.hardness()));
                MAGNETIZER_BLOCKS.add(block);
            } else if (def.id().equals("construction_foam")) {
                block = new ConstructionFoamBlock1201(
                        net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.WOOL).strength(0.2f).sounds(BlockSoundGroup.WOOL).noCollision());
            } else if (def.id().equals("construction_foam_wall") || def.id().startsWith("construction_foam_wall_")) {
                block = new CfWallBlock1201(
                        FabricBlockSettings.of(Material.STONE).strength(3.0f, 10.0f).sounds(BlockSoundGroup.STONE).breakByTool(FabricToolTags.PICKAXES, 0));
                CF_WALL_BLOCKS.add(block);
            } else if (def.id().equals("barrel")) {
                block = new BarrelBlock1201(
                        FabricBlockSettings.of(Material.WOOD).strength(def.hardness()).sounds(BlockSoundGroup.WOOD).breakByTool(FabricToolTags.AXES, 0));
                BARREL_BLOCKS.add(block);
            } else {
                FabricBlockSettings settings = FabricBlockSettings.of(
                        def.id().equals("rubber_planks") ? Material.WOOD : Material.STONE).strength(def.hardness());
                if (def.id().equals("rubber_planks")) {
                    settings.sounds(BlockSoundGroup.WOOD).breakByTool(FabricToolTags.AXES, 0);
                } else {
                    if (def.kind() == BlockCatalog.Kind.ORE || def.kind() == BlockCatalog.Kind.METAL_BLOCK) {
                        settings.breakByTool(FabricToolTags.PICKAXES, pickaxeLevelFor(def.id())).breakByHand(false);
                    }
                    if (def.kind() == BlockCatalog.Kind.ORE && def.id().startsWith("deepslate_")) {
                        settings.sounds(BlockSoundGroup.STONE);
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
                        settings.breakByTool(FabricToolTags.PICKAXES, pickaxeLevelFor(def.id())).breakByHand(false);
                    }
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
                        net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.METAL).strength(-1.0f, 3_600_000.0f).sounds(BlockSoundGroup.METAL))));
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
                Block.Settings logSettings = id.equals("energy_o_mat")
                        ? net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.of(Material.METAL).strength(-1.0f, 3_600_000.0f)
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
