package com.ic2port.fabric.v26;

import com.ic2port.core.content.BlockCatalog;
import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.energy.StorageBlock1201;
import com.ic2port.fabric.v26.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v26.energy.TransformerBlock1201;
import com.ic2port.fabric.v26.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v26.machine.GeneratorBlock1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.MultiOutputMachineBlock1201;
import com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v26.screen.GeneratorScreenHandler1201;
import com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v26.screen.StorageScreenHandler1201;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SaplingBlock;
//? if <26.4 {
import net.minecraft.world.level.block.SoundType;
//? } else {
/*import net.minecraft.world.level.block.sounds.BlockSoundSets;*///? }
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.fluid.FluidCatalog;
import com.ic2port.fabric.v26.block.ConstructionFoamBlock1201;
import com.ic2port.fabric.v26.block.Ic2SheetBlock1201;
import com.ic2port.fabric.v26.block.Ic2ThinPostBlock1201;
import com.ic2port.fabric.v26.block.LuminatorBlock1201;
import com.ic2port.fabric.v26.block.LuminatorBlockEntity1201;
import com.ic2port.fabric.v26.block.MiningPipeBlock1201;
import com.ic2port.fabric.v26.block.ScaffoldBlock1201;
import com.ic2port.fabric.v26.crop.BarrelBlock1201;
import com.ic2port.fabric.v26.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v26.crop.CropBlock1201;
import com.ic2port.fabric.v26.crop.CropBlockEntity1201;
import com.ic2port.fabric.v26.crop.CropMachineBlock1201;
import com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201;
import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v26.fluid.FluidPipeBlock1201;
import com.ic2port.fabric.v26.fluid.FluidPipeBlockEntity1201;
import com.ic2port.fabric.v26.fluid.ModFluids1201;
import com.ic2port.fabric.v26.fluid.TankBlock1201;
import com.ic2port.fabric.v26.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v26.machine.CokeKilnHatchBlock1201;
import com.ic2port.fabric.v26.machine.IronFurnaceBlock1201;
import com.ic2port.fabric.v26.machine.IronFurnaceBlockEntity1201;
import com.ic2port.fabric.v26.machine.LogisticsBlock1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.machine.MassFabricatorBlockEntity1201;
import com.ic2port.fabric.v26.machine.MatterMachineBlock1201;
import com.ic2port.fabric.v26.machine.MinerBlock1201;
import com.ic2port.fabric.v26.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v26.machine.PatternStorageBlock1201;
import com.ic2port.fabric.v26.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v26.machine.PumpBlock1201;
import com.ic2port.fabric.v26.machine.PumpBlockEntity1201;
import com.ic2port.fabric.v26.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v26.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v26.machine.TurningTableBlock1201;
import com.ic2port.fabric.v26.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v26.reactor.CondensatorInjectorBlock1201;
import com.ic2port.fabric.v26.reactor.CondensatorInjectorBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorBlock1201;
import com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorChamberBlock1201;
import com.ic2port.fabric.v26.reactor.ReactorChamberBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorPortBlock1201;
import com.ic2port.fabric.v26.reactor.ReactorPortBlockEntity1201;
import com.ic2port.fabric.v26.screen.CondensatorInjectorScreenHandler1201;
import com.ic2port.fabric.v26.screen.ContainmentBoxScreenHandler1201;
import com.ic2port.fabric.v26.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v26.screen.CropnalyzerScreenHandler1201;
import com.ic2port.fabric.v26.screen.IndustrialWorkbenchScreenHandler1201;
import com.ic2port.fabric.v26.screen.LatheScreenHandler1201;
import com.ic2port.fabric.v26.screen.LogisticsScreenHandler1201;
import com.ic2port.fabric.v26.screen.MatterScreenHandler1201;
import com.ic2port.fabric.v26.screen.MinerScreenHandler1201;
import com.ic2port.fabric.v26.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v26.screen.NukeScreenHandler1201;
import com.ic2port.fabric.v26.screen.PatternStorageScreenHandler1201;
import com.ic2port.fabric.v26.screen.PumpScreenHandler1201;
import com.ic2port.fabric.v26.screen.ReactorScreenHandler1201;
import com.ic2port.fabric.v26.screen.StorageBoxScreenHandler1201;
import com.ic2port.fabric.v26.screen.TransformerScreenHandler1201;
import com.ic2port.fabric.v26.special.CableAppearance1201;
import com.ic2port.fabric.v26.special.CfWallBlock1201;
import com.ic2port.fabric.v26.special.CfWallBlockEntity1201;
import com.ic2port.fabric.v26.special.DynamiteItem1201;
import com.ic2port.fabric.v26.special.ExplosiveBlock1201;
import com.ic2port.fabric.v26.special.ExplosiveEntity1201;
import com.ic2port.fabric.v26.special.MagnetizerBlock1201;
import com.ic2port.fabric.v26.special.NukeBlock1201;
import com.ic2port.fabric.v26.special.NukeBlockEntity1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlock1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v26.special.SpecialScreenHandler1201;
import com.ic2port.fabric.v26.special.StorageBoxBlock1201;
import com.ic2port.fabric.v26.special.StorageBoxBlockEntity1201;
import com.ic2port.fabric.v26.special.TeslaCoilBlock1201;
import com.ic2port.fabric.v26.world.RubberLogBlock1201;
import com.ic2port.fabric.v26.world.RubberSaplingGenerator1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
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
    public static final MenuType<SpecialScreenHandler1201> SPECIAL_SCREEN;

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

    public static final MenuType<OreProcessorScreenHandler1201> ORE_PROCESSOR_SCREEN;
    public static final MenuType<MultiOutputScreenHandler1201> MULTI_OUTPUT_SCREEN;
    public static final MenuType<MatterScreenHandler1201> MATTER_SCREEN;
    public static final MenuType<StorageScreenHandler1201> STORAGE_SCREEN;
    public static final MenuType<GeneratorScreenHandler1201> GENERATOR_SCREEN;
    public static final MenuType<ReactorScreenHandler1201> REACTOR_SCREEN;
    public static final MenuType<MinerScreenHandler1201> MINER_SCREEN;
    public static final MenuType<PumpScreenHandler1201> PUMP_SCREEN;
    public static final MenuType<CropMachineScreenHandler1201> CROP_MACHINE_SCREEN;
    public static final MenuType<PatternStorageScreenHandler1201> PATTERN_STORAGE_SCREEN;
    public static final MenuType<LogisticsScreenHandler1201> LOGISTICS_SCREEN;
    public static final MenuType<IndustrialWorkbenchScreenHandler1201> INDUSTRIAL_WORKBENCH_SCREEN;
    public static final MenuType<CropnalyzerScreenHandler1201> CROPNALYZER_SCREEN;
    public static final MenuType<LatheScreenHandler1201> LATHE_SCREEN;
    public static final MenuType<ContainmentBoxScreenHandler1201> CONTAINMENT_BOX_SCREEN;
    public static final MenuType<NukeScreenHandler1201> NUKE_SCREEN;
    public static final MenuType<StorageBoxScreenHandler1201> STORAGE_BOX_SCREEN;
    public static final MenuType<CondensatorInjectorScreenHandler1201> RCI_SCREEN;
    public static final MenuType<TransformerScreenHandler1201> TRANSFORMER_SCREEN;
    public static final CreativeModeTab ITEM_GROUP;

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
                        metalSettings("nuclear_reactor", 5.0f)));
        CROP = (CropBlock1201) registerBlock("crop",
                new CropBlock1201(com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, "crop",
                        BlockBehaviour.Properties.of().noCollision().noOcclusion().instabreak())));

        registerCatalogBlocks();
        registerCatalogMachines();
        registerCatalogGenerators();
        registerCatalogStorage();
        registerCatalogTransformers();
        registerCatalogCables();
        IRON_FURNACE_ENTITY = registerEntityType("iron_furnace", IronFurnaceBlockEntity1201::new,
                Collections.singletonList(BuiltInRegistries.BLOCK.getValue(id("iron_furnace"))));
        Block safe = registerBlock("personal_safe", new SpecialMachineBlock1201(
                com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, "personal_safe",
                        BlockBehaviour.Properties.of().strength(-1.0f, 3_600_000.0f)
                                //? if <26.4 {
                                .sound(SoundType.METAL).noOcclusion()), true));
                                //? } else {
                                /*.sound(BlockSoundSets.METAL).noOcclusion()), true));*///? }
        SPECIAL_BLOCKS.add(safe);
        SPECIAL_ENTITY = registerEntityType("special_machine", SpecialMachineBlockEntity1201::new, SPECIAL_BLOCKS);
        CABLE_APPEARANCE_ENTITY = registerEntityType("cable_appearance", CableAppearance1201::new, new ArrayList<>(CABLE_SPECS.keySet()));
        EXPLOSIVE_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("primed_explosive"),
                EntityType.Builder.<ExplosiveEntity1201>of(ExplosiveEntity1201::new, MobCategory.MISC)
                        .sized(0.98f, 0.98f)
                        .clientTrackingRange(10)
                        .updateInterval(10)
                        .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id("primed_explosive"))));
        IC2_BOAT_ENTITY = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("ic2_boat"),
                EntityType.Builder.<Ic2BoatEntity1201>of(Ic2BoatEntity1201::new, MobCategory.MISC)
                        .sized(1.375f, 0.5625f)
                        .clientTrackingRange(10)
                        .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, id("ic2_boat"))));
        SPECIAL_SCREEN = Registry.register(BuiltInRegistries.MENU, id("special_machine"),
                new ExtendedMenuType<>(SpecialScreenHandler1201::new, net.minecraft.network.codec.ByteBufCodecs.VAR_INT));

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
        MASS_FABRICATOR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "mass_fabricator"),
                FabricBlockEntityTypeBuilder.create(
                        MassFabricatorBlockEntity1201::new,
                        BuiltInRegistries.BLOCK.getValue(id("mass_fabricator")))
                        .build());
        SCANNER_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "scanner"),
                FabricBlockEntityTypeBuilder.create(
                        ScannerBlockEntity1201::new,
                        BuiltInRegistries.BLOCK.getValue(id("scanner")))
                        .build());
        REPLICATOR_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "replicator"),
                FabricBlockEntityTypeBuilder.create(
                        ReplicatorBlockEntity1201::new,
                        BuiltInRegistries.BLOCK.getValue(id("replicator")))
                        .build());
        PATTERN_STORAGE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "pattern_storage"),
                FabricBlockEntityTypeBuilder.create(
                        PatternStorageBlockEntity1201::new,
                        BuiltInRegistries.BLOCK.getValue(id("pattern_storage")))
                        .build());

        ORE_PROCESSOR_SCREEN = Registry.register(BuiltInRegistries.MENU, id("machine"),
                new ExtendedMenuType<>(OreProcessorScreenHandler1201::new, net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));
        MULTI_OUTPUT_SCREEN = Registry.register(BuiltInRegistries.MENU, id("multi_output_machine"),
                new ExtendedMenuType<>(MultiOutputScreenHandler1201::new, net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));
        MATTER_SCREEN = Registry.register(BuiltInRegistries.MENU, id("matter_machine"),
                new ExtendedMenuType<>(MatterScreenHandler1201::new, net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
        STORAGE_SCREEN = Registry.register(BuiltInRegistries.MENU, id("storage"),
                new MenuType<>(StorageScreenHandler1201::new, FeatureFlags.VANILLA_SET));
        GENERATOR_SCREEN = Registry.register(BuiltInRegistries.MENU, id("generator"),
                new ExtendedMenuType<>(GeneratorScreenHandler1201::new, net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));
        REACTOR_SCREEN = Registry.register(BuiltInRegistries.MENU, id("nuclear_reactor"),
                new MenuType<>(ReactorScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        MINER_SCREEN = Registry.register(BuiltInRegistries.MENU, id("miner"),
                new ExtendedMenuType<>(MinerScreenHandler1201::new, net.minecraft.network.codec.ByteBufCodecs.BOOL));
        PUMP_SCREEN = Registry.register(BuiltInRegistries.MENU, id("pump"),
                new MenuType<>(PumpScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        CROP_MACHINE_SCREEN = Registry.register(BuiltInRegistries.MENU, id("crop_machine"),
                new ExtendedMenuType<>(CropMachineScreenHandler1201::new, net.minecraft.network.codec.ByteBufCodecs.BOOL));
        PATTERN_STORAGE_SCREEN = Registry.register(BuiltInRegistries.MENU, id("pattern_storage"),
                new MenuType<>(PatternStorageScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        LOGISTICS_SCREEN = Registry.register(BuiltInRegistries.MENU, id("logistics"),
                new ExtendedMenuType<>(LogisticsScreenHandler1201::new, net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8));
        INDUSTRIAL_WORKBENCH_SCREEN = Registry.register(BuiltInRegistries.MENU, id("industrial_workbench"),
                new MenuType<>(IndustrialWorkbenchScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        CROPNALYZER_SCREEN = Registry.register(BuiltInRegistries.MENU, id("cropnalyzer"),
                new MenuType<>(CropnalyzerScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        LATHE_SCREEN = Registry.register(BuiltInRegistries.MENU, id("lathe"),
                new MenuType<>(LatheScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        CONTAINMENT_BOX_SCREEN = Registry.register(BuiltInRegistries.MENU, id("containment_box"),
                new MenuType<>(ContainmentBoxScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        NUKE_SCREEN = Registry.register(BuiltInRegistries.MENU, id("nuke"),
                new MenuType<>(NukeScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        STORAGE_BOX_SCREEN = Registry.register(BuiltInRegistries.MENU, id("storage_box"),
                new MenuType<>(StorageBoxScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        RCI_SCREEN = Registry.register(BuiltInRegistries.MENU, id("condensator_injector"),
                new MenuType<>(CondensatorInjectorScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));
        TRANSFORMER_SCREEN = Registry.register(BuiltInRegistries.MENU, id("transformer"),
                new MenuType<>(TransformerScreenHandler1201::new,
                        FeatureFlags.VANILLA_SET));

        ITEM_GROUP = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("main"),
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.ic2port.main"))
                        .icon(() -> new ItemStack(GENERATOR))
                        .displayItems((context, entries) -> {
                            for (Block block : ALL_BLOCKS) {
                                String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
                                if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
                                entries.accept(block);
                            }
                            ModItems1201.addToGroup(entries);
                        })
                        .build());
    }

    private ModBlocks1201() { }

    private static BlockBehaviour.Properties metalSettings(float hardness) {
        //? if <26.4 {
        return BlockBehaviour.Properties.of().strength(hardness).sound(SoundType.METAL).requiresCorrectToolForDrops();
        //? } else {
        /*return BlockBehaviour.Properties.of().strength(hardness).sound(BlockSoundSets.METAL).requiresCorrectToolForDrops();*///? }
    }
    private static BlockBehaviour.Properties metalSettings(String path, float hardness) {
        return com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, path, metalSettings(hardness));
    }

    private static Block registerMachine(String machineId) {
        MachineSpec spec = MachineCatalog.find(machineId);
        if (spec == null) throw new IllegalStateException("missing machine spec: " + machineId);
        Block block = new ProcessingMachineBlock1201(machineId, metalSettings(machineId, 3.5f));
        registerBlock(machineId, block);
        MACHINE_IDS.put(block, machineId);
        return block;
    }

    private static Block registerMultiOutputMachine(String machineId) {
        MachineSpec spec = MachineCatalog.find(machineId);
        if (spec == null) throw new IllegalStateException("missing machine spec: " + machineId);
        Block block = new MultiOutputMachineBlock1201(machineId, metalSettings(machineId, 3.5f));
        registerBlock(machineId, block);
        MULTI_OUTPUT_MACHINE_IDS.put(block, machineId);
        return block;
    }

    private static Block registerGenerator(String generatorId) {
        Block block = new GeneratorBlock1201(generatorId, metalSettings(generatorId, 3.5f));
        registerBlock(generatorId, block);
        GENERATOR_IDS.put(block, generatorId);
        return block;
    }

    private static Block registerStorage(String storageId) {
        BlockBehaviour.Properties settings = metalSettings(storageId, 3.5f);
        if (storageId.startsWith("chargepad_")) settings = settings.noOcclusion();
        Block block = new StorageBlock1201(storageId, settings);
        registerBlock(storageId, block);
        STORAGE_IDS.put(block, storageId);
        return block;
    }

    private static Block registerTransformer(String transformerId) {
        Block block = new TransformerBlock1201(transformerId, metalSettings(transformerId, 3.5f));
        registerBlock(transformerId, block);
        TRANSFORMER_IDS.put(block, transformerId);
        return block;
    }

    private static Block registerCable(String cableId, CableSpec spec) {
        //? if <26.4 {
        Block block = new CableBlock1201(spec, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, cableId, BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.METAL).noOcclusion()));
        //? } else {
        /*Block block = new CableBlock1201(spec, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, cableId, BlockBehaviour.Properties.of().strength(2.0f).sound(BlockSoundSets.METAL).noOcclusion()));*///? }
        registerBlock(cableId, block);
        CABLE_SPECS.put(block, spec);
        return block;
    }

    private static Block registerBlock(String path, Block block) {
        Registry.register(BuiltInRegistries.BLOCK, id(path), block);
        Item.Properties itemSettings = com.ic2port.fabric.v26.util.Reg121.blockItem(Ic2PortFabric1201.MOD_ID, path,
                new Item.Properties().stacksTo(ItemCatalog.find(path) == null ? 64
                        : ItemCatalog.find(path).maxStack()));
        Item blockItem;
        if (path.equals("dynamite") || path.equals("fluid_dynamite")) {
            blockItem = new DynamiteItem1201.Placeable(block, itemSettings);
        } else if (path.equals("personal_safe") || path.equals("personal_chest")) {
            blockItem = new BlockItem(block, itemSettings) {
                @Override public boolean canFitInsideContainerItems() { return false; }
            };
        } else {
            blockItem = new BlockItem(block, itemSettings);
        }
        Registry.register(BuiltInRegistries.ITEM, id(path), blockItem);
        ALL_BLOCKS.add(block);
        return block;
    }

    private static <T extends BlockEntity> BlockEntityType<T> registerEntityType(
            String path, FabricBlockEntityTypeBuilder.Factory<T> factory, List<Block> blocks) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(path),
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

    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, path); }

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

        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), PROCESSING_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), MULTI_OUTPUT_PROCESSING_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), GENERATOR_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), STORAGE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), MINER_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), PUMP_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), CROP_MACHINE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), IRON_FURNACE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), MASS_FABRICATOR_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), REPLICATOR_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), SCANNER_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), PATTERN_STORAGE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), LATHE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), RCI_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), STORAGE_BOX_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), NUKE_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> side == null ? Storage.empty() : ContainerStorage.of(entity, side), REACTOR_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> {
            if (side == null) return Storage.empty();
            ReactorBlockEntity1201 rx = ReactorChamberBlock1201.findAdjacentReactor(entity.getLevel(), entity.getBlockPos());
            return rx != null ? ContainerStorage.of(rx, side) : Storage.empty();
        }, REACTOR_CHAMBER_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> {
            if (side == null || !(entity.getBlockState().getBlock() instanceof ReactorPortBlock1201 port)
                    || !"reactor_access_hatch".equals(port.portId())) {
                return Storage.empty();
            }
            ReactorBlockEntity1201 rx = ReactorPortBlock1201.findCoreReactor(entity.getLevel(), entity.getBlockPos());
            return rx != null ? ContainerStorage.of(rx, side) : Storage.empty();
        }, REACTOR_PORT_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity(
                (entity, side) -> (side == null || "energy_o_mat".equals(entity.machineId()))
                        ? Storage.empty() : ContainerStorage.of(entity, side),
                LOGISTICS_ENTITY);
        ItemStorage.SIDED.registerForBlockEntity(
                (entity, side) -> (side == null || entity.isSafe() || entity.isWirelessTrade() || "teleporter".equals(entity.kind()))
                        ? Storage.empty() : ContainerStorage.of(entity, side),
                SPECIAL_ENTITY);
        Block cokeHatch = BuiltInRegistries.BLOCK.getValue(id("coke_kiln_hatch"));
        if (cokeHatch != Blocks.AIR) {
            ItemStorage.SIDED.registerForBlocks((world, pos, state, be, side) -> {
                if (side == null) return Storage.empty();
                ProcessingMachineBlockEntity1201 ctrl = CokeKilnHatchBlock1201.findController(world, pos);
                return ctrl != null ? ContainerStorage.of(ctrl, side) : Storage.empty();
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
                block = new IronFurnaceBlock1201(com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE)));
            } else if (def.id().equals("reinforced_glass")) {
                //? if <26.3 {
                block = new TransparentBlock(com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)).strength(3.0f, 1200.0f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
                //? } else {
                /*block = new TransparentBlock(com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)).strength(3.0f, 1200.0f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));*///? }
            } else if (def.id().equals("reinforced_glass_pane")) {
                //? if <26.3 {
                block = new IronBarsBlock(com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE)).strength(3.0f, 1200.0f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
                //? } else {
                /*block = new IronBarsBlock(com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE)).strength(3.0f, 1200.0f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));*///? }
            } else if (def.id().equals("reinforced_door")) {
                //? if <26.3 {
                block = new DoorBlock(BlockSetType.IRON, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_DOOR)).strength(50.0f, 1200.0f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
                //? } else {
                /*block = new DoorBlock(BlockSetType.IRON, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_DOOR)).strength(50.0f, 1200.0f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));*///? }
            } else if (def.id().equals("luminator")) {
                //? if <26.4 {
                block = LuminatorBlock1201.create(false, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(.5f).sound(SoundType.GLASS));
                //? } else {
                /*block = LuminatorBlock1201.create(false, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(.5f).sound(BlockSoundSets.GLASS));*///? }
                LUMINATOR_BLOCKS.add(block);
            } else if (def.id().equals("luminator_flat")) {
                //? if <26.4 {
                block = LuminatorBlock1201.create(true, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(.5f).sound(SoundType.GLASS).noOcclusion());
                //? } else {
                /*block = LuminatorBlock1201.create(true, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(.5f).sound(BlockSoundSets.GLASS).noOcclusion());*///? }
                LUMINATOR_BLOCKS.add(block);
            } else if (def.id().equals("mining_pipe")) {
                block = new MiningPipeBlock1201(metalSettings(def.id(), def.hardness()).noOcclusion());
            } else if (def.id().equals("coke_kiln_hatch")) {
                //? if <26.3 {
                block = new CokeKilnHatchBlock1201(metalSettings(def.id(), def.hardness()).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
                //? } else {
                /*block = new CokeKilnHatchBlock1201(metalSettings(def.id(), def.hardness()).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));*///? }
            } else if (def.id().equals("teleporter") || def.id().equals("terraformer") || def.id().equals("personal_chest")
                    || def.id().equals("wireless_trade_o_mat") || def.id().equals("trading_terminal")) {
                boolean isSafe = def.id().equals("personal_chest");
                BlockBehaviour.Properties settings = isSafe
                        //? if <26.4 {
                        ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(-1.0f, 3_600_000.0f).sound(SoundType.METAL).noOcclusion()
                        //? } else {
                        /* ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(-1.0f, 3_600_000.0f).sound(BlockSoundSets.METAL).noOcclusion()*///? }
                        : (def.id().equals("wireless_trade_o_mat") || def.id().equals("trading_terminal"))
                        //? if <26.4 {
                        ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(-1.0f, 3_600_000.0f).sound(SoundType.METAL)
                        //? } else {
                        /* ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(-1.0f, 3_600_000.0f).sound(BlockSoundSets.METAL)*///? }
                        : metalSettings(def.id(), def.hardness());
                block = new SpecialMachineBlock1201(settings, isSafe);
                SPECIAL_BLOCKS.add(block);
            } else if (def.id().endsWith("_storage_box")) {
                var boxSettings = def.id().startsWith("wooden_")
                        //? if <26.4 {
                        ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(SoundType.WOOD)
                        //? } else {
                        /* ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(BlockSoundSets.WOOD)*///? }
                        : metalSettings(def.id(), def.hardness()).requiresCorrectToolForDrops();
                block = new StorageBoxBlock1201(boxSettings);
                STORAGE_BOX_BLOCKS.add(block);
            } else if (def.id().equals("rci_rsh") || def.id().equals("rci_lzh")) {
                block = new CondensatorInjectorBlock1201(metalSettings(def.id(), def.hardness()));
                RCI_BLOCKS.add(block);
            } else if (def.id().equals("sheet_rubber") || def.id().equals("sheet_resin") || def.id().equals("sheet_wool")) {
                block = new Ic2SheetBlock1201(def.id(),
                        //? if <26.4 {
                        com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(SoundType.WOOL).noOcclusion());
                        //? } else {
                        /*com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(BlockSoundSets.WOOL).noOcclusion());*///? }
            } else if (def.id().equals("iron_fence") || def.id().equals("bronze_fence")
                    || def.id().equals("iron_post") || def.id().equals("wooden_post")) {
                var postSettings = def.id().equals("wooden_post")
                        //? if <26.4 {
                        ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(SoundType.WOOD).noOcclusion()
                        //? } else {
                        /* ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(BlockSoundSets.WOOD).noOcclusion()*///? }
                        : metalSettings(def.id(), def.hardness()).requiresCorrectToolForDrops().noOcclusion();
                block = new Ic2ThinPostBlock1201(postSettings);
            } else if (def.id().equals("fluid_pipe")) {
                block = new FluidPipeBlock1201(metalSettings(def.id(), def.hardness()).noOcclusion());
                FLUID_PIPE_BLOCKS.add(block);
            } else if (def.id().equals("reinforced_stone")) {
                //? if <26.3 {
                block = new Block(com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(50.0f, 1200.0f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
                //? } else {
                /*block = new Block(com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(50.0f, 1200.0f).requiresCorrectToolForDrops().pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE));*///? }
            } else if (def.id().equals("reinforced_construction_foam")) {
                block = new ConstructionFoamBlock1201(
                        //? if <26.4 {
                        com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(0.01f, 0.5f).sound(SoundType.WOOL).noOcclusion().noCollision().forceSolidOn());
                        //? } else {
                        /*com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(0.01f, 0.5f).sound(BlockSoundSets.WOOL).noOcclusion().noCollision().forceSolidOn());*///? }
            } else if (def.id().equals("nuke")) {
                block = new NukeBlock1201(metalSettings(def.id(), def.hardness()));
                NUKE_BLOCKS.add(block);
            } else if (ExplosiveBlock1201.supports(def.id())) {
                boolean isDynamite = def.id().contains("dynamite");
                float power = isDynamite ? 2.0f : 5.5f;
                int fuseTicks = isDynamite ? 80 : 60;
                BlockBehaviour.Properties settings = com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness());
                if (isDynamite) settings = settings.noOcclusion().noCollision();
                block = new ExplosiveBlock1201(settings, power, fuseTicks);
            } else if (def.id().equals("lathe")) {
                block = new TurningTableBlock1201(metalSettings(def.id(), def.hardness()));
                LATHE_BLOCKS.add(block);
            } else if (def.id().equals("rubber_log") || def.id().equals("rubber_log_dry") || def.id().equals("rubber_log_wet")) {
                block = new RubberLogBlock1201(
                        com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG)).randomTicks());
            } else if (def.id().equals("rubber_leaves")) {
                block = new net.minecraft.world.level.block.TintedParticleLeavesBlock(0.01f, com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)));
            } else if (def.id().equals("rubber_sapling")) {
                block = new SaplingBlock(RubberSaplingGenerator1201.INSTANCE,
                        com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)));
            } else if (def.id().equals("bronze_tank") || def.id().equals("iron_tank")
                    || def.id().equals("steel_tank") || def.id().equals("iridium_tank") || def.id().equals("steam_tank")) {
                long buckets = def.id().startsWith("bronze") ? 32 : def.id().startsWith("iron") ? 64
                        : def.id().startsWith("steel") ? 128 : def.id().startsWith("iridium") ? 1024 : 128;
                block = new TankBlock1201(
                        metalSettings(def.id(), def.hardness()).requiresCorrectToolForDrops().noOcclusion().isSuffocating((s, w, p) -> false), buckets);
                TANK_BLOCKS.add(block);
            } else if (def.id().equals("reactor_chamber")) {
                block = new ReactorChamberBlock1201(metalSettings(def.id(), def.hardness()).requiresCorrectToolForDrops());
                REACTOR_CHAMBER_BLOCKS.add(block);
            } else if (def.id().equals("reactor_fluid_port")
                    || def.id().equals("reactor_redstone_port")
                    || def.id().equals("reactor_access_hatch")) {
                block = new ReactorPortBlock1201(
                        def.id(), metalSettings(def.id(), def.hardness()).requiresCorrectToolForDrops());
                REACTOR_PORT_BLOCKS.add(block);
            } else if (def.id().equals("scaffold_wood") || def.id().equals("scaffold_iron")
                    || def.id().equals("scaffold_reinforced_wood") || def.id().equals("scaffold_reinforced_iron")) {
                var scafSettings = def.id().contains("iron")
                        ? metalSettings(def.id(), def.hardness()).requiresCorrectToolForDrops().noOcclusion()
                        //? if <26.4 {
                        : com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(SoundType.WOOD).noOcclusion();
                        //? } else {
                        /*: com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(BlockSoundSets.WOOD).noOcclusion();*///? }
                block = new ScaffoldBlock1201(scafSettings);
            } else if (def.id().equals("tesla_coil")) {
                block = new TeslaCoilBlock1201(metalSettings(def.id(), def.hardness()));
                TESLA_BLOCKS.add(block);
            } else if (def.id().equals("magnetizer")) {
                block = new MagnetizerBlock1201(metalSettings(def.id(), def.hardness()));
                MAGNETIZER_BLOCKS.add(block);
            } else if (def.id().equals("construction_foam")) {
                block = new ConstructionFoamBlock1201(
                        //? if <26.4 {
                        com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(0.2f).sound(SoundType.WOOL).noOcclusion().noCollision().forceSolidOn());
                        //? } else {
                        /*com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(0.2f).sound(BlockSoundSets.WOOL).noOcclusion().noCollision().forceSolidOn());*///? }
            } else if (def.id().equals("construction_foam_wall") || def.id().startsWith("construction_foam_wall_")) {
                block = new CfWallBlock1201(
                        //? if <26.4 {
                        com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(3.0f, 10.0f).sound(SoundType.STONE).requiresCorrectToolForDrops());
                        //? } else {
                        /*com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(3.0f, 10.0f).sound(BlockSoundSets.STONE).requiresCorrectToolForDrops());*///? }
                CF_WALL_BLOCKS.add(block);
            } else if (def.id().equals("barrel")) {
                block = new BarrelBlock1201(
                        //? if <26.4 {
                        com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(SoundType.WOOD));
                        //? } else {
                        /*com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness()).sound(BlockSoundSets.WOOD));*///? }
                BARREL_BLOCKS.add(block);
            } else {
                var settings = com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, def.id(), BlockBehaviour.Properties.of()).strength(def.hardness());
                if (def.kind() == BlockCatalog.Kind.ORE || def.kind() == BlockCatalog.Kind.METAL_BLOCK) {
                    settings.requiresCorrectToolForDrops();
                }
                if (def.kind() == BlockCatalog.Kind.ORE && def.id().startsWith("deepslate_")) {
                    //? if <26.4 {
                    settings.sound(SoundType.DEEPSLATE);
                    //? } else {
                    /*settings.sound(BlockSoundSets.DEEPSLATE);*///? }
                } else if (def.id().startsWith("raw_") && def.id().endsWith("_block")) {
                    //? if <26.4 {
                    settings.sound(SoundType.STONE);
                    //? } else {
                    /*settings.sound(BlockSoundSets.STONE);*///? }
                } else if (def.kind() == BlockCatalog.Kind.METAL_BLOCK || def.id().equals("machine")
                        || def.id().equals("advanced_machine") || def.id().equals("reactor_vessel")) {
                    //? if <26.4 {
                    settings.sound(SoundType.METAL);
                    //? } else {
                    /*settings.sound(BlockSoundSets.METAL);*///? }
                }
                if (def.id().equals("reactor_vessel")) {
                    //? if <26.3 {
                    settings.strength(40.0f, 150.0f).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
                    //? } else {
                    /*settings.strength(40.0f, 150.0f).pushReaction(net.minecraft.world.level.material.PushReaction.IMMOVEABLE);*///? }
                }
                if (def.id().equals("machine") || def.id().equals("advanced_machine")
                        || def.id().equals("reactor_vessel") || def.id().equals("refractory_bricks")
                        || def.id().equals("coke_kiln_grate") || def.id().equals("basalt")) {
                    settings.requiresCorrectToolForDrops();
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
                SPECIAL_BLOCKS.add(registerBlock(id, new SpecialMachineBlock1201(
                        //? if <26.4 {
                        com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, id, BlockBehaviour.Properties.of()).strength(-1.0f, 3_600_000.0f).sound(SoundType.METAL))));
                        //? } else {
                        /*com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, id, BlockBehaviour.Properties.of()).strength(-1.0f, 3_600_000.0f).sound(BlockSoundSets.METAL))));*///? }
                continue;
            }
            if (id.equals("mass_fabricator") || id.equals("scanner") || id.equals("replicator")) {
                Block block = registerBlock(id, new MatterMachineBlock1201(
                        id, metalSettings(id, 3.5f)));
                MATTER_MACHINE_IDS.put(block, id);
                continue;
            }
            if (id.equals("pattern_storage")) {
                registerBlock(id, new PatternStorageBlock1201(
                        metalSettings(id, 3.5f)));
                continue;
            }
            if (id.equals("miner") || id.equals("advanced_miner")) {
                Block block = registerBlock(id, new MinerBlock1201(
                        id, metalSettings(id, 3.5f)));
                MINER_IDS.put(block, id);
                continue;
            }
            if (id.equals("pump")) {
                PUMP_BLOCKS.add(registerBlock(id, new PumpBlock1201(
                        metalSettings(id, 3.5f))));
                continue;
            }
            if (id.equals("sorting_machine") || id.equals("item_buffer") || id.equals("batch_crafter")
                    || id.equals("industrial_workbench") || id.equals("fluid_distributor")
                    || id.equals("fluid_regulator") || id.equals("weighted_item_distributor")
                    || id.equals("weighted_fluid_distributor") || id.equals("energy_o_mat")
                    || id.equals("chunk_loader")) {
                BlockBehaviour.Properties logSettings = id.equals("energy_o_mat")
                        ? com.ic2port.fabric.v26.util.Reg121.block(Ic2PortFabric1201.MOD_ID, id, BlockBehaviour.Properties.of()).strength(-1.0f, 3_600_000.0f)
                                //? if <26.4 {
                                .sound(SoundType.METAL)
                                //? } else {
                                /*.sound(BlockSoundSets.METAL)*///? }
                        : metalSettings(id, 3.5f);
                Block block = registerBlock(id, new LogisticsBlock1201(
                        id, logSettings));
                LOGISTICS_IDS.put(block, id);
                continue;
            }
            if (id.equals("crop_harvester") || id.equals("cropmatron")) {
                CROP_MACHINE_BLOCKS.add(registerBlock(id, new CropMachineBlock1201(
                        id, metalSettings(id, 3.5f))));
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
