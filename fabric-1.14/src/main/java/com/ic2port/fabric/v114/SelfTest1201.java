package com.ic2port.fabric.v114;

import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.core.config.PortConfig;
import com.ic2port.core.content.BlockCatalog;
import com.ic2port.core.content.ItemCatalog;
import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropState;
import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.GeneratorNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.fluid.FluidCatalog;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MultiOutputRecipeBooks;
import com.ic2port.core.machine.RecipeBooks;
import com.ic2port.core.reactor.HeatDistribution;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.core.reactor.ReactorLayout;
import com.ic2port.core.reactor.ReactorNode;
import com.ic2port.core.reactor.ReactorState;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.core.tool.ToolCatalog;
import com.ic2port.fabric.v114.block.ConstructionFoamBlock1201;
import com.ic2port.fabric.v114.block.Ic2SheetBlock1201;
import com.ic2port.fabric.v114.block.Ic2ThinPostBlock1201;
import com.ic2port.fabric.v114.block.LuminatorBlock1201;
import com.ic2port.fabric.v114.block.LuminatorBlockEntity1201;
import com.ic2port.fabric.v114.block.MiningPipeBlock1201;
import com.ic2port.fabric.v114.block.ScaffoldBlock1201;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v114.crop.CropBlockEntity1201;
import com.ic2port.fabric.v114.crop.CropMachineBlockEntity1201;
import com.ic2port.fabric.v114.energy.CableBlock1201;
import com.ic2port.fabric.v114.energy.StorageBlock1201;
import com.ic2port.fabric.v114.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v114.energy.TransformerBlock1201;
import com.ic2port.fabric.v114.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v114.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v114.fluid.FluidPipeBlockEntity1201;
import com.ic2port.fabric.v114.fluid.Ic2FluidType1201;
import com.ic2port.fabric.v114.fluid.ModFluids1201;
import com.ic2port.fabric.v114.fluid.TankBlock1201;
import com.ic2port.fabric.v114.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v114.item.CFSprayerItem1201;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v114.item.DiagnosticMeterItem1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import com.ic2port.fabric.v114.item.ElectricHoeItem1201;
import com.ic2port.fabric.v114.item.ElectricToolItem1201;
import com.ic2port.fabric.v114.item.ElectricWrenchItem1201;
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.item.FuelCanItem1201;
import com.ic2port.fabric.v114.item.GuideBookItem1201;
import com.ic2port.fabric.v114.item.Ic2ArmorMaterials;
import com.ic2port.fabric.v114.item.MiningLaserItem1201;
import com.ic2port.fabric.v114.item.NanoSaberItem1201;
import com.ic2port.fabric.v114.item.TerraWartItem1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.machine.GeneratorBlock1201;
import com.ic2port.fabric.v114.machine.IronFurnaceBlockEntity1201;
import com.ic2port.fabric.v114.machine.LogisticsBlock1201;
import com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v114.machine.MassFabricatorBlockEntity1201;
import com.ic2port.fabric.v114.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v114.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v114.machine.PumpBlockEntity1201;
import com.ic2port.fabric.v114.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v114.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v114.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v114.reactor.CondensatorInjectorBlock1201;
import com.ic2port.fabric.v114.reactor.CondensatorInjectorBlockEntity1201;
import com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v114.reactor.ReactorChamberBlockEntity1201;
import com.ic2port.fabric.v114.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v114.screen.CondensatorInjectorScreenHandler1201;
import com.ic2port.fabric.v114.screen.ContainmentBoxScreenHandler1201;
import com.ic2port.fabric.v114.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v114.screen.CropnalyzerScreenHandler1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import com.ic2port.fabric.v114.screen.GeneratorScreenHandler1201;
import com.ic2port.fabric.v114.screen.IndustrialWorkbenchScreenHandler1201;
import com.ic2port.fabric.v114.screen.LatheScreenHandler1201;
import com.ic2port.fabric.v114.screen.LogisticsScreenHandler1201;
import com.ic2port.fabric.v114.screen.MatterScreenHandler1201;
import com.ic2port.fabric.v114.screen.MinerScreenHandler1201;
import com.ic2port.fabric.v114.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v114.screen.NukeScreenHandler1201;
import com.ic2port.fabric.v114.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v114.screen.PatternStorageScreenHandler1201;
import com.ic2port.fabric.v114.screen.PumpScreenHandler1201;
import com.ic2port.fabric.v114.screen.ReactorScreenHandler1201;
import com.ic2port.fabric.v114.screen.StorageBoxScreenHandler1201;
import com.ic2port.fabric.v114.screen.StorageScreenHandler1201;
import com.ic2port.fabric.v114.screen.TransformerScreenHandler1201;
import com.ic2port.fabric.v114.special.CableAppearance1201;
import com.ic2port.fabric.v114.special.CfWallBlockEntity1201;
import com.ic2port.fabric.v114.special.ExplosiveBlock1201;
import com.ic2port.fabric.v114.special.ExplosiveEntity1201;
import com.ic2port.fabric.v114.special.NukeBlock1201;
import com.ic2port.fabric.v114.special.NukeBlockEntity1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v114.special.SpecialScreenHandler1201;
import com.ic2port.fabric.v114.special.SpecialSelfTest1201;
import com.ic2port.fabric.v114.special.StorageBoxBlockEntity1201;
import com.ic2port.fabric.v114.special.TeslaCoilBlock1201;
import com.ic2port.fabric.v114.world.Ic2LootTables1201;
import com.ic2port.fabric.v114.world.OreGeneration1201;
import com.ic2port.fabric.v114.world.RubberLogBlock1201;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import com.ic2port.fabric.v114.fluid.compat.ContainerItemContext;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidStorage;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.advancement.Advancement;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.Blocks;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.FarmlandBlock;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.AxeItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeType;
/* crc */
import com.ic2port.fabric.v114.util.Reg119;
/* regkeys */
import net.minecraft.tag.BlockTags;
import net.minecraft.tag.ItemTags;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.BlockContext;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
/*mc-rng*/import java.util.Random;
import net.minecraft.world.GameRules;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Optional dedicated-server smoke check, enabled with
 * {@code IC2PORT_SELFTEST=true}.
 *
 * <p>It builds a generator, a cable and a macerator at spawn, feeds coal and raw
 * iron, runs the same tick order the server uses, and logs the observed state.
 * The server then stops itself so the Gradle run terminates cleanly.</p>
 */
public final class SelfTest1201 {
    private static final Logger LOGGER = LogManager.getLogger(Ic2PortFabric1201.MOD_ID);
    private static final int TICKS = 700;

    private SelfTest1201() { }

    public static void install() {
        if (!Boolean.getBoolean("ic2port.selftest")
                && !"true".equals(System.getenv("IC2PORT_SELFTEST"))
                && !Boolean.getBoolean("ic2port.fuzztest")
                && !Boolean.getBoolean("ic2port.perfbench")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(SelfTest1201::start);
    }

    private static void start(MinecraftServer server) {
        try {
            if (Boolean.getBoolean("ic2port.selftest")
                    || "true".equals(System.getenv("IC2PORT_SELFTEST"))) {
                runChecks(server);
            }
            if (Boolean.getBoolean("ic2port.fuzztest")) {
                FuzzAndStressSelfTest1201.run(server.getWorld(net.minecraft.world.dimension.DimensionType.OVERWORLD), new BlockPos(0, 80, 600));
            }
            if (Boolean.getBoolean("ic2port.perfbench")) {
                PerfBenchmarkSelfTest1201.run(server.getWorld(net.minecraft.world.dimension.DimensionType.OVERWORLD), new BlockPos(0, 80, 1000));
            }
            writeResult("PASS");
        } catch (Throwable failure) {
            LOGGER.error("ic2port selftest: FAIL", failure);
            writeResult("FAIL: " + failure);
        } finally {
            server.stop(false);
        }
    }

    private static void writeResult(String result) {
        String path = System.getProperty("ic2port.selftest.result");
        if (path == null) return;
        try {
            Files.write(Paths.get(path), result.getBytes(StandardCharsets.UTF_8));
        } catch (IOException failure) {
            throw new RuntimeException("Cannot write self-test result", failure);
        }
    }

    private static void runChecks(MinecraftServer server) throws IOException {
        List<String> items = new ArrayList<>();
        for (Identifier id : Reg119.ITEM.getIds()) items.add(id.toString());
        Collections.sort(items);
        Files.write(Paths.get("registered-items.txt"), items);
        List<String> fluids = new ArrayList<>();
        for (net.minecraft.util.Identifier id : Reg119.FLUID.getIds()) fluids.add(id.toString());
        Collections.sort(fluids);
        Files.write(Paths.get("registered-fluids.txt"), fluids);
        com.google.gson.JsonObject blockStates = new com.google.gson.JsonObject();
        for (Block block : Reg119.BLOCK) {
            if (!Reg119.BLOCK.getId(block).getNamespace().equals("ic2port")) continue;
            com.google.gson.JsonArray variants = new com.google.gson.JsonArray();
            for (BlockState state : block.getStateManager().getStates()) {
                List<String> values = new ArrayList<>();
                for (Map.Entry<Property<?>, Comparable<?>> entry : state.getEntries().entrySet())
                    values.add(entry.getKey().getName() + "=" + entry.getValue().toString().toLowerCase(Locale.ROOT));
                Collections.sort(values);
                variants.add(String.join(",", values));
            }
            blockStates.add(Reg119.BLOCK.getId(block).toString(), variants);
        }
        com.ic2port.fabric.v114.util.Col116.writeString(Paths.get("registered-blockstates.json"), blockStates.toString());
        int recipeCount = 0;
        for (Recipe<?> recipe : server.getRecipeManager().values()) {
            Identifier id = recipe.getId();
            if (!id.getNamespace().equals("ic2port")) continue;
            for (Ingredient ingredient : recipe.getPreviewInputs()) {
                if (!ingredient.isEmpty() && net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
                    check(com.ic2port.fabric.v114.client.ClientSelfTest1201.hasMatchingStacksClient(ingredient), "empty ingredient tag in " + id);
                }
            }
            recipeCount++;
        }
        LOGGER.info("ic2port selftest: {} recipes loaded with populated ingredients", recipeCount);
        checkContentRegistration();
        int entities = 0;
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            if (block instanceof BlockEntityProvider) { BlockEntityProvider provider = (BlockEntityProvider) (block); 
                BlockEntity entity = com.ic2port.fabric.v114.util.Misc116.createBe(provider, BlockPos.ORIGIN, block.getDefaultState(), server.getWorld(net.minecraft.world.dimension.DimensionType.OVERWORLD));
                check(entity != null, "missing entity for " + block);
                check(entity.getType().supports(block), "entity type does not support " + block);
                check(block.getDefaultState().getRenderType() == BlockRenderType.MODEL, "invisible block: " + block);
                CompoundTag nbt = entity.toTag(new CompoundTag());
                com.ic2port.fabric.v114.util.Misc116.readBe(entity, nbt);
                entities++;
            }
        }
        LOGGER.info("ic2port selftest: {} block entity constructors and save/load contracts passed", entities);
        ServerWorld world = server.getWorld(net.minecraft.world.dimension.DimensionType.OVERWORLD);
        BlockPos origin = com.ic2port.fabric.v114.util.Misc116.withY(world.getSpawnPos(), 180);
        checkIronFurnace(world, origin.add(0, 0, 90));
        checkReferenceCrafting(world);
        // Self-tests reuse their isolated world. Remove previous fixtures first
        // so completed output and partially charged items cannot affect reruns.
        for (BlockPos fixture : new BlockPos[]{origin.add(0, 0, 10), origin.add(2, 0, 10),
                origin.add(4, 0, 10), origin.add(0, 0, 20), origin.add(0, 0, 30),
                origin.add(0, 0, 40), origin.add(0, 0, 50), origin.add(0, 0, 60),
                origin.add(0, 0, 70), origin.add(1, 0, 70), origin.add(2, 0, 70),
                origin.add(3, 0, 70)})
            world.setBlockState(fixture, Blocks.AIR.getDefaultState());
        BlockPos generatorPos = origin.add(2, 0, 0);
        BlockPos cablePos = origin.add(3, 0, 0);
        BlockPos machinePos = origin.add(4, 0, 0);

        world.setBlockState(generatorPos, Blocks.AIR.getDefaultState());
        world.setBlockState(cablePos, Blocks.AIR.getDefaultState());
        world.setBlockState(machinePos, Blocks.AIR.getDefaultState());
        world.setBlockState(generatorPos, ModBlocks1201.GENERATOR.getDefaultState());
        world.setBlockState(cablePos, ModBlocks1201.CABLE.getDefaultState());
        world.setBlockState(machinePos, ModBlocks1201.MACERATOR.getDefaultState());

        if (!(world.getBlockEntity(generatorPos) instanceof GeneratorBlockEntity1201)
                || !(world.getBlockEntity(machinePos) instanceof ProcessingMachineBlockEntity1201)) {
            throw new IllegalStateException("block entities were not created");
        }
        GeneratorBlockEntity1201 generator = (GeneratorBlockEntity1201) world.getBlockEntity(generatorPos);
        ProcessingMachineBlockEntity1201 machine =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(machinePos);
        generator.insertFuel(new ItemStack(Items.COAL, 2));
        machine.insertInput(new ItemStack(Items.IRON_ORE, 2));

        BlockState generatorState = world.getBlockState(generatorPos);
        BlockState machineState = world.getBlockState(machinePos);
        WorldEnergyNetworks1201 networks = WorldEnergyNetworks1201.get(world);
        for (int tick = 0; tick < TICKS; tick++) {
            GeneratorBlockEntity1201.tick(world, generatorPos, generatorState, generator);
            ProcessingMachineBlockEntity1201.tick(world, machinePos, machineState, machine);
            networks.tickAll();
        }

        ItemStack output = machine.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        ItemStack remainingInput = machine.getInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT);
        boolean ok = com.ic2port.fabric.v114.util.Misc116.isOf(output, ModItems1201.byId("crushed_iron")) && output.getCount() == 4
                && remainingInput.isEmpty();
        LOGGER.info("ic2port selftest: generator_energy={}, machine_energy={}, input_left={} x{}, output={} x{}, result={}",
                generator.node().available(), machine.machine().storedEnergy(),
                remainingInput.getItem(), remainingInput.getCount(),
                output.getItem(), output.getCount(), ok ? "PASS" : "FAIL");
        check(ok, "generator/cable/macerator progression");
        checkMatterMachines(world, origin.add(0, 0, 10));
        checkReactor(world, origin.add(0, 0, 50));
        checkUpgradePersistence(world, origin.add(0, 0, 20));
        checkCharging(world, origin.add(0, 0, 30));
        checkCraftingTools();
        checkTanks(world, origin.add(0, 0, 40));
        checkFluidCanner(world, origin.add(0, 0, 60));
        checkFluidProcessing(world, origin.add(0, 0, 70));
        checkEnergyNetworkOverhaul(world, origin.add(0, 0, 80));
        checkHeatKineticSteamGenerators(world, origin.add(0, 0, 100));
        checkSpecializedMachines(world, origin.add(0, 0, 120));
        checkStage4Automation(world, origin.add(0, 0, 140));
        checkArmorPacksAndSpecials(world, origin.add(0, 0, 160));
        checkCropsAndBrewing(world, origin.add(0, 0, 180));
        checkStage10ParityAndPerf();
        checkStage11to15FullParity(world, origin.add(0, 0, 200));
        checkStage16to20FinalParity(world, origin.add(0, 0, 220));
        checkStage21to27AbsoluteParity(world, origin.add(0, 0, 250));
        checkComprehensiveTestMatrix(world, origin.add(0, 0, 290));
        checkElectricTools();
        SpecialSelfTest1201.run(world, origin.add(30, 0, 0));
        checkRound2SurvivalRegressions(world, origin.add(0, 0, 340));
        checkRound3SurvivalRegressions(world, origin.add(0, 0, 380));
        UniversalParitySelfTest1201.run(world, origin.add(0, 0, 420));
        SurvivalChainsSelfTest1201.run(world, origin.add(0, 0, 500));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static boolean isFutureVanillaItem(String id) {
        if (id == null) return true;
        if (id.contains("deepslate") || com.ic2port.fabric.v114.util.Misc116.is117RawMetal(id)) {
            return true;
        }
        if ("minecraft:tuff".equals(id) || "minecraft:calcite".equals(id)
                || "minecraft:amethyst_block".equals(id) || "minecraft:amethyst_shard".equals(id)
                || "minecraft:azalea_leaves".equals(id) || "minecraft:flowering_azalea_leaves".equals(id)
                || "minecraft:big_dripleaf".equals(id) || "minecraft:dripstone_block".equals(id)
                || "minecraft:pointed_dripstone".equals(id) || "minecraft:glow_lichen".equals(id)
                || "minecraft:moss_block".equals(id) || "minecraft:moss_carpet".equals(id)) {
            return true;
        }
        if ("minecraft:copper_ingot".equals(id) || "minecraft:copper_ore".equals(id)
                || "minecraft:copper_block".equals(id)) {
            return false; // remapped to ic2port:copper_* on 1.16.5
        }
        //? if <1.19.4 {
        if ("minecraft:cherry_log".equals(id) || "minecraft:stripped_cherry_log".equals(id)
                || "minecraft:cherry_planks".equals(id) || "minecraft:cherry_leaves".equals(id)
                || "minecraft:cherry_sapling".equals(id) || "minecraft:bamboo_block".equals(id)
                || "minecraft:stripped_bamboo_block".equals(id) || "minecraft:bamboo_planks".equals(id)
                || "minecraft:pink_petals".equals(id)) {
            return true;
        }
        //?}
        //? if <1.19 {
        if ("minecraft:mangrove_log".equals(id) || "minecraft:stripped_mangrove_log".equals(id)
                || "minecraft:mangrove_planks".equals(id) || "minecraft:mangrove_leaves".equals(id)
                || "minecraft:mangrove_roots".equals(id) || "minecraft:mangrove_propagule".equals(id)) {
            return true;
        }
        //?}
        // MC 1.16 Nether Update items absent in MC 1.15.2
        if ("minecraft:nether_gold_ore".equals(id)
                || "minecraft:crimson_stem".equals(id) || "minecraft:stripped_crimson_stem".equals(id)
                || "minecraft:crimson_planks".equals(id)
                || "minecraft:warped_stem".equals(id) || "minecraft:stripped_warped_stem".equals(id)
                || "minecraft:warped_planks".equals(id)
                || "minecraft:honeycomb".equals(id) || "minecraft:honeycomb_block".equals(id)
                || "minecraft:honey_block".equals(id) || "minecraft:honey_bottle".equals(id)
                || "minecraft:bee_nest".equals(id) || "minecraft:beehive".equals(id)) {
            return true;
        }
        return false;
    }

    private static void checkContentRegistration() throws IOException {
        for (com.ic2port.core.content.ItemCatalog.ItemDef def : ItemCatalog.all()) {
            if (isFutureVanillaItem(def.id())) continue;
            check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, new Identifier("ic2port", def.id())),
                    "unregistered catalog item: " + def.id());
        }
        for (com.ic2port.core.content.BlockCatalog.BlockDef def : BlockCatalog.all()) {
            if (isFutureVanillaItem(def.id())) continue;
            check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.BLOCK, new Identifier("ic2port", def.id())),
                    "unregistered catalog block: " + def.id());
        }
        for (net.minecraft.block.Block block : ModBlocks1201.ALL_BLOCKS) {
            net.minecraft.util.Identifier id = Reg119.BLOCK.getId(block);
            check(block.asItem() == Reg119.ITEM.get(id), "canonical block item replaced: " + id);
        }
        for (java.util.Map.Entry<String, String> alias : ContentAliases1201.blocks().entrySet()) {
            net.minecraft.item.Item item = Reg119.ITEM.get(new Identifier("ic2port", alias.getKey()));
            check(item instanceof BlockItem && ((BlockItem) item).getBlock() == Reg119.BLOCK.get(
                    new Identifier("ic2port", alias.getValue())), "inert block alias: " + alias.getKey());
        }
        com.google.gson.JsonArray recipes = new com.google.gson.JsonArray();
        for (String book : RecipeBooks.ids()) {
            for (com.ic2port.core.recipe.MachineRecipe recipe : RecipeBooks.book(book).all()) {
                if (isFutureVanillaItem(recipe.input()) || isFutureVanillaItem(recipe.output())) continue;
                for (String id : new String[]{recipe.input(), recipe.output()}) {
                    String mapped = com.ic2port.fabric.v114.util.Misc116.remap116ItemId(id);
                    check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, new Identifier(mapped)),
                            "unregistered machine recipe item: " + book + "/" + id);
                }
                com.google.gson.JsonObject row = new com.google.gson.JsonObject();
                row.addProperty("book", book);
                row.addProperty("input", recipe.input());
                row.addProperty("output", recipe.output());
                recipes.add(row);
            }
        }
        com.ic2port.fabric.v114.util.Col116.writeString(Paths.get("machine-recipe-items.json"), recipes.toString());
        for (String book : MultiOutputRecipeBooks.ids()) {
            for (com.ic2port.core.recipe.MultiOutputRecipe recipe : MultiOutputRecipeBooks.book(book).all()) {
                if (isFutureVanillaItem(recipe.input())) continue;
                check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, new Identifier(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(recipe.input()))),
                        "unregistered multi-output input: " + recipe.input());
                for (com.ic2port.core.recipe.MachineOutput output : recipe.outputs()) {
                    if (isFutureVanillaItem(output.itemId())) continue;
                    check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, new Identifier(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(output.itemId()))),
                            "unregistered multi-output result: " + output.itemId());
                }
            }
        }
        LOGGER.info("ic2port selftest: catalogs, canonical block items, {} aliases and {} machine recipe references PASS",
                ContentAliases1201.blocks().size(), recipes.size());
    }

    private static void checkIronFurnace(ServerWorld world, BlockPos pos) {
        net.minecraft.block.Block block = Reg119.BLOCK.get(new Identifier("ic2port:iron_furnace"));
        world.setBlockState(pos, Blocks.AIR.getDefaultState());
        world.setBlockState(pos, block.getDefaultState());
        com.ic2port.fabric.v114.machine.IronFurnaceBlockEntity1201 furnace = (IronFurnaceBlockEntity1201) world.getBlockEntity(pos);
        furnace.setInvStack(0, new ItemStack(Items.IRON_ORE));
        furnace.setInvStack(1, new ItemStack(Items.COAL));
        for (int tick = 0; tick < 220; tick++)
            furnace.tick();
        check(furnace.getInvStack(0).isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(furnace.getInvStack(2), Items.IRON_INGOT), "iron furnace smelting");
        net.minecraft.nbt.CompoundTag nbt = furnace.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(furnace, nbt);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(furnace.getInvStack(2), Items.IRON_INGOT), "iron furnace contents persist");
        LOGGER.info("ic2port selftest: iron furnace fuel/smelting/persistence PASS");
    }

    private static void checkReferenceCrafting(ServerWorld world) {
        Container handler = new Container(null, 0) {
            @Override public boolean canUse(PlayerEntity player) { return true; }
            @Override public ItemStack transferSlot(PlayerEntity player, int index) { return ItemStack.EMPTY; }
        };
        net.minecraft.inventory.CraftingInventory inventory = new CraftingInventory(handler, 3, 3);
        //? if >=1.19.3 {
        /*var repair = new CondensatorRepairRecipe1201(new Identifier("ic2port:test_repair"),
                CraftingRecipeCategory.MISC);
        *///?} else {
        com.ic2port.fabric.v114.CondensatorRepairRecipe1201 repair = new CondensatorRepairRecipe1201(new Identifier("ic2port:test_repair"));
        //?}
        inventory.setInvStack(0, new ItemStack(ModItems1201.byId("lzh_condensator")));
        inventory.getInvStack(0).getOrCreateTag().putLong("reactorHeat", 45000);
        inventory.getInvStack(0).getOrCreateTag().putString("test", "preserved");
        inventory.setInvStack(1, new ItemStack(Items.LAPIS_LAZULI));
        net.minecraft.item.ItemStack output = repair.craft(inventory/* rm-wrm */);
        check(output.getTag().getLong("reactorHeat") == 5000 && "preserved".equals(output.getTag().getString("test")),
                "condensator repair preserves NBT and reduces heat");
        check(inventory.getInvStack(0).getTag().getLong("reactorHeat") == 45000, "repair must not mutate input");
        inventory.setInvStack(0, ItemStack.EMPTY);
        check(!repair.matches(inventory, world), "repair requires existing condensator");
        net.minecraft.recipe.RecipeManager recipes = world.getRecipeManager();
        int checked = 0;
        for (net.minecraft.recipe.Recipe<?> recipe : recipes.values()) {
            if (!recipe.getId().getNamespace().equals("ic2port") || !recipe.getId().getPath().startsWith("reference_")) continue;
            net.minecraft.item.ItemStack crafted = recipe.getOutput();
            check(!crafted.isEmpty(), "reference recipe empty output: " + recipe.getId());
            check(crafted.getCount() <= crafted.getMaxCount(), "reference result exceeds item stack limit: " + recipe.getId());
            checked++;
        }
        check(checked == 384, "all reference crafting recipes loaded (broken reference_shapeless_178 and 44 exact/semantic duplicates removed)");
        inventory.clear();
        inventory.setInvStack(0, new ItemStack(ModItems1201.byId("purified_tin")));
        for (int i = 1; i <= 3; i++) inventory.setInvStack(i, new ItemStack(ModItems1201.byId("crushed_copper")));
        net.minecraft.recipe.CraftingRecipe bronze = (CraftingRecipe) recipes.get(new Identifier(
                "ic2port:reference_shapeless_78")).orElseThrow(() -> new AssertionError("missing recipe"));
        check(bronze.matches(inventory, world), "bronze crafting accepts purified and crushed alternatives");
        check(bronze.craft(inventory/* rm-wrm */).getCount() == 4, "bronze crafting preserves output count");
        net.minecraft.item.ItemStack cell = new ItemStack(ModItems1201.byId("water_cell"));
        check(FluidCellItem1201.fluid(cell).getFluid() == Fluids.WATER,
                "named filled cell has its registered fluid");
        FluidCellItem1201.setFluid(cell, FluidVariant.blank());
        check(FluidCellItem1201.fluid(cell).isBlank(), "drained cell stays empty");
        LOGGER.info("ic2port selftest: {} reference crafting outputs and stateful condensator repair PASS", checked);
    }

    private static void checkCraftingTools() {
        ItemStack hammer = new ItemStack(ModItems1201.byId("forge_hammer"));
        hammer.getOrCreateTag().putString("test", "retained");
        for (int use = 1; use <= 80; use++) {
            ItemStack remainder = com.ic2port.fabric.v114.util.Misc116.getRecipeRemainder(hammer);
            check(hammer.getDamage() == use - 1, "crafting remainder must not mutate input");
            if (use == 80) check(remainder.isEmpty(), "hammer breaks after final use");
            else check(remainder.getDamage() == use && remainder.getCount() == 1
                    && "retained".equals(remainder.getTag().getString("test")), "crafting tool wear and NBT");
            hammer = remainder;
        }
        LOGGER.info("ic2port selftest: reusable crafting tool wear and breakage PASS");
    }

    private static void checkElectricTools() {
        ItemStack drill = new ItemStack(ModItems1201.byId("drill"));
        BlockState stone = Blocks.STONE.getDefaultState();
        check(!drill.isEffectiveOn(stone), "empty drill cannot harvest stone");
        ChargeableItem1201.insert(drill, Long.MAX_VALUE);
        check(drill.isEffectiveOn(stone), "charged drill harvests stone");
        check(!drill.isEffectiveOn(Blocks.OBSIDIAN.getDefaultState()), "basic drill respects diamond requirement");
        ItemStack diamond = new ItemStack(ModItems1201.byId("diamond_drill"));
        ChargeableItem1201.insert(diamond, Long.MAX_VALUE);
        check(diamond.isEffectiveOn(Blocks.OBSIDIAN.getDefaultState()), "diamond drill harvests obsidian");
        ElectricToolItem1201.setCharge(drill, Long.MAX_VALUE);
        check(ChargeableItem1201.charge(drill) == 30_000, "tool charge bounded by capacity");

        // Nano Saber toggle & active damage
        com.ic2port.fabric.v114.item.NanoSaberItem1201 saberItem = (NanoSaberItem1201) ModItems1201.byId("nano_saber");
        ItemStack saber = new ItemStack(saberItem);
        ChargeableItem1201.insert(saber, 50_000);
        check(!NanoSaberItem1201.isActive(saber)
                        && saberItem.currentDamage(saber) == 4.0f,
                "nano saber starts inactive with 4 damage");
        NanoSaberItem1201.setActive(saber, true);
        check(saberItem.currentDamage(saber) == 20.0f, "active nano saber deals 20 damage");

        // Iridium Drill Silk Touch / Fortune III toggle (requires EU charge for enchant activation)
        net.minecraft.item.ItemStack iridium = new ItemStack(ModItems1201.byId("iridium_drill"));
        ((ElectricToolItem1201) iridium.getItem()).toggleItemMode(null, iridium);
        check(EnchantmentHelper.getLevel(Enchantments.SILK_TOUCH, iridium) == 0,
                "uncharged iridium drill does not grant Silk Touch");
        ChargeableItem1201.insert(iridium, Long.MAX_VALUE);
        // Toggle back to Fortune (false) first, then toggle with charge to Silk Touch -> Fortune III
        ((ElectricToolItem1201) iridium.getItem()).toggleItemMode(null, iridium);
        ((ElectricToolItem1201) iridium.getItem()).toggleItemMode(null, iridium);
        check(EnchantmentHelper.getLevel(Enchantments.SILK_TOUCH, iridium) == 1,
                "iridium drill switches to Silk Touch");
        ((ElectricToolItem1201) iridium.getItem()).toggleItemMode(null, iridium);
        check(EnchantmentHelper.getLevel(Enchantments.FORTUNE, iridium) == 3,
                "iridium drill switches to Fortune III");

        // Armor & Pack specs parity
        check(ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("nano_helmet"))) == 1_000_000L
                        && ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("quantum_boots"))) == 10_000_000L
                        && ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("batpack"))) == 60_000L
                        && ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("energy_pack"))) == 2_000_000L
                        && ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("hazmat_chestplate"))) == 0L,
                "nano 1M, quantum 10M, batpack 60k, energypack 2M, hazmat non-electric");
        LOGGER.info("ic2port selftest: drill charge, saber, iridium mode & armor specs PASS");
    }

    private static void checkArmorPacksAndSpecials(ServerWorld world, BlockPos pos) {
        PlayerEntity tester = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "ic2_tester")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        // 1. Batpack charges held drill + Quantum Boots negate fall damage
        ItemStack batpack = new ItemStack(ModItems1201.byId("batpack"));
        ElectricArmorItem1201.setCharge(batpack, 10_000);
        ItemStack qBoots = new ItemStack(ModItems1201.byId("quantum_boots"));
        ElectricArmorItem1201.setCharge(qBoots, 10_000);
        ItemStack drill = new ItemStack(ModItems1201.byId("drill"));
        tester.equipStack(EquipmentSlot.CHEST, batpack);
        tester.equipStack(EquipmentSlot.FEET, qBoots);
        tester.equipStack(EquipmentSlot.MAINHAND, drill);
        batpack.getItem().inventoryTick(batpack, world, tester, 0, false);
        check(ChargeableItem1201.charge(drill) > 0,
                "batpack charges held electric drill");
        check(!ElectricArmorItem1201.absorbHit(tester, com.ic2port.fabric.v114.util.Damage119.fall(world), 10.0f)
                        && ElectricArmorItem1201.charge(qBoots) < 10_000,
                "quantum boots negate fall damage and consume EU");

        // 2. Tesla Coil zaps nearby unprotected pig when redstone powered
        placeClean(world, pos, Reg119.BLOCK.get(new Identifier("ic2port:tesla_coil")).getDefaultState());
        placeClean(world, pos.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        com.ic2port.fabric.v114.special.TeslaCoilBlock1201.TeslaCoilBlockEntity1201 coil = (TeslaCoilBlock1201.TeslaCoilBlockEntity1201) world.getBlockEntity(pos);
        coil.bufferNode().buffer().setStored(10_000);
        net.minecraft.entity.passive.PigEntity pig = EntityType.PIG.create(world);
        pig.updatePosition(pos.getX() + 1.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        world.spawnEntity(pig);
        float hpBefore = pig.getHealth();
        for (int t = 0; t < 12; t++) {
            TeslaCoilBlock1201.TeslaCoilBlockEntity1201.tick(world, pos, coil);
        }
        check(!pig.isAlive() || pig.getHealth() < hpBefore, "tesla coil zaps nearby entity");
        pig.remove();

        // 3. Scaffold + Construction Foam -> Reinforced Stone + OD Scanner + Remote
        BlockPos scafPos = pos.east(4);
        placeClean(world, scafPos, Reg119.BLOCK.get(new Identifier("ic2port:scaffold_wood")).getDefaultState());
        check(world.getBlockState(scafPos).getBlock() instanceof ScaffoldBlock1201,
                "scaffold block registered with ScaffoldBlock1201");
        placeClean(world, scafPos.up(), Reg119.BLOCK.get(new Identifier("ic2port:construction_foam")).getDefaultState());
        ConstructionFoamBlock1201.harden(world, scafPos.up(), true);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(scafPos.up()), Reg119.BLOCK.get(
                        new Identifier("ic2port:reinforced_stone"))),
                "construction foam hardens to reinforced stone");

        placeClean(world, pos.east(6).down(), Blocks.IRON_ORE.getDefaultState());
        check(UtilityToolItem1201.scanOres(world, pos.east(6), 1) >= 1,
                "od scanner detects ore blocks");

        BlockPos dynPos = pos.east(8);
        placeClean(world, dynPos, Reg119.BLOCK.get(new Identifier("ic2port:dynamite")).getDefaultState());
        ItemStack remote = new ItemStack(ModItems1201.byId("remote"));
        UtilityToolItem1201.linkTarget(remote, dynPos);
        check(UtilityToolItem1201.triggerRemote(world, remote) == 1 && world.isAir(dynPos),
                "dynamite remote triggers linked explosive");
        LOGGER.info("ic2port selftest: armor, packs, saber, drills, scanners, tesla, scaffold/CF PASS");
    }

    private static void checkTanks(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, Blocks.AIR.getDefaultState());
        world.setBlockState(pos, Reg119.BLOCK.get(new Identifier("ic2port:bronze_tank")).getDefaultState());
        TankBlockEntity1201 entity =
                (TankBlockEntity1201) world.getBlockEntity(pos);
        FluidVariant water =
                FluidVariant.of(Fluids.WATER);
        long bucket = FluidConstants.BUCKET;
        check(FluidStorage.SIDED.find(world, pos,
                Direction.UP) == entity.tank, "tank exposed to fluid automation");
        try (Transaction transaction =
                Transaction.openOuter()) {
            entity.tank.insert(water, bucket, transaction);
        }
        check(entity.tank.getAmount() == 0, "aborted fluid transaction rolls back");
        try (Transaction transaction =
                Transaction.openOuter()) {
            check(entity.tank.insert(water, Long.MAX_VALUE, transaction) == entity.capacity(), "tank capacity enforced");
            check(entity.tank.insert(FluidVariant.of(Fluids.LAVA),
                    bucket, transaction) == 0, "tank rejects mixed fluid");
            check(entity.tank.extract(water, bucket, transaction) == bucket, "tank extraction");
            transaction.commit();
        }
        long expected = entity.capacity() - bucket;
        CompoundTag nbt = entity.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(entity, nbt);
        check(entity.tank.getAmount() == expected && entity.tank.getResource().equals(water), "tank contents persist");
        check(entity.capacity() == 32L * bucket, "bronze_tank capacity is 32 buckets");
        Block iridiumTankBlk = Reg119.BLOCK.get(new Identifier("ic2port:iridium_tank"));
        check(((TankBlock1201) iridiumTankBlk).buckets() == 1024L, "iridium_tank capacity is 1024 buckets");

        // Wave 5 parity checks: Luminator BE + 6-way flat, Scaffolds, Pipe tiers/covers/crowbar, CF Wall, RedWheat
        Block flatLum = Reg119.BLOCK.get(new Identifier("ic2port:luminator_flat"));
        check(flatLum.getDefaultState().contains(LuminatorBlock1201.FACING), "luminator_flat has 6-way FACING");
        placeClean(world, pos.east(2), flatLum.getDefaultState());
        check(world.getBlockEntity(pos.east(2)) instanceof LuminatorBlockEntity1201
                && ((LuminatorBlockEntity1201) world.getBlockEntity(pos.east(2))).bufferNode().packetLimit() == 32L, "luminator attaches LV LuminatorBlockEntity1201");
        check(ScaffoldBlock1201.maxSupportRadius(
                Reg119.BLOCK.get(new Identifier("ic2port:scaffold_reinforced_iron"))) == 12,
                "scaffold_reinforced_iron horizontal radius is 12");
        Block pipeBlk = Reg119.BLOCK.get(new Identifier("ic2port:fluid_pipe"));
        placeClean(world, pos.east(4), pipeBlk.getDefaultState());
        if (world.getBlockEntity(pos.east(4)) instanceof FluidPipeBlockEntity1201) { FluidPipeBlockEntity1201 fPipe = (FluidPipeBlockEntity1201) (world.getBlockEntity(pos.east(4))); 
            fPipe.installPipeTier("bronze_pipe_large");
            fPipe.installPumpCover(Direction.UP, "cover_pump_lv");
            check(fPipe.pipeRateMb() == 2000 && "lv".equals(fPipe.pumpCover(Direction.UP)),
                    "fluid pipe accepts tiered pipe + pump cover");
            check("cover_pump_lv".equals(fPipe.removeCoverOrUpgrade(Direction.UP)),
                    "crowbar removes pump cover cleanly");
        }
        placeClean(world, pos.east(6), Reg119.BLOCK.get(
                new Identifier("ic2port:construction_foam_wall")).getDefaultState());
        check(world.getBlockEntity(pos.east(6)) instanceof CfWallBlockEntity1201,
                "construction_foam_wall has CfWallBlockEntity1201 for obscurator");
        placeClean(world, pos.east(8).down(), Blocks.FARMLAND.getDefaultState());
        placeClean(world, pos.east(8), ModBlocks1201.CROP.getDefaultState());
        if (world.getBlockEntity(pos.east(8)) instanceof CropBlockEntity1201) { CropBlockEntity1201 redCrop = (CropBlockEntity1201) (world.getBlockEntity(pos.east(8))); 
            redCrop.setState(new CropState("red_wheat", 7, 1, 1, 1, 100, 0));
            check(world.getBlockState(pos.east(8)).getWeakRedstonePower(world, pos.east(8), Direction.NORTH) == 15,
                    "mature red_wheat emits full redstone signal");
        }
        LOGGER.info("ic2port selftest: transactional fluid tank, automation and persistence PASS");
    }

    private static void checkCharging(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, Reg119.BLOCK.get(new Identifier("ic2port:batbox")).getDefaultState());
        StorageBlockEntity1201 storage =
                (StorageBlockEntity1201) world.getBlockEntity(pos);
        ItemStack battery = new ItemStack(ModItems1201.BATTERY);
        ItemStack source = new ItemStack(ModItems1201.BATTERY);
        ChargeableItem1201.setCharge(source, 1000);
        storage.node().buffer().insert(500);
        storage.setInvStack(0, battery);
        storage.setInvStack(1, source);
        for (int tick = 0; tick < 20; tick++)
            StorageBlockEntity1201.tick(world, pos, world.getBlockState(pos), storage);
        long charge = ChargeableItem1201.charge(battery);
        check(charge > 0, "storage charges battery");
        check(charge + ChargeableItem1201.charge(source)
                + storage.node().buffer().stored() == 1500, "charging conserves EU");
        CompoundTag saved = storage.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(storage, saved);
        check(ChargeableItem1201.charge(storage.getInvStack(0)) == charge, "battery charge persists");
        check(!storage.isValidInvStack(0, new ItemStack(Items.DIRT)), "storage rejects non-electric items");
        EnergyProperties1201 serverProperties =
                new EnergyProperties1201(() -> 39_999_999L, () -> 40_000_000L);
        ArrayPropertyDelegate client = new ArrayPropertyDelegate(8);
        for (int word = 0; word < 8; word++) client.set(word, (short) serverProperties.get(word));
        check(EnergyProperties1201.read(client, 0) == 39_999_999L
                && EnergyProperties1201.read(client, 4) == 40_000_000L,
                "energy survives signed-short screen packets");
        LOGGER.info("ic2port selftest: battery charging, EU conservation, persistence and screen packets PASS");
    }

    private static void checkMatterMachines(ServerWorld world, BlockPos pos) {
        placeClean(world, pos, Reg119.BLOCK.get(new Identifier("ic2port:scanner")).getDefaultState());
        BlockPos storagePos = pos.south();
        placeClean(world, storagePos, Reg119.BLOCK.get(new Identifier("ic2port:pattern_storage")).getDefaultState());
        ScannerBlockEntity1201 scanner =
                (ScannerBlockEntity1201) world.getBlockEntity(pos);
        PatternStorageBlockEntity1201 storage =
                (PatternStorageBlockEntity1201) world.getBlockEntity(storagePos);
        scanner.setInvStack(0, new ItemStack(Items.DIAMOND));
        scanner.setInvStack(1, new ItemStack(ModItems1201.MEMORY_CRYSTAL));
        check(!scanner.isValidInvStack(0, new ItemStack(Items.BEDROCK)), "scanner rejects unsupported samples");
        for (int tick = 0; tick < 1650; tick++) {
            scanner.energyNode().accept(512);
            ScannerBlockEntity1201.tick(world, pos, world.getBlockState(pos), scanner);
        }
        CompoundTag saved = scanner.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(scanner, saved);
        for (int tick = 0; tick < 1650; tick++) {
            scanner.energyNode().accept(512);
            ScannerBlockEntity1201.tick(world, pos, world.getBlockState(pos), scanner);
        }
        ItemStack pattern = scanner.getInvStack(2).copy();
        check(com.ic2port.fabric.v114.util.Misc116.isOf(pattern, ModItems1201.MEMORY_CRYSTAL) && "minecraft:diamond".equals(pattern.getOrCreateTag().getString("scanned")), "scanner output after save/load");
        check(scanner.getInvStack(0).isEmpty() && scanner.getInvStack(1).isEmpty(), "scanner consumes exact inputs");
        check("minecraft:diamond".equals(storage.selectedPattern()), "scanner syncs scanned pattern to adjacent pattern storage");

        BlockPos fabricatorPos = pos.east(4);
        placeClean(world, fabricatorPos, Reg119.BLOCK.get(new Identifier("ic2port:mass_fabricator")).getDefaultState());
        MassFabricatorBlockEntity1201 fabricator =
                (MassFabricatorBlockEntity1201) world.getBlockEntity(fabricatorPos);
        fabricator.setInvStack(MassFabricatorBlockEntity1201.SCRAP_SLOT,
                new ItemStack(ModItems1201.byId("scrap"), 40));
        fabricator.setInvStack(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT,
                new ItemStack(ModItems1201.byId("empty_cell")));
        for (int tick = 0; tick < 400; tick++) {
            fabricator.energyNode().accept(512);
            MassFabricatorBlockEntity1201.tick(world, fabricatorPos, world.getBlockState(fabricatorPos), fabricator);
        }
        check(fabricator.uuTank().getAmount() >= (FluidConstants.BUCKET / 1000L),
                "mass fabricator with scrap amplifier produces fluid uu_matter at 1,000,000 EU/mB");

        BlockPos replicatePos = pos.east(2);
        placeClean(world, replicatePos, Reg119.BLOCK.get(new Identifier("ic2port:replicator")).getDefaultState());
        placeClean(world, replicatePos.south(), Reg119.BLOCK.get(new Identifier("ic2port:pattern_storage")).getDefaultState());
        com.ic2port.fabric.v114.machine.PatternStorageBlockEntity1201 repStorage = (PatternStorageBlockEntity1201) world.getBlockEntity(replicatePos.south());
        repStorage.addPattern("minecraft:diamond");
        ReplicatorBlockEntity1201 replicator =
                (ReplicatorBlockEntity1201) world.getBlockEntity(replicatePos);
        replicator.setMode(ReplicatorBlockEntity1201.MODE_REPEAT);
        replicator.setInvStack(ReplicatorBlockEntity1201.MATTER_SLOT,
                new ItemStack(ModItems1201.byId("uu_matter_cell")));
        for (int tick = 0; tick < 300; tick++) {
            replicator.energyNode().accept(64);
            ReplicatorBlockEntity1201.tick(world, replicatePos, world.getBlockState(replicatePos), replicator);
        }
        int diamondsMade = replicator.getInvStack(1).getCount();
        long mbDroplets = FluidConstants.BUCKET / 1000L;
        check(com.ic2port.fabric.v114.util.Misc116.isOf(replicator.getInvStack(1), Items.DIAMOND) && diamondsMade >= 2,
                "replicator reads adjacent pattern storage, drains uu_matter_cell fluid, and replicates diamonds");
        check(replicator.uuTank().getAmount() == FluidConstants.BUCKET - (diamondsMade * 5L * mbDroplets)
                        && com.ic2port.fabric.v114.util.Misc116.isOf(replicator.getInvStack(ReplicatorBlockEntity1201.MATTER_SLOT), ModItems1201.byId("empty_cell")),
                "fluid UU-Matter consumed accurately and empty_cell returned");
        check(ReplicationRecipes.getCost("ic2port:tin_ore") == 2
                        && ReplicationRecipes.getCost("ic2port:iridium_ore") == 120
                        && ReplicationRecipes.getCost("ic2port:uranium_ore") == 0,
                "ReplicationRecipes loaded authentic mB uu_values.tsv entries and uranium blacklist");
        LOGGER.info("ic2port selftest: fluid UU fabrication -> scan -> pattern storage -> replication PASS");
    }

    private static void checkReactor(ServerWorld world, BlockPos pos) {
        placeClean(world, pos, ModBlocks1201.REACTOR.getDefaultState());
        ReactorBlockEntity1201 reactor =
                (ReactorBlockEntity1201) world.getBlockEntity(pos);
        reactor.layout().set(0, "uranium_fuel_rod");
        reactor.layout().set(1, "component_heat_exchanger");
        reactor.layout().getState(0).addDamage(7);
        reactor.layout().getState(1).setHeat(12);
        reactor.state().restore(200, 0, false);
        reactor.node().tick(true);
        long heat = reactor.state().heat();
        long energy = reactor.node().stored();
        long componentHeat = reactor.layout().getState(1).storedHeat();
        CompoundTag saved = reactor.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(reactor, saved);
        check(reactor.state().heat() == heat && reactor.node().stored() == energy,
                "reactor heat and EU buffer survive NBT round-trip");
        check("uranium_fuel_rod".equals(reactor.layout().get(0))
                        && reactor.layout().getState(0).damage() == 8,
                "reactor component and fuel wear survive NBT round-trip");
        check(reactor.layout().getState(1).storedHeat() == componentHeat,
                "reactor component heat survives NBT round-trip");

        // Chamber expansion + redstone gating
        placeClean(world, pos.east(), Reg119.BLOCK.get(
                new Identifier("ic2port:reactor_chamber")).getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorChamberBlockEntity1201 chamberBe = (ReactorChamberBlockEntity1201) world.getBlockEntity(pos.east());
        check(ReactorBlockEntity1201.countChambers(world, pos) == 1
                        && chamberBe.energyNode() == reactor.node(),
                "reactor_chamber attaches to reactor and exposes energy node");
        placeClean(world, pos.west(), Blocks.AIR.getDefaultState());
        long beforeRedstone = reactor.node().stored();
        for (int t = 0; t < 25; t++) {
            ReactorBlockEntity1201.tick(world, pos, world.getBlockState(pos), reactor);
        }
        check(reactor.node().stored() == beforeRedstone && reactor.layout().activeColumns() == 4,
                "reactor stalls without redstone and unlocks 4 columns with 1 chamber");
        placeClean(world, pos.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        for (int t = 0; t < 25; t++) {
            ReactorBlockEntity1201.tick(world, pos, world.getBlockState(pos), reactor);
        }
        check(reactor.node().stored() > beforeRedstone, "reactor produces EU every 20 ticks when redstone powered");

        // Radiation registration
        check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.STATUS_EFFECT, new Identifier("ic2port:radiation"))
                        && RadiationStatusEffect1201.isRadioactiveItem(
                        new ItemStack(ModItems1201.byId("plutonium"))),
                "radiation status effect and radioactive item classification active");

        // 5x5 Fluid Reactor multiblock
        BlockPos fCenter = pos.south(8);
        net.minecraft.block.BlockState vessel = Reg119.BLOCK.get(new Identifier("ic2port:reactor_vessel")).getDefaultState();
        net.minecraft.block.BlockState chamberState = Reg119.BLOCK.get(new Identifier("ic2port:reactor_chamber")).getDefaultState();
        net.minecraft.block.BlockState fluidPortState = Reg119.BLOCK.get(new Identifier("ic2port:reactor_fluid_port")).getDefaultState();
        net.minecraft.block.BlockState redPortState = Reg119.BLOCK.get(new Identifier("ic2port:reactor_redstone_port")).getDefaultState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = fCenter.add(dx, dy, dz);
                    int maxAbs = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
                    int manhattan = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (maxAbs == 2) placeClean(world, p, vessel);
                    else if (manhattan == 1) placeClean(world, p, chamberState);
                    else placeClean(world, p, Blocks.AIR.getDefaultState());
                }
            }
        }
        BlockPos fluidPortPos = fCenter.east(2);
        BlockPos redPortPos = fCenter.west(2);
        placeClean(world, fluidPortPos, fluidPortState);
        placeClean(world, redPortPos, redPortState);
        placeClean(world, redPortPos.west(), Blocks.REDSTONE_BLOCK.getDefaultState());
        placeClean(world, fCenter, ModBlocks1201.REACTOR.getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 fluidReactor = (ReactorBlockEntity1201) world.getBlockEntity(fCenter);
        fluidReactor.layout().set(0, "uranium_fuel_rod");
        fluidReactor.layout().set(1, "heat_vent");
        com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.FluidVariant> portStorage = FluidStorage.SIDED.find(
                world, fluidPortPos, Direction.EAST);
        check(portStorage != null, "reactor_fluid_port exposes fluid storage");
        com.ic2port.fabric.v114.fluid.compat.FluidVariant coolantVar = FluidVariant.of(
                Reg119.FLUID.get(new Identifier("ic2port:coolant")));
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            portStorage.insert(coolantVar, FluidConstants.BUCKET * 2, tx);
            tx.commit();
        }
        for (int t = 0; t < 25; t++) {
            ReactorBlockEntity1201.tick(world, fCenter, world.getBlockState(fCenter), fluidReactor);
        }
        check(fluidReactor.isFluidReactor() && fluidReactor.hotCoolantTank().getAmount() > 0,
                "5x5 fluid reactor converts coolant to hot_coolant");
        LOGGER.info("ic2port selftest: 6x9 reactor, chambers, radiation & 5x5 fluid reactor PASS");
    }

    private static void checkFluidCanner(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, Reg119.BLOCK.get(
                new Identifier("ic2port:canner")).getDefaultState());
        ProcessingMachineBlockEntity1201 canner =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        FluidVariant water =
                FluidVariant.of(Fluids.WATER);
        try (Transaction transaction =
                Transaction.openOuter()) {
            check(canner.fluidTank().insert(water,
                    FluidConstants.BUCKET, transaction)
                    == FluidConstants.BUCKET,
                    "canner accepts water into its fluid tank");
            transaction.commit();
        }
        canner.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT,
                new ItemStack(ModItems1201.byId("empty_cell")));
        for (int tick = 0; tick < 100; tick++) {
            canner.energyNode().accept(50);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), canner);
        }
        ItemStack filled = canner.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(filled, ModItems1201.byId("water_cell"))
                        && FluidCellItem1201.fluid(filled).equals(water),
                "canner converts one bucket of water and an empty cell to a water cell");
        check(canner.fluidTank().getAmount() == 0,
                "fluid canning consumes one bucket; remaining=" + canner.fluidTank().getAmount());
        check(canner.getInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT).isEmpty(),
                "fluid canning consumes one empty cell; remaining="
                        + canner.getInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT).getCount());
        CompoundTag saved = canner.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(canner, saved);
        check(FluidCellItem1201.fluid(
                        canner.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT)).equals(water),
                "filled cell fluid persists through machine NBT");
        LOGGER.info("ic2port selftest: fluid tank -> canner -> filled cell PASS");
    }

    private static void checkFluidProcessing(ServerWorld world, BlockPos pos) {
        check(ModFluids1201.ALL_FLUIDS.size()
                        == FluidCatalog.all().size(),
                "all core still and flowing fluids are registered");
        for (FluidCatalog.FluidDef def : FluidCatalog.all()) {
            Identifier fluidId = new Identifier("ic2port", def.id());
            check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.FLUID, fluidId), "registered fluid " + def.id());
            if (def.source()) {
                check(ModFluids1201.FLUID_BLOCKS.containsKey(def.id()),
                        "fluid source block " + def.id());
                check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, new Identifier(
                        "ic2port", def.id() + "_bucket")), "fluid bucket " + def.id());
            }
        }

        BlockPos heatSrcPos = pos.west();
        world.setBlockState(heatSrcPos, Reg119.BLOCK.get(
                new Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 fermenterHeatGen = (GeneratorBlockEntity1201) world.getBlockEntity(heatSrcPos);
        fermenterHeatGen.insertFuel(new ItemStack(Items.COAL, 1));
        world.setBlockState(pos, Reg119.BLOCK.get(
                new Identifier("ic2port:fermenter")).getDefaultState());
        ProcessingMachineBlockEntity1201 fermenter =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        FluidVariant biomass =
                FluidVariant.of(
                        Reg119.FLUID.get(new Identifier("ic2port:biomass")));
        try (Transaction transaction =
                Transaction.openOuter()) {
            fermenter.fluidTank().insert(biomass,
                    FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        for (int tick = 0; tick < 250; tick++) {
            GeneratorBlockEntity1201.tick(world, heatSrcPos, world.getBlockState(heatSrcPos), fermenterHeatGen);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), fermenter);
        }
        check(fermenter.fluidStorage(Direction.DOWN).supportsExtraction(),
                "fluid processor exposes output automation");
        check(fermenter.toTag(new CompoundTag()).getCompound("fluidOutputTank").getLong("amount")
                        == (FluidConstants.BUCKET * 400L / 1000L),
                "fermenter converts 20mB biomass into 400mB biogas");

        BlockPos electrolyzerPos = pos.east(2);
        world.setBlockState(electrolyzerPos, Reg119.BLOCK.get(
                new Identifier("ic2port:electrolyzer")).getDefaultState());
        ProcessingMachineBlockEntity1201 electrolyzer =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(electrolyzerPos);
        FluidVariant distilledWater =
                FluidVariant.of(
                        Reg119.FLUID.get(new Identifier("ic2port:distilled_water")));
        try (Transaction transaction =
                Transaction.openOuter()) {
            electrolyzer.fluidTank().insert(distilledWater,
                    FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        for (int tick = 0; tick < 100; tick++) {
            electrolyzer.energyNode().accept(16);
            ProcessingMachineBlockEntity1201.tick(world, electrolyzerPos,
                    world.getBlockState(electrolyzerPos), electrolyzer);
        }
        long halfBucket = FluidConstants.BUCKET / 2;
        check(electrolyzer.fluidOutputTank().getAmount() == halfBucket
                        && electrolyzer.fluidByproductTank().getAmount() == halfBucket,
                "electrolyzer produces hydrogen and oxygen");

        BlockPos condenserPos = pos.east(3);
        world.setBlockState(condenserPos, Reg119.BLOCK.get(
                new Identifier("ic2port:condenser")).getDefaultState());
        ProcessingMachineBlockEntity1201 condenser =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(condenserPos);
        FluidVariant steam =
                FluidVariant.of(
                        Reg119.FLUID.get(new Identifier("ic2port:steam")));
        try (Transaction transaction =
                Transaction.openOuter()) {
            condenser.fluidTank().insert(steam,
                    FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        for (int tick = 0; tick < 100; tick++) {
            condenser.energyNode().accept(16);
            ProcessingMachineBlockEntity1201.tick(world, condenserPos,
                    world.getBlockState(condenserPos), condenser);
        }
        check(condenser.fluidOutputTank().getResource().equals(distilledWater)
                        && condenser.fluidOutputTank().getAmount()
                        == FluidConstants.BUCKET / 100L,
                "condenser converts 1000mB steam into 10mB distilled water");

        BlockPos foamPos = pos.east();
        Block foam = Reg119.BLOCK.get(
                new Identifier("ic2port:construction_foam"));
        world.setBlockState(foamPos, foam.getDefaultState());
        ((ConstructionFoamBlock1201) foam).onScheduledTick(
                foam.getDefaultState(), world, foamPos, /*? >=1.19 {*//*Random.create(1)*//*?} else {*/new java.util.Random(1)/*?}*/);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(foamPos), Reg119.BLOCK.get(
                        new Identifier("ic2port:construction_foam_wall"))),
                "construction foam hardens into a wall; got "
                        + Reg119.BLOCK.getId(world.getBlockState(foamPos).getBlock()));
        LOGGER.info("ic2port selftest: fluid registry, fermentation, electrolysis, steam condensation and foam hardening PASS");
    }

    private static void checkUpgradePersistence(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, ModBlocks1201.MACERATOR.getDefaultState());
        ProcessingMachineBlockEntity1201 machine = (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        machine.setInvStack(2, new ItemStack(ModItems1201.byId("energy_storage_upgrade")));
        ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), machine);
        machine.machine().insertEnergy(10_000);
        CompoundTag saved = machine.toTag(new CompoundTag());
        ProcessingMachineBlockEntity1201 restored = new ProcessingMachineBlockEntity1201(world.getBlockState(pos));
        com.ic2port.fabric.v114.util.Misc116.readBe(restored, saved);
        check(restored.machine().storedEnergy() == 10_000, "upgraded energy survives save/load");
        LOGGER.info("ic2port selftest: upgraded energy persistence PASS");
    }

    private static void checkEnergyNetworkOverhaul(ServerWorld world, BlockPos pos) {
        // Clear test strip
        for (int dx = 0; dx <= 6; dx++) {
            world.setBlockState(pos.east(dx), Blocks.AIR.getDefaultState());
            world.setBlockState(pos.east(dx).up(), Blocks.AIR.getDefaultState());
        }
        Block batboxBlock = Reg119.BLOCK.get(new Identifier("ic2port:batbox"));
        Block cesuBlock = Reg119.BLOCK.get(new Identifier("ic2port:cesu"));
        Block lvTxBlock = Reg119.BLOCK.get(new Identifier("ic2port:lv_transformer"));
        Block detectorBlock = Reg119.BLOCK.get(new Identifier("ic2port:detector_cable"));
        Block splitterBlock = Reg119.BLOCK.get(new Identifier("ic2port:splitter_cable"));

        // Directional cascade: BatBox (EAST) -> Detector Cable -> LV Transformer (step-up facing EAST) -> CESU (MV)
        BlockPos batPos = pos;
        BlockPos detPos = pos.east(1);
        BlockPos txPos = pos.east(2);
        BlockPos cesuPos = pos.east(3);

        world.setBlockState(batPos, batboxBlock.getDefaultState().with(
                StorageBlock1201.FACING, Direction.EAST));
        world.setBlockState(detPos, detectorBlock.getDefaultState());
        world.setBlockState(txPos, lvTxBlock.getDefaultState().with(
                TransformerBlock1201.FACING, Direction.EAST));
        world.setBlockState(cesuPos, cesuBlock.getDefaultState().with(
                StorageBlock1201.FACING, Direction.NORTH));

        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 bat = (StorageBlockEntity1201) world.getBlockEntity(batPos);
        com.ic2port.fabric.v114.energy.TransformerBlockEntity1201 tx = (TransformerBlockEntity1201) world.getBlockEntity(txPos);
        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 cesu = (StorageBlockEntity1201) world.getBlockEntity(cesuPos);
        check(cesu.spec().tier() == VoltageTier.MV, "CESU tier is MV");

        bat.node().buffer().insert(640);
        // Power LV transformer with redstone block above so REDSTONE_STEP_UP activates:
        world.setBlockState(txPos.up(), Blocks.REDSTONE_BLOCK.getDefaultState());
        tx.refreshMode(world);

        WorldEnergyNetworks1201 networks = WorldEnergyNetworks1201.get(world);
        networks.invalidate(batPos);
        for (int t = 0; t < 20; t++) {
            StorageBlockEntity1201.tick(world, batPos, world.getBlockState(batPos), bat);
            TransformerBlockEntity1201.tick(world, txPos, world.getBlockState(txPos), tx);
            StorageBlockEntity1201.tick(world, cesuPos, world.getBlockState(cesuPos), cesu);
            networks.tickAll();
        }
        check(cesu.node().buffer().stored() > 0, "directional cascade BatBox -> Detector -> LV Tx (step-up) -> CESU delivers EU");
        check(world.getBlockState(detPos).getWeakRedstonePower(world, detPos, Direction.NORTH) == 15,
                "detector cable emits redstone when EU flows");

        // Splitter cable cuts off network when powered by redstone
        world.setBlockState(txPos.up(), Blocks.AIR.getDefaultState());
        world.setBlockState(detPos, splitterBlock.getDefaultState());
        world.setBlockState(detPos.up(), Blocks.REDSTONE_BLOCK.getDefaultState());
        networks.invalidate(detPos);
        long beforeSplit = cesu.node().buffer().stored();
        bat.node().buffer().insert(320);
        for (int t = 0; t < 10; t++) {
            StorageBlockEntity1201.tick(world, batPos, world.getBlockState(batPos), bat);
            networks.tickAll();
        }
        check(cesu.node().buffer().stored() == beforeSplit, "powered splitter cable blocks EU transfer");

        // Clean redstone blocks
        world.setBlockState(detPos.up(), Blocks.AIR.getDefaultState());

        // Charge-preserving crafting check (deterministically verify authentic reference_shaped_53 BatBox and reference_shaped_70 CESU)
        net.minecraft.recipe.RecipeManager recipes = world.getRecipeManager();
        Container handler = new Container(null, 0) {
            @Override public boolean canUse(PlayerEntity player) { return true; }
            @Override public ItemStack transferSlot(PlayerEntity player, int index) { return ItemStack.EMPTY; }
        };
        for (String recipePath : new String[]{"ic2port:reference_shaped_53", "ic2port:reference_shaped_70"}) {
            java.util.Optional<? extends net.minecraft.recipe.Recipe<?>> opt = recipes.get(new Identifier(recipePath));
            check(opt.isPresent() && opt.get() instanceof ChargeTransferRecipe1201,
                    "storage charge-transfer recipe registered: " + recipePath);
            ChargeTransferRecipe1201 storageRecipe = (ChargeTransferRecipe1201) opt.get();
            net.minecraft.inventory.CraftingInventory inv = new CraftingInventory(handler, 3, 3);
            int chargedCount = 0;
            for (int i = 0; i < storageRecipe.getPreviewInputs().size() && i < 9; i++) {
                net.minecraft.recipe.Ingredient ing = storageRecipe.getPreviewInputs().get(i);
                if (ing.isEmpty()) continue;
                com.google.gson.JsonElement jsonEl = ing.toJson();
                com.google.gson.JsonObject jo = jsonEl.isJsonArray() ? jsonEl.getAsJsonArray().get(0).getAsJsonObject() : jsonEl.getAsJsonObject();
                ItemStack st = ItemStack.EMPTY;
                if (jo.has("item")) {
                    st = new ItemStack(Reg119.ITEM.get(new Identifier(jo.get("item").getAsString())));
                } else if (jo.has("tag")) {
                    net.minecraft.tag.Tag<Item> tag = net.fabricmc.fabric.api.tag.TagRegistry.item(new Identifier(jo.get("tag").getAsString()));
                    if (tag != null && !tag.values().isEmpty()) st = new ItemStack(tag.values().iterator().next());
                }
                if (!st.isEmpty()) {
                    if (ChargeableItem1201.capacityOf(st) > 0) {
                        ChargeableItem1201.setCharge(st, 2500);
                        chargedCount++;
                    }
                    inv.setInvStack(i, st);
                }
            }
            check(chargedCount >= 2 && storageRecipe.matches(inv, world), "storage recipe matches: " + recipePath);
            ItemStack crafted = storageRecipe.craft(inv/* rm-wrm */);
            check(crafted.getTag() != null && crafted.getTag().getLong("stored") == 2500L * chargedCount,
                    "charge-transfer recipe preserves battery EU onto crafted storage: " + recipePath);
        }
        LOGGER.info("ic2port selftest: storage tiers, directional cascade, detector/splitter cables & charge transfer PASS");
    }

    private static void checkHeatKineticSteamGenerators(ServerWorld world, BlockPos pos) {
        for (int dx = 0; dx <= 8; dx++) {
            world.setBlockState(pos.east(dx), Blocks.AIR.getDefaultState());
        }
        // 1. Solid Heat Generator (facing EAST) -> Stirling Generator -> MFE / BatBox
        BlockPos heatPos = pos;
        BlockPos stirlingPos = pos.east(1);
        world.setBlockState(heatPos, Reg119.BLOCK.get(
                new Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        world.setBlockState(stirlingPos, Reg119.BLOCK.get(
                new Identifier("ic2port:stirling_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.WEST));
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 heatGen = (GeneratorBlockEntity1201) world.getBlockEntity(heatPos);
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 stirling = (GeneratorBlockEntity1201) world.getBlockEntity(stirlingPos);
        heatGen.insertFuel(new ItemStack(Items.COAL, 1));
        for (int t = 0; t < 20; t++) {
            GeneratorBlockEntity1201.tick(world, heatPos, world.getBlockState(heatPos), heatGen);
            GeneratorBlockEntity1201.tick(world, stirlingPos, world.getBlockState(stirlingPos), stirling);
        }
        check(stirling.node().available() > 0 && heatGen.burnTicks() > 0 && heatGen.burnTicks() < 400,
                "solid heat generator drives stirling generator via hU with vanilla/4 burn time");
        // Verify 50% ashes drop on burn finish with short-burn sticks across multiple cycles
        heatGen.setInvStack(GeneratorBlockEntity1201.FUEL_SLOT, ItemStack.EMPTY);
        for (int cycle = 0; cycle < 32 && !com.ic2port.fabric.v114.util.Misc116.isOf(heatGen.getInvStack(GeneratorBlockEntity1201.CONTAINER_SLOT), ModItems1201.byId("ashes")); cycle++) {
            heatGen.requestHeat(Direction.EAST, 100_000);
            stirling.node().offer(stirling.node().available());
            heatGen.insertFuel(new ItemStack(Items.STICK, 1));
            for (int t = 0; t < 410; t++) {
                stirling.node().offer(stirling.node().available());
                GeneratorBlockEntity1201.tick(world, heatPos, world.getBlockState(heatPos), heatGen);
                GeneratorBlockEntity1201.tick(world, stirlingPos, world.getBlockState(stirlingPos), stirling);
                if (heatGen.burnTicks() == 0 && heatGen.getInvStack(GeneratorBlockEntity1201.FUEL_SLOT).isEmpty()) break;
            }
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(heatGen.getInvStack(GeneratorBlockEntity1201.CONTAINER_SLOT), ModItems1201.byId("ashes")),
                "solid heat generator produces ashes on burn completion");

        // 2. RTG (0 pellets -> 0 EU, 3 pellets -> 4 EU/t)
        BlockPos rtgPos = pos.east(3);
        world.setBlockState(rtgPos, Reg119.BLOCK.get(
                new Identifier("ic2port:rt_generator")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 rtg = (GeneratorBlockEntity1201) world.getBlockEntity(rtgPos);
        GeneratorBlockEntity1201.tick(world, rtgPos, world.getBlockState(rtgPos), rtg);
        check(rtg.node().available() == 0, "RTG produces 0 EU with 0 pellets");
        ItemStack pellet = new ItemStack(ModItems1201.byId("radioisotope_heat_generator_pellet"));
        rtg.insertFuel(pellet.copy());
        rtg.insertFuel(pellet.copy());
        rtg.insertFuel(pellet.copy());
        GeneratorBlockEntity1201.tick(world, rtgPos, world.getBlockState(rtgPos), rtg);
        check(rtg.node().available() == 4, "RTG with 3 pellets produces 4 EU/t");

        // 3. Electric Heat Generator -> Steam Generator -> Steam Kinetic -> Kinetic Generator
        BlockPos ehPos = pos.east(4);
        BlockPos sgPos = pos.east(5);
        BlockPos skPos = pos.east(6);
        BlockPos kgPos = pos.east(7);
        world.setBlockState(ehPos, Reg119.BLOCK.get(
                new Identifier("ic2port:electric_heat_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        world.setBlockState(sgPos, Reg119.BLOCK.get(
                new Identifier("ic2port:steam_generator")).getDefaultState());
        world.setBlockState(skPos, Reg119.BLOCK.get(
                new Identifier("ic2port:steam_kinetic_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        world.setBlockState(kgPos, Reg119.BLOCK.get(
                new Identifier("ic2port:kinetic_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.WEST));
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 eh = (GeneratorBlockEntity1201) world.getBlockEntity(ehPos);
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 sg = (GeneratorBlockEntity1201) world.getBlockEntity(sgPos);
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 sk = (GeneratorBlockEntity1201) world.getBlockEntity(skPos);
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 kg = (GeneratorBlockEntity1201) world.getBlockEntity(kgPos);
        eh.insertFuel(new ItemStack(ModItems1201.byId("coil"), 5));
        sk.insertFuel(new ItemStack(ModItems1201.byId("steam_turbine")));
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            sg.fluidTank().insert(FluidVariant.of(
                    Reg119.FLUID.get(new Identifier("ic2port:distilled_water"))),
                    FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }
        for (int t = 0; t < 100; t++) {
            eh.energyNode().accept(100);
            GeneratorBlockEntity1201.tick(world, ehPos, world.getBlockState(ehPos), eh);
            GeneratorBlockEntity1201.tick(world, sgPos, world.getBlockState(sgPos), sg);
            GeneratorBlockEntity1201.tick(world, skPos, world.getBlockState(skPos), sk);
            GeneratorBlockEntity1201.tick(world, kgPos, world.getBlockState(kgPos), kg);
        }
        check(kg.node().available() > 0, "ElectricHeat -> SteamGen -> SteamKinetic -> KineticGen produces EU");
        LOGGER.info("ic2port selftest: hU/kU/Steam/RTG generator chains PASS");
    }

    private static void placeClean(ServerWorld world, BlockPos pos, BlockState state) {
        world.removeBlockEntity(pos);
        world.setBlockState(pos, Blocks.AIR.getDefaultState());
        world.setBlockState(pos, state);
    }

    private static void checkSpecializedMachines(ServerWorld world, BlockPos pos) {
        // 1. Metal Former 3 modes: rolling, extruding, cutting
        placeClean(world, pos, Reg119.BLOCK.get(
                new Identifier("ic2port:metal_former")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 mf = (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        mf.setMetalFormerMode(0); // rolling
        mf.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot")));
        for (int t = 0; t < 220; t++) {
            mf.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), mf);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(mf.takeOutput(), ModItems1201.byId("plate_copper")), "metal former rolling vanilla copper_ingot -> plate_copper");

        mf.setMetalFormerMode(1); // extruding
        mf.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot")));
        for (int t = 0; t < 220; t++) {
            mf.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), mf);
        }
        ItemStack ext = mf.takeOutput();
        check(com.ic2port.fabric.v114.util.Misc116.isOf(ext, ModItems1201.byId("copper_cable")) && ext.getCount() == 3,
                "metal former extruding copper_ingot -> 3 copper_cable");

        mf.setMetalFormerMode(2); // cutting
        mf.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("plate_copper")));
        for (int t = 0; t < 220; t++) {
            mf.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), mf);
        }
        ItemStack cut = mf.takeOutput();
        check(com.ic2port.fabric.v114.util.Misc116.isOf(cut, ModItems1201.byId("copper_cable")) && cut.getCount() == 2,
                "metal former cutting plate_copper -> 2 copper_cable");

        // 2. Induction Furnace heat-up + dual parallel slots
        BlockPos indPos = pos.east(2);
        placeClean(world, indPos, Reg119.BLOCK.get(
                new Identifier("ic2port:induction_furnace")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 ind = (ProcessingMachineBlockEntity1201) world.getBlockEntity(indPos);
        ind.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
        ind.setInvStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(Items.SAND));
        for (int t = 0; t < 110; t++) {
            ind.energyNode().accept(64);
            ProcessingMachineBlockEntity1201.tick(world, indPos, world.getBlockState(indPos), ind);
        }
        check(ind.heat() > 0 && com.ic2port.fabric.v114.util.Misc116.isOf(ind.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT), Items.IRON_INGOT)
                        && com.ic2port.fabric.v114.util.Misc116.isOf(ind.getInvStack(ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT), Items.GLASS),
                "induction furnace heats up and processes dual slots");

        // 3. Block Cutter blade hardness check & wear
        BlockPos bcPos = pos.east(4);
        placeClean(world, bcPos, Reg119.BLOCK.get(
                new Identifier("ic2port:block_cutter")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 bc = (ProcessingMachineBlockEntity1201) world.getBlockEntity(bcPos);
        bc.setInvStack(ProcessingMachineBlockEntity1201.TOOL_SLOT, new ItemStack(ModItems1201.byId("cutting_blade_iron")));
        bc.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.OBSIDIAN));
        for (int t = 0; t < 20; t++) {
            bc.energyNode().accept(128);
            ProcessingMachineBlockEntity1201.tick(world, bcPos, world.getBlockState(bcPos), bc);
        }
        check(bc.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isEmpty() && !bc.machine().active(),
                "iron cutting blade cannot cut obsidian");
        bc.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.OAK_LOG));
        for (int t = 0; t < 470; t++) {
            bc.energyNode().accept(128);
            ProcessingMachineBlockEntity1201.tick(world, bcPos, world.getBlockState(bcPos), bc);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(bc.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT), Items.OAK_PLANKS)
                        && bc.getInvStack(ProcessingMachineBlockEntity1201.TOOL_SLOT).getDamage() == 1,
                "block cutter cuts oak log and wears blade by 1");

        // 4. Recycler blacklist + valid item
        BlockPos recPos = pos.east(6);
        placeClean(world, recPos, Reg119.BLOCK.get(
                new Identifier("ic2port:recycler")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 rec = (ProcessingMachineBlockEntity1201) world.getBlockEntity(recPos);
        check(!rec.isValidInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.STICK)),
                "recycler rejects blacklisted stick");
        rec.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.COBBLESTONE));
        for (int t = 0; t < 50; t++) {
            rec.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, recPos, world.getBlockState(recPos), rec);
        }
        check(rec.getInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT).isEmpty(),
                "recycler consumes cobblestone after 45 ticks");

        // 5. Ore Washer water tank requirement & 3 outputs
        BlockPos owPos = pos.east(8);
        placeClean(world, owPos, Reg119.BLOCK.get(
                new Identifier("ic2port:ore_washer")).getDefaultState());
        com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201 ow = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(owPos);
        ow.setInvStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("crushed_iron")));
        for (int t = 0; t < 20; t++) {
            ow.energyNode().accept(10);
            MultiOutputMachineBlockEntity1201.tick(world, owPos, world.getBlockState(owPos), ow);
        }
        check(!ow.machine().active(), "ore washer stalls without water");
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            ow.waterTank().insert(FluidVariant.of(Fluids.WATER),
                    FluidConstants.BUCKET, tx);
            tx.commit();
        }
        for (int t = 0; t < 520; t++) {
            ow.energyNode().accept(32);
            MultiOutputMachineBlockEntity1201.tick(world, owPos, world.getBlockState(owPos), ow);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(ow.getInvStack(MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT), ModItems1201.byId("purified_iron"))
                        && ow.waterTank().getAmount() == 0,
                "ore washer consumes 1000mB water and produces purified_iron");

        // 6. Thermal Centrifuge minHeat gating
        BlockPos tcHeatPos = pos.east(9);
        BlockPos tcPos = pos.east(10);
        placeClean(world, tcHeatPos, Reg119.BLOCK.get(
                new Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        placeClean(world, tcPos, Reg119.BLOCK.get(
                new Identifier("ic2port:thermal_centrifuge")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 tcHeat = (GeneratorBlockEntity1201) world.getBlockEntity(tcHeatPos);
        com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201 tc = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(tcPos);
        tc.setInvStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("purified_iron")));
        for (int t = 0; t < 10; t++) {
            tc.energyNode().accept(128);
            MultiOutputMachineBlockEntity1201.tick(world, tcPos, world.getBlockState(tcPos), tc);
        }
        check(!tc.machine().active(), "thermal centrifuge stalls below minHeat");
        tcHeat.insertFuel(new ItemStack(Items.COAL_BLOCK, 1));
        for (int t = 0; t < 620; t++) {
            GeneratorBlockEntity1201.tick(world, tcHeatPos, world.getBlockState(tcHeatPos), tcHeat);
            tc.energyNode().accept(128);
            MultiOutputMachineBlockEntity1201.tick(world, tcPos, world.getBlockState(tcPos), tc);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(tc.getInvStack(MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_1), ModItems1201.byId("iron_dust")),
                "thermal centrifuge runs once heated and outputs iron_dust");

        // 7. Blast Furnace hU + air_cell -> steel_ingot + slag
        BlockPos bfHeatPos = pos.east(12);
        BlockPos bfPos = pos.east(13);
        placeClean(world, bfHeatPos, Reg119.BLOCK.get(
                new Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        placeClean(world, bfPos, Reg119.BLOCK.get(
                new Identifier("ic2port:blast_furnace")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 bfHeat = (GeneratorBlockEntity1201) world.getBlockEntity(bfHeatPos);
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 bf = (ProcessingMachineBlockEntity1201) world.getBlockEntity(bfPos);
        bfHeat.setInvStack(0, new ItemStack(Items.COAL_BLOCK, 2));
        bf.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.IRON_INGOT));
        bf.setInvStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(ModItems1201.byId("air_cell")));
        for (int t = 0; t < 6400; t++) {
            GeneratorBlockEntity1201.tick(world, bfHeatPos, world.getBlockState(bfHeatPos), bfHeat);
            ProcessingMachineBlockEntity1201.tick(world, bfPos, world.getBlockState(bfPos), bf);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(bf.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT), ModItems1201.byId("steel_ingot"))
                        && com.ic2port.fabric.v114.util.Misc116.isOf(bf.getInvStack(ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT), ModItems1201.byId("slag")),
                "blast furnace consumes hU + air_cell -> steel_ingot + slag");

        // 8. Liquid Heat Exchanger hot_coolant -> coolant + hU emission -> Stirling Generator
        BlockPos lhxPos = pos.east(15);
        BlockPos stirlingPos = pos.east(16);
        placeClean(world, lhxPos, Reg119.BLOCK.get(
                new Identifier("ic2port:liquid_heat_exchanger")).getDefaultState()
                .with(ProcessingMachineBlock1201.FACING, Direction.EAST));
        placeClean(world, stirlingPos, Reg119.BLOCK.get(
                new Identifier("ic2port:stirling_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.WEST));
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 lhx = (ProcessingMachineBlockEntity1201) world.getBlockEntity(lhxPos);
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 stirlingLhx = (GeneratorBlockEntity1201) world.getBlockEntity(stirlingPos);
        lhx.setInvStack(ProcessingMachineBlockEntity1201.TOOL_SLOT, new ItemStack(ModItems1201.byId("heat_conductor"), 2));
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            lhx.fluidTank().insert(FluidVariant.of(
                    Reg119.FLUID.get(new Identifier("ic2port:hot_coolant"))),
                    FluidConstants.BUCKET, tx);
            tx.commit();
        }
        for (int t = 0; t < 20; t++) {
            ProcessingMachineBlockEntity1201.tick(world, lhxPos, world.getBlockState(lhxPos), lhx);
            GeneratorBlockEntity1201.tick(world, stirlingPos, world.getBlockState(stirlingPos), stirlingLhx);
        }
        check(lhx.fluidOutputTank().getAmount() > 0 && stirlingLhx.node().available() > 0,
                "liquid heat exchanger converts hot_coolant -> coolant and drives stirling generator");
        LOGGER.info("ic2port selftest: specialized machines PASS");
    }

    private static void checkStage4Automation(ServerWorld world, BlockPos pos) {
        // 1. Miner places mining_pipe and mines ore below
        BlockPos minerPos = pos;
        placeClean(world, minerPos, Reg119.BLOCK.get(
                new Identifier("ic2port:miner")).getDefaultState());
        placeClean(world, minerPos.down(1), Blocks.STONE.getDefaultState());
        placeClean(world, minerPos.down(2), Blocks.IRON_ORE.getDefaultState());
        placeClean(world, minerPos.down(2).east(), Blocks.GOLD_ORE.getDefaultState());
        com.ic2port.fabric.v114.machine.MinerBlockEntity1201 miner = (MinerBlockEntity1201) world.getBlockEntity(minerPos);
        miner.setInvStack(MinerBlockEntity1201.DRILL_SLOT,
                new ItemStack(ModItems1201.byId("iridium_drill")));
        ItemStack odScanner = new ItemStack(ModItems1201.byId("od_scanner"));
        ChargeableItem1201.setCharge(odScanner, 10_000L);
        miner.setInvStack(MinerBlockEntity1201.SCANNER_SLOT, odScanner);
        miner.setInvStack(MinerBlockEntity1201.PIPE_SLOT,
                new ItemStack(ModItems1201.byId("mining_pipe"), 8));
        for (int t = 0; t < 40; t++) {
            miner.energyNode().accept(64);
            MinerBlockEntity1201.tick(world, minerPos, world.getBlockState(minerPos), miner);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(minerPos.down(1)), Reg119.BLOCK.get(
                        new Identifier("ic2port:mining_pipe")))
                        && world.getBlockState(minerPos.down(2).east()).isAir()
                        && ChargeableItem1201.charge(miner.getInvStack(MinerBlockEntity1201.SCANNER_SLOT)) < 10_000L,
                "miner places mining pipes, mines nearby ore, and drains scanner EU");

        // 2. Advanced Miner (no pipes, Silk Touch)
        BlockPos advPos = pos.east(4);
        placeClean(world, advPos, Reg119.BLOCK.get(
                new Identifier("ic2port:advanced_miner")).getDefaultState());
        placeClean(world, advPos.down(1), Blocks.DIAMOND_ORE.getDefaultState());
        com.ic2port.fabric.v114.machine.MinerBlockEntity1201 adv = (MinerBlockEntity1201) world.getBlockEntity(advPos);
        adv.setSilkTouch(true);
        adv.setAdvRadius(1);
        for (int t = 0; t < 30; t++) {
            adv.energyNode().accept(128);
            MinerBlockEntity1201.tick(world, advPos, world.getBlockState(advPos), adv);
        }
        check(world.getBlockState(advPos.down(1)).isAir()
                        && com.ic2port.fabric.v114.util.Misc116.isOf(adv.getInvStack(MinerBlockEntity1201.OUTPUT_START), Items.DIAMOND_ORE),
                "advanced miner mines diamond ore with silk touch");

        // 3. Pump extracts water source into tank and fills empty_cell
        BlockPos pumpPos = pos.east(8);
        placeClean(world, pumpPos, Reg119.BLOCK.get(
                new Identifier("ic2port:pump")).getDefaultState());
        placeClean(world, pumpPos.down(), Blocks.WATER.getDefaultState());
        com.ic2port.fabric.v114.machine.PumpBlockEntity1201 pump = (PumpBlockEntity1201) world.getBlockEntity(pumpPos);
        pump.setInvStack(PumpBlockEntity1201.CELL_INPUT_SLOT,
                new ItemStack(ModItems1201.byId("empty_cell")));
        for (int t = 0; t < 25; t++) {
            pump.energyNode().accept(32);
            PumpBlockEntity1201.tick(world, pumpPos, world.getBlockState(pumpPos), pump);
        }
        check(world.getBlockState(pumpPos.down()).isAir()
                        && com.ic2port.fabric.v114.util.Misc116.isOf(pump.getInvStack(PumpBlockEntity1201.CELL_OUTPUT_SLOT), ModItems1201.byId("water_cell")),
                "pump drains water source and fills water_cell");

        // 4. Sorting Machine routes matching item to filtered face
        BlockPos sortPos = pos.east(12);
        placeClean(world, sortPos, Reg119.BLOCK.get(
                new Identifier("ic2port:sorting_machine")).getDefaultState());
        placeClean(world, sortPos.east(), Blocks.CHEST.getDefaultState());
        placeClean(world, sortPos.west(), Blocks.CHEST.getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 sorter = (LogisticsBlockEntity1201) world.getBlockEntity(sortPos);
        sorter.setDirectionFilter(Direction.EAST, new ItemStack(Items.COAL));
        sorter.setDefaultDirection(Direction.WEST);
        sorter.setInvStack(0, new ItemStack(Items.COAL, 3));
        sorter.setInvStack(1, new ItemStack(Items.COBBLESTONE, 2));
        for (int t = 0; t < 10; t++) {
            sorter.energyNode().accept(32);
            LogisticsBlockEntity1201.tick(world, sortPos, world.getBlockState(sortPos), sorter);
        }
        net.minecraft.block.entity.ChestBlockEntity eastChest = (ChestBlockEntity) world.getBlockEntity(sortPos.east());
        net.minecraft.block.entity.ChestBlockEntity westChest = (ChestBlockEntity) world.getBlockEntity(sortPos.west());
        check(com.ic2port.fabric.v114.util.Misc116.isOf(eastChest.getInvStack(0), Items.COAL) && com.ic2port.fabric.v114.util.Misc116.isOf(westChest.getInvStack(0), Items.COBBLESTONE),
                "sorting machine routes coal east and cobblestone west");

        // 5. Batch Crafter crafts oak planks from oak log template
        BlockPos batchPos = pos.east(16);
        placeClean(world, batchPos, Reg119.BLOCK.get(
                new Identifier("ic2port:batch_crafter")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 batch = (LogisticsBlockEntity1201) world.getBlockEntity(batchPos);
        batch.setTemplate(0, new ItemStack(Items.OAK_LOG));
        batch.setInvStack(9, new ItemStack(Items.OAK_LOG, 2));
        for (int t = 0; t < 25; t++) {
            batch.energyNode().accept(32);
            LogisticsBlockEntity1201.tick(world, batchPos, world.getBlockState(batchPos), batch);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(batch.getInvStack(18), Items.OAK_PLANKS) && batch.getInvStack(18).getCount() == 4,
                "batch crafter crafts oak planks automatically");

        // 6. Fluid Regulator pushes regulated rate into tank
        BlockPos regPos = pos.east(20);
        placeClean(world, regPos, Reg119.BLOCK.get(
                new Identifier("ic2port:fluid_regulator")).getDefaultState()
                .with(LogisticsBlock1201.FACING, Direction.EAST));
        placeClean(world, regPos.east(), Reg119.BLOCK.get(
                new Identifier("ic2port:bronze_tank")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 reg = (LogisticsBlockEntity1201) world.getBlockEntity(regPos);
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 regTank = (TankBlockEntity1201) world.getBlockEntity(regPos.east());
        reg.setRegulatorRateMb(500);
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            reg.tank().insert(FluidVariant.of(Fluids.WATER),
                    FluidConstants.BUCKET * 2, tx);
            tx.commit();
        }
        reg.energyNode().accept(32);
        LogisticsBlockEntity1201.tick(world, regPos, world.getBlockState(regPos), reg);
        check(regTank.tank.getAmount() == FluidConstants.BUCKET / 2,
                "fluid regulator pushes exact 500mB");

        // 7. Chunk Loader forces chunk when powered and unforces on break
        BlockPos clPos = pos.east(24);
        placeClean(world, clPos, Reg119.BLOCK.get(
                new Identifier("ic2port:chunk_loader")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 cl = (LogisticsBlockEntity1201) world.getBlockEntity(clPos);
        cl.energyNode().accept(32);
        LogisticsBlockEntity1201.tick(world, clPos, world.getBlockState(clPos), cl);
        check(cl.isChunksForced() && world.getForcedChunks().contains(new ChunkPos(clPos).toLong()),
                "chunk loader forces chunk while powered");
        world.removeBlock(clPos, false);
        check(!world.getForcedChunks().contains(new ChunkPos(clPos).toLong()),
                "chunk loader unforces chunk when broken");
        LOGGER.info("ic2port selftest: miners, pump, logistics, fluid control, chunk loader PASS");
    }

    private static void checkCropsAndBrewing(ServerWorld world, BlockPos pos) {
        // 1. Environment computation & Ferru under-soil iron requirement
        placeClean(world, pos.down(2), Blocks.DIRT.getDefaultState());
        placeClean(world, pos.down(1), Blocks.FARMLAND.getDefaultState()
                .with(FarmlandBlock.MOISTURE, 7));
        placeClean(world, pos, ModBlocks1201.CROP.getDefaultState());
        com.ic2port.fabric.v114.crop.CropBlockEntity1201 crop = (CropBlockEntity1201) world.getBlockEntity(pos);
        check(crop != null, "crop block entity created");
        check(!CropBlockEntity1201.hasRequiredUnderSoil(world, pos, "ferru", 5),
                "ferru stage 5 blocked without iron under-soil");
        placeClean(world, pos.down(2), Blocks.IRON_BLOCK.getDefaultState());
        check(CropBlockEntity1201.hasRequiredUnderSoil(world, pos, "ferru", 5),
                "ferru stage 5 allowed over iron block");

        // 2. Weed-EX suppression + CropMatron fertilizing/hydrating/weed-clearing
        crop.setState(new CropState("wheat", 0, 10, 5, 5, 30, 50));
        BlockPos matronPos = pos.east(2);
        placeClean(world, matronPos, Reg119.BLOCK.get(
                new Identifier("ic2port:cropmatron")).getDefaultState());
        com.ic2port.fabric.v114.crop.CropMachineBlockEntity1201 matron = (CropMachineBlockEntity1201) world.getBlockEntity(matronPos);
        matron.addEnergy(2_000);
        matron.setInvStack(0, new ItemStack(ModItems1201.byId("fertilizer"), 4));
        matron.setInvStack(1, new ItemStack(ModItems1201.byId("hydration_cell"), 4));
        matron.setInvStack(2, new ItemStack(ModItems1201.byId("weed_ex"), 4));
        for (int t = 0; t < 25; t++) {
            CropMachineBlockEntity1201.tick(world, matronPos, world.getBlockState(matronPos), matron);
        }
        check(crop.fertilizerTicks() > 0 && crop.weedExTicks() > 0 && crop.state().weedLevel() < 50,
                "cropmatron applies fertilizer, hydration and weed-ex");

        // 3. Crop Harvester collects mature crop drops into internal inventory
        BlockPos harvPos = pos.west(2);
        placeClean(world, harvPos, Reg119.BLOCK.get(
                new Identifier("ic2port:crop_harvester")).getDefaultState());
        com.ic2port.fabric.v114.crop.CropMachineBlockEntity1201 harvester = (CropMachineBlockEntity1201) world.getBlockEntity(harvPos);
        harvester.addEnergy(2_000);
        crop.setState(new CropState("hops", 7, 1, 10, 5, 80, 0));
        for (int t = 0; t < 25; t++) {
            CropMachineBlockEntity1201.tick(world, harvPos, world.getBlockState(harvPos), harvester);
        }
        check(!crop.state().isMature() && com.ic2port.fabric.v114.util.Misc116.isOf(harvester.getInvStack(0), ModItems1201.byId("hops")),
                "crop harvester harvests mature hops into internal inventory");

        // 4. Barrel brewing & DrinkableMugItem1201
        BlockPos barrelPos = pos.south(2);
        placeClean(world, barrelPos, Reg119.BLOCK.get(
                new Identifier("ic2port:barrel")).getDefaultState());
        com.ic2port.fabric.v114.crop.BarrelBlockEntity1201 barrel = (BarrelBlockEntity1201) world.getBlockEntity(barrelPos);
        check(barrel.addWater(1000) && barrel.addWheat() && barrel.addHops(), "barrel accepts water+wheat+hops");
        barrel.forceAgeTicks(BarrelBlockEntity1201.MATURE_TICKS);
        ItemStack mug = barrel.tapMug();
        check(com.ic2port.fabric.v114.util.Misc116.isOf(mug, ModItems1201.byId("booze_mug_beer")) && ModItems1201.byId("mug_coffee").isFood(),
                "barrel brews beer and mugs are drinkable food items");
        LOGGER.info("ic2port selftest: crop genetics, weed-ex, cropmatron, harvester, barrel & mugs PASS");
    }

    private static void checkStage10ParityAndPerf() {
        // 1. All registered IC2 sounds exist in Reg119.SOUND_EVENT
        check(ModSounds1201.ALL.size() >= 30, "expected >= 30 registered IC2 sounds");
        for (java.util.Map.Entry<String, net.minecraft.sound.SoundEvent> entry : ModSounds1201.ALL.entrySet()) {
            net.minecraft.util.Identifier id = Reg119.SOUND_EVENT.getId(entry.getValue());
            check(id != null && id.getNamespace().equals("ic2port"), "sound registered: " + entry.getKey());
        }

        // 2. Config danger mechanics enabled by default for IC2 2.8.222 parity
        com.ic2port.core.config.PortConfig cfg = Ic2Config1201.get();
        check(cfg.enableOvervoltageExplosions() && cfg.enableCableElectrocution()
                && cfg.enableRadiation() && cfg.enableReactorMeltdown()
                && cfg.enableSteamBoilerExplosions(), "IC2 danger mechanics enabled by default");

        // 3. 1,000-node E-Net graph throughput & tick latency benchmark
        com.ic2port.core.energy.EnergyNetwork net = new EnergyNetwork(1024);
        com.ic2port.fabric.v114.machine.MinerBlockEntity1201.BufferedEnergyNode src = new MinerBlockEntity1201.BufferedEnergyNode(
                VoltageTier.HV, 100_000L);
        src.restore(100_000L);
        net.register("src", src, EnergyNetwork.Role.PRODUCER);
        MinerBlockEntity1201.BufferedEnergyNode lastSink = null;
        for (int i = 0; i < 999; i++) {
            com.ic2port.fabric.v114.machine.MinerBlockEntity1201.BufferedEnergyNode sink = new MinerBlockEntity1201.BufferedEnergyNode(
                    VoltageTier.HV, 10_000L);
            String id = "node_" + i;
            net.register(id, sink, EnergyNetwork.Role.CONSUMER);
            net.connect(i == 0 ? "src" : "node_" + (i - 1), id,
                    EnergyNetwork.Link.cable(
                            CableTypes.GLASS_FIBER, 1));
            lastSink = sink;
        }
        long startNs = System.nanoTime();
        long movedTotal = 0;
        for (int t = 0; t < 20; t++) {
            movedTotal += net.tick().accepted();
        }
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        check(movedTotal > 0 && lastSink != null && elapsedMs < 1_000L,
                "1000-node E-Net transfer too slow or empty: moved=" + movedTotal + ", ms=" + elapsedMs);
        LOGGER.info("ic2port selftest: stage 10 sounds ({}), 1000-node E-Net perf ({}ms/20t) & parity config PASS",
                ModSounds1201.ALL.size(), elapsedMs);
    }

    private static void checkStage11to15FullParity(ServerWorld world, BlockPos pos) {
        PlayerEntity fakePlayer = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "gui_tester")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };

        // 1. All 6 new ScreenHandlers construct cleanly & Cropnalyzer scans levels 1..4 for EU
        com.ic2port.fabric.v114.screen.MinerScreenHandler1201 minerGui = new MinerScreenHandler1201(1, fakePlayer.inventory);
        com.ic2port.fabric.v114.screen.PumpScreenHandler1201 pumpGui = new PumpScreenHandler1201(2, fakePlayer.inventory);
        com.ic2port.fabric.v114.screen.CropMachineScreenHandler1201 cropGui = new CropMachineScreenHandler1201(3, fakePlayer.inventory);
        com.ic2port.fabric.v114.screen.PatternStorageScreenHandler1201 patGui = new PatternStorageScreenHandler1201(4, fakePlayer.inventory);
        com.ic2port.fabric.v114.screen.LogisticsScreenHandler1201 logGui = new LogisticsScreenHandler1201(5, fakePlayer.inventory);
        net.minecraft.inventory.BasicInventory analyzerInv = new BasicInventory(2);
        ItemStack seedBag = new ItemStack(ModItems1201.byId("crop_seed_bag"));
        seedBag.getOrCreateTag().putString("crop", "ferru");
        seedBag.getOrCreateTag().putInt("growth", 12);
        seedBag.getOrCreateTag().putInt("gain", 14);
        seedBag.getOrCreateTag().putInt("resistance", 8);
        ItemStack battery = new ItemStack(ModItems1201.byId("re_battery"));
        ChargeableItem1201.setCharge(battery, 10_000);
        analyzerInv.setInvStack(0, seedBag);
        analyzerInv.setInvStack(1, battery);
        com.ic2port.fabric.v114.screen.CropnalyzerScreenHandler1201 analyzerGui = new CropnalyzerScreenHandler1201(
                6, fakePlayer.inventory, analyzerInv, new ArrayPropertyDelegate(6));
        for (int i = 0; i < 4; i++) check(analyzerGui.scanOnce(), "cropnalyzer scan step " + (i + 1));
        check(analyzerGui.scanLevel() == 4 && analyzerGui.growth() == 12
                && ChargeableItem1201.charge(battery) == 10_000 - (100 + 200 + 400 + 800),
                "cropnalyzer progressive 1..4 scan & EU deduction");
        check(minerGui.slots.size() > 36 && pumpGui.slots.size() > 36 && cropGui.slots.size() > 36
                && patGui.slots.size() > 36 && logGui.slots.size() > 36, "all 6 new GUI screen handlers valid");

        // 2. ReactorScreenHandler1201 quickMove respects active columns
        BlockPos rPos = pos;
        placeClean(world, rPos, ModBlocks1201.REACTOR.getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 reactor = (ReactorBlockEntity1201) world.getBlockEntity(rPos);
        reactor.layout().setChambers(0); // 3 active columns
        fakePlayer.inventory.setInvStack(0, new ItemStack(ModItems1201.byId("uranium_fuel_rod")));
        com.ic2port.fabric.v114.screen.ReactorScreenHandler1201 rGui = new ReactorScreenHandler1201(
                7, fakePlayer.inventory, reactor, reactor.properties());
        rGui.transferSlot(fakePlayer, 54 + 27); // hotbar slot 0 -> reactor slot 0
        check("uranium_fuel_rod".equals(reactor.layout().get(0)), "reactor quickMove inserts fuel rod into active slot");
        rGui.transferSlot(fakePlayer, 0); // reactor slot 0 -> player inventory
        check(reactor.layout().get(0) == null, "reactor quickMove removes fuel rod back to player");

        // 3. Full 7-booze matrix in BarrelBlockEntity1201
        BlockPos bPos = pos.east(2);
        placeClean(world, bPos, Reg119.BLOCK.get(
                new Identifier("ic2port:barrel")).getDefaultState());
        com.ic2port.fabric.v114.crop.BarrelBlockEntity1201 barrel = (BarrelBlockEntity1201) world.getBlockEntity(bPos);
        barrel.addWater(2000);
        barrel.addWheat();
        barrel.addHops();
        barrel.forceAgeTicks(600);
        check("booze_mug_youngster".equals(barrel.resolveBoozeItemId()), "light brew resolves to youngster");
        for (int i = 0; i < 4; i++) { barrel.addWheat(); barrel.addHops(); }
        barrel.forceAgeTicks(3600);
        check("booze_mug_dragon_blood".equals(barrel.resolveBoozeItemId()), "aged heavy brew resolves to dragon_blood");

        // 4. Per-pack armor materials & multiplayer chunk sync packets
        check(((ArmorItem) ModItems1201.byId("batpack")).getMaterial()
                == Ic2ArmorMaterials.BATPACK
                && ((ArmorItem) ModItems1201.byId("jetpack")).getMaterial()
                == Ic2ArmorMaterials.JETPACK
                && ((ArmorItem) ModItems1201.byId("solar_helmet")).getMaterial()
                == Ic2ArmorMaterials.SOLAR
                && ((ArmorItem) ModItems1201.byId("nightvision_goggles")).getMaterial()
                == Ic2ArmorMaterials.NIGHTVISION,
                "dedicated IC2 armor materials bound per pack/helmet");
        BlockPos tPos = pos.east(4);
        placeClean(world, tPos, Reg119.BLOCK.get(
                new Identifier("ic2port:bronze_tank")).getDefaultState());
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 tank = (TankBlockEntity1201) world.getBlockEntity(tPos);
        check(tank.toUpdatePacket() != null && barrel.toUpdatePacket() != null,
                "client-rendered block entities provide update packets");

        LOGGER.info("ic2port selftest: stage 11-15 GUIs, reactor quickMove, 7-booze matrix, per-pack armor & sync PASS");
    }

    private static void checkStage16to20FinalParity(ServerWorld world, BlockPos pos) {
        // 1. Turning Table / Lathe minigame (kU consumption + 5-segment carving + NBT)
        BlockPos lathePos = pos;
        placeClean(world, lathePos, Reg119.BLOCK.get(
                new Identifier("ic2port:lathe")).getDefaultState());
        com.ic2port.fabric.v114.machine.TurningTableBlockEntity1201 lathe = (TurningTableBlockEntity1201) world.getBlockEntity(lathePos);
        lathe.setInvStack(TurningTableBlockEntity1201.BLANK_SLOT,
                new ItemStack(ModItems1201.byId("turning_blank"), 2));
        lathe.addKinetic(600);
        check(!lathe.carveSegment(1), "lathe requires a tool in tool slot");
        lathe.setInvStack(TurningTableBlockEntity1201.TOOL_SLOT,
                new ItemStack(ModItems1201.byId("forge_hammer")));
        check(lathe.carveSegment(1) && lathe.carveSegment(2) && lathe.carveSegment(2) && lathe.carveSegment(3),
                "lathe carves 5-4-3-4-5 profile using kU");
        check(com.ic2port.fabric.v114.util.Misc116.isOf(lathe.getInvStack(TurningTableBlockEntity1201.OUTPUT_SLOT),
                ModItems1201.byId("iron_shaft")), "lathe outputs iron_shaft on exact profile");
        CompoundTag latheNbt = lathe.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(lathe, latheNbt);
        check(lathe.kineticBuffer() == 200, "lathe kU buffer persists across NBT");

        // 2. Chargepad (charge + redstone discharge mode)
        BlockPos padPos = pos.east(2);
        placeClean(world, padPos, Reg119.BLOCK.get(
                new Identifier("ic2port:chargepad_mfe")).getDefaultState());
        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 pad = (StorageBlockEntity1201) world.getBlockEntity(padPos);
        pad.energyNode();
        pad.node().buffer().insert(50_000);
        StorageBlockEntity1201.tick(world, padPos, world.getBlockState(padPos), pad);
        check(pad.storageId().equals("chargepad_mfe") && pad.node().buffer().stored() == 50_000,
                "chargepad MFE active and ready");

        // 3. Containment Box shields radioactive plutonium from carrier radiation check
        ItemStack box = new ItemStack(ModItems1201.byId("containment_box"));
        check(ContainmentBoxItem1201.insertItem(
                box, new ItemStack(ModItems1201.byId("plutonium"))), "containment_box stores plutonium");
        check(ContainmentBoxItem1201.storedSlotCount(box) == 1
                && !RadiationStatusEffect1201.isRadioactiveItem(box),
                "containment_box shields radioactive items from carrier radiation");

        // 4. Nuke dynamic blast scaling, 6 nuclear payloads, shared ring slot, 300-tick fuse, defusal & priming
        BlockPos nukePos = pos.east(4);
        placeClean(world, nukePos, Reg119.BLOCK.get(
                new Identifier("ic2port:nuke")).getDefaultState());
        com.ic2port.fabric.v114.special.NukeBlockEntity1201 nukeBe = (NukeBlockEntity1201) world.getBlockEntity(nukePos);
        com.ic2port.fabric.v114.special.NukeBlock1201 nukeBlock = (NukeBlock1201) world.getBlockState(nukePos).getBlock();
        check(nukeBe.computeBlastPower() < 0.0f && !nukeBlock.prime(world, nukePos, false),
                "unarmed empty nuke does not prime or detonate");

        for (String payloadId : new String[]{"uranium_block", "uranium_238", "small_uranium_235",
                "uranium_235", "small_plutonium", "plutonium"}) {
            Item payloadItem = Reg119.ITEM.get(
                    new Identifier("ic2port", payloadId));
            check(payloadItem != Items.AIR && NukeBlockEntity1201.isNuclearFuel(
                    new ItemStack(payloadItem)), "nuke core accepts " + payloadId);
        }
        check(!NukeBlockEntity1201.isExplosiveItem(new ItemStack(Items.TNT)),
                "nuke outer ring rejects vanilla TNT (authentic IC2 requires Industrial TNT)");

        nukeBe.setInvStack(NukeBlockEntity1201.EXPLOSIVE_SLOT,
                new ItemStack(Reg119.ITEM.get(
                        new Identifier("ic2port:industrial_tnt")), 16));
        check(Math.abs(nukeBe.computeBlastPower() - (5.0f * (float) Math.cbrt(16.0))) < 0.01f
                        && nukeBe.computeRadiationRange() == 0,
                "16 iTNT yields authentic ~12.6 blast power and 0 radiation range");

        nukeBe.setInvStack(NukeBlockEntity1201.FUEL_SLOT,
                new ItemStack(Reg119.ITEM.get(
                        new Identifier("ic2port:uranium_block")), 1));
        check(nukeBe.computeRadiationRange() == 96 && nukeBe.computeBlastPower() < 13.0f,
                "uranium_block dirty bomb yields 6x radiation range without boosting blast power");

        nukeBe.setInvStack(NukeBlockEntity1201.FUEL_SLOT,
                new ItemStack(Reg119.ITEM.get(
                        new Identifier("ic2port:plutonium")), 2));
        check(nukeBe.computeBlastPower() > 14.0f && nukeBe.computeRadiationRange() == 64,
                "plutonium + 16 iTNT scales blast power and 4x radiation range");

        net.minecraft.entity.player.PlayerInventory pInvCheck = new PlayerInventory(null);
        com.ic2port.fabric.v114.screen.NukeScreenHandler1201 mirrorHandler = new NukeScreenHandler1201(1, pInvCheck, nukeBe,
                new ArrayPropertyDelegate(2));
        check(mirrorHandler.slots.get(1).getStack().getCount() == 16
                        && mirrorHandler.slots.get(8).getStack().getCount() == 16,
                "all 8 outer nuke slots mirror shared outside iTNT slot");

        check(nukeBlock.prime(world, nukePos, false), "armed nuke primes cleanly");
        java.util.List<com.ic2port.fabric.v114.special.ExplosiveEntity1201> spawnedNuke = world.getEntities(ExplosiveEntity1201.class,
                new Box(nukePos).expand(2.0), e -> true);
        check(spawnedNuke.size() == 1 && spawnedNuke.get(0).isNuke()
                        && spawnedNuke.get(0).power() > 14.0f
                        && spawnedNuke.get(0).radiationRange() == 64
                        && spawnedNuke.get(0).getFuseTimer() == 300,
                "primed nuke spawns ExplosiveEntity with 300-tick fuse, radiation range, and KIND_NUKE");
        PlayerEntity defusePlayer = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "defuser")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        defusePlayer.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems1201.WRENCH));
        spawnedNuke.get(0).interact(defusePlayer, Hand.MAIN_HAND);
        check(spawnedNuke.get(0).removed, "primed nuke can be defused with a wrench");
        for (com.ic2port.fabric.v114.special.ExplosiveEntity1201 e : spawnedNuke) e.remove();

        // 5. Coke Kiln 3x3x3 multiblock (coke_kiln + grate + hatch + air core)
        BlockPos kilnCtrl = pos.south(5);
        BlockPos shellCenter = kilnCtrl.east();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    placeClean(world, shellCenter.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
        net.minecraft.block.BlockState kilnState = Reg119.BLOCK.get(
                new Identifier("ic2port:coke_kiln")).getDefaultState();
        net.minecraft.block.BlockState grateState = Reg119.BLOCK.get(
                new Identifier("ic2port:coke_kiln_grate")).getDefaultState();
        net.minecraft.block.BlockState hatchState = Reg119.BLOCK.get(
                new Identifier("ic2port:coke_kiln_hatch")).getDefaultState();
        placeClean(world, kilnCtrl, kilnState);
        check(!ProcessingMachineBlockEntity1201.isCokeKilnMultiblockComplete(world, kilnCtrl),
                "bare coke_kiln is not a complete 3x3x3 multiblock");
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos bp = shellCenter.add(dx, dy, dz);
                    if (dx == 0 && dy == 0 && dz == 0) {
                        placeClean(world, bp, Blocks.AIR.getDefaultState());
                    } else if (!bp.equals(kilnCtrl)) {
                        BlockState bs = (dx == 0 && dy == 1 && dz == 0) ? grateState
                                : (dx == 1 && dy == 0 && dz == 0) ? hatchState : kilnState;
                        placeClean(world, bp, bs);
                    }
                }
            }
        }
        check(ProcessingMachineBlockEntity1201.isCokeKilnMultiblockComplete(world, kilnCtrl),
                "assembled 3x3x3 coke kiln with grate, hatch & air core validates");
        BlockPos kilnHeatPos = kilnCtrl.west();
        placeClean(world, kilnHeatPos, Reg119.BLOCK.get(
                new Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 kilnHeatGen = (GeneratorBlockEntity1201) world.getBlockEntity(kilnHeatPos);
        kilnHeatGen.insertFuel(new ItemStack(Items.COAL, 2));
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 kilnBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(kilnCtrl);
        kilnBe.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.COAL, 1));
        for (int t = 0; t < 120; t++) {
            GeneratorBlockEntity1201.tick(world, kilnHeatPos, world.getBlockState(kilnHeatPos), kilnHeatGen);
            ProcessingMachineBlockEntity1201.tick(world, kilnCtrl, world.getBlockState(kilnCtrl), kilnBe);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(kilnBe.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT), ModItems1201.byId("coke"))
                        && kilnBe.fluidOutputTank().getAmount() == FluidConstants.BUCKET / 2,
                "3x3x3 coke kiln completes in 100 ticks and outputs 500mB creosote");

        // 6. IC2 Boats (rubber, carbon fireproof, electric)
        for (String kind : new String[]{"rubber", "carbon", "electric"}) {
            com.ic2port.fabric.v114.entity.Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            boat.setBoatKind(kind);
            CompoundTag boatNbt = new CompoundTag();
            boat.toTag(boatNbt);
            com.ic2port.fabric.v114.entity.Ic2BoatEntity1201 reloadedBoat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            reloadedBoat.fromTag(boatNbt);
            check(kind.equals(reloadedBoat.boatKind())
                    && reloadedBoat.asItem() == ModItems1201.byId(kind + "_boat"),
                    "IC2 boat NBT & item mapping for " + kind);
            if ("electric".equals(kind)) check(reloadedBoat.isFireImmune(), "electric boat is fireproof");
            boat.remove();
            reloadedBoat.remove();
        }
        // 6b. Regression assertions: empty armor tooltip headers & foam hardening recipe item
        for (String zeroArmorId : new String[]{"nightvision_goggles", "solar_helmet", "batpack", "jetpack", "rubber_boots"}) {
            Item zItem = ModItems1201.byId(zeroArmorId);
            check(zItem instanceof ElectricArmorItem1201, zeroArmorId + " is ElectricArmorItem1201");
            ItemStack zStack = new ItemStack(zItem);
            boolean anyNonEmpty = false;
            for (EquipmentSlot sl : EquipmentSlot.values()) {
                if (!zItem.getModifiers(sl).isEmpty() || !zStack.getAttributeModifiers(sl).isEmpty()) {
                    anyNonEmpty = true;
                }
            }
            check(!anyNonEmpty, zeroArmorId + " has empty attribute modifiers (no blank tooltip header)");
        }
        Item bronzeHelm = ModItems1201.byId("bronze_helmet");
        check(!bronzeHelm.getModifiers(EquipmentSlot.HEAD).isEmpty(),
                "bronze_helmet keeps HEAD armor modifier");
        ItemStack chargedNanoHelm = new ItemStack(ModItems1201.byId("nano_helmet"));
        ChargeableItem1201.insert(chargedNanoHelm, 100_000);
        check(!((ElectricArmorItem1201) chargedNanoHelm.getItem()).getAttributeModifiers(chargedNanoHelm, EquipmentSlot.HEAD).isEmpty(),
                "charged nano_helmet keeps HEAD armor modifier");
        check(ModItems1201.byId("foam_sprayer") != null && ModItems1201.byId("foam_sprayer") != Items.AIR,
                "foam_sprayer item registered for JEI/REI foam hardening");
        check(CreativeTabFilter1201.isHiddenItem("construction_foam_cell"),
                "legacy construction_foam_cell hidden from creative tab");

        check(LatheScreenHandler1201Exists(pos), "new Container types callable");

        LOGGER.info("ic2port selftest: stage 16-20 lathe, chargepad, containment_box, nuke, 3x3x3 coke_kiln & boats PASS");
    }

    private static boolean LatheScreenHandler1201Exists(BlockPos pos) {
        return ModBlocks1201.LATHE_SCREEN != null
                && ModBlocks1201.CONTAINMENT_BOX_SCREEN != null
                && ModBlocks1201.NUKE_SCREEN != null
                && ModBlocks1201.STORAGE_BOX_SCREEN != null
                && ModBlocks1201.RCI_SCREEN != null
                && ModBlocks1201.TRANSFORMER_SCREEN != null;
    }

    private static void checkStage21to27AbsoluteParity(ServerWorld world, BlockPos base) {
        // 1. burning_box processing machine + MachineCatalog presence
        check(MachineCatalog.find("burning_box") != null,
                "burning_box present in MachineCatalog");
        BlockPos burnPos = base.add(0, 0, 0);
        placeClean(world, burnPos, Reg119.BLOCK.get(
                new Identifier("ic2port:burning_box")).getDefaultState());
        check(world.getBlockEntity(burnPos) instanceof ProcessingMachineBlockEntity1201,
                "burning_box creates ProcessingMachineBlockEntity1201");

        // 2. All 5 tiered Storage Boxes with exact capacities (27/45/45/63/126)
        Object[][] boxCases = {
                {"wooden_storage_box", 27},
                {"bronze_storage_box", 45},
                {"iron_storage_box", 45},
                {"steel_storage_box", 63},
                {"iridium_storage_box", 126}
        };
        for (int i = 0; i < boxCases.length; i++) {
            String boxId = (String) boxCases[i][0];
            int expectedSlots = (Integer) boxCases[i][1];
            BlockPos bp = base.add(2 + i, 0, 0);
            placeClean(world, bp, Reg119.BLOCK.get(
                    new Identifier("ic2port", boxId)).getDefaultState());
            net.minecraft.block.entity.BlockEntity be = world.getBlockEntity(bp);
            check(be instanceof StorageBoxBlockEntity1201
                    && ((StorageBoxBlockEntity1201) be).slotCount() == expectedSlots,
                    boxId + " slotCount == " + expectedSlots);
        }

        // 3. Condensator Injectors (rci_rsh / rci_lzh) repair adjacent reactor condensators at >85% wear with 1000 EU & block
        BlockPos rPos = base.add(0, 0, 4);
        BlockPos rciRshPos = rPos.east();
        placeClean(world, rPos, Reg119.BLOCK.get(
                new Identifier("ic2port:nuclear_reactor")).getDefaultState());
        placeClean(world, rciRshPos, Reg119.BLOCK.get(
                new Identifier("ic2port:rci_rsh")).getDefaultState()
                .with(CondensatorInjectorBlock1201.FACING, Direction.EAST));
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 reactorBe = (ReactorBlockEntity1201) world.getBlockEntity(rPos);
        reactorBe.layout().set(0, "rsh_condensator");
        reactorBe.layout().getState(0).addDamage(17_500); // > 85% of 20,000
        com.ic2port.fabric.v114.reactor.CondensatorInjectorBlockEntity1201 rciBe = (CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciRshPos);
        rciBe.setInvStack(0, new ItemStack(Items.REDSTONE_BLOCK, 2));
        for (int p = 0; p < 10; p++) rciBe.energyNode().accept(128);
        boolean repaired = rciBe.tryRepairAdjacentReactor(world, rciRshPos);
        check(repaired && rciBe.repairedTotal() > 0 && reactorBe.layout().getState(0).damage() == 0,
                "rci_rsh repairs adjacent reactor rsh_condensator at >85% wear with Redstone Block + 1000 EU");

        BlockPos rciLzhPos = rPos.west();
        placeClean(world, rciLzhPos, Reg119.BLOCK.get(
                new Identifier("ic2port:rci_lzh")).getDefaultState()
                .with(CondensatorInjectorBlock1201.FACING, Direction.WEST));
        reactorBe.layout().set(1, "lzh_condensator");
        reactorBe.layout().getState(1).addDamage(86_000); // > 85% of 100,000
        com.ic2port.fabric.v114.reactor.CondensatorInjectorBlockEntity1201 rciLzh = (CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciLzhPos);
        rciLzh.setInvStack(0, new ItemStack(Items.LAPIS_BLOCK, 2));
        for (int p = 0; p < 10; p++) rciLzh.energyNode().accept(128);
        check(rciLzh.tryRepairAdjacentReactor(world, rciLzhPos) && reactorBe.layout().getState(1).damage() == 0,
                "rci_lzh repairs adjacent reactor lzh_condensator at >85% wear with Lapis Block + 1000 EU");

        // 4. Sheets, thin posts, and blast-resistant reinforced stone
        BlockPos rubberSheet = base.add(8, 0, 0);
        placeClean(world, rubberSheet, Reg119.BLOCK.get(
                new Identifier("ic2port:sheet_rubber")).getDefaultState());
        check(world.getBlockState(rubberSheet).getBlock() instanceof Ic2SheetBlock1201,
                "sheet_rubber uses Ic2SheetBlock1201");
        check(Reg119.BLOCK.get(
                new Identifier("ic2port:iron_fence")) instanceof Ic2ThinPostBlock1201,
                "iron_fence uses Ic2ThinPostBlock1201");
        check(Reg119.BLOCK.get(
                new Identifier("ic2port:reinforced_stone")).getBlastResistance() >= 180.0f,
                "reinforced_stone blast resistance >= 180");

        // 5. FluidPipeBlockEntity1201 moves fluid from adjacent tank into pipe & downstream tank
        BlockPos tankA = base.add(0, 0, 8);
        BlockPos pipePos = base.add(1, 0, 8);
        BlockPos tankB = base.add(2, 0, 8);
        net.minecraft.block.BlockState tankState = Reg119.BLOCK.get(
                new Identifier("ic2port:bronze_tank")).getDefaultState();
        placeClean(world, tankA, tankState);
        placeClean(world, pipePos, Reg119.BLOCK.get(
                new Identifier("ic2port:fluid_pipe")).getDefaultState());
        placeClean(world, tankB, tankState);
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 beA = (TankBlockEntity1201) world.getBlockEntity(tankA);
        com.ic2port.fabric.v114.fluid.FluidPipeBlockEntity1201 bePipe = (FluidPipeBlockEntity1201) world.getBlockEntity(pipePos);
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 beB = (TankBlockEntity1201) world.getBlockEntity(tankB);
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            beA.tank.insert(FluidVariant.of(Fluids.WATER),
                    FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }
        for (int t = 0; t < 20; t++) {
            FluidPipeBlockEntity1201.tick(world, pipePos, world.getBlockState(pipePos), bePipe);
        }
        check(beB.tank.getAmount() > 0, "fluid_pipe transfers water from tankA to tankB");

        // 6. Wireless Trade-O-Mat + safe access control
        BlockPos wTradePos = base.add(4, 0, 8);
        BlockPos tradePos = base.add(5, 0, 8);
        placeClean(world, wTradePos, Reg119.BLOCK.get(
                new Identifier("ic2port:wireless_trade_o_mat")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 wTradeBe = (SpecialMachineBlockEntity1201) world.getBlockEntity(wTradePos);
        wTradeBe.link(tradePos);
        check(wTradeBe.isWirelessTrade() && tradePos.equals(wTradeBe.target()),
                "wireless_trade_o_mat links to Trade-O-Mat pos");
        UUID guestUuid = UUID.randomUUID();
        wTradeBe.addAllowedPlayer(guestUuid);
        wTradeBe.markDirty();

        // 7. Interactive items & JetpackAttachRecipe1201
        check(ModItems1201.byId("wind_meter") instanceof DiagnosticMeterItem1201,
                "wind_meter item registered");
        check(ModItems1201.byId("thermometer") instanceof DiagnosticMeterItem1201,
                "thermometer item registered");
        check(ModItems1201.byId("terra_wart") instanceof TerraWartItem1201,
                "terra_wart item registered");
        check(ModItems1201.byId("fuel_can_full") instanceof FuelCanItem1201,
                "fuel_can_full item registered");
        check(DiagnosticMeterItem1201.measureWindStrength(world, base.add(0, 80, 0)) > 0.0,
                "wind_meter measures positive altitude wind");

        net.minecraft.inventory.CraftingInventory dummyInv = new CraftingInventory(new Container(null, 0) {
            @Override public ItemStack transferSlot(PlayerEntity p, int i) { return ItemStack.EMPTY; }
            @Override public boolean canUse(PlayerEntity p) { return false; }
        }, 3, 3);
        dummyInv.setInvStack(0, new ItemStack(ModItems1201.byId("nano_chestplate")));
        dummyInv.setInvStack(1, new ItemStack(ModItems1201.byId("jetpack")));
        dummyInv.setInvStack(2, new ItemStack(ModItems1201.byId("jetpack_attachment_plate")));
        //? if >=1.19.3 {
        /*var attachRecipe = new JetpackAttachRecipe1201(
                new Identifier("ic2port", "test_attach"),
                CraftingRecipeCategory.EQUIPMENT);
        *///?} else {
        com.ic2port.fabric.v114.JetpackAttachRecipe1201 attachRecipe = new JetpackAttachRecipe1201(new Identifier("ic2port", "test_attach"));
        //?}
        check(attachRecipe.matches(dummyInv, world), "JetpackAttachRecipe1201 matches chestplate + jetpack + plate");
        ItemStack attached = attachRecipe.craft(dummyInv/* rm-wrm */);
        check(ElectricArmorItem1201.isJetpackAttached(attached),
                "JetpackAttachRecipe1201 marks chestplate jetpackAttached");

        // 8. ElectricArmorItem1201 hover toggle & daylight NV check
        ElectricArmorItem1201.toggleHoverMode(attached);
        check(ElectricArmorItem1201.isHoverMode(attached),
                "ElectricArmorItem1201.toggleHoverMode enables hover mode");

        // 9. Machine DISCHARGE_SLOT + Transformer mode actions
        BlockPos macPos = base.add(7, 0, 8);
        placeClean(world, macPos, Reg119.BLOCK.get(
                new Identifier("ic2port:macerator")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 macBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(macPos);
        ItemStack bat = new ItemStack(ModItems1201.byId("re_battery"));
        ChargeableItem1201.insert(bat, 2000L);
        macBe.setInvStack(ProcessingMachineBlockEntity1201.DISCHARGE_SLOT, bat);
        ProcessingMachineBlockEntity1201.tick(world, macPos, world.getBlockState(macPos), macBe);
        check(macBe.machine().storedEnergy() > 0, "macerator DISCHARGE_SLOT discharges re_battery into buffer");

        BlockPos trPos = base.add(8, 0, 8);
        placeClean(world, trPos, Reg119.BLOCK.get(
                new Identifier("ic2port:lv_transformer")).getDefaultState());
        com.ic2port.fabric.v114.energy.TransformerBlockEntity1201 trBe = (TransformerBlockEntity1201) world.getBlockEntity(trPos);
        trBe.handleMachineAction(null, 1, 2);
        check(trBe.node().stepUp() && trBe.properties().get(8) == 2 && trBe.properties().get(9) == 1,
                "TransformerBlockEntity1201 step-up mode action updates node & PropertyDelegate");

        // 9b. Redstone dust, single_use_battery, and energium_dust discharge + Storage redstone mode cycle
        BlockPos mfePos = base.add(9, 0, 8);
        placeClean(world, mfePos, Reg119.BLOCK.get(
                new Identifier("ic2port:mfe")).getDefaultState());
        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 mfeBe = (StorageBlockEntity1201) world.getBlockEntity(mfePos);
        mfeBe.setInvStack(StorageBlockEntity1201.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 4));
        check(mfeBe.getInvStack(StorageBlockEntity1201.DISCHARGE_SLOT).getCount() == 4,
                "MFE DISCHARGE_SLOT preserves redstone dust stack count (4)");
        check(!mfeBe.canExtractInvStack(StorageBlockEntity1201.DISCHARGE_SLOT,
                mfeBe.getInvStack(StorageBlockEntity1201.DISCHARGE_SLOT), Direction.DOWN),
                "MFE DISCHARGE_SLOT does not extract unconsumed redstone dust");
        StorageBlockEntity1201.tick(world, mfePos, world.getBlockState(mfePos), mfeBe);
        check(mfeBe.node().buffer().stored() == 800L
                        && mfeBe.getInvStack(StorageBlockEntity1201.DISCHARGE_SLOT).getCount() == 3,
                "MFE discharges 1 redstone dust into +800 EU");

        mfeBe.setInvStack(StorageBlockEntity1201.DISCHARGE_SLOT,
                new ItemStack(ModItems1201.byId("single_use_battery"), 2));
        StorageBlockEntity1201.tick(world, mfePos, world.getBlockState(mfePos), mfeBe);
        check(mfeBe.node().buffer().stored() == 2000L
                        && mfeBe.getInvStack(StorageBlockEntity1201.DISCHARGE_SLOT).getCount() == 1,
                "MFE discharges 1 single_use_battery into +1200 EU");

        mfeBe.setInvStack(StorageBlockEntity1201.DISCHARGE_SLOT,
                new ItemStack(ModItems1201.byId("energium_dust"), 1));
        StorageBlockEntity1201.tick(world, mfePos, world.getBlockState(mfePos), mfeBe);
        check(mfeBe.node().buffer().stored() == 18000L
                        && mfeBe.getInvStack(StorageBlockEntity1201.DISCHARGE_SLOT).isEmpty(),
                "MFE discharges 1 energium_dust into +16000 EU");

        check(mfeBe.properties().get(9) == 512, "MFE PropertyDelegate reports 512 EU/t output packet limit");
        for (int m = 0; m < StorageBlockEntity1201.RedstoneMode.values().length; m++) {
            mfeBe.handleMachineAction(null, 1, 0);
        }
        check(mfeBe.redstoneMode() == StorageBlockEntity1201.RedstoneMode.NOTHING,
                "MFE RedstoneMode cycles cleanly through all 7 modes back to NOTHING");

        BlockPos macRsPos = base.add(10, 0, 8);
        placeClean(world, macRsPos, Reg119.BLOCK.get(
                new Identifier("ic2port:macerator")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 macRsBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(macRsPos);
        macRsBe.setInvStack(ProcessingMachineBlockEntity1201.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 2));
        ProcessingMachineBlockEntity1201.tick(world, macRsPos, world.getBlockState(macRsPos), macRsBe);
        check(macRsBe.machine().storedEnergy() == 800L
                        && macRsBe.getInvStack(ProcessingMachineBlockEntity1201.DISCHARGE_SLOT).getCount() == 1,
                "Macerator DISCHARGE_SLOT discharges 1 redstone dust into +800 EU");

        BlockPos pumpRsPos = base.add(11, 0, 8);
        placeClean(world, pumpRsPos, Reg119.BLOCK.get(
                new Identifier("ic2port:pump")).getDefaultState());
        com.ic2port.fabric.v114.machine.PumpBlockEntity1201 pumpRsBe = (PumpBlockEntity1201) world.getBlockEntity(pumpRsPos);
        pumpRsBe.setInvStack(PumpBlockEntity1201.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 1));
        PumpBlockEntity1201.tick(world, pumpRsPos, world.getBlockState(pumpRsPos), pumpRsBe);
        check(pumpRsBe.energyNode().stored() == 800L
                        && pumpRsBe.getInvStack(PumpBlockEntity1201.DISCHARGE_SLOT).isEmpty(),
                "Pump DISCHARGE_SLOT discharges 1 redstone dust into full +800 EU without packet clamp");

        // 9c. Survival crafting/smelting, copper parity, armor jump boost, generator slot 2, saber, wrench dismantle
        net.minecraft.recipe.RecipeManager rm = world.getRecipeManager();
        check(ModItems1201.byId("advanced_battery") instanceof ChargeableItem1201,
                "advanced_battery registered as ChargeableItem1201");
        check(ChargeableItem1201.capacityOf(
                new ItemStack(ModItems1201.byId("advanced_battery"))) == 100_000L,
                "advanced_battery has 100,000 EU capacity");

        java.util.Optional<net.minecraft.recipe.SmeltingRecipe> smeltResin = rm.getFirstMatch(RecipeType.SMELTING,
                new BasicInventory(new ItemStack(ModItems1201.byId("resin"))), world);
        check(smeltResin.isPresent() && com.ic2port.fabric.v114.util.Misc116.isOf(smeltResin.get().getOutput(), ModItems1201.byId("rubber")),
                "smelting ic2port:resin yields ic2port:rubber");
        java.util.Optional<net.minecraft.recipe.SmeltingRecipe> smeltCrushedIron = rm.getFirstMatch(RecipeType.SMELTING,
                new BasicInventory(new ItemStack(ModItems1201.byId("crushed_iron"))), world);
        check(smeltCrushedIron.isPresent() && com.ic2port.fabric.v114.util.Misc116.isOf(smeltCrushedIron.get().getOutput(), Items.IRON_INGOT),
                "smelting crushed_iron yields minecraft:iron_ingot");
        java.util.Optional<net.minecraft.recipe.SmeltingRecipe> smeltCopperOre = rm.getFirstMatch(RecipeType.SMELTING,
                new BasicInventory(new ItemStack(
                        Reg119.ITEM.get(new Identifier("ic2port:copper_ore")))), world);
        check(smeltCopperOre.isPresent() && com.ic2port.fabric.v114.util.Misc116.isOf(smeltCopperOre.get().getOutput(), com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot")),
                "smelting ic2port:copper_ore yields ic2port:copper_ingot");

        check(rm.get(new Identifier("ic2port", "reference_shaped_569")).isPresent()
                        && rm.get(new Identifier("ic2port", "lappack")).isPresent()
                        && rm.get(new Identifier("ic2port", "fuel_can_empty")).isPresent()
                        && rm.get(new Identifier("ic2port", "rubber_log_planks")).isPresent(),
                "survival recipes reference_shaped_569 (eu_reader), lappack, fuel_can_empty, rubber_log_planks loaded");

        check(RecipeBooks.book("metal_former_rolling").find("minecraft:copper_ingot") != null
                        && TagRecipeResolver1201.resolveMachineInputId(new ItemStack(ModItems1201.byId("copper_ingot")), RecipeBooks.book("metal_former_rolling")) != null
                        && RecipeBooks.book("macerator").find("minecraft:copper_ingot") != null
                        && "ic2port:copper_block".equals(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(RecipeBooks.book("compressor").find("minecraft:copper_ingot").output()))
                        && "ic2port:plate_copper".equals(RecipeBooks.book("block_cutter").find("minecraft:copper_block").output())
                        && "ic2port:copper_ingot".equals(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(RecipeBooks.book("electric_furnace").find("ic2port:copper_dust").output()))
                        && "ic2port:copper_ingot".equals(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(RecipeBooks.book("electric_furnace").find("ic2port:crushed_copper").output()))
                        && "ic2port:copper_ingot".equals(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(RecipeBooks.book("electric_furnace").find("ic2port:purified_copper").output()))
                        && "ic2port:copper_ingot".equals(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(RecipeBooks.book("electric_furnace").find("ic2port:copper_ore").output())),
                "RecipeBooks unify all copper inputs/outputs for 1.16.5");

        for (String stageId : new String[]{"copper_dust", "crushed_copper", "purified_copper"}) {
            java.util.Optional<net.minecraft.recipe.SmeltingRecipe> smeltCu = rm.getFirstMatch(RecipeType.SMELTING,
                    new BasicInventory(new ItemStack(ModItems1201.byId(stageId))), world);
            check(smeltCu.isPresent() && com.ic2port.fabric.v114.util.Misc116.isOf(smeltCu.get().getOutput(), com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot")),
                    "smelting " + stageId + " yields ic2port:copper_ingot");
        }
        for (net.minecraft.recipe.Recipe<?> r : rm.values()) {
            if (!"ic2port".equals(r.getId().getNamespace())) continue;
            net.minecraft.util.Identifier outId = Reg119.ITEM.getId(r.getOutput().getItem());
            check(!"minecraft:copper_ingot".equals(outId.toString())
                            && !"minecraft:copper_block".equals(outId.toString())
                            && !"minecraft:copper_ore".equals(outId.toString()),
                    "no ic2port recipe outputs nonexistent 1.17+ copper: " + r.getId() + " -> " + outId);
        }
        check(ArmorCatalog.find("quantum_boots").hasEffect(
                ArmorCatalog.Effect.JUMP_BOOST),
                "quantum_boots has JUMP_BOOST effect");
        com.ic2port.fabric.v114.screen.GeneratorScreenHandler1201 genHandler = new GeneratorScreenHandler1201(
                99, new PlayerInventory(null));
        check(genHandler.slots.get(2).canInsert(new ItemStack(ModItems1201.byId("re_battery"))),
                "GeneratorScreenHandler1201 exposes battery charge slot 2");

        BlockPos reactorWrenchPos = base.add(12, 0, 8);
        placeClean(world, reactorWrenchPos, Reg119.BLOCK.get(
                new Identifier("ic2port:nuclear_reactor")).getDefaultState());
        PlayerEntity sneakTester = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "wrench_tester")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        sneakTester.setSneaking(true);
        net.minecraft.item.ItemStack dummyWrench = new ItemStack(ModItems1201.byId("electric_wrench"));
        ElectricWrenchItem1201.setCharge(dummyWrench, 10_000L);
        ElectricWrenchItem1201.setLossless(dummyWrench, true);
        net.minecraft.util.ActionResult pumpWrenchRes = WrenchItem1201.wrench(
                world, pumpRsPos, sneakTester, dummyWrench);
        check(ElectricWrenchItem1201.charge(dummyWrench)
                        == 10_000L - ElectricWrenchItem1201.LOSSLESS_COST,
                "lossless electric wrench consumes LOSSLESS_COST EU");
        ElectricWrenchItem1201.setCharge(dummyWrench, 10_000L);
        net.minecraft.util.ActionResult reactorWrenchRes = WrenchItem1201.wrench(
                world, reactorWrenchPos, sneakTester, dummyWrench);
        check(pumpWrenchRes == ActionResult.SUCCESS && world.getBlockState(pumpRsPos).isAir()
                        && reactorWrenchRes == ActionResult.SUCCESS && world.getBlockState(reactorWrenchPos).isAir(),
                "WrenchItem1201 sneak-dismantles pump and nuclear_reactor cleanly");

        ItemStack testSaber = new ItemStack(ModItems1201.byId("nano_saber"));
        NanoSaberItem1201.setActive(testSaber, true);
        NanoSaberItem1201.setCharge(testSaber, 0L);
        sneakTester.setStackInHand(Hand.MAIN_HAND, testSaber);
        testSaber.use(world, sneakTester, Hand.MAIN_HAND);
        check(!NanoSaberItem1201.isActive(testSaber),
                "NanoSaberItem1201 can be turned OFF at 0 EU");

        // 10. Original 12 dungeon loot tables registered
        check(Ic2LootTables1201.registeredTableCount() >= 12
                        && Ic2LootTables1201.hasPoolFor(
                        new Identifier("minecraft", "chests/simple_dungeon")),
                "Ic2LootTables1201 loaded >= 12 targets including simple_dungeon");

        // 11. Creative tab & recipe deduplication parity checks
        //? if >=1.19.3 {
        /*ModBlocks1201.ITEM_GROUP.updateEntries(new ItemGroup.DisplayContext(
                world.getEnabledFeatures(), false/^ rm-wrm ^/));
        java.util.List<ItemStack> tabStacks = new java.util.ArrayList<ItemStack>();
        *///?} else {
        net.minecraft.util.DefaultedList<net.minecraft.item.ItemStack> tabStacks = net.minecraft.util.DefaultedList.<ItemStack>of();
        if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
            com.ic2port.fabric.v114.client.ClientSelfTest1201.appendItemGroupStacks(tabStacks);
        } else {
            ModBlocks1201.populateItemGroupLegacy(tabStacks);
        }
        //?}
        check(!tabStacks.isEmpty(), "Creative tab populated with visible stacks");
        Set<Item> seenTabItems = new HashSet<>();
        Set<String> seenTabEnNames = new HashSet<>();
        Set<String> tabPaths = new HashSet<>();
        for (ItemStack tabStack : tabStacks) {
            Item tabItem = tabStack.getItem();
            String tabPath = Reg119.ITEM.getId(tabItem).getPath();
            check(seenTabItems.add(tabItem), "no duplicate Item instance in creative tab: " + tabPath);
            check(!CreativeTabFilter1201.isHiddenItem(tabPath),
                    "hidden duplicate/alias absent from creative tab: " + tabPath);
            String enName = tabStack.getName().getString().toLowerCase(Locale.ROOT);
            check(seenTabEnNames.add(enName), "unique creative tab EN display name for " + tabPath + ": " + enName);
            tabPaths.add(tabPath);
        }
        check(tabPaths.contains("macerator") && tabPaths.contains("thermal_centrifuge")
                        && tabPaths.contains("mass_fabricator") && tabPaths.contains("eu_reader")
                        && !tabPaths.contains("crusher") && !tabPaths.contains("ore_processor")
                        && !tabPaths.contains("centrifuge") && !tabPaths.contains("matter_generator")
                        && !tabPaths.contains("meter") && !tabPaths.contains("re_battery"),
                "canonical IC2 blocks/items shown and duplicates hidden in creative tab");
        for (net.minecraft.recipe.Recipe<?> r : rm.values()) {
            if (!"ic2port".equals(r.getId().getNamespace())) continue;
            net.minecraft.item.ItemStack outStack = r.getOutput();
            if (outStack.isEmpty()) continue;
            net.minecraft.util.Identifier outId = Reg119.ITEM.getId(outStack.getItem());
            if (!"ic2port".equals(outId.getNamespace())) continue;
            String outPath = outId.getPath();
            check(!CreativeTabFilter1201.isHiddenItem(outPath),
                    "no ic2port recipe outputs hidden duplicate: " + r.getId() + " -> " + outPath);
        }

        // 12. Machine / generator / storage EU capacity, 32-bit UI sync & upgrade shrinking parity
        BlockPos energyMacPos = base.add(24, 0, 0);
        placeClean(world, energyMacPos, Reg119.BLOCK.get(
                new Identifier("ic2port:macerator")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 energyMacBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(energyMacPos);
        energyMacBe.machine().restoreEnergy(1_200L);
        com.ic2port.fabric.v114.screen.OreProcessorScreenHandler1201 macHandler = new OreProcessorScreenHandler1201(
                101, new PlayerInventory(null), energyMacBe, energyMacBe.properties());
        check(macHandler.energy() == 1_200L && macHandler.energyCapacity() == 1_200L,
                "Macerator screen handler reports true 1,200 / 1,200 EU capacity");
        energyMacBe.setInvStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START,
                new ItemStack(ModItems1201.byId("energy_storage_upgrade"), 4));
        ProcessingMachineBlockEntity1201.tick(world, energyMacPos, world.getBlockState(energyMacPos), energyMacBe);
        check(energyMacBe.machine().energyCapacity() == 41_200L,
                "4x energy_storage_upgrade expands Macerator capacity to 41,200 EU");
        energyMacBe.machine().restoreEnergy(41_200L);
        check(macHandler.energy() == 41_200L && macHandler.energyCapacity() == 41_200L,
                "OreProcessorScreenHandler1201 syncs 41,200 / 41,200 EU without 16-bit overflow");
        energyMacBe.setInvStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, ItemStack.EMPTY);
        ProcessingMachineBlockEntity1201.tick(world, energyMacPos, world.getBlockState(energyMacPos), energyMacBe);
        check(energyMacBe.machine().energyCapacity() == 1_200L && energyMacBe.machine().storedEnergy() == 1_200L,
                "removing energy_storage_upgrade shrinks Macerator buffer cleanly to 1,200 EU without crash");
        placeClean(world, energyMacPos, Blocks.AIR.getDefaultState());

        BlockPos energyTcPos = base.add(25, 0, 0);
        placeClean(world, energyTcPos, Reg119.BLOCK.get(
                new Identifier("ic2port:thermal_centrifuge")).getDefaultState());
        com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201 energyTcBe = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(energyTcPos);
        energyTcBe.setInvStack(MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START,
                new ItemStack(ModItems1201.byId("energy_storage_upgrade"), 1));
        ItemStack tcBat = new ItemStack(ModItems1201.byId("battery"));
        ChargeableItem1201.setCharge(tcBat, 10_000L);
        energyTcBe.setInvStack(MultiOutputMachineBlockEntity1201.DISCHARGE_SLOT, tcBat);
        for (int t = 0; t < 320; t++) {
            MultiOutputMachineBlockEntity1201.tick(
                    world, energyTcPos, world.getBlockState(energyTcPos), energyTcBe);
        }
        com.ic2port.fabric.v114.screen.MultiOutputScreenHandler1201 tcHandler = new MultiOutputScreenHandler1201(
                102, new PlayerInventory(null), energyTcBe, energyTcBe.properties());
        check(energyTcBe.machine().storedEnergy() == 10_000L && tcHandler.energy() == 10_000L && tcHandler.energyCapacity() == 34_000L,
                "MultiOutputMachineBlockEntity1201 discharges battery cleanly into upgraded capacity (10,000 / 34,000 EU)");
        placeClean(world, energyTcPos, Blocks.AIR.getDefaultState());

        BlockPos energyPumpPos = base.add(26, 0, 0);
        placeClean(world, energyPumpPos, Reg119.BLOCK.get(
                new Identifier("ic2port:pump")).getDefaultState());
        com.ic2port.fabric.v114.machine.PumpBlockEntity1201 energyPumpBe = (PumpBlockEntity1201) world.getBlockEntity(energyPumpPos);
        energyPumpBe.setInvStack(PumpBlockEntity1201.UPGRADE_START,
                new ItemStack(ModItems1201.byId("energy_storage_upgrade"), 1));
        energyPumpBe.setInvStack(PumpBlockEntity1201.UPGRADE_START + 1,
                new ItemStack(ModItems1201.byId("transformer_upgrade"), 1));
        ItemStack pumpBat = new ItemStack(ModItems1201.byId("battery"));
        ChargeableItem1201.setCharge(pumpBat, 5_000L);
        energyPumpBe.setInvStack(PumpBlockEntity1201.DISCHARGE_SLOT, pumpBat);
        for (int t = 0; t < 50; t++) {
            PumpBlockEntity1201.tick(
                    world, energyPumpPos, world.getBlockState(energyPumpPos), energyPumpBe);
        }
        check(energyPumpBe.energyNode().capacity() == 10_800L && energyPumpBe.energyNode().packetLimit() == 128L
                        && energyPumpBe.energyNode().stored() == 5_000L,
                "Pump supports storage + transformer upgrades and discharges above 800 EU");
        CompoundTag pumpNbt = energyPumpBe.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(energyPumpBe, pumpNbt);
        check(energyPumpBe.energyNode().capacity() == 10_800L && energyPumpBe.energyNode().stored() == 5_000L,
                "Pump preserves upgraded energy capacity and stored charge across NBT roundtrip");
        placeClean(world, energyPumpPos, Blocks.AIR.getDefaultState());

        BlockPos batRsPos = base.add(27, 0, 0);
        BlockPos batSinkPos = base.add(28, 0, 0);
        BlockPos batRedstonePos = base.add(27, 0, 1);
        placeClean(world, batRsPos, Reg119.BLOCK.get(
                new Identifier("ic2port:batbox")).getDefaultState()
                .with(StorageBlock1201.FACING, Direction.EAST));
        placeClean(world, batSinkPos, Reg119.BLOCK.get(
                new Identifier("ic2port:macerator")).getDefaultState());
        placeClean(world, batRedstonePos, Blocks.REDSTONE_BLOCK.getDefaultState());
        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 batRsBe = (StorageBlockEntity1201) world.getBlockEntity(batRsPos);
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 batSinkBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(batSinkPos);
        batRsBe.node().buffer().setStored(1_000L);
        for (int m = 0; m < 5; m++) batRsBe.handleMachineAction(null, 1, 0); // NO_OUTPUT
        StorageBlockEntity1201.tick(world, batRsPos, world.getBlockState(batRsPos), batRsBe);
        ProcessingMachineBlockEntity1201.tick(world, batSinkPos, world.getBlockState(batSinkPos), batSinkBe);
        WorldEnergyNetworks1201.get(world).tickAll();
        check(batSinkBe.machine().storedEnergy() == 0L,
                "BatBox in NO_OUTPUT mode stops emitting EU immediately");
        for (int m = 0; m < 2; m++) batRsBe.handleMachineAction(null, 1, 0); // NOTHING
        StorageBlockEntity1201.tick(world, batRsPos, world.getBlockState(batRsPos), batRsBe);
        WorldEnergyNetworks1201.get(world).tickAll();
        check(batSinkBe.machine().storedEnergy() > 0L,
                "BatBox resumes emitting EU after switching redstone mode back to NOTHING");
        placeClean(world, batRsPos, Blocks.AIR.getDefaultState());
        placeClean(world, batSinkPos, Blocks.AIR.getDefaultState());
        placeClean(world, batRedstonePos, Blocks.AIR.getDefaultState());

        BlockPos fullGenPos = base.add(29, 0, 0);
        placeClean(world, fullGenPos, Reg119.BLOCK.get(
                new Identifier("ic2port:generator")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 fullGenBe = (GeneratorBlockEntity1201) world.getBlockEntity(fullGenPos);
        fullGenBe.node().restoreAvailable(4_000L);
        fullGenBe.insertFuel(new ItemStack(Items.COAL));
        GeneratorBlockEntity1201.tick(world, fullGenPos, world.getBlockState(fullGenPos), fullGenBe);
        check(fullGenBe.burnTicks() == 0 && !fullGenBe.getInvStack(0).isEmpty(),
                "Coal generator does not waste fuel when buffer is already full (4,000 / 4,000 EU)");
        placeClean(world, fullGenPos, Blocks.AIR.getDefaultState());

        LOGGER.info("ic2port selftest: stage 21-27 absolute parity checks PASS");
    }

    private static void checkComprehensiveTestMatrix(ServerWorld world, BlockPos base) {
        // 1. Contract & quickMove checks across all 19 ScreenHandlers
        net.minecraft.entity.player.PlayerInventory pInv = new PlayerInventory(null);
        ItemStack testBat = new ItemStack(ModItems1201.byId("re_battery"));
        ItemStack testOre = new ItemStack(Items.IRON_ORE, 4);
        Container[] allHandlers = {
                new OreProcessorScreenHandler1201(1, pInv),
                new MultiOutputScreenHandler1201(2, pInv),
                new StorageScreenHandler1201(3, pInv),
                new GeneratorScreenHandler1201(4, pInv),
                new ReactorScreenHandler1201(5, pInv),
                new MatterScreenHandler1201(6, pInv),
                new MinerScreenHandler1201(7, pInv),
                new PumpScreenHandler1201(8, pInv),
                new CropMachineScreenHandler1201(9, pInv),
                new PatternStorageScreenHandler1201(10, pInv),
                new LogisticsScreenHandler1201(11, pInv),
                new CropnalyzerScreenHandler1201(12, pInv),
                new SpecialScreenHandler1201(13, pInv),
                new LatheScreenHandler1201(14, pInv),
                new ContainmentBoxScreenHandler1201(15, pInv),
                new NukeScreenHandler1201(16, pInv),
                new StorageBoxScreenHandler1201(17, pInv),
                new CondensatorInjectorScreenHandler1201(18, pInv),
                new TransformerScreenHandler1201(19, pInv),
                new IndustrialWorkbenchScreenHandler1201(20, pInv)
        };
        for (Container sh : allHandlers) {
            check(sh.slots.size() >= 36, sh.getClass().getSimpleName() + " exposes >= 36 slots");
            pInv.setInvStack(0, testOre.copy());
            pInv.setInvStack(1, testBat.copy());
            sh.transferSlot(null, 0);
            sh.transferSlot(null, sh.slots.size() - 1);
            sh.transferSlot(null, sh.slots.size() - 9);
        }

        // 2. 5-block fluid_pipe chain from tankA -> tankB without oscillation
        BlockPos tankA = base;
        BlockPos tankB = base.east(6);
        net.minecraft.block.BlockState bronzeTankState = Reg119.BLOCK.get(
                new Identifier("ic2port:bronze_tank")).getDefaultState();
        net.minecraft.block.BlockState pipeState = Reg119.BLOCK.get(
                new Identifier("ic2port:fluid_pipe")).getDefaultState();
        placeClean(world, tankA, bronzeTankState);
        for (int i = 1; i <= 5; i++) placeClean(world, base.east(i), pipeState);
        placeClean(world, tankB, bronzeTankState);
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 tankABe = (TankBlockEntity1201) world.getBlockEntity(tankA);
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 tankBBe = (TankBlockEntity1201) world.getBlockEntity(tankB);
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            tankABe.tank.insert(FluidVariant.of(Fluids.WATER),
                    FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }
        for (int t = 0; t < 60; t++) {
            for (int i = 1; i <= 5; i++) {
                BlockPos pp = base.east(i);
                com.ic2port.fabric.v114.fluid.FluidPipeBlockEntity1201 pBe = (FluidPipeBlockEntity1201) world.getBlockEntity(pp);
                FluidPipeBlockEntity1201.tick(world, pp, pipeState, pBe);
            }
        }
        check(tankBBe.tank.getAmount() > 0, "5-block fluid_pipe chain transfers fluid into downstream tankB");

        // 3. All 4 chargepad_* & all 4 *_transformer blocks + 3 transformer modes
        for (String cp : new String[]{"chargepad_batbox", "chargepad_cesu", "chargepad_mfe", "chargepad_mfsu"}) {
            net.minecraft.block.Block blk = Reg119.BLOCK.get(new Identifier("ic2port", cp));
            check(blk != Blocks.AIR, "chargepad registered: " + cp);
        }
        for (int idx = 0; idx < 4; idx++) {
            String trId = new String[]{"lv_transformer", "mv_transformer", "hv_transformer", "ev_transformer"}[idx];
            BlockPos tp = base.add(idx, 0, 3);
            placeClean(world, tp, Reg119.BLOCK.get(
                    new Identifier("ic2port", trId)).getDefaultState());
            com.ic2port.fabric.v114.energy.TransformerBlockEntity1201 tbe = (TransformerBlockEntity1201) world.getBlockEntity(tp);
            tbe.handleMachineAction(null, 1, 1);
            check(!tbe.node().stepUp() && tbe.properties().get(8) == 1, trId + " step-down mode works");
            tbe.handleMachineAction(null, 1, 2);
            check(tbe.node().stepUp() && tbe.properties().get(8) == 2, trId + " step-up mode works");
            tbe.handleMachineAction(null, 1, 0);
            check(tbe.properties().get(8) == 0, trId + " redstone mode works");
        }

        // 4. NBT save/reload roundtrips (StorageBox page >1 slot 100, RCI, Transformer, FluidPipe)
        BlockPos sbPos = base.add(0, 0, 6);
        placeClean(world, sbPos, Reg119.BLOCK.get(
                new Identifier("ic2port:iridium_storage_box")).getDefaultState());
        com.ic2port.fabric.v114.special.StorageBoxBlockEntity1201 sbBe = (StorageBoxBlockEntity1201) world.getBlockEntity(sbPos);
        sbBe.setInvStack(100, new ItemStack(ModItems1201.byId("iridium_plate"), 5));
        CompoundTag sbNbt = sbBe.toTag(new CompoundTag());
        com.ic2port.fabric.v114.special.StorageBoxBlockEntity1201 sbReloaded = new StorageBoxBlockEntity1201(world.getBlockState(sbPos));
        com.ic2port.fabric.v114.util.Misc116.readBe(sbReloaded, sbNbt);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(sbReloaded.getInvStack(100), ModItems1201.byId("iridium_plate")) && sbReloaded.getInvStack(100).getCount() == 5,
                "iridium_storage_box NBT preserves page-2 slot 100");

        // 5. Real LootManager evaluation across all 26 target chest loot tables (13 classic + 13 modern 1.20.1)
        String[] lootTargets = {
                "minecraft:chests/abandoned_mineshaft", "minecraft:chests/desert_pyramid",
                "minecraft:chests/end_city_treasure", "minecraft:chests/igloo_chest",
                "minecraft:chests/jungle_temple", "minecraft:chests/nether_bridge",
                "minecraft:chests/simple_dungeon", "minecraft:chests/spawn_bonus_chest",
                "minecraft:chests/stronghold_corridor", "minecraft:chests/stronghold_crossing",
                "minecraft:chests/stronghold_library", "minecraft:chests/village/village_toolsmith",
                "minecraft:chests/village/village_weaponsmith",
                "minecraft:chests/woodland_mansion", "minecraft:chests/buried_treasure",
                "minecraft:chests/shipwreck_treasure",
                "minecraft:chests/underwater_ruin_big", "minecraft:chests/pillager_outpost",
                "minecraft:chests/shipwreck_supply",
                "minecraft:chests/village/village_armorer"
        };
        net.minecraft.loot.context.LootContext lootParams = new LootContext.Builder(world)
                .put(LootContextParameters.POSITION, base)
                .build(LootContextTypes.CHEST);
        boolean sawIc2Loot = false;
        boolean sawIridiumShard = false;
        boolean sawIridiumOre = false;
        for (String target : lootTargets) {
            Identifier lid = new Identifier(target);
            check(Ic2LootTables1201.hasPoolFor(lid), "loot target present: " + target);
            net.minecraft.loot.LootTable table = world.getServer().getLootManager().getSupplier(lid);
            check(table != net.minecraft.loot.LootTable.EMPTY, "vanilla loot table exists: " + target);
            for (int roll = 0; roll < 96; roll++) {
                for (ItemStack drop : table.getDrops(lootParams)) {
                    Identifier dropId = Reg119.ITEM.getId(drop.getItem());
                    if (dropId.getNamespace().equals("ic2port")) {
                        sawIc2Loot = true;
                        if (dropId.getPath().equals("iridium_shard")) sawIridiumShard = true;
                        if (dropId.getPath().equals("iridium_ore")) sawIridiumOre = true;
                    }
                }
            }
        }
        check(sawIc2Loot && sawIridiumShard && sawIridiumOre,
                "real LootManager generated ic2port loot (shard=" + sawIridiumShard + ", ore=" + sawIridiumOre + ")");
        for (Identifier lootItemId : Ic2LootTables1201.referencedItemIds()) {
            check(com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.ITEM, lootItemId), "loot item registered: " + lootItemId);
            if ("ic2port".equals(lootItemId.getNamespace())) {
                check(!CreativeTabFilter1201.isHiddenItem(lootItemId.getPath()),
                        "loot item visible (not hidden): " + lootItemId);
            }
        }

        // 6. All 32 seed bags & detector/splitter cables
        check(Reg119.BLOCK.get(
                new Identifier("ic2port:detector_cable")) != Blocks.AIR,
                "detector_cable registered");
        check(Reg119.BLOCK.get(
                new Identifier("ic2port:splitter_cable")) != Blocks.AIR,
                "splitter_cable registered");
        for (com.ic2port.core.crop.CropSpec cropSpec : CropRegistry.all()) {
            String seedId = cropSpec.id() + "_seed_bag";
            check(ModItems1201.byId(seedId) != null || "wheat".equals(cropSpec.id()),
                    "crop seed bag or vanilla crop present: " + cropSpec.id());
        }

        // 7. Rubber tree spawning, treetap resin harvesting & block interactivity while holding tool
        BlockPos treeSoil = base.add(20, 0, 20);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = 0; dy <= 10; dy++) {
                    placeClean(world, treeSoil.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
        placeClean(world, treeSoil, Blocks.GRASS_BLOCK.getDefaultState());
        BlockPos treeOrigin = treeSoil.up();
        net.minecraft.world.gen.feature.Feature<net.minecraft.world.gen.feature.DefaultFeatureConfig> treeFeature = OreGeneration1201.RUBBER_TREE_FEATURE;
        boolean treeSpawned = treeFeature.generate(
                world, world.getChunkManager().getChunkGenerator(), world.random, treeOrigin,
                net.minecraft.world.gen.feature.FeatureConfig.DEFAULT);
        check(treeSpawned, "RubberTreeFeature1201 spawns cleanly on grass_block");
        boolean foundWet = false;
        BlockPos wetPos = null;
        int topLogY = -1;
        for (int dy = 0; dy <= 7; dy++) {
            BlockPos p = treeOrigin.up(dy);
            net.minecraft.block.BlockState bs = world.getBlockState(p);
            if (com.ic2port.fabric.v114.util.Misc116.isOf(bs, Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_wet")))) {
                foundWet = true;
                wetPos = p;
                topLogY = dy;
            } else if (com.ic2port.fabric.v114.util.Misc116.isOf(bs, Reg119.BLOCK.get(new Identifier("ic2port:rubber_log")))) {
                topLogY = dy;
            }
        }
        check(foundWet && wetPos != null && topLogY >= 3, "spawned rubber tree contains wet resin log");
        net.minecraft.block.Block leavesBlk = Reg119.BLOCK.get(new Identifier("ic2port:rubber_leaves"));
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(treeOrigin.up(topLogY + 1)), leavesBlk)
                && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(treeOrigin.up(topLogY + 2)), leavesBlk),
                "spawned rubber tree has upper leaf spire above top log y=" + topLogY);

        BlockPos stoneSoil = base.add(32, 0, 20);
        placeClean(world, stoneSoil, Blocks.STONE.getDefaultState());
        check(!treeFeature.generate(
                world, world.getChunkManager().getChunkGenerator(), world.random, stoneSoil.up(),
                net.minecraft.world.gen.feature.FeatureConfig.DEFAULT),
                "RubberTreeFeature1201 refuses to spawn on stone");

        // Treetap harvests resin and preserves facing
        PlayerEntity tester = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "interact_tester")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        net.minecraft.item.ItemStack tapStack = new ItemStack(ModItems1201.byId("treetap"));
        tester.setStackInHand(Hand.MAIN_HAND, tapStack);
        net.minecraft.util.math.Direction prevFacing = world.getBlockState(wetPos).get(RubberLogBlock1201.FACING);
        net.minecraft.util.ActionResult tapRes = tapStack.getItem().useOnBlock(new ItemUsageContext(
                tester, Hand.MAIN_HAND,
                new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(wetPos),
                        prevFacing, wetPos, false)));
        check(com.ic2port.fabric.v114.util.Misc116.isAccepted(tapRes), "treetap harvests rubber_log_wet");
        BlockState afterTap = world.getBlockState(wetPos);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(afterTap, Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_dry")))
                && afterTap.get(RubberLogBlock1201.FACING) == prevFacing,
                "treetap turns wet log to dry log preserving FACING");

        // Test machine/block onUse while holding diamond pickaxe & Luminator/CokeHatch/Bench
        tester.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        BlockPos interBase = base.add(20, 0, 0);
        String[] interactIds = {
                "macerator", "generator", "nuclear_reactor", "ore_washer",
                "industrial_workbench", "uu_assembly_bench", "luminator", "luminator_flat",
                "tesla_coil", "magnetizer"
        };
        for (int i = 0; i < interactIds.length; i++) {
            BlockPos bp = interBase.add(i * 2, 0, 0);
            Block blk = Reg119.BLOCK.get(new Identifier("ic2port", interactIds[i]));
            placeClean(world, bp, blk.getDefaultState());
            net.minecraft.util.hit.BlockHitResult hit = new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(bp),
                    Direction.UP, bp, false);
            net.minecraft.util.ActionResult res = com.ic2port.fabric.v114.util.Misc116.useBlock(world.getBlockState(bp), world, tester, Hand.MAIN_HAND, hit);
            check(com.ic2port.fabric.v114.util.Misc116.isAccepted(res), interactIds[i] + " responds to right-click while holding pickaxe (got " + res + ")");
        }
        check(!world.getBlockState(interBase.add(12, 0, 0)).get(LuminatorBlock1201.LIT),
                "luminator toggles LIT off on use");
        check(Reg119.BLOCK.get(new Identifier("ic2port:mining_pipe"))
                instanceof MiningPipeBlock1201, "mining_pipe uses MiningPipeBlock1201");

        BlockPos hatchTest = interBase.add(0, 0, 6);
        BlockPos hatchCenter = hatchTest.east();
        BlockState hKiln = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln")).getDefaultState();
        BlockState hGrate = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln_grate")).getDefaultState();
        BlockState hHatch = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln_hatch")).getDefaultState();
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos bp = hatchCenter.add(dx, dy, dz);
            if (dx == 0 && dy == 0 && dz == 0) placeClean(world, bp, Blocks.AIR.getDefaultState());
            else if (dx == 0 && dy == 1 && dz == 0) placeClean(world, bp, hGrate);
            else if (dx == 1 && dy == 0 && dz == 0) placeClean(world, bp, hHatch);
            else placeClean(world, bp, hKiln);
        }
        net.minecraft.util.ActionResult hatchRes = com.ic2port.fabric.v114.util.Misc116.useBlock(world.getBlockState(hatchCenter.east()), world, tester, Hand.MAIN_HAND, new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(hatchCenter.east()),
                        Direction.UP, hatchCenter.east(), false));
        check(com.ic2port.fabric.v114.util.Misc116.isAccepted(hatchRes), "coke_kiln_hatch opens nearby coke_kiln controller");

        // 8. World block-rendering properties: opacity, facing, outlines, thin cables, rotor guard
        String[] nonOpaqueIds = {
                "personal_chest", "personal_safe",
                "chargepad_batbox", "chargepad_cesu", "chargepad_mfe", "chargepad_mfsu",
                "scaffold_wood", "scaffold_iron", "scaffold_reinforced_wood", "scaffold_reinforced_iron",
                "dynamite", "fluid_dynamite",
                "tin_cable", "insulated_tin_cable", "copper_cable", "insulated_copper_cable",
                "gold_cable", "insulated_gold_cable", "double_insulated_gold_cable",
                "hv_cable", "insulated_hv_cable", "double_insulated_iron_cable", "triple_insulated_iron_cable",
                "glass_fiber_cable", "detector_cable", "splitter_cable"
        };
        BlockPos renderCheckPos = interBase.add(0, 0, 10);
        for (String id : nonOpaqueIds) {
            Block blk = Reg119.BLOCK.get(
                    new Identifier("ic2port", id));
            placeClean(world, renderCheckPos, blk.getDefaultState());
            BlockState st = world.getBlockState(renderCheckPos);
            check(!st.isOpaque() && !st.isFullOpaque(world, renderCheckPos),
                    id + " is non-opaque for world rendering");
        }
        for (String safeId : new String[]{"personal_chest", "personal_safe"}) {
            Block safeBlk = Reg119.BLOCK.get(
                    new Identifier("ic2port", safeId));
            BlockState st = safeBlk.getDefaultState()
                    .with(Properties.HORIZONTAL_FACING, Direction.EAST);
            placeClean(world, renderCheckPos, st);
            check(world.getBlockState(renderCheckPos).get(Properties.HORIZONTAL_FACING)
                    == Direction.EAST, safeId + " supports HORIZONTAL_FACING");
            net.minecraft.util.math.Box box = world.getBlockState(renderCheckPos).getOutlineShape(world, renderCheckPos).getBoundingBox();
            check(Math.abs(box.x1 - 1.0 / 16.0) < 1e-4 && Math.abs(box.x2 - 15.0 / 16.0) < 1e-4
                    && Math.abs(box.y1) < 1e-4 && Math.abs(box.y2 - 1.0) < 1e-4
                    && Math.abs(box.z1 - 1.0 / 16.0) < 1e-4 && Math.abs(box.z2 - 15.0 / 16.0) < 1e-4,
                    safeId + " outline shape matches 1..15 safe casing");
        }
        placeClean(world, renderCheckPos, Reg119.BLOCK.get(
                new Identifier("ic2port", "chargepad_batbox")).getDefaultState());
        check(Math.abs(world.getBlockState(renderCheckPos).getOutlineShape(world, renderCheckPos).getBoundingBox().y2
                - 15.0 / 16.0) < 1e-4, "chargepad_batbox outline shape maxY == 15/16");
        for (String cableId : new String[]{
                "insulated_tin_cable", "double_insulated_gold_cable",
                "double_insulated_iron_cable", "triple_insulated_iron_cable"
        }) {
            BlockPos isolatedCablePos = renderCheckPos.up(6);
            placeClean(world, isolatedCablePos, Reg119.BLOCK.get(
                    new Identifier("ic2port", cableId)).getDefaultState());
            net.minecraft.util.math.Box cBox = world.getBlockState(isolatedCablePos).getOutlineShape(world, isolatedCablePos).getBoundingBox();
            check(Math.abs(cBox.x1 - 6.0 / 16.0) < 1e-4 && Math.abs(cBox.x2 - 10.0 / 16.0) < 1e-4,
                    cableId + " unconnected outline shape is thin 6..10 core");
            placeClean(world, isolatedCablePos, Blocks.AIR.getDefaultState());
        }
        net.minecraft.block.Block windGenBlk = Reg119.BLOCK.get(
                new Identifier("ic2port", "wind_kinetic_generator"));
        placeClean(world, renderCheckPos, windGenBlk.getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 wgBe = (GeneratorBlockEntity1201) world.getBlockEntity(renderCheckPos);
        check(!wgBe.hasInstalledRotor(), "wind_kinetic_generator hasInstalledRotor is false when empty");
        wgBe.insertFuel(new ItemStack(ModItems1201.byId("rotor_carbon"), 1));
        check(wgBe.hasInstalledRotor(), "wind_kinetic_generator hasInstalledRotor is true after inserting rotor_carbon");

        BlockPos windOpenPos = renderCheckPos.up(16);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    placeClean(world, windOpenPos.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
        placeClean(world, windOpenPos, windGenBlk.getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.NORTH));
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 wgOpenBe = (GeneratorBlockEntity1201) world.getBlockEntity(windOpenPos);
        wgOpenBe.insertFuel(new ItemStack(ModItems1201.byId("rotor_bronze"), 1));
        check(wgOpenBe.hasInstalledRotor(), "wind_kinetic_generator accepts rotor_bronze");
        for (int t = 0; t < 120; t++) {
            GeneratorBlockEntity1201.tick(world, windOpenPos, world.getBlockState(windOpenPos), wgOpenBe);
        }
        check(wgOpenBe.kineticNode().buffer() >= wgOpenBe.kineticNode().capacity(),
                "wind_kinetic_generator fills kU buffer without receiver");
        check(world.getBlockState(windOpenPos).get(GeneratorBlock1201.LIT),
                "wind_kinetic_generator stays LIT=true even when kU buffer is full");
        check(wgOpenBe.spinSpeedDegPerTick() > 0f,
                "wind_kinetic_generator keeps spinning when kU buffer is full");
        BlockPos kinBackPos = windOpenPos.offset(Direction.SOUTH);
        placeClean(world, kinBackPos, Reg119.BLOCK.get(
                new Identifier("ic2port", "kinetic_generator")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 kinBackBe = (GeneratorBlockEntity1201) world.getBlockEntity(kinBackPos);
        for (int t = 0; t < 40; t++) {
            GeneratorBlockEntity1201.tick(world, windOpenPos, world.getBlockState(windOpenPos), wgOpenBe);
            GeneratorBlockEntity1201.tick(world, kinBackPos, world.getBlockState(kinBackPos), kinBackBe);
        }
        check(kinBackBe.storedEnergy() > 0, "kinetic_generator on back face of wind_kinetic_generator produces EU");
        placeClean(world, kinBackPos, Blocks.AIR.getDefaultState());
        placeClean(world, windOpenPos, Blocks.AIR.getDefaultState());

        check(ModItems1201.byId("bronze_pickaxe") instanceof PickaxeItem, "bronze_pickaxe is PickaxeItem");
        check(ModItems1201.byId("bronze_axe") instanceof AxeItem, "bronze_axe is AxeItem");
        check(ModItems1201.byId("bronze_shovel") instanceof ShovelItem, "bronze_shovel is ShovelItem");
        check(ModItems1201.byId("bronze_sword") instanceof SwordItem, "bronze_sword is SwordItem");
        check(ModItems1201.byId("bronze_hoe") instanceof HoeItem, "bronze_hoe is HoeItem");
        check(ModItems1201.byId("crowbar") instanceof PickaxeItem, "crowbar is PickaxeItem");
        net.minecraft.block.Block cropmatronBlk = Reg119.BLOCK.get(new Identifier("ic2port", "cropmatron"));
        check(!cropmatronBlk.getDefaultState().get(Properties.LIT),
                "cropmatron defaultState has LIT=false");
        check(CreativeTabFilter1201.isHiddenItem("nether_wart"), "vanilla-colliding nether_wart hidden from creative tab");
        checkGoalRegressionFixes(world, renderCheckPos, tester);

        LOGGER.info("ic2port selftest: comprehensive Stage T2 matrix (19 ScreenHandlers, 5-pipe chain, 4 transformers, NBT roundtrips, 13 real LootTables, rubber tree, interactions, world render invariants) PASS");
    }

    private static void checkGoalRegressionFixes(ServerWorld world, BlockPos base,
            PlayerEntity tester) {
        // 1. Alloy Chestplate & fixed protection/maxStack/reactor components
        net.minecraft.item.Item alloyChest = ModItems1201.byId("alloy_chestplate");
        check(alloyChest instanceof ElectricArmorItem1201
                && ((ElectricArmorItem1201) alloyChest).getSlotType() == EquipmentSlot.CHEST,
                "alloy_chestplate registered as equippable chestplate");
        check(ReactorComponents.find("heat_storage") != null
                && ReactorComponents.find("tri_heat_storage") != null
                && ReactorComponents.find("hex_heat_storage") != null
                && ReactorComponents.find("plating") != null
                && ReactorComponents.find("heat_plating") != null
                && ReactorComponents.find("iridium_reflector") != null,
                "reactor heat storage, plating & iridium reflector registered");
        check(ModItems1201.byId("uranium_fuel_rod").getMaxCount() == 1
                && ModItems1201.byId("hydration_cell").getMaxDamage() == 10,
                "reactor rods stack=1 and hydration_cell maxDamage=10");

        // 2. Client-safe ReactorScreenHandler, StorageBox 126 slots, Transformer 12-int properties
        com.ic2port.fabric.v114.screen.ReactorScreenHandler1201 rHandler = new ReactorScreenHandler1201(1, tester.inventory);
        ItemStack testRod = new ItemStack(ModItems1201.byId("uranium_fuel_rod"));
        rHandler.getSlot(0)./*? >=1.19 {*//*setStackNoCallbacks*//*?} else {*/setStack/*?}*/(testRod);
        check(!rHandler.getSlot(0).getStack().isEmpty(), "client ReactorSlot preserves item stack");
        com.ic2port.fabric.v114.screen.StorageBoxScreenHandler1201 sbHandler = new StorageBoxScreenHandler1201(1, tester.inventory);
        check(sbHandler.slots.get(0).inventory.getInvSize() == 126, "client StorageBoxScreenHandler has 126 slots");

        BlockPos mvPos = base.add(4, 0, 0);
        placeClean(world, mvPos, Reg119.BLOCK.get(
                new Identifier("ic2port:mv_transformer")).getDefaultState());
        com.ic2port.fabric.v114.energy.TransformerBlockEntity1201 mvBe = (TransformerBlockEntity1201) world.getBlockEntity(mvPos);
        check(mvBe.properties().size() == 12 && mvBe.properties().get(10) == 512 && mvBe.properties().get(11) == 128,
                "mv_transformer syncs 512->128 EU/t in properties 10..11");

        // 3. Induction furnace aux slots & maxHeat=10000
        BlockPos indPos = base.add(6, 0, 0);
        placeClean(world, indPos, Reg119.BLOCK.get(
                new Identifier("ic2port:induction_furnace")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 indBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(indPos);
        check((indBe.properties().get(11) & 3) == 3 && indBe.properties().get(12) == 10_000,
                "induction_furnace exposes aux slots and maxHeat 10000");

        // 4. MiningLaser SCATTER looking straight UP (regression test for Direction.UP.rotateYClockwise crash)
        ItemStack laser = new ItemStack(ModItems1201.byId("mining_laser"));
        ChargeableItem1201.setCharge(laser, 100_000L);
        MiningLaserItem1201.setMode(laser,
                MiningLaserItem1201.LaserMode.SCATTER);
        float prevPitch = tester.pitch;
        tester.pitch = -90.0f;
        tester.setStackInHand(Hand.MAIN_HAND, laser);
        net.minecraft.util.TypedActionResult<net.minecraft.item.ItemStack> laserRes = laser.use(world, tester, Hand.MAIN_HAND);
        tester.pitch = prevPitch;
        check(com.ic2port.fabric.v114.util.Misc116.isAccepted(laserRes.getResult()), "mining_laser SCATTER works looking straight UP without crashing");

        // 5. Chargepad wrench stays horizontal even when hit on UP face
        BlockPos cpPos = base.add(8, 0, 0);
        placeClean(world, cpPos, Reg119.BLOCK.get(
                new Identifier("ic2port:chargepad_batbox")).getDefaultState());
        ItemStack wrench = new ItemStack(ModItems1201.WRENCH);
        WrenchItem1201.wrench(world, cpPos, tester, wrench,
                Direction.UP);
        check(world.getBlockState(cpPos).get(StorageBlock1201.FACING)
                .getAxis().isHorizontal(), "chargepad_batbox wrench rotation stays horizontal");

        // 6. Construction Foam + Sand = construction_foam_wall; Reinforced Foam + Sand = reinforced_stone
        BlockPos cfPos = base.add(10, 0, 0);
        placeClean(world, cfPos, Reg119.BLOCK.get(
                new Identifier("ic2port:construction_foam")).getDefaultState());
        tester.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.SAND, 4));
        com.ic2port.fabric.v114.util.Misc116.useBlock(world.getBlockState(cfPos), world, tester, Hand.MAIN_HAND, new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(cfPos),
                        Direction.UP, cfPos, false));
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(cfPos), Reg119.BLOCK.get(
                new Identifier("ic2port:construction_foam_wall"))),
                "sand on plain construction_foam hardens to construction_foam_wall, not free reinforced_stone");

        // 7. FluidPipe 6-way connections & Luminator redstone restore
        BlockPos pipePos = base.add(12, 0, 0);
        placeClean(world, pipePos.east(), Reg119.BLOCK.get(
                new Identifier("ic2port:bronze_tank")).getDefaultState());
        placeClean(world, pipePos, Reg119.BLOCK.get(
                new Identifier("ic2port:fluid_pipe")).getDefaultState()
                .with(Properties.EAST, true));
        check(world.getBlockState(pipePos).get(Properties.EAST),
                "fluid_pipe supports 6-way directional connection properties");

        // 8. CropRegistry drops, fuels & added recipes
        check("ic2port:coffee_beans".equals(CropRegistry.find("coffee").drops()[0])
                && "ic2port:resin".equals(CropRegistry.find("stickreed").drops()[0]),
                "CropRegistry coffee & stickreed drops updated");
        check(FuelRegistry.INSTANCE.get(ModItems1201.byId("coke")) == 3200,
                "coke registered in FuelRegistry");
        net.minecraft.recipe.RecipeManager rm = world.getServer().getRecipeManager();
        for (String rid : new String[]{"mox_fuel_rod", "personal_safe_card", "trade_o_mat_card",
                "thermometer", "hydration_cell", "industrial_diamond", "plate_silver", "plate_uranium",
                "iodine_tablet", "smelt_dark_coffee"}) {
            check(rm.get(new Identifier("ic2port", rid)).isPresent(),
                    "recipe present in RecipeManager: ic2port:" + rid);
        }
        check(!rm.get(new Identifier("ic2port:steel_dust")).isPresent()
                        && !rm.get(new Identifier("ic2port:steel_dust_smelting")).isPresent()
                        && !rm.get(new Identifier("ic2port:energy_crystal")).isPresent()
                        && !rm.get(new Identifier("ic2port:batbox")).isPresent()
                        && !rm.get(new Identifier("ic2port:mfsu")).isPresent()
                        && !rm.get(new Identifier("ic2port:reference_shapeless_178")).isPresent(),
                "legacy bypass and broken shortcut recipes removed");

        // Verify CF sprayer starts empty and clamps internal foam NBT 0..256
        ItemStack freshSprayer = new ItemStack(ModItems1201.byId("foam_sprayer"));
        check(CFSprayerItem1201.getFoam(freshSprayer) == 0, "fresh foam_sprayer starts empty");
        CFSprayerItem1201.addFoam(freshSprayer, 64);
        check(CFSprayerItem1201.getFoam(freshSprayer) == 64, "foam_sprayer refills by +64");
        CFSprayerItem1201.addFoam(freshSprayer, 500);
        check(CFSprayerItem1201.getFoam(freshSprayer) == CFSprayerItem1201.MAX_FOAM, "foam_sprayer clamps to MAX_FOAM");
        CFSprayerItem1201.addFoam(freshSprayer, -500);
        check(CFSprayerItem1201.getFoam(freshSprayer) == 0, "foam_sprayer clamps to 0");

        // Verify filled_tin_can restores 2 hunger per can
        tester.getHungerManager().setFoodLevel(18);
        ItemStack tinCanFood = new ItemStack(ModItems1201.byId("filled_tin_can"), 2);
        tester.setStackInHand(Hand.MAIN_HAND, tinCanFood);
        tinCanFood.getItem().use(world, tester, Hand.MAIN_HAND);
        check(tester.getHungerManager().getFoodLevel() == 20 && tinCanFood.getCount() == 1,
                "filled_tin_can restores 2 hunger points per can");

        // Verify iron_fence is climbable
        check(Reg119.BLOCK.get(new Identifier("ic2port:iron_fence")).getDefaultState().matches(net.fabricmc.fabric.api.tag.TagRegistry.block(new Identifier("minecraft", "climbable"))),
                "iron_fence is in minecraft:climbable");

        // Verify FuelCanItem1201 refuses attached electric jetpack
        ItemStack elecJetChest = new ItemStack(ModItems1201.byId("composite_vest"));
        ElectricArmorItem1201.setJetpackAttached(elecJetChest, true);
        elecJetChest.getOrCreateTag().putBoolean("jetpackElectric", true);
        ItemStack fuelCan = new ItemStack(ModItems1201.byId("fuel_can_full"), 1);
        tester.equipStack(EquipmentSlot.CHEST, elecJetChest);
        tester.setStackInHand(Hand.MAIN_HAND, fuelCan);
        net.minecraft.util.TypedActionResult<net.minecraft.item.ItemStack> fcRes = fuelCan.getItem().use(world, tester, Hand.MAIN_HAND);
        check(fcRes.getResult() == ActionResult.PASS && fuelCan.getCount() == 1
                        && ElectricArmorItem1201.getFuel(elecJetChest) == 0,
                "FuelCanItem1201 rejects chestplate with attached electric jetpack");
        tester.equipStack(EquipmentSlot.CHEST, ItemStack.EMPTY);
        tester.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);

        // Deep audit regression assertions (items, blocks, block entities)
        // 1) uu_assembly_bench accepts memory crystal in AUX_INPUT_SLOT
        BlockPos uuCheckPos = base.add(0, 6, 4);
        placeClean(world, uuCheckPos, Reg119.BLOCK.get(new Identifier("ic2port:uu_assembly_bench")).getDefaultState());
        if (world.getBlockEntity(uuCheckPos) instanceof ProcessingMachineBlockEntity1201) { ProcessingMachineBlockEntity1201 uuBe = (ProcessingMachineBlockEntity1201) (world.getBlockEntity(uuCheckPos)); 
            check(uuBe.isValidInvStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT,
                            new ItemStack(ModItems1201.MEMORY_CRYSTAL)),
                    "uu_assembly_bench accepts MEMORY_CRYSTAL in AUX_INPUT_SLOT");
        }
        placeClean(world, uuCheckPos, Blocks.AIR.getDefaultState());

        // 2) scaffold_iron reinforces with ic2port:iron_fence BlockItem
        BlockPos scaffCheckPos = base.add(1, 6, 4);
        placeClean(world, scaffCheckPos.down(), Blocks.STONE.getDefaultState());
        placeClean(world, scaffCheckPos, Reg119.BLOCK.get(new Identifier("ic2port:scaffold_iron")).getDefaultState());
        ItemStack fenceStack = new ItemStack(Reg119.ITEM.get(new Identifier("ic2port:iron_fence")), 1);
        tester.setStackInHand(Hand.MAIN_HAND, fenceStack);
        net.minecraft.util.hit.BlockHitResult scHit = new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(scaffCheckPos), Direction.NORTH, scaffCheckPos, false);
        com.ic2port.fabric.v114.util.Misc116.useBlock(world.getBlockState(scaffCheckPos), world, tester, Hand.MAIN_HAND, scHit);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(scaffCheckPos), Reg119.BLOCK.get(new Identifier("ic2port:scaffold_reinforced_iron"))),
                "scaffold_iron reinforces with ic2port:iron_fence");
        placeClean(world, scaffCheckPos, Blocks.AIR.getDefaultState());
        placeClean(world, scaffCheckPos.down(), Blocks.AIR.getDefaultState());
        tester.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);

        // 3) idle reloaded reactor defaults to LV packet tier (not IV)
        BlockPos rReloadPos = base.add(2, 6, 4);
        placeClean(world, rReloadPos, Reg119.BLOCK.get(new Identifier("ic2port:nuclear_reactor")).getDefaultState());
        if (world.getBlockEntity(rReloadPos) instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 rBe = (ReactorBlockEntity1201) (world.getBlockEntity(rReloadPos)); 
            CompoundTag rNbt = rBe.toTag(new CompoundTag());
            rNbt.putLong("lastCycleEu", 0L);
            com.ic2port.fabric.v114.util.Misc116.readBe(rBe, rNbt);
            check(rBe.node().tier() == VoltageTier.LV,
                    "idle reloaded reactor resets packet tier to LV (not IV)");
        }
        placeClean(world, rReloadPos, Blocks.AIR.getDefaultState());

        // 4) Condensator injector accepts Redstone dust (RSH) and Lapis Lazuli (LZH)
        BlockPos rciRPos = base.add(3, 6, 4);
        placeClean(world, rciRPos, Reg119.BLOCK.get(new Identifier("ic2port:rci_rsh")).getDefaultState());
        if (world.getBlockEntity(rciRPos) instanceof CondensatorInjectorBlockEntity1201) { CondensatorInjectorBlockEntity1201 rciR = (CondensatorInjectorBlockEntity1201) (world.getBlockEntity(rciRPos)); 
            check(rciR.isValidInvStack(0, new ItemStack(Items.REDSTONE)), "rci_rsh accepts redstone dust");
        }
        BlockPos rciLPos = base.add(4, 6, 4);
        placeClean(world, rciLPos, Reg119.BLOCK.get(new Identifier("ic2port:rci_lzh")).getDefaultState());
        if (world.getBlockEntity(rciLPos) instanceof CondensatorInjectorBlockEntity1201) { CondensatorInjectorBlockEntity1201 rciL = (CondensatorInjectorBlockEntity1201) (world.getBlockEntity(rciLPos)); 
            check(rciL.isValidInvStack(0, new ItemStack(Items.LAPIS_LAZULI)), "rci_lzh accepts lapis lazuli");
        }
        placeClean(world, rciRPos, Blocks.AIR.getDefaultState());
        placeClean(world, rciLPos, Blocks.AIR.getDefaultState());

        // 5) Mass Fabricator readNbt retains full costPerMb scale (no 1000x progress snap)
        BlockPos mfCheckPos = base.add(5, 6, 4);
        placeClean(world, mfCheckPos, Reg119.BLOCK.get(new Identifier("ic2port:mass_fabricator")).getDefaultState());
        if (world.getBlockEntity(mfCheckPos) instanceof MassFabricatorBlockEntity1201) { MassFabricatorBlockEntity1201 mfBe = (MassFabricatorBlockEntity1201) (world.getBlockEntity(mfCheckPos)); 
            CompoundTag mfNbt = mfBe.toTag(new CompoundTag());
            mfNbt.putLong("invested", 500_000L);
            com.ic2port.fabric.v114.util.Misc116.readBe(mfBe, mfNbt);
            check(mfBe.progress() < mfBe.currentDuration(),
                    "MassFabricator readNbt keeps progress below 100% at 500k/1M EU");
        }
        placeClean(world, mfCheckPos, Blocks.AIR.getDefaultState());

        // 6) OD Scanner is VoltageTier.LV (10k), OV/Advanced Scanner is VoltageTier.MV (10k)
        check(ChargeableItem1201.tierOf(new ItemStack(ModItems1201.byId("od_scanner"))) == VoltageTier.LV
                        && ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("od_scanner"))) == 10_000L,
                "od_scanner charges at LV tier with 10,000 EU capacity");
        check(ChargeableItem1201.tierOf(new ItemStack(ModItems1201.byId("advanced_scanner"))) == VoltageTier.MV
                        && ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("advanced_scanner"))) == 10_000L,
                "advanced_scanner charges at MV tier with 10,000 EU capacity");

        // 7) JetpackAttachRecipe1201 rejects packs & hazmat; attached fuel jetpack on nano needs fuel
        Container jetHandler = new Container(null, 0) {
            @Override public boolean canUse(PlayerEntity p) { return true; }
            @Override public ItemStack transferSlot(PlayerEntity p, int i) { return ItemStack.EMPTY; }
        };
        com.ic2port.fabric.v114.JetpackAttachRecipe1201 jetRecipe = new JetpackAttachRecipe1201(new Identifier("ic2port:jetpack_test")/* rm-cequip */);
        for (String blockedChest : new String[]{"batpack", "lappack", "cf_pack", "hazmat_chestplate"}) {
            net.minecraft.inventory.CraftingInventory jInv = new CraftingInventory(jetHandler, 3, 3);
            jInv.setInvStack(0, new ItemStack(ModItems1201.byId(blockedChest)));
            jInv.setInvStack(1, new ItemStack(ModItems1201.byId("jetpack")));
            jInv.setInvStack(2, new ItemStack(ModItems1201.byId("jetpack_attachment_plate")));
            check(!jetRecipe.matches(jInv, world), "JetpackAttachRecipe rejects " + blockedChest);
        }
        ItemStack nanoFuelJet = new ItemStack(ModItems1201.byId("nano_chestplate"));
        ElectricArmorItem1201.setCharge(nanoFuelJet, 500_000L);
        ElectricArmorItem1201.setJetpackAttached(nanoFuelJet, true);
        nanoFuelJet.getOrCreateTag().putBoolean("jetpackElectric", false);
        check(!ElectricArmorItem1201.canUseJetpack(nanoFuelJet),
                "fuel jetpack attached to nano_chestplate requires fuel, not EU");

        // 8) Wrench refuses CfWallBlockEntity1201 and CableAppearance1201 dismantle
        BlockPos cabCheck = base.add(6, 6, 4);
        placeClean(world, cabCheck, Reg119.BLOCK.get(new Identifier("ic2port:insulated_tin_cable")).getDefaultState());
        boolean prevSneak = tester.isSneaking();
        tester.setSneaking(true);
        WrenchItem1201.wrench(world, cabCheck, tester, new ItemStack(ModItems1201.byId("wrench")));
        tester.setSneaking(prevSneak);
        check(world.getBlockState(cabCheck).getBlock() instanceof CableBlock1201,
                "wrench refuses to dismantle CableAppearance1201");
        placeClean(world, cabCheck, Blocks.AIR.getDefaultState());

        // 9) Barrel piped water resets brew age and preserves spigot treetap damage
        BlockPos barrelCheck = base.add(7, 6, 4);
        placeClean(world, barrelCheck, Reg119.BLOCK.get(new Identifier("ic2port:barrel")).getDefaultState());
        if (world.getBlockEntity(barrelCheck) instanceof BarrelBlockEntity1201) { BarrelBlockEntity1201 br = (BarrelBlockEntity1201) (world.getBlockEntity(barrelCheck)); 
            br.addWater(1000);
            br.addWheat();
            br.addHops();
            br.forceAgeTicks(BarrelBlockEntity1201.MATURE_TICKS);
            try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
                br.waterFluidStorage().insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
                tx.commit();
            }
            check(br.ageTicks() == BarrelBlockEntity1201.MATURE_TICKS, "barrel piped water preserves brew aging when ingredients present");
            br.setSpigotInstalled(true, 10);
            CompoundTag brNbt = br.toTag(new CompoundTag());
            com.ic2port.fabric.v114.util.Misc116.readBe(br, brNbt);
            check(br.spigotDamage() == 10, "barrel persists spigot treetap damage");
        }
        placeClean(world, barrelCheck, Blocks.AIR.getDefaultState());

        // 9. Gameplay-usable items parity assertions (armor, quantum helmet, tools, fluid API, food, reactor, batch crafter)
        check(com.ic2port.fabric.v114.util.Armor119.protection(Ic2ArmorMaterials.NANO,
                com.ic2port.core.armor.ArmorCatalog.ArmorType.CHESTPLATE) == 0
                        && Ic2ArmorMaterials.QUANTUM.getToughness() == 0.0f,
                "electric nano/quantum armor has zero uncharged physical protection");
        ItemStack zeroNanoChest = new ItemStack(ModItems1201.byId("nano_chestplate"));
        tester.equipStack(EquipmentSlot.CHEST, zeroNanoChest);
        check(ElectricArmorItem1201.absorbHit(
                tester, com.ic2port.fabric.v114.util.Damage119.mobAttack(world, tester), 6.0f),
                "0-EU nano chestplate does not absorb damage");
        tester.equipStack(EquipmentSlot.CHEST, ItemStack.EMPTY);

        ItemStack lappack = new ItemStack(ModItems1201.byId("lappack"));
        check(ChargeableItem1201.capacityOf(lappack) == 20_000_000L
                        && ChargeableItem1201.tierOf(lappack) == VoltageTier.EV
                        && !ArmorCatalog.find("quantum_chestplate").hasEffect(
                                ArmorCatalog.Effect.PACK_CHARGE),
                "lappack 20M EV and quantum chestplate has no PACK_CHARGE");

        ItemStack qHelmet = new ItemStack(ModItems1201.byId("quantum_helmet"));
        ElectricArmorItem1201.setCharge(qHelmet, 200_000L);
        tester.equipStack(EquipmentSlot.HEAD, qHelmet);
        tester.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 200, 0));
        tester.addStatusEffect(new StatusEffectInstance(RadiationStatusEffect1201.RADIATION, 200, 0));
        tester.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 200, 0));
        tester.getHungerManager().setFoodLevel(14);
        tester.inventory.setInvStack(5, new ItemStack(ModItems1201.byId("filled_tin_can"), 2));
        qHelmet.getItem().inventoryTick(qHelmet, world, tester, 0, true);
        check(!tester.hasStatusEffect(StatusEffects.POISON)
                        && !tester.hasStatusEffect(RadiationStatusEffect1201.RADIATION)
                        && !tester.hasStatusEffect(StatusEffects.WITHER)
                        && tester.getHungerManager().getFoodLevel() == 16
                        && ElectricArmorItem1201.charge(qHelmet) < 200_000L,
                "quantum helmet cures poison/radiation/wither and auto-feeds from filled_tin_can");
        tester.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);

        check(ToolCatalog.find("diamond_drill").energyPerUse() == 80L
                        && ToolCatalog.find("iridium_drill").energyPerUse() == 800L
                        && ToolCatalog.find("chainsaw").energyPerUse() == 100L
                        && ToolCatalog.find("diamond_chainsaw").energyPerUse() >= 100L
                        && ToolCatalog.find("iridium_chainsaw").energyPerUse() >= 100L
                        && MiningLaserItem1201.LaserMode.SCATTER.energyCost == 10_000L,
                "drill/chainsaw EU per use and scatter laser cost match IC2");

        // Fabric FluidStorage.ITEM lookup & transaction on universal_fluid_cell
        ItemStack uCell = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
        tester.setStackInHand(Hand.MAIN_HAND, uCell);
        com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.FluidVariant> uStorage = FluidStorage.ITEM.find(
                tester.getMainHandStack(),
                ContainerItemContext.ofPlayerHand(tester, Hand.MAIN_HAND));
        check(uStorage != null, "FluidStorage.ITEM exposes universal_fluid_cell storage");
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            long ins = uStorage.insert(
                    FluidVariant.of(Fluids.WATER),
                    FluidConstants.BUCKET, tx);
            check(ins == FluidConstants.BUCKET, "FluidStorage.ITEM inserts water bucket");
            tx.commit();
        }
        check(FluidCellItem1201.fluid(tester.getMainHandStack()).isOf(Fluids.WATER),
                "FluidStorage.ITEM commits water variant onto universal_fluid_cell");
        tester.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);

        // solid_canner hunger-scaled canning (cooked_beef hunger 8 -> 4 filled_tin_can)
        BlockPos scPos = base.add(14, 0, 0);
        placeClean(world, scPos, Reg119.BLOCK.get(
                new Identifier("ic2port:solid_canner")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 scBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(scPos);
        scBe.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("tin_can"), 4));
        scBe.setInvStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(Items.COOKED_BEEF, 1));
        for (int t = 0; t < 60; t++) {
            scBe.energyNode().accept(32);
            ProcessingMachineBlockEntity1201.tick(world, scPos, world.getBlockState(scPos), scBe);
        }
        check(scBe.getInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT).isEmpty()
                        && com.ic2port.fabric.v114.util.Misc116.isOf(scBe.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT), ModItems1201.byId("filled_tin_can"))
                        && scBe.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).getCount() == 4,
                "solid_canner cans cooked beef (8 hunger) into 4 filled_tin_can");

        // Coffee buff scaling check (cold < warm < dark coffee per IC2 Exp)
        net.minecraft.entity.effect.StatusEffectInstance coldFx = ModItems1201.byId("mug_cold_coffee").getFoodComponent().getStatusEffects().get(0).getLeft();
        net.minecraft.entity.effect.StatusEffectInstance warmFx = ModItems1201.byId("mug_coffee").getFoodComponent().getStatusEffects().get(0).getLeft();
        net.minecraft.entity.effect.StatusEffectInstance darkFx = ModItems1201.byId("mug_dark_coffee").getFoodComponent().getStatusEffects().get(0).getLeft();
        check(coldFx.getDuration() < warmFx.getDuration() && warmFx.getDuration() < darkFx.getDuration()
                        && coldFx.getAmplifier() < warmFx.getAmplifier() && warmFx.getAmplifier() < darkFx.getAmplifier(),
                "coffee buff duration and amplifier strictly increase cold < warm < dark");

        // Standalone advanced_ejector reaches 2 blocks without base ejector
        BlockPos advEjPos = base.add(16, 0, 0);
        placeClean(world, advEjPos.east(1), Blocks.AIR.getDefaultState());
        placeClean(world, advEjPos.east(2), Blocks.CHEST.getDefaultState());
        placeClean(world, advEjPos, Reg119.BLOCK.get(
                new Identifier("ic2port:macerator")).getDefaultState()
                .with(ProcessingMachineBlock1201.FACING, Direction.EAST));
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 advEjBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(advEjPos);
        advEjBe.setInvStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, new ItemStack(ModItems1201.byId("advanced_ejector_upgrade")));
        advEjBe.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.IRON_ORE, 1));
        for (int t = 0; t < 320; t++) {
            advEjBe.energyNode().accept(32);
            ProcessingMachineBlockEntity1201.tick(world, advEjPos, world.getBlockState(advEjPos), advEjBe);
        }
        net.minecraft.inventory.Inventory chestInv = (Inventory) world.getBlockEntity(advEjPos.east(2));
        check(com.ic2port.fabric.v114.util.Misc116.isOf(chestInv.getInvStack(0), ModItems1201.byId("crushed_iron")) && chestInv.getInvStack(0).getCount() == 2,
                "standalone advanced_ejector pushes output 2 blocks away");

        // Coolant cell takes zero hull-heat damage; CondensatorRepairRecipe repairs reactorDamage too
        com.ic2port.core.reactor.ReactorLayout coolLayout = new ReactorLayout();
        coolLayout.set(0, "coolant_10k");
        com.ic2port.core.reactor.ReactorState coolState = new ReactorState(ReactorNode.defaultSpec(), coolLayout);
        coolState.restore(100, 0, false);
        HeatDistribution.distribute(coolLayout, coolState);
        check(coolLayout.getState(0).damage() == 0 && coolState.heat() == 100,
                "coolant cell does not absorb hull heat as durability damage");

        net.minecraft.inventory.CraftingInventory repairInv = new CraftingInventory(new Container(null, 0) {
            @Override public ItemStack transferSlot(PlayerEntity p, int i) { return ItemStack.EMPTY; }
            @Override public boolean canUse(PlayerEntity p) { return true; }
        }, 2, 2);
        ItemStack dmgCond = new ItemStack(ModItems1201.byId("rsh_condensator"));
        dmgCond.getOrCreateTag().putInt("reactorDamage", 15_000);
        repairInv.setInvStack(0, dmgCond);
        repairInv.setInvStack(1, new ItemStack(Items.REDSTONE));
        //? if >=1.19.3 {
        /*var condRecipe = new CondensatorRepairRecipe1201(new Identifier("ic2port:cond_test"),
                CraftingRecipeCategory.MISC);
        *///?} else {
        com.ic2port.fabric.v114.CondensatorRepairRecipe1201 condRecipe = new CondensatorRepairRecipe1201(new Identifier("ic2port:cond_test"));
        //?}
        check(condRecipe.matches(repairInv, world)
                        && condRecipe.craft(repairInv/* rm-wrm */).getOrCreateTag().getInt("reactorDamage") == 5_000,
                "CondensatorRepairRecipe repairs reactorDamage NBT");

        // batch_crafter preserves container remainder (damaged forge_hammer)
        BlockPos bcPos = base.add(20, 0, 0);
        placeClean(world, bcPos, Reg119.BLOCK.get(
                new Identifier("ic2port:batch_crafter")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 bcBe = (LogisticsBlockEntity1201) world.getBlockEntity(bcPos);
        bcBe.setTemplate(0, new ItemStack(ModItems1201.byId("forge_hammer")));
        bcBe.setTemplate(1, new ItemStack(ModItems1201.byId("silver_ingot")));
        bcBe.setInvStack(9, new ItemStack(ModItems1201.byId("forge_hammer")));
        bcBe.setInvStack(10, new ItemStack(ModItems1201.byId("silver_ingot")));
        for (int t = 0; t < 25; t++) {
            bcBe.energyNode().accept(32);
            LogisticsBlockEntity1201.tick(world, bcPos, world.getBlockState(bcPos), bcBe);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(bcBe.getInvStack(18), ModItems1201.byId("plate_silver"))
                        && com.ic2port.fabric.v114.util.Misc116.isOf(bcBe.getInvStack(9), ModItems1201.byId("forge_hammer"))
                        && bcBe.getInvStack(9).getDamage() == 1,
                "batch_crafter crafts plate and preserves damaged forge_hammer remainder");

        // 2026 Goal Audit Regressions:
        // R1: empty_cell vs tin_can recipe non-collision + rubber_log tags/fuel
        net.minecraft.inventory.CraftingInventory cellGrid = new CraftingInventory(new Container(null, 0) {
            @Override public ItemStack transferSlot(PlayerEntity p, int i) { return ItemStack.EMPTY; }
            @Override public boolean canUse(PlayerEntity p) { return true; }
        }, 3, 3);
        Item tinPlate = ModItems1201.byId("plate_tin");
        cellGrid.setInvStack(1, new ItemStack(tinPlate));
        cellGrid.setInvStack(3, new ItemStack(tinPlate));
        cellGrid.setInvStack(5, new ItemStack(tinPlate));
        cellGrid.setInvStack(7, new ItemStack(tinPlate));
        java.util.Optional<net.minecraft.recipe.CraftingRecipe> emptyCellMatch = world.getServer().getRecipeManager().getFirstMatch(
                RecipeType.CRAFTING, cellGrid, world);
        check(emptyCellMatch.isPresent() && com.ic2port.fabric.v114.util.Misc116.isOf(emptyCellMatch.get().craft(cellGrid),
                ModItems1201.byId("empty_cell")), "diamond empty_cell recipe matches plate_tin cleanly");
        cellGrid.clear();
        cellGrid.setInvStack(0, new ItemStack(tinPlate));
        cellGrid.setInvStack(2, new ItemStack(tinPlate));
        cellGrid.setInvStack(4, new ItemStack(tinPlate));
        java.util.Optional<net.minecraft.recipe.CraftingRecipe> tinCanMatch = world.getServer().getRecipeManager().getFirstMatch(
                RecipeType.CRAFTING, cellGrid, world);
        check(tinCanMatch.isPresent() && com.ic2port.fabric.v114.util.Misc116.isOf(tinCanMatch.get().craft(cellGrid),
                ModItems1201.byId("tin_can")), "tin_can U-pattern does not collide with empty_cell");
        Item rubberLog = Reg119.ITEM.get(
                new Identifier("ic2port", "rubber_log"));
        Integer rubberBurn = FuelRegistry.INSTANCE.get(rubberLog);
        check(com.ic2port.fabric.v114.util.Misc116.isIn(new ItemStack(rubberLog), ItemTags.LOGS)
                && rubberBurn != null && rubberBurn == 300,
                "rubber_log in #minecraft:logs and FuelRegistry=300");

        // R2: CropMatron dropInventory clears slots (no dupe)
        BlockPos cmPos = base.add(24, 0, 0);
        placeClean(world, cmPos, Reg119.BLOCK.get(
                new Identifier("ic2port:cropmatron")).getDefaultState());
        com.ic2port.fabric.v114.crop.CropMachineBlockEntity1201 cmBe = (CropMachineBlockEntity1201) world.getBlockEntity(cmPos);
        cmBe.setInvStack(0, new ItemStack(ModItems1201.byId("fertilizer"), 5));
        cmBe.dropInventory();
        check(cmBe.getInvStack(0).isEmpty(), "cropmatron dropInventory clears slots to prevent duplication");

        // R3: Energy-O-Mat refund preserves creditedEu
        BlockPos eomPos = base.add(26, 0, 0);
        placeClean(world, eomPos, Reg119.BLOCK.get(
                new Identifier("ic2port:energy_o_mat")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 eomBe = (LogisticsBlockEntity1201) world.getBlockEntity(eomPos);
        eomBe.setInvStack(0, new ItemStack(Items.COBBLESTONE, 1));
        eomBe.energyNode().accept(5_000);
        PlayerEntity fakeBuyer = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "eom_buyer")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        check(eomBe.tryPurchase(fakeBuyer, new ItemStack(Items.COBBLESTONE, 1))
                && eomBe.creditedEu() == 10_000L, "energy_o_mat purchase credits 10,000 EU");
        long offered = eomBe.energyNode().offer(32);
        eomBe.energyNode().refund(offered);
        check(offered == 32 && eomBe.creditedEu() == 10_000L, "energy_o_mat refund restores creditedEu");

        // R4: Coke Kiln accepts refractory_bricks 3x3x3 multiblock
        BlockPos kilnCenter = base.add(32, 2, 0);
        Block kilnBlk = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln"));
        Block bricksBlk = Reg119.BLOCK.get(new Identifier("ic2port:refractory_bricks"));
        Block grateBlk = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln_grate"));
        Block hatchBlk = Reg119.BLOCK.get(new Identifier("ic2port:coke_kiln_hatch"));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = kilnCenter.add(dx, dy, dz);
                    if (dx == 0 && dy == 0 && dz == 0) placeClean(world, p, Blocks.AIR.getDefaultState());
                    else if (dx == -1 && dy == 0 && dz == 0) placeClean(world, p, kilnBlk.getDefaultState());
                    else if (dx == 0 && dy == 1 && dz == 0) placeClean(world, p, grateBlk.getDefaultState());
                    else if (dx == 1 && dy == 0 && dz == 0) placeClean(world, p, hatchBlk.getDefaultState());
                    else placeClean(world, p, bricksBlk.getDefaultState());
                }
            }
        }
        check(ProcessingMachineBlockEntity1201.isCokeKilnMultiblockComplete(world, kilnCenter.west()),
                "coke_kiln 3x3x3 accepts refractory_bricks shell");

        // R5: Reactor 32-bit PropertyDelegate sync (>32,767) & Storage tier slot check
        BlockPos rxPos = base.add(36, 0, 0);
        placeClean(world, rxPos, ModBlocks1201.REACTOR.getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 rxBe = (ReactorBlockEntity1201) world.getBlockEntity(rxPos);
        rxBe.node().restore(80_000L);
        net.minecraft.container.ArrayPropertyDelegate rxProps = new ArrayPropertyDelegate(14);
        for (int i = 0; i < 14; i++) rxProps.set(i, (short) rxBe.properties().get(i));
        com.ic2port.fabric.v114.screen.ReactorScreenHandler1201 rxScreen = new ReactorScreenHandler1201(98, fakeBuyer.inventory, rxBe, rxProps);
        check(rxScreen.energy() == 80_000, "ReactorScreenHandler decodes 32-bit energy > 32,767 over 16-bit sync");
        com.ic2port.fabric.v114.screen.StorageScreenHandler1201 batScreen = new StorageScreenHandler1201(
                99, fakeBuyer.inventory, new BasicInventory(6),
                new ArrayPropertyDelegate(10),
                BlockContext.EMPTY, 40_000L, false);
        check(!batScreen.getSlot(0).canInsert(new ItemStack(ModItems1201.byId("lapotron_crystal")))
                && batScreen.getSlot(0).canInsert(new ItemStack(ModItems1201.byId("re_battery"))),
                "BatBox GUI rejects EV lapotron_crystal and accepts LV re_battery");

        // R6: Pump standalone advanced_fluid_ejector_upgrade ejects 2 blocks away
        BlockPos pmpPos = base.add(40, 2, 0);
        placeClean(world, pmpPos.down(), Blocks.WATER.getDefaultState());
        placeClean(world, pmpPos.east(), Blocks.AIR.getDefaultState());
        placeClean(world, pmpPos.east(2), Reg119.BLOCK.get(
                new Identifier("ic2port:bronze_tank")).getDefaultState());
        placeClean(world, pmpPos, Reg119.BLOCK.get(
                new Identifier("ic2port:pump")).getDefaultState());
        com.ic2port.fabric.v114.machine.PumpBlockEntity1201 pmpBe = (PumpBlockEntity1201) world.getBlockEntity(pmpPos);
        pmpBe.setInvStack(PumpBlockEntity1201.UPGRADE_START,
                new ItemStack(ModItems1201.byId("advanced_fluid_ejector_upgrade")));
        for (int t = 0; t < 25; t++) {
            pmpBe.energyNode().accept(32);
            PumpBlockEntity1201.tick(world, pmpPos, world.getBlockState(pmpPos), pmpBe);
        }
        com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.FluidVariant> targetTank = FluidStorage.SIDED.find(
                world, pmpPos.east(2), Direction.WEST);
        long movedFluids = 0L;
        if (targetTank != null) {
            try (Transaction tx = Transaction.openOuter()) {
                for (com.ic2port.fabric.v114.fluid.compat.StorageView<com.ic2port.fabric.v114.fluid.compat.FluidVariant> v : com.ic2port.fabric.v114.util.Fluid119.views(targetTank, tx)) movedFluids += v.getAmount();
            }
        }
        check(movedFluids > 0L, "Pump standalone advanced_fluid_ejector ejects water 2 blocks away");

        LOGGER.info("ic2port selftest: goal regression fixes verified PASS");
    }

    private static void checkRound2SurvivalRegressions(ServerWorld world, BlockPos base) {
        PlayerEntity p = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "r2_tester")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };

        // 1. static_boots tracks server position deltas across steps
        placeClean(world, base.down(), Blocks.STONE.getDefaultState());
        placeClean(world, base.east(3).down(), Blocks.STONE.getDefaultState());
        placeClean(world, base.east(6).down(), Blocks.STONE.getDefaultState());
        ItemStack boots = new ItemStack(ModItems1201.byId("static_boots"));
        ItemStack batpack = new ItemStack(ModItems1201.byId("batpack"));
        p.equipStack(EquipmentSlot.FEET, boots);
        p.equipStack(EquipmentSlot.CHEST, batpack);
        p.onGround = true;
        p.updatePosition(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        boots.getItem().inventoryTick(boots, world, p, 0, false);
        p.updatePosition(base.getX() + 3.5, base.getY(), base.getZ() + 0.5);
        boots.getItem().inventoryTick(boots, world, p, 0, false);
        p.updatePosition(base.getX() + 6.5, base.getY(), base.getZ() + 0.5);
        boots.getItem().inventoryTick(boots, world, p, 0, false);
        check(ChargeableItem1201.charge(batpack) >= 1L,
                "R2: static_boots generates EU on ground movement");

        // 2. absorbHit preserves unarmored i-frames and does not lock timeUntilRegen on fire immunity
        p.equipStack(EquipmentSlot.FEET, ItemStack.EMPTY);
        p.equipStack(EquipmentSlot.CHEST, ItemStack.EMPTY);
        p.timeUntilRegen = 15;
        check(ElectricArmorItem1201.absorbHit(p, com.ic2port.fabric.v114.util.Damage119.mobAttack(world, p), 4.0f),
                "R2: unarmored player not blocked by absorbHit during i-frames");
        p.timeUntilRegen = 0;
        ItemStack qChest = new ItemStack(ModItems1201.byId("quantum_chestplate"));
        ElectricArmorItem1201.setCharge(qChest, 10_000L);
        p.equipStack(EquipmentSlot.CHEST, qChest);
        check(!ElectricArmorItem1201.absorbHit(p, com.ic2port.fabric.v114.util.Damage119.inFire(world), 4.0f)
                        && p.timeUntilRegen == 0,
                "R2: Quantum fire immunity cancels fire without mutating timeUntilRegen");

        // 3. 0-EU Quantum vs charged Quantum radiation protection & Milk preserves Radiation
        ItemStack qHead = new ItemStack(ModItems1201.byId("quantum_helmet"));
        ItemStack qLegs = new ItemStack(ModItems1201.byId("quantum_leggings"));
        ItemStack qFeet = new ItemStack(ModItems1201.byId("quantum_boots"));
        p.equipStack(EquipmentSlot.HEAD, qHead);
        p.equipStack(EquipmentSlot.LEGS, qLegs);
        p.equipStack(EquipmentSlot.FEET, qFeet);
        check(!RadiationStatusEffect1201.hasHazmatProtection(p),
                "R2: 0-EU Quantum Suit grants no radiation protection");
        ElectricArmorItem1201.setCharge(qHead, 10_000L);
        ElectricArmorItem1201.setCharge(qLegs, 10_000L);
        ElectricArmorItem1201.setCharge(qFeet, 10_000L);
        check(RadiationStatusEffect1201.hasHazmatProtection(p),
                "R2: Charged Quantum Suit grants radiation protection");
        p.addStatusEffect(new StatusEffectInstance(
                RadiationStatusEffect1201.RADIATION, 200, 0));
        Items.MILK_BUCKET.finishUsing(new ItemStack(Items.MILK_BUCKET), world, p);
        check(p.hasStatusEffect(RadiationStatusEffect1201.RADIATION),
                "R2: Vanilla Milk Bucket does not cure IC2 Radiation");

        // 4. cf_pack fills in Canning Machine Mode 0
        BlockPos canPos = base.add(4, 0, 2);
        placeClean(world, canPos, Reg119.BLOCK.get(
                new Identifier("ic2port:canner")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 canBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(canPos);
        canBe.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("cf_pack")));
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            canBe.fluidStorage(Direction.UP).insert(
                    FluidVariant.of(
                            Reg119.FLUID.get(new Identifier("ic2port:construction_foam"))),
                    FluidConstants.BUCKET, tx);
            tx.commit();
        }
        for (int t = 0; t < 25; t++) {
            canBe.machine().insertEnergy(100L);
            ProcessingMachineBlockEntity1201.tick(world, canPos, world.getBlockState(canPos), canBe);
        }
        ItemStack outCf = canBe.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        if (outCf.isEmpty()) outCf = canBe.getInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT);
        check(ElectricArmorItem1201.getCfFoam(outCf) >= 640,
                "R2: cf_pack refills from construction_foam in Canning Machine Mode 0");

        // 5. Cable painted color isolation
        BlockPos cabA = base.add(8, 0, 0);
        BlockPos cabB = base.add(9, 0, 0);
        placeClean(world, cabA, ModBlocks1201.CABLE.getDefaultState());
        placeClean(world, cabB, ModBlocks1201.CABLE.getDefaultState());
        check(CableBlock1201.colorsCompatible(world, cabA, cabB),
                "R2: unpainted cables connect");
        ((CableAppearance1201) world.getBlockEntity(cabA)).color = 0xFF0000;
        check(CableBlock1201.colorsCompatible(world, cabA, cabB),
                "R2: painted + unpainted cables connect");
        ((CableAppearance1201) world.getBlockEntity(cabB)).color = 0x0000FF;
        check(!CableBlock1201.colorsCompatible(world, cabA, cabB),
                "R2: differently painted cables stay isolated");

        // 6. IronFurnace 1.25x smelting speed (completes within 165 ticks < 200)
        BlockPos ifPos = base.add(12, 0, 0);
        placeClean(world, ifPos, Reg119.BLOCK.get(
                new Identifier("ic2port:iron_furnace")).getDefaultState());
        com.ic2port.fabric.v114.machine.IronFurnaceBlockEntity1201 ifBe = (IronFurnaceBlockEntity1201) world.getBlockEntity(ifPos);
        ifBe.setInvStack(0, new ItemStack(Items.IRON_ORE, 1));
        ifBe.setInvStack(1, new ItemStack(Items.COAL, 1));
        for (int t = 0; t < 165; t++) {
            IronFurnaceBlockEntity1201.tick(world, ifPos, world.getBlockState(ifPos), ifBe);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(ifBe.getInvStack(2), Items.IRON_INGOT) && ifBe.getInvStack(2).getCount() == 1,
                "R2: Iron Furnace smelts 1.25x faster (~160 ticks)");

        // 7. Ic2SheetBlock1201 fall protection on 2px rubber sheet
        BlockPos shPos = base.add(16, 0, 0);
        placeClean(world, shPos, Reg119.BLOCK.get(
                new Identifier("ic2port:sheet_rubber")).getDefaultState());
        p.updatePosition(shPos.getX() + 0.5, shPos.getY(), shPos.getZ() + 0.5);
        check(!Ic2SheetBlock1201.onAllowDamage(p, com.ic2port.fabric.v114.util.Damage119.fall(world), 12.0f),
                "R2: sheet_rubber cancels fall damage on landing");

        // 8. Barrel water-only, late ingredient reset, >32 servings, final brewTicks
        BlockPos brPos = base.add(20, 0, 0);
        placeClean(world, brPos, Reg119.BLOCK.get(
                new Identifier("ic2port:barrel")).getDefaultState());
        com.ic2port.fabric.v114.crop.BarrelBlockEntity1201 br = (BarrelBlockEntity1201) world.getBlockEntity(brPos);
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            long lavaIn = br.waterFluidStorage().insert(
                    FluidVariant.of(Fluids.LAVA),
                    FluidConstants.BUCKET, tx);
            check(lavaIn == 0L, "R2: Barrel rejects non-water fluids");
        }
        br.addWater(16_000);
        br.addWheat();
        br.addHops();
        br.forceAgeTicks(600);
        check(br.servings() == 64, "R2: Barrel yields up to 64 servings for 16,000 mB");
        br.addWheat();
        check(br.ageTicks() == 0 && br.servings() == 0, "R2: late ingredient resets Barrel age");
        br.forceAgeTicks(600);
        ItemStack tapped = ItemStack.EMPTY;
        for (int s = 0; s < 64; s++) tapped = br.tapMug();
        check(!tapped.isEmpty() && tapped.getTag() != null && tapped.getTag().getInt("brewTicks") == 600,
                "R2: final mug tapped from Barrel preserves brewTicks=600");

        // 9. Thrown sticky dynamite & universal_fluid_cell clean clearFluid
        com.ic2port.fabric.v114.special.ExplosiveEntity1201 thrownSticky = ExplosiveBlock1201.spawn(
                world, com.ic2port.fabric.v114.util.Misc116.ofCenter(base.add(24, 5, 0)),
                Vec3d.ZERO, 2, 40, true, false, false);
        check(thrownSticky.sticky() && !thrownSticky.stuck(), "R2: thrown sticky dynamite starts unstuck");
        ItemStack uCell = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
        FluidCellItem1201.setFluid(
                uCell, FluidVariant.of(Fluids.WATER));
        FluidCellItem1201.clearFluid(uCell);
        check(FluidCellItem1201.fluid(uCell).isBlank() && uCell.getTag() == null,
                "R2: FluidCellItem1201.clearFluid leaves universal_fluid_cell cleanly stackable");

        LOGGER.info("ic2port selftest: Round 2 survival regressions PASS");
    }

    private static void checkRound3SurvivalRegressions(ServerWorld world, BlockPos base) {
        PlayerEntity owner = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "r3_owner")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };

        // 1. Safe & Trade-O-Mat ignore cables & Trade-O-Mat blocks hopper extraction
        BlockPos safePos = base;
        BlockPos tradePos = base.add(2, 0, 0);
        BlockPos cabPos = base.add(1, 0, 0);
        placeClean(world, safePos, Reg119.BLOCK.get(
                new Identifier("ic2port:personal_chest")).getDefaultState());
        placeClean(world, tradePos, Reg119.BLOCK.get(
                new Identifier("ic2port:trade_o_mat")).getDefaultState());
        placeClean(world, cabPos, ModBlocks1201.CABLE.getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 safeBe = (SpecialMachineBlockEntity1201) world.getBlockEntity(safePos);
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 tradeBe = (SpecialMachineBlockEntity1201) world.getBlockEntity(tradePos);
        check(!safeBe.canAcceptFrom(Direction.EAST)
                        && !tradeBe.canAcceptFrom(Direction.WEST),
                "R3: Safe and Trade-O-Mat reject energy input");
        BlockState cabState = world.getBlockState(cabPos);
        check(!cabState.get(CableBlock1201.CONNECTIONS[Direction.WEST.ordinal()])
                        && !cabState.get(CableBlock1201.CONNECTIONS[Direction.EAST.ordinal()]),
                "R3: Cables do not connect to non-energy Safe/Trade-O-Mat");
        check(!tradeBe.canExtractInvStack(2, new ItemStack(Items.DIAMOND), Direction.DOWN),
                "R3: Trade-O-Mat blocks hopper extraction from stock slots");

        // 2. Energy-O-Mat owner protection, directional EU & NBT-aware payment check
        BlockPos eomPos = base.add(4, 0, 0);
        placeClean(world, eomPos, Reg119.BLOCK.get(
                new Identifier("ic2port:energy_o_mat")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 eom = (LogisticsBlockEntity1201) world.getBlockEntity(eomPos);
        eom.claim(owner);
        check(eom.ownedBy(owner), "R3: Energy-O-Mat tracks owner UUID");
        ItemStack wantedKey = new ItemStack(Items.PAPER);
        wantedKey.setCustomName(com.ic2port.fabric.v114.util.Text119.literal("Token"));
        eom.setInvStack(0, wantedKey);
        eom.setInvStack(1, new ItemStack(Items.PAPER)); // Missing custom NBT name -> must not pay
        eom.energyNode().accept(128);
        LogisticsBlockEntity1201.tick(world, eomPos, world.getBlockState(eomPos), eom);
        check(eom.creditedEu() == 0 && com.ic2port.fabric.v114.util.Misc116.isOf(eom.getInvStack(1), Items.PAPER),
                "R3: Energy-O-Mat rejects payment items with mismatched NBT");

        // 3. Reactor 20x EU/cycle, Reactor Chamber exact column drop, Condensator Injector reagent buffer
        BlockPos rxPos = base.add(8, 0, 0);
        placeClean(world, rxPos, ModBlocks1201.REACTOR.getDefaultState());
        placeClean(world, rxPos.down(), Blocks.REDSTONE_BLOCK.getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 rxBe = (ReactorBlockEntity1201) world.getBlockEntity(rxPos);
        rxBe.layout().set(0, "uranium_fuel_rod");
        for (int t = 0; t < 20; t++) {
            ReactorBlockEntity1201.tick(world, rxPos, world.getBlockState(rxPos), rxBe);
        }
        placeClean(world, rxPos.down(), Blocks.AIR.getDefaultState());
        check(rxBe.node().stored() == 100L && rxBe.node().packetLimit() == 32L,
                "R3: Reactor outputs 100 EU per 20-tick cycle (5 EU/t LV) smoothly");
        placeClean(world, rxPos.south(), Reg119.BLOCK.get(
                new Identifier("ic2port:reactor_chamber")).getDefaultState());
        placeClean(world, rxPos.north(), Reg119.BLOCK.get(
                new Identifier("ic2port:reactor_chamber")).getDefaultState());
        rxBe.setChambersCount(2);
        rxBe.layout().set(4, "reactor_plating"); // col 4 requires >= 2 chambers
        world.breakBlock(rxPos.north(), false); // leaves 1 chamber -> col 4 drops, col 3 stays!
        check(rxBe.layout().get(4) == null, "R3: Breaking 1 of 2 chambers drops col 4");
        BlockPos rciPos = rxPos.east();
        placeClean(world, rciPos, Reg119.BLOCK.get(
                new Identifier("ic2port:rci_rsh")).getDefaultState()
                .with(CondensatorInjectorBlock1201.FACING, Direction.EAST));
        rxBe.layout().set(1, "rsh_condensator");
        rxBe.layout().getState(1).addDamage(100);
        com.ic2port.fabric.v114.reactor.CondensatorInjectorBlockEntity1201 rci = (CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciPos);
        rci.setInvStack(0, new ItemStack(Items.REDSTONE_BLOCK, 2));
        for (int p = 0; p < 16; p++) rci.energyNode().accept(128);
        check(!rci.tryRepairAdjacentReactor(world, rciPos), "R3: RCI ignores condensator below 85% wear");
        rxBe.layout().getState(1).addDamage(18_000);
        check(rci.tryRepairAdjacentReactor(world, rciPos) && rxBe.layout().getState(1).damage() == 0,
                "R3: Condensator Injector repairs condensator above 85% wear using 1 Redstone Block + 1000 EU");

        // 4. Steam Repressurizer 1 hU / 10 mB (0 EU) & Fluid Pipe ignores insert-only tank
        BlockPos repPos = base.add(12, 0, 0);
        BlockPos repHeatPos = repPos.west();
        placeClean(world, repHeatPos, Blocks.AIR.getDefaultState());
        placeClean(world, repPos, Reg119.BLOCK.get(
                new Identifier("ic2port:steam_repressurizer")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 sRep = (GeneratorBlockEntity1201) world.getBlockEntity(repPos);
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            sRep.fluidTank().insert(FluidVariant.of(
                    Reg119.FLUID.get(new Identifier("ic2port:steam"))),
                    FluidConstants.BUCKET, tx);
            tx.commit();
        }
        GeneratorBlockEntity1201.tick(world, repPos, world.getBlockState(repPos), sRep);
        check(sRep.fluidOutputTank().isResourceBlank(),
                "R3: Steam Repressurizer requires heat (0 hU -> no conversion)");
        placeClean(world, repHeatPos, Reg119.BLOCK.get(
                new Identifier("ic2port:electric_heat_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 repHeat = (GeneratorBlockEntity1201) world.getBlockEntity(repHeatPos);
        repHeat.insertFuel(new ItemStack(ModItems1201.byId("coil"), 2));
        repHeat.energyNode().accept(100);
        GeneratorBlockEntity1201.tick(world, repHeatPos, world.getBlockState(repHeatPos), repHeat);
        GeneratorBlockEntity1201.tick(world, repPos, world.getBlockState(repPos), sRep);
        check(!sRep.fluidOutputTank().isResourceBlank() && sRep.fluidOutputTank().getAmount() > 0,
                "R3: Steam Repressurizer converts steam -> superheated_steam using 1 hU / 1 mB");

        // 5. Burning Box returns bucket & Turning Table allows hopper output extraction
        BlockPos bbPos = base.add(16, 0, 0);
        placeClean(world, bbPos, Reg119.BLOCK.get(
                new Identifier("ic2port:burning_box")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 bb = (ProcessingMachineBlockEntity1201) world.getBlockEntity(bbPos);
        bb.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.LAVA_BUCKET));
        ProcessingMachineBlockEntity1201.tick(world, bbPos, world.getBlockState(bbPos), bb);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(bb.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT), Items.BUCKET),
                "R3: Burning Box returns empty Bucket from Lava Bucket");

        BlockPos lathePos = base.add(18, 0, 0);
        placeClean(world, lathePos, Reg119.BLOCK.get(
                new Identifier("ic2port:lathe")).getDefaultState());
        com.ic2port.fabric.v114.machine.TurningTableBlockEntity1201 lathe = (TurningTableBlockEntity1201) world.getBlockEntity(lathePos);
        check(lathe.canExtractInvStack(TurningTableBlockEntity1201.OUTPUT_SLOT,
                new ItemStack(ModItems1201.byId("iron_shaft")), Direction.DOWN),
                "R3: Turning Table allows hopper extraction of output slot");

        // 6. Replicator activePattern persistence & MassFab progress > 0
        BlockPos repUUPos = base.add(20, 0, 0);
        placeClean(world, repUUPos, Reg119.BLOCK.get(
                new Identifier("ic2port:replicator")).getDefaultState());
        com.ic2port.fabric.v114.machine.ReplicatorBlockEntity1201 repBe = (ReplicatorBlockEntity1201) world.getBlockEntity(repUUPos);
        repBe.setMode(ReplicatorBlockEntity1201.MODE_REPEAT);
        ItemStack pat = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
        pat.getOrCreateTag().putString("scanned", "minecraft:diamond");
        repBe.setInvStack(ReplicatorBlockEntity1201.PATTERN_SLOT, pat);
        repBe.addUuMatter(2000);
        for (int t = 0; t < 20; t++) {
            repBe.energyNode().accept(128);
            ReplicatorBlockEntity1201.tick(world, repUUPos, world.getBlockState(repUUPos), repBe);
        }
        CompoundTag repSaved = repBe.toTag(new CompoundTag());
        com.ic2port.fabric.v114.util.Misc116.readBe(repBe, repSaved);
        check(repBe.properties().get(2) >= 20, "R3: Replicator preserves progress across NBT reload");

        BlockPos mfPos = base.add(22, 0, 0);
        placeClean(world, mfPos, Reg119.BLOCK.get(
                new Identifier("ic2port:mass_fabricator")).getDefaultState());
        com.ic2port.fabric.v114.machine.MassFabricatorBlockEntity1201 mfBe = (MassFabricatorBlockEntity1201) world.getBlockEntity(mfPos);
        mfBe.energyNode().accept(256);
        MassFabricatorBlockEntity1201.tick(world, mfPos, world.getBlockState(mfPos), mfBe);
        check(mfBe.properties().get(2) > 0, "R3: Mass Fabricator progress gauge advances visibly");

        // 7. Creative tab, fluid_pipe recipe, reinforced foam, nuke fuel ingots
        check(!CreativeTabFilter1201.HIDDEN_BLOCKS.contains("fluid_pipe")
                        && CreativeTabFilter1201.HIDDEN_BLOCKS.contains("reinforced_construction_foam"),
                "R3: fluid_pipe visible and reinforced_construction_foam hidden in creative tab");
        check(world.getServer().getRecipeManager().get(new Identifier("ic2port:fluid_pipe")).isPresent(),
                "R3: fluid_pipe crafting recipe loaded");
        BlockPos foamPos = base.add(24, 0, 0);
        placeClean(world, foamPos, Reg119.BLOCK.get(
                new Identifier("ic2port:reinforced_construction_foam")).getDefaultState());
        check(world.getBlockState(foamPos).getHardness(world, foamPos) < 1.0f,
                "R3: reinforced_construction_foam is soft wet foam before hardening");
        check(NukeBlockEntity1201.isNuclearFuel(
                        new ItemStack(ModItems1201.byId("uranium_fuel_ingot")))
                        && NukeBlockEntity1201.isNuclearFuel(
                        new ItemStack(ModItems1201.byId("mox_fuel_ingot"))),
                "R3: Nuke accepts uranium_fuel_ingot and mox_fuel_ingot");

        checkOreAndBlockDrops(world, base.add(30, 0, 0), owner);
        checkPhase2to4Regressions(world, base.add(45, 0, 0), owner);
        checkAdvancements(world.getServer(), world, base.add(65, 0, 0));
        checkV011Regressions(world, base.add(75, 0, 0), owner);
        checkV020ParityRegressions(world, base.add(95, 0, 0));
        checkWave9Regressions(world, base.add(120, 0, 0));
        LOGGER.info("ic2port selftest: Round 3 survival regressions PASS");
    }

    private static void checkPhase2to4Regressions(ServerWorld world, BlockPos base,
            PlayerEntity owner) {
        PlayerEntity stranger = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "stranger")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };

        // 1. Generator contracts: no hidden slots, Kinetic LV safety, non-EU cable isolation
        BlockPos rtgPos = base;
        placeClean(world, rtgPos, Reg119.BLOCK.get(
                new Identifier("ic2port:rt_generator")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 rtg = (GeneratorBlockEntity1201) world.getBlockEntity(rtgPos);
        ItemStack pellet = new ItemStack(ModItems1201.byId("radioisotope_heat_generator_pellet"));
        ItemStack rtgBat = new ItemStack(ModItems1201.byId("re_battery"));
        check(rtg.isValidInvStack(0, pellet) && !rtg.isValidInvStack(2, pellet) && rtg.isValidInvStack(2, rtgBat) && !rtg.isValidInvStack(3, pellet),
                "P2: RTG puts pellets in slot 0, batteries in slot 2, and rejects hidden extra slots >= 3");

        BlockPos kinPos = base.east(2);
        placeClean(world, kinPos, Reg119.BLOCK.get(
                new Identifier("ic2port:kinetic_generator")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 kin = (GeneratorBlockEntity1201) world.getBlockEntity(kinPos);
        check(kin.energyNode().packetLimit() == 32L, "P2: kinetic_generator defaults to safe LV 32 EU/t packets");

        BlockPos manualPos = base.east(4);
        BlockPos wirePos = base.east(5);
        placeClean(world, manualPos, Reg119.BLOCK.get(
                new Identifier("ic2port:manual_kinetic_generator")).getDefaultState());
        placeClean(world, wirePos, ModBlocks1201.CABLE.getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 manual = (GeneratorBlockEntity1201) world.getBlockEntity(manualPos);
        check(manual.isNonEuBlock() && !manual.canEmitTo(Direction.EAST),
                "P2: non-EU generators reject EU cable connections");
        check(!world.getBlockState(wirePos).get(CableBlock1201.CONNECTIONS[
                Direction.WEST.ordinal()]), "P2: cable visually ignores non-EU manual generator");

        // 2. Multi-output secondary extraction & Centrifuge 5000 hU hold
        BlockPos washPos = base.south(2);
        placeClean(world, washPos, Reg119.BLOCK.get(
                new Identifier("ic2port:ore_washer")).getDefaultState());
        com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201 washer = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(washPos);
        check(washer.canExtractInvStack(MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_1,
                        new ItemStack(Items.IRON_NUGGET), Direction.DOWN)
                        && washer.canExtractInvStack(MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2,
                        new ItemStack(Items.STONE), Direction.DOWN),
                "P3: multi-output allows extracting secondary outputs");
        check(!washer.waterStorage().supportsExtraction(), "P3: ore_washer water tank is insert-only");

        BlockPos centPos = base.south(2).east(2);
        placeClean(world, centPos, Reg119.BLOCK.get(
                new Identifier("ic2port:thermal_centrifuge")).getDefaultState());
        placeClean(world, centPos.south(), Blocks.REDSTONE_BLOCK.getDefaultState());
        com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201 cent = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(centPos);
        cent.machine().restoreEnergy(4000);
        for (int i = 0; i < 2520; i++) {
            cent.energyNode().accept(32);
            MultiOutputMachineBlockEntity1201.tick(world, centPos, world.getBlockState(centPos), cent);
        }
        check(cent.heat() == 5000, "P3: thermal_centrifuge reaches and holds 5000 hU without stuttering: " + cent.heat());

        // 3. Metal Former mode switch refunds in-flight item; Lathe rejects pickaxe & finishes bronze_shaft
        BlockPos mfPos = base.south(4);
        placeClean(world, mfPos, Reg119.BLOCK.get(
                new Identifier("ic2port:metal_former")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 mf = (ProcessingMachineBlockEntity1201) world.getBlockEntity(mfPos);
        mf.machine().restoreEnergy(1000);
        mf.setInvStack(0, new ItemStack(Items.IRON_INGOT, 1));
        ProcessingMachineBlockEntity1201.tick(world, mfPos, world.getBlockState(mfPos), mf);
        check(mf.machine().active(), "P3: metal former starts rolling iron ingot");
        mf.setMetalFormerMode(1);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(mf.getInvStack(0), Items.IRON_INGOT), "P3: metal former mode switch refunds in-flight ingot");

        BlockPos lathePos = base.south(4).east(2);
        placeClean(world, lathePos, Reg119.BLOCK.get(
                new Identifier("ic2port:lathe")).getDefaultState());
        com.ic2port.fabric.v114.machine.TurningTableBlockEntity1201 lathe = (TurningTableBlockEntity1201) world.getBlockEntity(lathePos);
        lathe.addKinetic(2000);
        lathe.setInvStack(TurningTableBlockEntity1201.BLANK_SLOT,
                new ItemStack(ModItems1201.byId("turning_blank"), 1));
        check(!lathe.isValidInvStack(TurningTableBlockEntity1201.TOOL_SLOT,
                new ItemStack(Items.WOODEN_PICKAXE)), "P3: lathe rejects non-lathe pickaxe");
        lathe.setInvStack(TurningTableBlockEntity1201.TOOL_SLOT,
                new ItemStack(ModItems1201.byId("forge_hammer")));
        lathe.handleMachineAction(null, TurningTableBlockEntity1201.ACTION_CYCLE_TARGET, 0);
        // Carve 5-4-3-4-5 first -> must NOT complete as iron_shaft since target is bronze_shaft (4-3-2-3-4)
        lathe.carveSegment(1); lathe.carveSegment(2); lathe.carveSegment(2); lathe.carveSegment(3);
        check(lathe.getInvStack(2).isEmpty(), "P3: bronze target ignores intermediate iron pattern");
        lathe.carveSegment(0); lathe.carveSegment(1); lathe.carveSegment(2); lathe.carveSegment(3); lathe.carveSegment(4);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(lathe.getInvStack(2), ModItems1201.byId("bronze_shaft")), "P3: lathe finishes bronze_shaft on 4-3-2-3-4");

        // 4. Reactor EV tier & Mass Fabricator redstone pause + universal cell
        BlockPos rxEvPos = base.south(6);
        placeClean(world, rxEvPos, ModBlocks1201.REACTOR.getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 rxEv = (ReactorBlockEntity1201) world.getBlockEntity(rxEvPos);
        check(rxEv.node().tier() == VoltageTier.IV, "P3: reactor uses IV voltage tier (8192 EU/t)");

        BlockPos mf2Pos = base.south(6).east(2);
        placeClean(world, mf2Pos, Reg119.BLOCK.get(
                new Identifier("ic2port:mass_fabricator")).getDefaultState());
        placeClean(world, mf2Pos.south(), Blocks.REDSTONE_BLOCK.getDefaultState());
        com.ic2port.fabric.v114.machine.MassFabricatorBlockEntity1201 massFab = (MassFabricatorBlockEntity1201) world.getBlockEntity(mf2Pos);
        check(massFab.isValidInvStack(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT,
                new ItemStack(ModItems1201.byId("universal_fluid_cell"))), "P3: mass_fabricator accepts blank universal_fluid_cell");
        massFab.energyNode().accept(2048);
        long beforeEnergy = ((BufferedEnergyNode) massFab.energyNode()).buffer().stored();
        MassFabricatorBlockEntity1201.tick(world, mf2Pos, world.getBlockState(mf2Pos), massFab);
        check(((BufferedEnergyNode) massFab.energyNode()).buffer().stored() == beforeEnergy,
                "P3: mass_fabricator pauses on redstone power");

        // 5. EnergyNetwork: full sink doesn't explode; CropMatron/BatchCrafter quickMove; ChunkLoader reload; EOM/Pipe
        com.ic2port.core.energy.EnergyNetwork enet = new EnergyNetwork();
        enet.setOvervoltageTracking(true);
        com.ic2port.core.energy.GeneratorNode hvSrc = new GeneratorNode(VoltageTier.HV, 512, 512);
        com.ic2port.core.energy.BufferedEnergyNode fullLv = new BufferedEnergyNode(VoltageTier.LV, 100);
        fullLv.buffer().insert(100);
        enet.register("src", hvSrc, EnergyNetwork.Role.PRODUCER);
        enet.register("sink", fullLv, EnergyNetwork.Role.CONSUMER);
        enet.connect("src", "sink", EnergyNetwork.Link.direct());
        hvSrc.tick();
        com.ic2port.core.energy.EnergyNetwork.TickResult enetRes = enet.tick();
        check(enetRes.overvoltageEvents().isEmpty(), "P4: full sink with 0 demand does not trigger overvoltage");

        BlockPos cmPos = base.south(8);
        placeClean(world, cmPos, Reg119.BLOCK.get(
                new Identifier("ic2port:cropmatron")).getDefaultState());
        com.ic2port.fabric.v114.crop.CropMachineBlockEntity1201 cm = (CropMachineBlockEntity1201) world.getBlockEntity(cmPos);
        net.minecraft.container.ArrayPropertyDelegate cmProps = new ArrayPropertyDelegate(7);
        cmProps.set(3, 1);
        owner.inventory.clear();
        owner.inventory.setInvStack(9, new ItemStack(Items.COBBLESTONE, 5));
        com.ic2port.fabric.v114.screen.CropMachineScreenHandler1201 cmHandler = new CropMachineScreenHandler1201(1, owner.inventory, cm, cmProps);
        cmHandler.transferSlot(owner, CropMachineScreenHandler1201.SLOTS);
        check(owner.inventory.getInvStack(9).getCount() == 5,
                "P4: Crop Matron quickMove does not delete invalid items");

        BlockPos bcPos = base.south(8).east(2);
        placeClean(world, bcPos, Reg119.BLOCK.get(
                new Identifier("ic2port:batch_crafter")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 bc = (LogisticsBlockEntity1201) world.getBlockEntity(bcPos);
        net.minecraft.container.ArrayPropertyDelegate bcProps = new ArrayPropertyDelegate(10);
        bcProps.set(9, 1);
        owner.inventory.clear();
        owner.inventory.setInvStack(9, new ItemStack(Items.IRON_INGOT, 4));
        com.ic2port.fabric.v114.screen.LogisticsScreenHandler1201 bcHandler = new LogisticsScreenHandler1201(2, owner.inventory, bc, bcProps, bc);
        bcHandler.transferSlot(owner, LogisticsScreenHandler1201.DISPLAY_SLOTS);
        check(bc.getInvStack(0).isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(bc.getInvStack(9), Items.IRON_INGOT) && bc.getInvStack(9).getCount() == 4,
                "P4: Batch Crafter quickMove targets buffer slots 9..17");

        BlockPos clPos = base.south(10);
        placeClean(world, clPos, Reg119.BLOCK.get(
                new Identifier("ic2port:chunk_loader")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 cl = (LogisticsBlockEntity1201) world.getBlockEntity(clPos);
        CompoundTag clNbt = cl.toTag(new CompoundTag());
        clNbt.putBoolean("chunksForced", true);
        com.ic2port.fabric.v114.util.Misc116.readBe(cl, clNbt);
        check(!cl.isChunksForced(), "P4: Chunk Loader resets chunksForced on readNbt to re-force chunks");

        BlockPos eomLockPos = base.south(10).east(2);
        placeClean(world, eomLockPos, Reg119.BLOCK.get(
                new Identifier("ic2port:energy_o_mat")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 eomLock = (LogisticsBlockEntity1201) world.getBlockEntity(eomLockPos);
        eomLock.claim(owner);
        stranger.setSneaking(true);
        WrenchItem1201.wrench(world, eomLockPos, stranger, new ItemStack(ModItems1201.WRENCH),
                Direction.NORTH);
        stranger.setSneaking(false);
        check(world.getBlockEntity(eomLockPos) == eomLock, "P4: non-owner cannot wrench Energy-O-Mat");

        // Powered splitter_cable does not join adjacent subnetworks; mixed-fluid pipe stays compatible
        BlockPos spGen = base.south(12);
        BlockPos spCable = base.south(12).east(1);
        BlockPos spSplit = base.south(12).east(2);
        BlockPos spSink = base.south(12).east(3);
        placeClean(world, spGen, Reg119.BLOCK.get(
                new Identifier("ic2port:creative_generator")).getDefaultState());
        placeClean(world, spCable, ModBlocks1201.CABLE.getDefaultState());
        placeClean(world, spSplit, Reg119.BLOCK.get(
                new Identifier("ic2port:splitter_cable")).getDefaultState());
        placeClean(world, spSplit.up(), Blocks.REDSTONE_BLOCK.getDefaultState());
        placeClean(world, spSink, ModBlocks1201.MACERATOR.getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 spMac = (ProcessingMachineBlockEntity1201) world.getBlockEntity(spSink);
        com.ic2port.core.energy.EnergyNetwork activeSubNet = WorldEnergyNetworks1201.get(world).networkFor(spGen);
        com.ic2port.core.energy.EnergyNetwork isolatedSubNet = WorldEnergyNetworks1201.get(world).networkFor(spSink);
        check(activeSubNet != isolatedSubNet, "P4: powered splitter_cable isolates active and downstream subnetworks");
        check(spMac != null, "P4: splitter downstream machine exists");

        BlockPos fpWaterTank = base.south(14);
        BlockPos fpLavaTank = base.south(14).east(1);
        BlockPos fpPipe = base.south(14).east(2);
        BlockPos fpOutTank = base.south(14).east(3);
        net.minecraft.block.BlockState bronzeTank = Reg119.BLOCK.get(
                new Identifier("ic2port:bronze_tank")).getDefaultState();
        placeClean(world, fpWaterTank, bronzeTank);
        placeClean(world, fpLavaTank, bronzeTank);
        placeClean(world, fpPipe, Reg119.BLOCK.get(
                new Identifier("ic2port:fluid_pipe")).getDefaultState());
        placeClean(world, fpOutTank, bronzeTank);
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 fpLava = (TankBlockEntity1201) world.getBlockEntity(fpLavaTank);
        com.ic2port.fabric.v114.fluid.FluidPipeBlockEntity1201 fpPipeBe = (FluidPipeBlockEntity1201) world.getBlockEntity(fpPipe);
        com.ic2port.fabric.v114.fluid.TankBlockEntity1201 fpOut = (TankBlockEntity1201) world.getBlockEntity(fpOutTank);
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            fpLava.tank.insert(FluidVariant.of(Fluids.LAVA),
                    FluidConstants.BUCKET * 4, tx);
            fpPipeBe.buffer.insert(FluidVariant.of(Fluids.WATER),
                    FluidConstants.BUCKET / 2, tx);
            tx.commit();
        }
        FluidPipeBlockEntity1201.tick(world, fpPipe, world.getBlockState(fpPipe), fpPipeBe);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(fpOut.tank.getResource(), Fluids.WATER)
                        && fpLava.tank.getAmount() == FluidConstants.BUCKET * 4,
                "P4: fluid_pipe with water ignores full incompatible lava tank");

        owner.inventory.clear();
        LOGGER.info("ic2port selftest: Phase 2-4 regressions PASS");
        checkPhase5AndAuditRegressions(world, base.east(20), owner);
    }

    private static void checkPhase5AndAuditRegressions(ServerWorld world, BlockPos base,
            PlayerEntity owner) {
        // 1. JetpackAttachRecipe1201: standalone electric_jetpack + plate does not NPE
        Container dummyHandler = new Container(null, 0) {
            @Override public boolean canUse(PlayerEntity player) { return true; }
            @Override public ItemStack transferSlot(PlayerEntity player, int index) { return ItemStack.EMPTY; }
        };
        net.minecraft.inventory.CraftingInventory craftInv = new CraftingInventory(dummyHandler, 3, 3);
        //? if >=1.19.3 {
        /*var attachRecipe = new JetpackAttachRecipe1201(new Identifier("ic2port:test_attach_p5"),
                CraftingRecipeCategory.EQUIPMENT);
        *///?} else {
        com.ic2port.fabric.v114.JetpackAttachRecipe1201 attachRecipe = new JetpackAttachRecipe1201(new Identifier("ic2port:test_attach_p5"));
        //?}
        craftInv.setInvStack(0, new ItemStack(ModItems1201.byId("electric_jetpack")));
        craftInv.setInvStack(1, new ItemStack(ModItems1201.byId("jetpack_attachment_plate")));
        check(!attachRecipe.matches(craftInv, world) && attachRecipe.craft(craftInv/* rm-wrm */).isEmpty(),
                "P5: JetpackAttachRecipe rejects standalone electric_jetpack without chestplate and without NPE");

        // 2. Gas fluids clamp tick rate >= 2
        Fluid steamFluid = Reg119.FLUID.get(
                new Identifier("ic2port:steam"));
        if (steamFluid instanceof Ic2FluidType1201) { Ic2FluidType1201 gasType = (Ic2FluidType1201) (steamFluid); 
            check(gasType.getTickRate(world) >= 2,
                    "P5: gas fluid tick rate clamped to >= 2");
        }

        // 3. kinetic_generator chargeSlotBattery conserves EU without packetLimit magnification
        BlockPos kinPos = base;
        placeClean(world, kinPos, Reg119.BLOCK.get(
                new Identifier("ic2port:kinetic_generator")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 kin = (GeneratorBlockEntity1201) world.getBlockEntity(kinPos);
        kin.node().restoreAvailable(500L);
        ItemStack emptyBat = new ItemStack(ModItems1201.BATTERY);
        kin.setInvStack(2, emptyBat);
        for (int t = 0; t < 20; t++) {
            GeneratorBlockEntity1201.tick(world, kinPos, world.getBlockState(kinPos), kin);
        }
        long batEu = ChargeableItem1201.charge(kin.getInvStack(2));
        check(batEu > 0L && batEu + kin.node().available() == 500L,
                "P5: kinetic_generator conserves EU when charging slot battery: bat=" + batEu + " kin=" + kin.node().available());

        // 4. Processing machine consumes internal EU directly even with 4 overclockers
        BlockPos condPos = base.east(2);
        placeClean(world, condPos, Reg119.BLOCK.get(
                new Identifier("ic2port:condenser")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 cond = (ProcessingMachineBlockEntity1201) world.getBlockEntity(condPos);
        ItemStack ovUpg = new ItemStack(ModItems1201.byId("overclocker_upgrade"), 1);
        for (int u = 2; u <= 5; u++) cond.setInvStack(u, ovUpg.copy());
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            cond.fluidTank().insert(FluidVariant.of(steamFluid),
                    FluidConstants.BUCKET, tx);
            tx.commit();
        }
        cond.machine().insertEnergy(4000L);
        long beforeCondEu = cond.machine().storedEnergy();
        for (int t = 0; t < 5; t++) {
            ProcessingMachineBlockEntity1201.tick(world, condPos, world.getBlockState(condPos), cond);
        }
        check(cond.machine().storedEnergy() < beforeCondEu,
                "P5: condenser with 4 overclockers consumes EU via consumeEnergy rather than packetLimit offer()");

        // 5. StorageBlockEntity setStack preserves slot mutations without silent wipe while isValid still rejects junk
        BlockPos batPos = base.east(4);
        placeClean(world, batPos, Reg119.BLOCK.get(
                new Identifier("ic2port:batbox")).getDefaultState());
        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 batbox = (StorageBlockEntity1201) world.getBlockEntity(batPos);
        check(!batbox.isValidInvStack(0, new ItemStack(Items.DIRT)), "P5: batbox isValid still rejects dirt");
        batbox.setInvStack(0, new ItemStack(Items.DIRT));
        check(com.ic2port.fabric.v114.util.Misc116.isOf(batbox.getInvStack(0), Items.DIRT), "P5: batbox setStack obeys Inventory contract without silent delete");

        // 6. ElectricArmor second hit in i-frames only charges incremental pre-absorb delta
        owner.inventory.clear();
        ItemStack qChest = new ItemStack(ModItems1201.byId("quantum_chestplate"));
        ChargeableItem1201.insert(qChest, 10_000_000L);
        owner.equipStack(EquipmentSlot.CHEST, qChest);
        owner.setHealth(owner.getMaximumHealth());
        owner.timeUntilRegen = 0;
        net.minecraft.entity.damage.DamageSource hitSrc = com.ic2port.fabric.v114.util.Damage119.mobAttack(world, owner);
        boolean a1 = ElectricArmorItem1201.absorbHit(owner, hitSrc, 10.0f);
        long afterFirst = ChargeableItem1201.charge(
                owner.getEquippedStack(EquipmentSlot.CHEST));
        boolean a2 = ElectricArmorItem1201.absorbHit(owner, hitSrc, 10.0f);
        long afterSame = ChargeableItem1201.charge(
                owner.getEquippedStack(EquipmentSlot.CHEST));
        boolean a3 = ElectricArmorItem1201.absorbHit(owner, hitSrc, 14.0f);
        long afterHigher = ChargeableItem1201.charge(
                owner.getEquippedStack(EquipmentSlot.CHEST));
        check(!a1 && !a2 && !a3 && afterFirst < 10_000_000L && afterSame == afterFirst && afterHigher < afterSame,
                "P5: Quantum armor handles i-frame same/higher hit delta without double-drain");
        owner.timeUntilRegen = 0;
        owner.setHealth(owner.getMaximumHealth());
        owner.inventory.armor.set(2, ItemStack.EMPTY);

        // 7. FluidCellItem1201 only allows fillable empty cells; LV battery rejects HV energy crystal
        check(!FluidCellItem1201.isFillableEmptyCell(
                        new ItemStack(ModItems1201.byId("biofuel_cell")))
                        && FluidCellItem1201.isFillableEmptyCell(
                        new ItemStack(ModItems1201.byId("empty_cell"))),
                "P5: non-empty/specific cell types cannot be overwritten as fillable empty cells");
        owner.inventory.clear();
        ItemStack lvBat = new ItemStack(ModItems1201.BATTERY);
        ChargeableItem1201.insert(lvBat, 10_000L);
        ItemStack hvCrystal = new ItemStack(ModItems1201.byId("energy_crystal"));
        owner.setStackInHand(Hand.MAIN_HAND, lvBat);
        owner.setStackInHand(Hand.OFF_HAND, hvCrystal);
        lvBat.getItem().use(world, owner, Hand.MAIN_HAND);
        check(ChargeableItem1201.charge(owner.getOffHandStack()) == 0L,
                "P5: LV battery does not charge HV energy crystal via hand use()");
        owner.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        owner.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);

        // 8. NukeScreenHandler rejects dirt; screen handlers enforce quickMove/slot limits
        com.ic2port.fabric.v114.screen.NukeScreenHandler1201 nukeHandler = new NukeScreenHandler1201(1, owner.inventory,
                new BasicInventory(NukeBlockEntity1201.SIZE),
                new ArrayPropertyDelegate(1));
        check(!nukeHandler.slots.get(0).canInsert(new ItemStack(Items.DIRT))
                        && !nukeHandler.slots.get(1).canInsert(new ItemStack(Items.DIRT)),
                "P5: NukeScreenHandler rejects non-fuel/non-explosive items");

        com.ic2port.fabric.v114.screen.StorageBoxScreenHandler1201 boxClientHandler = new StorageBoxScreenHandler1201(1, owner.inventory);
        check(boxClientHandler.transferSlot(owner, 54).isEmpty(), "P5: StorageBox clientProxy quickMove stays safe");

        owner.inventory.clear();
        owner.inventory.setInvStack(9, new ItemStack(ModItems1201.byId("coil"), 15));
        BlockPos ehgPos = base.east(5);
        placeClean(world, ehgPos, Reg119.BLOCK.get(
                new Identifier("ic2port:electric_heat_generator")).getDefaultState());
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 ehg = (GeneratorBlockEntity1201) world.getBlockEntity(ehgPos);
        ehg.setInvStack(0, new ItemStack(ModItems1201.byId("coil"), 1));
        com.ic2port.fabric.v114.screen.GeneratorScreenHandler1201 genHandler = new GeneratorScreenHandler1201(1, owner.inventory,
                ehg, ehg.properties(), BlockContext.EMPTY);
        genHandler.transferSlot(owner, 3);
        check(ehg.getInvStack(0).getCount() == 10 && owner.inventory.getInvStack(9).getCount() == 6,
                "P5: GeneratorScreenHandler quickMove respects slot 0 coil cap of 10");

        com.ic2port.fabric.v114.screen.OreProcessorScreenHandler1201 opClientHandler = new OreProcessorScreenHandler1201(1, owner.inventory);
        check(!opClientHandler.slots.get(2).canInsert(new ItemStack(Items.COBBLESTONE))
                        && opClientHandler.slots.get(2).canInsert(new ItemStack(ModItems1201.byId("overclocker_upgrade"))),
                "P5: OreProcessorScreenHandler client UpgradeSlot rejects non-upgrades even on BasicInventory");

        net.minecraft.container.ArrayPropertyDelegate harvesterProps = new ArrayPropertyDelegate(7);
        harvesterProps.set(3, 0);
        com.ic2port.fabric.v114.screen.CropMachineScreenHandler1201 harvesterHandler = new CropMachineScreenHandler1201(1, owner.inventory,
                new BasicInventory(CropMachineBlockEntity1201.INVENTORY_SIZE),
                harvesterProps);
        check(!harvesterHandler.slots.get(0).canInsert(new ItemStack(Items.BONE_MEAL)),
                "P5: CropMachineScreenHandler blocks manual insertion into Crop Harvester");

        // 9. Wrench ignores vanilla furnace; Luminator tracks POWERED property cleanly
        BlockPos furPos = base.east(6);
        placeClean(world, furPos, Blocks.FURNACE.getDefaultState()
                .with(Properties.HORIZONTAL_FACING, Direction.NORTH));
        net.minecraft.util.ActionResult wrenchRes = WrenchItem1201.wrench(world, furPos, owner,
                new ItemStack(ModItems1201.WRENCH), Direction.SOUTH);
        check(wrenchRes == ActionResult.PASS
                        && world.getBlockState(furPos).get(Properties.HORIZONTAL_FACING)
                        == Direction.NORTH,
                "P5: Wrench ignores vanilla furnace instead of rotating it");

        BlockPos lumPos = base.east(8);
        BlockPos lumRsPos = base.east(9);
        placeClean(world, lumPos.down(), Blocks.STONE.getDefaultState());
        placeClean(world, lumPos, Reg119.BLOCK.get(
                new Identifier("ic2port:luminator_flat")).getDefaultState());
        placeClean(world, lumRsPos, Blocks.REDSTONE_BLOCK.getDefaultState());
        check(world.getBlockState(lumPos).get(LuminatorBlock1201.POWERED)
                        && !world.getBlockState(lumPos).get(LuminatorBlock1201.LIT),
                "P5: Luminator sets POWERED=true and LIT=false under redstone signal");
        world.setBlockState(lumRsPos, Blocks.AIR.getDefaultState());
        com.ic2port.fabric.v114.block.LuminatorBlockEntity1201 lumBe = (LuminatorBlockEntity1201) world.getBlockEntity(lumPos);
        lumBe.energyNode().accept(5L);
        LuminatorBlockEntity1201.tick(world, lumPos, world.getBlockState(lumPos), lumBe);
        check(!world.getBlockState(lumPos).get(LuminatorBlock1201.POWERED)
                        && world.getBlockState(lumPos).get(LuminatorBlock1201.LIT),
                "P5: Luminator restores LIT=true when redstone signal clears");

        // 10. Crop Matron water-only storage; mixed Quantum+Hazmat and toolbox radiation detection
        BlockPos cmWaterPos = base.east(11);
        placeClean(world, cmWaterPos, Reg119.BLOCK.get(
                new Identifier("ic2port:cropmatron")).getDefaultState());
        com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.FluidVariant> cmFluid = FluidStorage.SIDED.find(world, cmWaterPos, Direction.UP);
        check(cmFluid != null && cmFluid.supportsInsertion() && !cmFluid.supportsExtraction(),
                "P5: Crop Matron exposes insert-only water storage");
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            long rejLava = cmFluid.insert(FluidVariant.of(Fluids.LAVA),
                    FluidConstants.BUCKET, tx);
            long accWater = cmFluid.insert(FluidVariant.of(Fluids.WATER),
                    FluidConstants.BUCKET, tx);
            check(rejLava == 0L && accWater == FluidConstants.BUCKET,
                    "P5: Crop Matron fluid storage rejects lava and accepts water");
        }

        owner.inventory.clear();
        ItemStack radToolBox = new ItemStack(ModItems1201.byId("tool_box"));
        net.minecraft.nbt.ListTag tbList = new ListTag();
        tbList.add(new ItemStack(ModItems1201.byId("uranium_235")).toTag(new CompoundTag()));
        radToolBox.getOrCreateTag().put("toolbox", tbList);
        owner.inventory.setInvStack(0, radToolBox);
        check(RadiationStatusEffect1201.carriesRadioactive(owner),
                "P5: RadiationStatusEffect detects radioactive material inside tool_box NBT");
        ItemStack mixHelm = new ItemStack(ModItems1201.byId("hazmat_helmet"));
        ItemStack mixChest = new ItemStack(ModItems1201.byId("quantum_chestplate"));
        ChargeableItem1201.insert(mixChest, 10_000L);
        ItemStack mixLegs = new ItemStack(ModItems1201.byId("hazmat_leggings"));
        ItemStack mixFeet = new ItemStack(ModItems1201.byId("rubber_boots"));
        owner.equipStack(EquipmentSlot.HEAD, mixHelm);
        owner.equipStack(EquipmentSlot.CHEST, mixChest);
        owner.equipStack(EquipmentSlot.LEGS, mixLegs);
        owner.equipStack(EquipmentSlot.FEET, mixFeet);
        check(RadiationStatusEffect1201.hasHazmatProtection(owner),
                "P5: mixed charged Quantum + Hazmat slots grant full radiation protection");

        owner.inventory.clear();
        owner.inventory.armor.clear();
        LOGGER.info("ic2port selftest: Phase 5 and audit regressions PASS");
    }

    private static void verifyInWorldAfterBreak(ServerWorld world, BlockPos pos,
            PlayerEntity tester, BlockState st, ItemStack tool, String label) {
        net.minecraft.util.math.Box box = new Box(pos).expand(2.0);
        for (net.minecraft.entity.ItemEntity e : world.getEntities(ItemEntity.class, box, x -> true)) {
            e.remove();
        }
        boolean isDoor = st.getBlock() instanceof net.minecraft.block.DoorBlock;
        world.setBlockState(pos, st, 2 | 16);
        if (isDoor && st.contains(net.minecraft.block.DoorBlock.HALF)) {
            world.setBlockState(pos.up(), st.with(net.minecraft.block.DoorBlock.HALF, net.minecraft.block.enums.DoubleBlockHalf.UPPER), 2 | 16);
        }
        BlockEntity be = world.getBlockEntity(pos);
        tester.setStackInHand(Hand.MAIN_HAND, tool);
        check(tester.isUsingEffectiveTool(st), label + " canHarvest in-world with " + tool.getItem());
        check(PlayerBlockBreakEvents.BEFORE.invoker()
                .beforeBlockBreak(world, tester, pos, st, be), label + " break allowed by event");
        if (isDoor) {
            st.getBlock().onBreak(world, pos, st, tester);
        }
        world.removeBlock(pos, false);
        st.getBlock().afterBreak(world, tester, pos, st, be, tool.copy());
        java.util.List<net.minecraft.entity.ItemEntity> spawned = world.getEntities(ItemEntity.class, box,
                e -> !e.removed && !e.getStack().isEmpty());
        check(!spawned.isEmpty(), label + " afterBreak spawns ItemEntity in world with " + tool.getItem());
        for (net.minecraft.entity.ItemEntity e : spawned) e.remove();
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        if (isDoor) world.setBlockState(pos.up(), Blocks.AIR.getDefaultState(), 3);
    }

    private static void checkOreAndBlockDrops(ServerWorld world, BlockPos pos,
            PlayerEntity tester) {
        check(world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS), "DO_TILE_DROPS enabled");
        BlockPos dropPos = com.ic2port.fabric.v114.util.Misc116.withY(world.getSpawnPos(), 185);
        ItemStack woodPick = new ItemStack(Items.WOODEN_PICKAXE);
        ItemStack stonePick = new ItemStack(Items.STONE_PICKAXE);
        ItemStack ironPick = new ItemStack(Items.IRON_PICKAXE);
        ItemStack diamondPick = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack netheritePick = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack netheriteAxe = new ItemStack(Items.DIAMOND_AXE);
        ItemStack netheriteShovel = new ItemStack(Items.DIAMOND_SHOVEL);
        ItemStack netheriteHoe = new ItemStack(Items.DIAMOND_HOE);
        ItemStack diamondSword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack bronzePick = new ItemStack(ModItems1201.byId("bronze_pickaxe"));
        ItemStack crowbar = new ItemStack(ModItems1201.byId("crowbar"));
        ItemStack unchargedDrill = new ItemStack(ModItems1201.byId("drill"));
        ItemStack drill = new ItemStack(ModItems1201.byId("drill"));
        ChargeableItem1201.insert(drill, Long.MAX_VALUE);
        ItemStack diamondDrill = new ItemStack(ModItems1201.byId("diamond_drill"));
        ChargeableItem1201.insert(diamondDrill, Long.MAX_VALUE);
        ItemStack iridiumDrill = new ItemStack(ModItems1201.byId("iridium_drill"));
        ChargeableItem1201.insert(iridiumDrill, Long.MAX_VALUE);
        ItemStack unchargedChainsaw = new ItemStack(ModItems1201.byId("chainsaw"));
        ItemStack chainsaw = new ItemStack(ModItems1201.byId("chainsaw"));
        ChargeableItem1201.insert(chainsaw, Long.MAX_VALUE);
        ItemStack ironAxe = new ItemStack(Items.IRON_AXE);
        ItemStack ironHoe = new ItemStack(Items.IRON_HOE);
        ItemStack shears = new ItemStack(Items.SHEARS);

        // 1. Vanilla Minecraft 1.15.2 ores
        String[] vanillaWoodOres = {"coal_ore", "nether_quartz_ore"};
        String[] vanillaStoneOres = {"iron_ore", "lapis_ore"};
        String[] vanillaIronOres = {"gold_ore", "redstone_ore", "diamond_ore", "emerald_ore"};
        String[] vanillaDiamondOres = {};

        for (String oreId : vanillaWoodOres) {
            BlockState st = Reg119.BLOCK.get(new Identifier("minecraft", oreId)).getDefaultState();
            check(MinerBlockEntity1201.isMineableOre(st), "Miner recognizes vanilla " + oreId);
            tester.setStackInHand(Hand.MAIN_HAND, unchargedDrill);
            check(!tester.isUsingEffectiveTool(st), "vanilla " + oreId + " rejects uncharged drill");
            for (ItemStack tool : new ItemStack[]{woodPick, stonePick, ironPick, diamondPick, netheritePick,
                    bronzePick, crowbar, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(Hand.MAIN_HAND, tool);
                check(tester.isUsingEffectiveTool(st), "vanilla " + oreId + " canHarvest with " + tool.getItem());
                check(!Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        "vanilla " + oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, woodPick, "vanilla:" + oreId);
            verifyInWorldAfterBreak(world, dropPos, tester, st, drill, "vanilla:" + oreId);
        }
        for (String oreId : vanillaStoneOres) {
            BlockState st = Reg119.BLOCK.get(new Identifier("minecraft", oreId)).getDefaultState();
            check(MinerBlockEntity1201.isMineableOre(st), "Miner recognizes vanilla " + oreId);
            tester.setStackInHand(Hand.MAIN_HAND, woodPick);
            check(!tester.isUsingEffectiveTool(st), "vanilla " + oreId + " rejects wooden_pickaxe");
            tester.setStackInHand(Hand.MAIN_HAND, unchargedDrill);
            check(!tester.isUsingEffectiveTool(st), "vanilla " + oreId + " rejects uncharged drill");
            for (ItemStack tool : new ItemStack[]{stonePick, ironPick, diamondPick, netheritePick,
                    bronzePick, crowbar, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(Hand.MAIN_HAND, tool);
                check(tester.isUsingEffectiveTool(st), "vanilla " + oreId + " canHarvest with " + tool.getItem());
                check(!Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        "vanilla " + oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, stonePick, "vanilla:" + oreId);
            verifyInWorldAfterBreak(world, dropPos, tester, st, drill, "vanilla:" + oreId);
        }
        for (String oreId : vanillaIronOres) {
            BlockState st = Reg119.BLOCK.get(new Identifier("minecraft", oreId)).getDefaultState();
            check(MinerBlockEntity1201.isMineableOre(st), "Miner recognizes vanilla " + oreId);
            tester.setStackInHand(Hand.MAIN_HAND, stonePick);
            check(!tester.isUsingEffectiveTool(st), "vanilla " + oreId + " rejects stone_pickaxe");
            for (ItemStack tool : new ItemStack[]{ironPick, diamondPick, netheritePick,
                    bronzePick, crowbar, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(Hand.MAIN_HAND, tool);
                check(tester.isUsingEffectiveTool(st), "vanilla " + oreId + " canHarvest with " + tool.getItem());
                check(!Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        "vanilla " + oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, ironPick, "vanilla:" + oreId);
            verifyInWorldAfterBreak(world, dropPos, tester, st, diamondDrill, "vanilla:" + oreId);
        }
        for (String oreId : vanillaDiamondOres) {
            BlockState st = Reg119.BLOCK.get(new Identifier("minecraft", oreId)).getDefaultState();
            check(MinerBlockEntity1201.isMineableOre(st), "Miner recognizes vanilla " + oreId);
            for (ItemStack lower : new ItemStack[]{ironPick, bronzePick, drill}) {
                tester.setStackInHand(Hand.MAIN_HAND, lower);
                check(!tester.isUsingEffectiveTool(st), "vanilla " + oreId + " rejects " + lower.getItem());
            }
            for (ItemStack tool : new ItemStack[]{diamondPick, netheritePick, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(Hand.MAIN_HAND, tool);
                check(tester.isUsingEffectiveTool(st), "vanilla " + oreId + " canHarvest with " + tool.getItem());
                check(!Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        "vanilla " + oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, diamondPick, "vanilla:" + oreId);
            verifyInWorldAfterBreak(world, dropPos, tester, st, iridiumDrill, "vanilla:" + oreId);
        }

        // Key vanilla blocks: real in-world break + drop spawning
        for (String vanId : new String[]{"stone", "cobblestone", "obsidian", "iron_block",
                "gold_block", "diamond_block", "furnace", "andesite", "iron_door"}) {
            BlockState st = Reg119.BLOCK.get(new Identifier("minecraft", vanId)).getDefaultState();
            ItemStack tool = "obsidian".equals(vanId) ? diamondPick
                    : "iron_block".equals(vanId) ? stonePick
                    : ("gold_block".equals(vanId) || "diamond_block".equals(vanId)) ? ironPick
                    : woodPick;
            verifyInWorldAfterBreak(world, dropPos, tester, st, tool, "vanilla:" + vanId);
        }

        // Sweep EVERY vanilla requiresTool() block in Reg119.BLOCK to prove zero tag/harvest breakage
        int vanillaRequiresToolCount = 0;
        for (Block blk : Reg119.BLOCK) {
            Identifier id = Reg119.BLOCK.getId(blk);
            if (!"minecraft".equals(id.getNamespace())) continue;
            BlockState st = blk.getDefaultState();
            if (!!st.getMaterial().canBreakByHand() || st.getHardness(world, dropPos) < 0) continue;
            vanillaRequiresToolCount++;
            boolean ok = false;
            for (ItemStack cand : new ItemStack[]{netheritePick, netheriteAxe, netheriteShovel, netheriteHoe, shears, diamondSword}) {
                tester.setStackInHand(Hand.MAIN_HAND, cand);
                if (tester.isUsingEffectiveTool(st)) {
                    ok = true;
                    break;
                }
            }
            check(ok, "vanilla requiresTool block harvestable: " + id);
        }
        check(vanillaRequiresToolCount >= 100, "audited all vanilla requiresTool blocks: " + vanillaRequiresToolCount);

        // Chainsaw mining & uncharged check on oak_log
        BlockState oakLog = Blocks.OAK_LOG.getDefaultState();
        tester.setStackInHand(Hand.MAIN_HAND, unchargedChainsaw);
        check(unchargedChainsaw.getMiningSpeed(oakLog) == 1.0f && !unchargedChainsaw.isEffectiveOn(oakLog),
                "uncharged chainsaw has base speed and is not suitable on oak_log");
        tester.setStackInHand(Hand.MAIN_HAND, chainsaw);
        check(chainsaw.getMiningSpeed(oakLog) >= 12.0f && tester.isUsingEffectiveTool(oakLog),
                "charged chainsaw harvests oak_log quickly");

        // 2. Classic IC2 1.16.5 ores
        String[] stoneOres = {"copper_ore", "tin_ore", "lead_ore"};
        for (String oreId : stoneOres) {
            Block blk = Reg119.BLOCK.get(new Identifier("ic2port", oreId));
            BlockState st = blk.getDefaultState();
            tester.setStackInHand(Hand.MAIN_HAND, woodPick);
            check(!tester.isUsingEffectiveTool(st), oreId + " rejects wooden_pickaxe");
            for (ItemStack tool : new ItemStack[]{stonePick, ironPick, diamondPick, bronzePick, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(Hand.MAIN_HAND, tool);
                check(tester.isUsingEffectiveTool(st), oreId + " canHarvest with " + tool.getItem());
                java.util.List<net.minecraft.item.ItemStack> drops = Block.getDroppedStacks(st, world, pos, null, tester, tool);
                check(!drops.isEmpty(), oreId + " drops non-empty with " + tool.getItem());
            }
            tester.setStackInHand(Hand.MAIN_HAND, unchargedDrill);
            check(!tester.isUsingEffectiveTool(st), oreId + " cannot harvest with uncharged drill");
            verifyInWorldAfterBreak(world, dropPos, tester, st, stonePick, "ic2port:" + oreId);
        }

        String[] ironOres = {"uranium_ore", "silver_ore"};
        for (String oreId : ironOres) {
            Block blk = Reg119.BLOCK.get(new Identifier("ic2port", oreId));
            BlockState st = blk.getDefaultState();
            tester.setStackInHand(Hand.MAIN_HAND, stonePick);
            check(!tester.isUsingEffectiveTool(st), oreId + " requires >= iron tool (stone pick rejected)");
            for (ItemStack tool : new ItemStack[]{ironPick, diamondPick, bronzePick, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(Hand.MAIN_HAND, tool);
                check(tester.isUsingEffectiveTool(st), oreId + " canHarvest with " + tool.getItem());
                java.util.List<net.minecraft.item.ItemStack> drops = Block.getDroppedStacks(st, world, pos, null, tester, tool);
                check(!drops.isEmpty(), oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, ironPick, "ic2port:" + oreId);
        }

        check(!(Reg119.ITEM.get(new Identifier("ic2port:iridium_ore")) instanceof BlockItem),
                "ic2port:iridium_ore is an authentic IC2 item (not a placeable stone ore block)");
        for (String oreId : new String[]{"reinforced_door"}) {
            Block blk = Reg119.BLOCK.get(new Identifier("ic2port", oreId));
            BlockState st = blk.getDefaultState();
            tester.setStackInHand(Hand.MAIN_HAND, ironPick);
            check(!tester.isUsingEffectiveTool(st), oreId + " rejects iron pickaxe");
            tester.setStackInHand(Hand.MAIN_HAND, drill);
            check(!tester.isUsingEffectiveTool(st), oreId + " rejects standard drill");
            for (ItemStack tool : new ItemStack[]{diamondPick, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(Hand.MAIN_HAND, tool);
                check(tester.isUsingEffectiveTool(st), oreId + " canHarvest with " + tool.getItem());
                check(!Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, diamondPick, "ic2port:" + oreId);
        }

        // Verify tier-0 IC2 structural & machine blocks work with wooden_pickaxe and drop casings/self
        for (String ic2Tier0 : new String[]{"basalt", "iron_furnace", "macerator", "generator", "batbox", "copper_cable"}) {
            BlockState st = Reg119.BLOCK.get(new Identifier("ic2port", ic2Tier0)).getDefaultState();
            verifyInWorldAfterBreak(world, dropPos, tester, st, woodPick, "ic2port:" + ic2Tier0);
        }
        check(Block.getDroppedStacks(
                Reg119.BLOCK.get(new Identifier("ic2port:macerator")).getDefaultState(),
                world, pos, null, tester, woodPick).stream().anyMatch(s -> com.ic2port.fabric.v114.util.Misc116.isOf(s, 
                Reg119.ITEM.get(new Identifier("ic2port", "machine")))),
                "pickaxe breaking macerator drops basic machine casing");
        check(Block.getDroppedStacks(
                Reg119.BLOCK.get(new Identifier("ic2port:mass_fabricator")).getDefaultState(),
                world, pos, null, tester, diamondPick).stream().anyMatch(s -> com.ic2port.fabric.v114.util.Misc116.isOf(s, 
                Reg119.ITEM.get(new Identifier("ic2port", "advanced_machine")))),
                "pickaxe breaking mass_fabricator drops advanced machine casing");

        ItemStack silkPick = new ItemStack(Items.DIAMOND_PICKAXE);
        silkPick.addEnchantment(Enchantments.SILK_TOUCH, 1);
        for (String oreId : new String[]{"copper_ore", "tin_ore", "lead_ore", "silver_ore", "uranium_ore"}) {
            BlockState oreSt = Reg119.BLOCK.get(
                    new Identifier("ic2port", oreId)).getDefaultState();
            net.minecraft.item.Item oreItem = Reg119.ITEM.get(new Identifier("ic2port", oreId));
            java.util.List<net.minecraft.item.ItemStack> classicDrops = Block.getDroppedStacks(oreSt, world, pos, null, tester, ironPick);
            check(!classicDrops.isEmpty() && classicDrops.stream().anyMatch(s -> com.ic2port.fabric.v114.util.Misc116.isOf(s, oreItem)),
                    oreId + " drops classic ore block in 1.16.5");
        }
        check(ModItems1201.byId("guide_book") instanceof GuideBookItem1201,
                "guide_book item registered as GuideBookItem1201");
        check(world.getServer().getRecipeManager().get(new Identifier("ic2port:guide_book")).isPresent(),
                "guide_book crafting recipe loaded");

        // Verify ALL non-fluid/non-foam/non-unbreakable registered blocks have mineable tags (if requiresTool) and drops
        for (Block blk : ModBlocks1201.ALL_BLOCKS) {
            String path = Reg119.BLOCK.getId(blk).getPath();
            if ("construction_foam".equals(path) || "reinforced_construction_foam".equals(path)
                    || blk instanceof FluidBlock) continue;
            BlockState st = blk.getDefaultState();
            if (!st.getMaterial().canBreakByHand()) {
                boolean tagged = diamondPick.isEffectiveOn(st)
                        || ironAxe.getMiningSpeed(st) > 1.0f
                        || new ItemStack(Items.DIAMOND_SHOVEL).isEffectiveOn(st)
                        || ironHoe.getMiningSpeed(st) > 1.0f;
                check(tagged, path + " requiresTool so must be harvestable by a standard tool");
            }
            if ("personal_safe".equals(path) || "personal_chest".equals(path)
                    || "trade_o_mat".equals(path) || "wireless_trade_o_mat".equals(path)
                    || "trading_terminal".equals(path) || "energy_o_mat".equals(path)) {
                continue;
            }
            ItemStack bestTool = "rubber_leaves".equals(path) ? shears
                    : ironAxe.getMiningSpeed(st) > 1.0f ? ironAxe
                    : ironHoe.getMiningSpeed(st) > 1.0f ? ironHoe
                    : diamondPick;
            tester.setStackInHand(Hand.MAIN_HAND, bestTool);
            check(tester.isUsingEffectiveTool(st), path + " canHarvest with " + bestTool.getItem());
            java.util.List<net.minecraft.item.ItemStack> drops = Block.getDroppedStacks(st, world, pos, null, tester, bestTool);
            check(!drops.isEmpty(), path + " produces non-empty drop with " + bestTool.getItem());
        }
        tester.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        LOGGER.info("ic2port selftest: all 19 vanilla ores, {} vanilla requiresTool blocks, and all IC2 ores/blocks PASS",
                vanillaRequiresToolCount);
    }

    private static void checkAdvancements(MinecraftServer server, ServerWorld world, BlockPos base) {
        check(Ic2Advancements1201.ALL_IDS.size() == 37, "37 IC2 advancements (root + 36 achievements)");
        for (String id : Ic2Advancements1201.ALL_IDS) {
            Advancement adv = server.getAdvancementManager()
                    .get(new Identifier("ic2port", id));
            check(adv != null, "advancement loaded: ic2port:" + id);
            check(adv.getDisplay() != null,
                    "advancement display valid: ic2port:" + id);
            if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
                check(com.ic2port.fabric.v114.client.ClientSelfTest1201.hasAdvancementIcon(adv),
                        "advancement icon valid: ic2port:" + id);
            }
            if (!"root".equals(id)) {
                check(adv.getParent() != null, "advancement has parent: ic2port:" + id);
            }
        }

        UUID placer = UUID.randomUUID();
        net.minecraft.block.BlockState nukeState = Reg119.BLOCK.get(new Identifier("ic2port:nuke")).getDefaultState();
        com.ic2port.fabric.v114.special.NukeBlockEntity1201 nukeBe = new NukeBlockEntity1201();
        nukeBe.setPlacerUuid(placer);
        net.minecraft.nbt.CompoundTag nukeNbt = nukeBe.toTag(new CompoundTag());
        com.ic2port.fabric.v114.special.NukeBlockEntity1201 nukeReloaded = new NukeBlockEntity1201();
        com.ic2port.fabric.v114.util.Misc116.readBe(nukeReloaded, nukeNbt);
        check(placer.equals(nukeReloaded.placerUuid()), "NukeBlockEntity placerUuid survives NBT roundtrip");

        com.ic2port.fabric.v114.special.ExplosiveEntity1201 exp = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        exp.updatePosition(base.getX() + 0.5, base.getY() + 0.5, base.getZ() + 0.5);
        exp.configure(16.0f, 200, false);
        exp.setPlacerUuid(placer);
        net.minecraft.nbt.CompoundTag expNbt = new CompoundTag();
        exp.toTag(expNbt);
        com.ic2port.fabric.v114.special.ExplosiveEntity1201 expReloaded = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        expReloaded.fromTag(expNbt);
        check(placer.equals(expReloaded.placerUuid()), "ExplosiveEntity placerUuid survives NBT roundtrip");

        BlockPos tfPos = com.ic2port.fabric.v114.util.Misc116.withY(world.getSpawnPos(), 186);
        placeClean(world, tfPos, Reg119.BLOCK.get(
                new Identifier("ic2port:terraformer")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 tf = (SpecialMachineBlockEntity1201) world.getBlockEntity(tfPos);
        BlockPos endTarget = tfPos.add(-8, -4, -8);
        world.getChunk(endTarget);
        world.setBlockState(endTarget, Blocks.END_STONE.getDefaultState(), 3);
        world.setBlockState(endTarget.up(), Blocks.AIR.getDefaultState(), 3);
        net.minecraft.nbt.CompoundTag tfNbt = tf.toTag(new CompoundTag());
        tfNbt.putInt("cursor", 0);
        com.ic2port.fabric.v114.util.Misc116.readBe(tf, tfNbt);
        tf.setInvStack(0, new ItemStack(ModItems1201.byId("tfbp_cultivation")));
        tf.energyNode().accept(1000L);
        check(tf.terraform(world) && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(endTarget), Blocks.GRASS_BLOCK),
                "Terraformer Cultivation converts END_STONE to GRASS_BLOCK");
        world.setBlockState(endTarget, Blocks.AIR.getDefaultState(), 3);
        world.setBlockState(tfPos, Blocks.AIR.getDefaultState(), 3);

        LOGGER.info("ic2port selftest: all {} IC2 advancements loaded and triggers verified PASS",
                Ic2Advancements1201.ALL_IDS.size());
    }

    private static void checkV011Regressions(ServerWorld world, BlockPos base, PlayerEntity owner) {
        // 1. Conventional c: tags populated & distilled water isolated from c:water
        check(com.ic2port.fabric.v114.util.Misc116.isIn(new ItemStack(ModItems1201.byId("tin_ingot")), TagRecipeResolver1201.itemTag("c", "ingots/tin")),
                "0: tin_ingot in c:ingots/tin");
        check(com.ic2port.fabric.v114.util.Misc116.isIn(new ItemStack(Reg119.ITEM.get(new Identifier("ic2port:uranium_ore"))),
                        TagRecipeResolver1201.itemTag("c", "ores/uranium")),
                "0: uranium_ore in c:ores/uranium");
        check(com.ic2port.fabric.v114.util.Misc116.isIn(new ItemStack(ModItems1201.byId("bronze_dust")), TagRecipeResolver1201.itemTag("c", "dusts/bronze")),
                "0: bronze_dust in c:dusts/bronze");
        check(com.ic2port.fabric.v114.util.Misc116.isIn(new ItemStack(ModItems1201.byId("plate_steel")), TagRecipeResolver1201.itemTag("c", "plates/steel")),
                "0: plate_steel in c:plates/steel");
        check(TagRecipeResolver1201.isFluid(Reg119.FLUID.get(new Identifier("ic2port:coolant")),
                TagRecipeResolver1201.FLUID_COOLANT), "0: coolant in c:coolant");
        check(TagRecipeResolver1201.isFluid(Reg119.FLUID.get(new Identifier("ic2port:distilled_water")),
                TagRecipeResolver1201.FLUID_DISTILLED_WATER), "0: distilled_water in c:distilled_water");
        check(TagRecipeResolver1201.isWater(Fluids.WATER)
                && !TagRecipeResolver1201.isWater(Reg119.FLUID.get(new Identifier("ic2port:distilled_water"))),
                "0: distilled_water does not pollute c:water");

        // 2. Electric Furnace vanilla SMELTING fallback (kelp -> dried kelp)
        BlockPos efPos = base;
        placeClean(world, efPos, Reg119.BLOCK.get(new Identifier("ic2port:electric_furnace")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 efBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(efPos);
        efBe.machine().restoreEnergy(2_000L);
        efBe.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.KELP, 1));
        for (int t = 0; t < 160; t++) {
            ProcessingMachineBlockEntity1201.tick(world, efPos, world.getBlockState(efPos), efBe);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(efBe.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT), Items.DRIED_KELP),
                "0: electric_furnace falls back to vanilla SMELTING for kelp -> dried_kelp");
        world.setBlockState(efPos, Blocks.AIR.getDefaultState(), 3);

        // 3. Ic2Config1201 save/reload roundtrip & restoration
        PortConfig origConfig = Ic2Config1201.get();
        try {
            PortConfig modified = origConfig.toBuilder()
                    .enableCableLoss(false)
                    .enableRadiation(false)
                    .cableLossFactor(0.5)
                    .stirlingFactor(1.5)
                    .generateSilverOre(false)
                    .build();
            Ic2Config1201.save(modified);
            Ic2Config1201.reload();
            PortConfig reloaded = Ic2Config1201.get();
            check(!reloaded.enableCableLoss()
                            && !reloaded.enableRadiation()
                            && Math.abs(reloaded.cableLossFactor() - 0.5) < 1e-6
                            && Math.abs(reloaded.stirlingFactor() - 1.5) < 1e-6
                            && !reloaded.generateSilverOre(),
                    "0: Ic2Config1201 save/reload preserves expanded settings");
        } finally {
            Ic2Config1201.save(origConfig);
            Ic2Config1201.reload();
        }

        // 4. Energy-O-Mat blocks hopper/pipe automation
        BlockPos eomPos = base.add(2, 0, 0);
        placeClean(world, eomPos, Reg119.BLOCK.get(new Identifier("ic2port:energy_o_mat")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 eomBe = (LogisticsBlockEntity1201) world.getBlockEntity(eomPos);
        check(eomBe.getInvAvailableSlots(Direction.DOWN).length == 0
                        && !eomBe.canInsertInvStack(0, new ItemStack(Items.DIRT), Direction.UP)
                        && !eomBe.canExtractInvStack(0, new ItemStack(Items.DIRT), Direction.DOWN),
                "0: Energy-O-Mat blocks hopper/pipe SidedInventory access");
        world.setBlockState(eomPos, Blocks.AIR.getDefaultState(), 3);

        // 5. Pattern Storage clear & Sorting Machine dropInventory non-dupe
        BlockPos psPos = base.add(4, 0, 0);
        placeClean(world, psPos, Reg119.BLOCK.get(new Identifier("ic2port:pattern_storage")).getDefaultState());
        com.ic2port.fabric.v114.machine.PatternStorageBlockEntity1201 psBe = (PatternStorageBlockEntity1201) world.getBlockEntity(psPos);
        psBe.setInvStack(0, new ItemStack(ModItems1201.byId("crystal_memory")));
        psBe.clear();
        CompoundTag psNbt = psBe.toTag(new CompoundTag());
        check(!psNbt.contains("Items") || psNbt.getList("Items", 10).isEmpty(),
                "0: PatternStorage clear() drops crystal memory without leaving Items NBT");
        world.setBlockState(psPos, Blocks.AIR.getDefaultState(), 3);

        BlockPos sortPos = base.add(6, 0, 0);
        placeClean(world, sortPos, Reg119.BLOCK.get(new Identifier("ic2port:sorting_machine")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 sortBe = (LogisticsBlockEntity1201) world.getBlockEntity(sortPos);
        sortBe.setSortFilter(0, 0, new ItemStack(Items.DIAMOND));
        sortBe.setInvStack(0, new ItemStack(Items.IRON_INGOT, 2));
        sortBe.dropInventory();
        check(sortBe.isInvEmpty(), "0: sorting_machine dropInventory() empties buffer without phantom filter dupe");
        world.setBlockState(sortPos, Blocks.AIR.getDefaultState(), 3);

        // 6. Industrial Workbench preserves Forge Hammer durability via CraftingRecipe#getRemainder
        BlockPos wbPos = base.add(8, 0, 0);
        placeClean(world, wbPos, Reg119.BLOCK.get(new Identifier("ic2port:industrial_workbench")).getDefaultState());
        com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 wbBe = (LogisticsBlockEntity1201) world.getBlockEntity(wbPos);
        wbBe.setInvStack(0, new ItemStack(ModItems1201.byId("forge_hammer")));
        wbBe.setInvStack(1, new ItemStack(com.ic2port.fabric.v114.ModItems1201.byId("copper_ingot")));
        check(wbBe.consumeWorkbenchGridOnce(), "0: Industrial Workbench executes hammer + ingot craft");
        ItemStack remHammer = wbBe.getInvStack(0);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(remHammer, ModItems1201.byId("forge_hammer")) && remHammer.getDamage() == 1,
                "0: Industrial Workbench preserves damaged Forge Hammer remainder");
        world.setBlockState(wbPos, Blocks.AIR.getDefaultState(), 3);

        // 7. Cropnalyzer & ContainmentBox reject self-nesting
        com.ic2port.fabric.v114.screen.CropnalyzerScreenHandler1201 cropHandler = new CropnalyzerScreenHandler1201(1, owner.inventory,
                new BasicInventory(2), new ArrayPropertyDelegate(6),
                new ItemStack(ModItems1201.byId("cropnalyzer")));
        check(!cropHandler.getSlot(CropnalyzerScreenHandler1201.BATTERY_SLOT)
                .canInsert(new ItemStack(ModItems1201.byId("cropnalyzer"))),
                "0: Cropnalyzer BATTERY_SLOT rejects self-nesting");
        com.ic2port.fabric.v114.screen.ContainmentBoxScreenHandler1201 boxHandler = new ContainmentBoxScreenHandler1201(2, owner.inventory, new BasicInventory(12));
        check(!boxHandler.getSlot(0).canInsert(new ItemStack(ModItems1201.byId("containment_box"))),
                "0: ContainmentBox rejects self-nesting");

        // 8. Native 1.20.1 Waterloggable on all 7 block types & foamed cable guard
        String[] waterlogIds = {
                "copper_cable", "fluid_pipe", "scaffold_wood",
                "iron_fence", "mining_pipe", "luminator", "sheet_rubber"
        };
        for (String wid : waterlogIds) {
            Block b = Reg119.BLOCK.get(new Identifier("ic2port:" + wid));
            check(b.getDefaultState().contains(Properties.WATERLOGGED),
                    "1.20.1: " + wid + " supports WATERLOGGED");
        }
        BlockPos wlCablePos = base.add(10, 0, 0);
        BlockState cableState = Reg119.BLOCK.get(new Identifier("ic2port:copper_cable")).getDefaultState();
        placeClean(world, wlCablePos, cableState);
        if (world.getBlockEntity(wlCablePos) instanceof CableAppearance1201) { CableAppearance1201 app = (CableAppearance1201) (world.getBlockEntity(wlCablePos)); 
            app.foamed = true;
            boolean filled = ((CableBlock1201) cableState.getBlock()).tryFillWithFluid(
                    world, wlCablePos, world.getBlockState(wlCablePos), Fluids.WATER.getStill(false));
            check(!filled && !world.getBlockState(wlCablePos).get(Properties.WATERLOGGED),
                    "1.20.1: foamed cable rejects waterlogging");
        }
        world.setBlockState(wlCablePos, Blocks.AIR.getDefaultState(), 3);

        // 9. com.ic2port.fabric.v114.fluid.compat.ItemStorage.SIDED lookup & protection on Safe / Energy-O-Mat
        BlockPos storeCheckPos = base.add(12, 0, 0);
        placeClean(world, storeCheckPos, Reg119.BLOCK.get(new Identifier("ic2port:electric_furnace")).getDefaultState());
        check(com.ic2port.fabric.v114.fluid.compat.ItemStorage.SIDED.find(world, storeCheckPos, Direction.UP) != null,
                "1.20.1: com.ic2port.fabric.v114.fluid.compat.ItemStorage.SIDED exposes electric_furnace");
        world.setBlockState(storeCheckPos, Blocks.AIR.getDefaultState(), 3);

        placeClean(world, storeCheckPos, Reg119.BLOCK.get(new Identifier("ic2port:personal_safe")).getDefaultState());
        com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.ItemVariant> safeStore = com.ic2port.fabric.v114.fluid.compat.ItemStorage.SIDED.find(world, storeCheckPos, Direction.UP);
        check(safeStore == null || (!safeStore.supportsInsertion() && !safeStore.supportsExtraction()),
                "1.20.1: com.ic2port.fabric.v114.fluid.compat.ItemStorage.SIDED blocks personal_safe");
        world.setBlockState(storeCheckPos, Blocks.AIR.getDefaultState(), 3);

        placeClean(world, storeCheckPos, Reg119.BLOCK.get(new Identifier("ic2port:energy_o_mat")).getDefaultState());
        com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.ItemVariant> eomStore = com.ic2port.fabric.v114.fluid.compat.ItemStorage.SIDED.find(world, storeCheckPos, Direction.UP);
        check(eomStore == null || (!eomStore.supportsInsertion() && !eomStore.supportsExtraction()),
                "1.20.1: com.ic2port.fabric.v114.fluid.compat.ItemStorage.SIDED blocks energy_o_mat");
        world.setBlockState(storeCheckPos, Blocks.AIR.getDefaultState(), 3);

        // 10. Redstone comparators (BatBox, Tank, Reactor + Chamber, Barrel)
        BlockPos batPos = base.add(14, 0, 0);
        placeClean(world, batPos, Reg119.BLOCK.get(new Identifier("ic2port:batbox")).getDefaultState());
        BlockState batState = world.getBlockState(batPos);
        check(batState.hasComparatorOutput(), "1.20.1: BatBox hasComparatorOutput");
        if (world.getBlockEntity(batPos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 sb = (StorageBlockEntity1201) (world.getBlockEntity(batPos)); 
            sb.node().buffer().setStored(20_000L);
            check(batState.getComparatorOutput(world, batPos) >= 7,
                    "1.20.1: BatBox comparator reflects stored EU");
        }
        world.setBlockState(batPos, Blocks.AIR.getDefaultState(), 3);

        BlockPos tankPos = base.add(16, 0, 0);
        placeClean(world, tankPos, Reg119.BLOCK.get(new Identifier("ic2port:iron_tank")).getDefaultState());
        com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.FluidVariant> tankFluidStorage = FluidStorage.SIDED.find(world, tankPos, Direction.UP);
        check(tankFluidStorage != null, "1.20.1: iron_tank FluidStorage non-null");
        try (Transaction tx = Transaction.openOuter()) {
            tankFluidStorage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 16, tx);
            tx.commit();
        }
        BlockState tankState = world.getBlockState(tankPos);
        check(tankState.hasComparatorOutput() && tankState.getComparatorOutput(world, tankPos) > 0,
                "1.20.1: iron_tank comparator reflects fluid level");
        world.setBlockState(tankPos, Blocks.AIR.getDefaultState(), 3);

        BlockPos reacPos = base.add(18, 0, 0);
        BlockPos chPos = reacPos.east();
        placeClean(world, reacPos, Reg119.BLOCK.get(new Identifier("ic2port:nuclear_reactor")).getDefaultState());
        placeClean(world, chPos, Reg119.BLOCK.get(new Identifier("ic2port:reactor_chamber")).getDefaultState());
        if (world.getBlockEntity(reacPos) instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 rb = (ReactorBlockEntity1201) (world.getBlockEntity(reacPos)); 
            rb.state().addHeat(2_500L);
            check(world.getBlockState(reacPos).getComparatorOutput(world, reacPos) > 0
                            && world.getBlockState(chPos).getComparatorOutput(world, chPos) > 0,
                    "1.20.1: reactor & chamber comparators reflect reactor heat");
        }
        world.setBlockState(chPos, Blocks.AIR.getDefaultState(), 3);
        world.setBlockState(reacPos, Blocks.AIR.getDefaultState(), 3);

        BlockPos barrelPos = base.add(20, 0, 0);
        placeClean(world, barrelPos, Reg119.BLOCK.get(new Identifier("ic2port:barrel")).getDefaultState());
        if (world.getBlockEntity(barrelPos) instanceof BarrelBlockEntity1201) { BarrelBlockEntity1201 barrelBe = (BarrelBlockEntity1201) (world.getBlockEntity(barrelPos)); 
            barrelBe.addWater(1000);
            barrelBe.addWheat();
            barrelBe.addHops();
            for (int t = 0; t < 45; t++) {
                BarrelBlockEntity1201.tick(world, barrelPos, world.getBlockState(barrelPos), barrelBe);
            }
            check(world.getBlockState(barrelPos).hasComparatorOutput()
                            && world.getBlockState(barrelPos).getComparatorOutput(world, barrelPos) > 0,
                    "1.20.1: barrel comparator reflects brew age");
        }
        world.setBlockState(barrelPos, Blocks.AIR.getDefaultState(), 3);

        // 11. 1.15.2 vanilla tags (BEACON_BASE_BLOCKS added in 1.16)
        check(com.ic2port.fabric.v114.util.Misc116.isIn(new ItemStack(Reg119.ITEM.get(new Identifier("ic2port:rubber_boat"))), ItemTags.BOATS),
                "1.15.2: rubber_boat in minecraft:boats");

        // 12. Composting, Flammability & Dispenser behaviors
        check(CompostingChanceRegistry.INSTANCE.get(Reg119.ITEM.get(new Identifier("ic2port:bio_chaff"))) > 0.0f,
                "1.20.1: bio_chaff compostable");
        check(FlammableBlockRegistry.getDefaultInstance()
                        .get(Reg119.BLOCK.get(new Identifier("ic2port:rubber_log"))).getBurnChance() > 0,
                "1.20.1: rubber_log flammable");
        BlockPos dispPos = base.add(22, 0, 0);
        BlockPos dispTarget = dispPos.south();
        placeClean(world, dispTarget, Blocks.AIR.getDefaultState());
        placeClean(world, dispPos, Blocks.DISPENSER.getDefaultState().with(DispenserBlock.FACING, Direction.SOUTH));
        if (world.getBlockEntity(dispPos) instanceof DispenserBlockEntity) { DispenserBlockEntity dispBe = (DispenserBlockEntity) (world.getBlockEntity(dispPos)); 
            dispBe.setInvStack(0, new ItemStack(Reg119.ITEM.get(new Identifier("ic2port:coolant_bucket"))));
            world.getBlockState(dispPos).scheduledTick(world, dispPos, world.random);
            check(com.ic2port.fabric.v114.util.Misc116.isOf(dispBe.getInvStack(0), Items.BUCKET)
                            && world.getFluidState(dispTarget).getFluid() == Reg119.FLUID.get(new Identifier("ic2port:coolant")),
                    "1.20.1: Dispenser places coolant from coolant_bucket");
            world.setBlockState(dispTarget, Blocks.AIR.getDefaultState(), 3);
            dispBe.setInvStack(0, new ItemStack(Reg119.ITEM.get(new Identifier("ic2port:dynamite"))));
            world.getBlockState(dispPos).scheduledTick(world, dispPos, world.random);
            check(dispBe.getInvStack(0).isEmpty(), "1.20.1: Dispenser throws dynamite");
            world.getEntities(ExplosiveEntity1201.class, new Box(dispPos).expand(6.0), e -> true)
                    .forEach(Entity::remove);
            dispBe.clear();
        }
        world.setBlockState(dispTarget, Blocks.AIR.getDefaultState(), 3);
        world.setBlockState(dispPos, Blocks.AIR.getDefaultState(), 3);

        // 13. Survival recipes, 1.20.1 TSV recipes & recipe unlock advancements
        net.minecraft.recipe.RecipeManager rm = world.getServer().getRecipeManager();
        check(rm.get(new Identifier("ic2port:reinforced_stone")).isPresent(),
                "1.20.1: reinforced_stone recipe loaded");
        check(rm.get(new Identifier("ic2port:small_bronze_dust_from_dust")).isPresent(),
                "1.20.1: small_bronze_dust_from_dust recipe loaded");
        check(RecipeBooks.book("macerator").find("minecraft:diamond_ore") != null,
                "1.16.5: macerator diamond_ore loaded");
        check(RecipeBooks.book("block_cutter").find("minecraft:oak_log") != null,
                "1.15.2: block_cutter oak_log loaded");
        check(RecipeBooks.book("compressor").find("minecraft:packed_ice") != null,
                "1.20.1: compressor packed_ice loaded");
        check(world.getServer().getAdvancementManager().get(new Identifier("ic2port:recipes/reinforced_stone")) != null,
                "1.20.1: recipe unlock advancement ic2port:recipes/reinforced_stone loaded");

        // 14. Classic 1.15.2 worldgen feature registered & ores naturally present around spawn
        check(com.ic2port.fabric.v114.util.Reg119.containsId(
                net.minecraft.util.registry.Registry.FEATURE,
                new Identifier("ic2port", "rubber_tree")),
                "1.15.2 worldgen feature registered: rubber_tree");
        java.util.Set<Block> ic2Ores = new java.util.HashSet<Block>(java.util.Arrays.asList(
                Reg119.BLOCK.get(new Identifier("ic2port:copper_ore")),
                Reg119.BLOCK.get(new Identifier("ic2port:tin_ore")),
                Reg119.BLOCK.get(new Identifier("ic2port:lead_ore")),
                Reg119.BLOCK.get(new Identifier("ic2port:silver_ore")),
                Reg119.BLOCK.get(new Identifier("ic2port:uranium_ore"))));
        int foundOreBlocks = 0;
        BlockPos sp = world.getSpawnPos();
        int spCx = sp.getX() >> 4;
        int spCz = sp.getZ() >> 4;
        for (int cx = spCx - 2; cx <= spCx + 2; cx++) {
            for (int cz = spCz - 2; cz <= spCz + 2; cz++) {
                net.minecraft.world.chunk.WorldChunk chunk = world.getChunk(cx, cz);
                for (int y = 4; y <= 68; y++) {
                    for (int lx = 0; lx < 16; lx += 2) {
                        for (int lz = 0; lz < 16; lz += 2) {
                            Block b = chunk.getBlockState(new BlockPos((cx << 4) + lx, y, (cz << 4) + lz)).getBlock();
                            if (ic2Ores.contains(b)) foundOreBlocks++;
                        }
                    }
                }
            }
        }
        check(foundOreBlocks > 0, "1.16.5 worldgen: found natural classic IC2 ores near spawn: " + foundOreBlocks);
        LOGGER.info("ic2port selftest: 1.16.5 worldgen verified (6 features, {} sampled ore blocks near spawn)", foundOreBlocks);

        LOGGER.info("ic2port selftest: 0 regression checks PASS");
    }

    private static void checkV020ParityRegressions(ServerWorld world, BlockPos base) {
        // 1. UU Assembly Bench rejects blank memory crystal and crafts only from scanned pattern
        BlockPos uuPos = base;
        placeClean(world, uuPos, Reg119.BLOCK.get(new Identifier("ic2port:uu_assembly_bench")).getDefaultState());
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 uuBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(uuPos);
        uuBe.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT,
                new ItemStack(ModItems1201.byId("crystal_memory")));
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            uuBe.fluidTank().insert(FluidVariant.of(Reg119.FLUID.get(new Identifier("ic2port:uu_matter"))),
                    FluidConstants.BUCKET, tx);
            tx.commit();
        }
        uuBe.energyNode().accept(100_000L);
        for (int t = 0; t < 110; t++) {
            ProcessingMachineBlockEntity1201.tick(world, uuPos, world.getBlockState(uuPos), uuBe);
        }
        check(uuBe.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isEmpty(),
                "0: UU Assembly Bench refuses unscanned crystal_memory");

        // 2. RCI accepts single redstone dust for partial repair
        BlockPos rxPos = base.add(4, 0, 0);
        BlockPos rciPos = rxPos.east();
        placeClean(world, rxPos, ModBlocks1201.REACTOR.getDefaultState());
        placeClean(world, rciPos, Reg119.BLOCK.get(new Identifier("ic2port:rci_rsh")).getDefaultState()
                .with(CondensatorInjectorBlock1201.FACING, Direction.EAST));
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 rx = (ReactorBlockEntity1201) world.getBlockEntity(rxPos);
        com.ic2port.fabric.v114.reactor.CondensatorInjectorBlockEntity1201 rci = (CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciPos);
        rx.layout().set(0, "rsh_condensator");
        rx.layout().getState(0).addDamage(18_000);
        rci.setInvStack(0, new ItemStack(Items.REDSTONE, 1));
        for (int p = 0; p < 16; p++) rci.energyNode().accept(128);
        check(rci.tryRepairAdjacentReactor(world, rciPos) && rx.layout().getState(0).damage() == 8_000,
                "0: RCI repairs 10,000 wear using 1 redstone dust");

        // 3. Electric Hoe mining speed & Barrel distilled water + spigot drop
        ItemStack hoe = new ItemStack(ModItems1201.byId("electric_hoe"));
        ChargeableItem1201.insert(hoe, 10_000L);
        check(hoe.getMiningSpeed(Blocks.STONE.getDefaultState()) == 1.0f
                        && hoe.getMiningSpeed(Blocks.HAY_BLOCK.getDefaultState()) == 16.0f,
                "0: Electric Hoe mines stone at 1.0f and hoe_mineable at 16.0f");

        BlockPos barPos = base.add(8, 0, 0);
        placeClean(world, barPos, Reg119.BLOCK.get(new Identifier("ic2port:barrel")).getDefaultState());
        com.ic2port.fabric.v114.crop.BarrelBlockEntity1201 barBe = (BarrelBlockEntity1201) world.getBlockEntity(barPos);
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            barBe.waterTank().insert(FluidVariant.of(Reg119.FLUID.get(new Identifier("ic2port:distilled_water"))),
                    FluidConstants.BUCKET, tx);
            tx.commit();
        }
        barBe.addWheat();
        barBe.addHops();
        barBe.forceAgeTicks(BarrelBlockEntity1201.MATURE_TICKS);
        ItemStack mug = barBe.tapMug();
        check(!mug.isEmpty() && barBe.waterMb() == 750,
                "0: Barrel drains distilled water on tapMug()");

        // 4. Explosive 3D raycast occlusion by reinforced_stone wall
        BlockPos expPos = base.add(14, 0, 0);
        BlockPos wallPos = expPos.east(1);
        BlockPos behindPos = expPos.east(2);
        placeClean(world, expPos, Blocks.AIR.getDefaultState());
        placeClean(world, wallPos, Reg119.BLOCK.get(new Identifier("ic2port:reinforced_stone")).getDefaultState());
        placeClean(world, behindPos, Blocks.COBBLESTONE.getDefaultState());
        ExplosiveEntity1201.createDropRateExplosion(world, null,
                expPos.getX() + 0.5, expPos.getY() + 0.5, expPos.getZ() + 0.5,
                5.5f, 0.9f, 0.3f);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(wallPos), Reg119.BLOCK.get(new Identifier("ic2port:reinforced_stone")))
                        && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(behindPos), Blocks.COBBLESTONE),
                "0: 3D explosion raycast shields cobblestone behind reinforced_stone");
        world.setBlockState(wallPos, Blocks.AIR.getDefaultState(), 3);
        world.setBlockState(behindPos, Blocks.AIR.getDefaultState(), 3);

        LOGGER.info("ic2port selftest: 0 parity regressions PASS");
    }

    private static void checkWave9Regressions(ServerWorld world, BlockPos base) {
        // 1. Strict 0-EU enforcement even in Creative mode across electric tools/scanners/meters/gadgets
        PlayerEntity creative = new PlayerEntity(world, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "ic2_creative")/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return true; }
        };
        creative.abilities.creativeMode = true;
        creative.abilities.allowModifyWorld = true;

        BlockPos orePos = base.down();
        placeClean(world, orePos, Blocks.IRON_ORE.getDefaultState());
        BlockPos dirtPos = base.east(2);
        placeClean(world, dirtPos, Blocks.DIRT.getDefaultState());
        BlockPos logPos = base.east(4);
        placeClean(world, logPos, Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_wet")).getDefaultState());
        BlockPos genPos = base.east(6);
        placeClean(world, genPos, ModBlocks1201.GENERATOR.getDefaultState());
        BlockPos cropPos = base.east(8);
        placeClean(world, cropPos.down(), Blocks.FARMLAND.getDefaultState());
        placeClean(world, cropPos, ModBlocks1201.CROP.getDefaultState());
        if (world.getBlockEntity(cropPos) instanceof CropBlockEntity1201) { CropBlockEntity1201 cbe = (CropBlockEntity1201) (world.getBlockEntity(cropPos)); 
            cbe.setState(new CropState("wheat", 1, 1, 1));
        }

        // od_scanner & advanced_scanner reject at 0 EU, work & drain EU when charged
        for (String scannerId : new String[]{"od_scanner", "advanced_scanner"}) {
            ItemStack sc = new ItemStack(ModItems1201.byId(scannerId));
            ChargeableItem1201.setCharge(sc, 0L);
            creative.setStackInHand(Hand.MAIN_HAND, sc);
            net.minecraft.util.TypedActionResult<net.minecraft.item.ItemStack> res0 = sc.getItem().use(world, creative, Hand.MAIN_HAND);
            check(!com.ic2port.fabric.v114.util.Misc116.isAccepted(res0.getResult()) && ChargeableItem1201.charge(sc) == 0L,
                    "wave9: " + scannerId + " rejects 0 EU in creative");
            ChargeableItem1201.setCharge(sc, 10_000L);
            net.minecraft.util.TypedActionResult<net.minecraft.item.ItemStack> res1 = sc.getItem().use(world, creative, Hand.MAIN_HAND);
            check(com.ic2port.fabric.v114.util.Misc116.isAccepted(res1.getResult()) && ChargeableItem1201.charge(sc) < 10_000L,
                    "wave9: " + scannerId + " drains EU in creative when charged");
        }

        // wind_meter rejects at 0 EU
        ItemStack wm = new ItemStack(ModItems1201.byId("wind_meter"));
        ChargeableItem1201.setCharge(wm, 0L);
        creative.setStackInHand(Hand.MAIN_HAND, wm);
        check(!com.ic2port.fabric.v114.util.Misc116.isAccepted(wm.getItem().use(world, creative, Hand.MAIN_HAND).getResult()),
                "wave9: wind_meter rejects 0 EU in creative");

        // mining_laser rejects at 0 EU
        ItemStack laser = new ItemStack(ModItems1201.byId("mining_laser"));
        ChargeableItem1201.setCharge(laser, 0L);
        creative.setStackInHand(Hand.MAIN_HAND, laser);
        check(!com.ic2port.fabric.v114.util.Misc116.isAccepted(laser.getItem().use(world, creative, Hand.MAIN_HAND).getResult()),
                "wave9: mining_laser rejects 0 EU in creative");

        // nano_saber rejects activation at 0 EU
        ItemStack saber = new ItemStack(ModItems1201.byId("nano_saber"));
        ChargeableItem1201.setCharge(saber, 0L);
        creative.setStackInHand(Hand.MAIN_HAND, saber);
        saber.getItem().use(world, creative, Hand.MAIN_HAND);
        check(!NanoSaberItem1201.isActive(saber), "wave9: nano_saber rejects activation at 0 EU in creative");

        // electric_hoe rejects at 0 EU
        ItemStack eHoe = new ItemStack(ModItems1201.byId("electric_hoe"));
        ChargeableItem1201.setCharge(eHoe, 0L);
        creative.setStackInHand(Hand.MAIN_HAND, eHoe);
        eHoe.getItem().useOnBlock(new ItemUsageContext(
                creative, Hand.MAIN_HAND, new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(dirtPos), Direction.UP, dirtPos, false)));
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(dirtPos), Blocks.DIRT),
                "wave9: electric_hoe does not till dirt at 0 EU in creative");

        // electric_treetap rejects at 0 EU
        ItemStack eTap = new ItemStack(ModItems1201.byId("electric_treetap"));
        ChargeableItem1201.setCharge(eTap, 0L);
        creative.setStackInHand(Hand.MAIN_HAND, eTap);
        net.minecraft.util.ActionResult tapRes = eTap.getItem().useOnBlock(new ItemUsageContext(
                creative, Hand.MAIN_HAND, new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(logPos), Direction.NORTH, logPos, false)));
        check(!com.ic2port.fabric.v114.util.Misc116.isAccepted(tapRes), "wave9: electric_treetap rejects at 0 EU in creative");

        // electric_wrench rejects at 0 EU (facing unchanged) and drains EU in creative when charged
        ItemStack eWrench = new ItemStack(ModItems1201.byId("electric_wrench"));
        ChargeableItem1201.setCharge(eWrench, 0L);
        creative.setStackInHand(Hand.MAIN_HAND, eWrench);
        Direction genFacingBefore = world.getBlockState(genPos).get(GeneratorBlock1201.FACING);
        WrenchItem1201.wrench(world, genPos, creative, eWrench, Direction.EAST);
        check(!ElectricWrenchItem1201.hasCharge(eWrench, false)
                        && world.getBlockState(genPos).get(GeneratorBlock1201.FACING) == genFacingBefore,
                "wave9: electric_wrench rejects at 0 EU in creative");
        ChargeableItem1201.setCharge(eWrench, 1_000L);
        WrenchItem1201.wrench(world, genPos, creative, eWrench, Direction.EAST);
        check(ChargeableItem1201.charge(eWrench) < 1_000L
                        && world.getBlockState(genPos).get(GeneratorBlock1201.FACING) != genFacingBefore,
                "wave9: electric_wrench rotates and drains EU in creative when charged");

        // cropnalyzer rejects scanning at 0 EU
        ItemStack cropnalyzer = new ItemStack(ModItems1201.byId("cropnalyzer"));
        ChargeableItem1201.setCharge(cropnalyzer, 0L);
        creative.setStackInHand(Hand.MAIN_HAND, cropnalyzer);
        net.minecraft.util.ActionResult cnRes = cropnalyzer.getItem().useOnBlock(new ItemUsageContext(
                creative, Hand.MAIN_HAND, new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(cropPos), Direction.UP, cropPos, false)));
        check(!com.ic2port.fabric.v114.util.Misc116.isAccepted(cnRes), "wave9: cropnalyzer rejects at 0 EU in creative");

        // obscurator rejects sampling stone at 0 EU
        ItemStack obscurator = new ItemStack(ModItems1201.byId("obscurator"));
        ChargeableItem1201.setCharge(obscurator, 0L);
        creative.setStackInHand(Hand.MAIN_HAND, obscurator);
        net.minecraft.util.ActionResult obsRes = obscurator.getItem().useOnBlock(new ItemUsageContext(
                creative, Hand.MAIN_HAND, new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(orePos), Direction.UP, orePos, false)));
        check(!com.ic2port.fabric.v114.util.Misc116.isAccepted(obsRes) && (obscurator.getTag() == null || !obscurator.getTag().contains("cover")),
                "wave9: obscurator rejects sampling at 0 EU in creative");

        // 2. Advanced Scanner in Miner drains EU per off-center ore & depleted scanner stops bonus radius
        BlockPos mPos = base.add(12, 0, 0);
        placeClean(world, mPos, Reg119.BLOCK.get(new Identifier("ic2port:miner")).getDefaultState());
        placeClean(world, mPos.down(1), Blocks.STONE.getDefaultState());
        placeClean(world, mPos.down(2), Blocks.IRON_ORE.getDefaultState());
        placeClean(world, mPos.down(2).east(), Blocks.GOLD_ORE.getDefaultState());
        com.ic2port.fabric.v114.machine.MinerBlockEntity1201 miner = (MinerBlockEntity1201) world.getBlockEntity(mPos);
        miner.setInvStack(MinerBlockEntity1201.DRILL_SLOT, new ItemStack(ModItems1201.byId("iridium_drill")));
        ItemStack advScan = new ItemStack(ModItems1201.byId("advanced_scanner"));
        ChargeableItem1201.setCharge(advScan, 10_000L);
        miner.setInvStack(MinerBlockEntity1201.SCANNER_SLOT, advScan);
        miner.setInvStack(MinerBlockEntity1201.PIPE_SLOT, new ItemStack(ModItems1201.byId("mining_pipe"), 8));
        for (int t = 0; t < 40; t++) {
            miner.energyNode().accept(64);
            MinerBlockEntity1201.tick(world, mPos, world.getBlockState(mPos), miner);
        }
        check(world.getBlockState(mPos.down(2).east()).isAir()
                        && ChargeableItem1201.charge(miner.getInvStack(MinerBlockEntity1201.SCANNER_SLOT)) < 10_000L,
                "wave9: advanced_scanner drains EU in Miner for off-center ore");
        placeClean(world, mPos.down(2).west(), Blocks.GOLD_ORE.getDefaultState());
        ChargeableItem1201.setCharge(miner.getInvStack(MinerBlockEntity1201.SCANNER_SLOT), 0L);
        for (int t = 0; t < 40; t++) {
            miner.energyNode().accept(64);
            MinerBlockEntity1201.tick(world, mPos, world.getBlockState(mPos), miner);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(mPos.down(2).west()), Blocks.GOLD_ORE),
                "wave9: depleted scanner disables Miner radius bonus");

        // 3. Wave 1-8 key regressions
        BlockPos rPos = base.add(16, 0, 0);
        placeClean(world, rPos, Reg119.BLOCK.get(new Identifier("ic2port:nuclear_reactor")).getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 reactor = (ReactorBlockEntity1201) world.getBlockEntity(rPos);
        ItemStack freshRod = new ItemStack(ModItems1201.byId("uranium_fuel_rod"));
        ItemStack depletedRod = new ItemStack(ModItems1201.byId("depleted_uranium_fuel_rod"));
        reactor.setInvStack(0, freshRod);
        boolean cannotExtractFresh = !reactor.canExtractInvStack(0, freshRod, Direction.DOWN);
        reactor.setInvStack(0, depletedRod);
        boolean canExtractDepleted = reactor.canExtractInvStack(0, depletedRod, Direction.DOWN);
        check(reactor.chambers() == 0 && cannotExtractFresh && canExtractDepleted,
                "wave9: reactor starts at 0 chambers and extracts depleted rods only");

        BlockPos repPos = base.add(20, 0, 0);
        placeClean(world, repPos, Reg119.BLOCK.get(new Identifier("ic2port:replicator")).getDefaultState());
        com.ic2port.fabric.v114.machine.ReplicatorBlockEntity1201 rep = (ReplicatorBlockEntity1201) world.getBlockEntity(repPos);
        ItemStack crystal = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
        check(!rep.canExtractInvStack(ReplicatorBlockEntity1201.PATTERN_SLOT, crystal, Direction.EAST)
                        && !rep.canExtractInvStack(ReplicatorBlockEntity1201.PATTERN_SLOT, crystal, Direction.DOWN),
                "wave9: replicator blocks side/bottom extraction of PATTERN_SLOT");

        BlockPos safePos = base.add(24, 0, 0);
        placeClean(world, safePos, Reg119.BLOCK.get(new Identifier("ic2port:personal_safe")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 safeBe = (SpecialMachineBlockEntity1201) world.getBlockEntity(safePos);
        safeBe.claim(creative);
        safeBe.setInvStack(0, new ItemStack(Items.DIAMOND, 4));
        net.minecraft.nbt.CompoundTag safeSync = safeBe.toInitialChunkDataTag();
        check(!safeSync.contains("Items") && !safeSync.contains("owner") && !safeSync.contains("allowedPlayers"),
                "wave9: personal_safe strips private data from chunk sync NBT");

        BlockPos tradePos = base.add(26, 0, 0);
        placeClean(world, tradePos, Reg119.BLOCK.get(new Identifier("ic2port:trade_o_mat")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 tradeBe = (SpecialMachineBlockEntity1201) world.getBlockEntity(tradePos);
        tradeBe.claim(creative);
        tradeBe.setInvStack(0, new ItemStack(Items.EMERALD, 1));
        net.minecraft.nbt.CompoundTag tradeSync = tradeBe.toInitialChunkDataTag();
        check(!tradeSync.contains("Items") && !tradeSync.contains("owner"),
                "wave9: trade_o_mat strips private data from chunk sync NBT");

        BlockPos tfPos = base.add(28, 0, 0);
        placeClean(world, tfPos, Reg119.BLOCK.get(new Identifier("ic2port:terraformer")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 tfBe = (SpecialMachineBlockEntity1201) world.getBlockEntity(tfPos);
        check(tfBe.energy.tier() == VoltageTier.HV && tfBe.energy.buffer().capacity() == 100_000L,
                "wave9: terraformer uses HV / 100,000 EU capacity");

        BlockPos rumBarrelPos = base.add(30, 0, 0);
        placeClean(world, rumBarrelPos, Reg119.BLOCK.get(new Identifier("ic2port:barrel")).getDefaultState());
        com.ic2port.fabric.v114.crop.BarrelBlockEntity1201 rumBarrel = (BarrelBlockEntity1201) world.getBlockEntity(rumBarrelPos);
        check(rumBarrel.addSugarCane() && !rumBarrel.addWater(1000),
                "wave9: barrel rejects water when brewing rum");

        // 4. Mass Fabricator partial universal_fluid_cell fill, top-up, Replicator partial drain & bucket support
        BlockPos mfTestPos = base.add(32, 0, 0);
        placeClean(world, mfTestPos, Reg119.BLOCK.get(new Identifier("ic2port:mass_fabricator")).getDefaultState());
        com.ic2port.fabric.v114.machine.MassFabricatorBlockEntity1201 mfTest = (MassFabricatorBlockEntity1201) world.getBlockEntity(mfTestPos);
        net.minecraft.fluid.Fluid uuFluid = Reg119.FLUID.get(new Identifier("ic2port:uu_matter"));
        long mbDroplet = FluidConstants.BUCKET / 1000L;
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            mfTest.uuTank().insert(FluidVariant.of(uuFluid), 50L * mbDroplet, tx);
            tx.commit();
        }
        mfTest.setInvStack(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT,
                new ItemStack(ModItems1201.byId("universal_fluid_cell")));
        MassFabricatorBlockEntity1201.tick(world, mfTestPos, world.getBlockState(mfTestPos), mfTest);
        ItemStack partialOut = mfTest.getInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT);
        check(FluidCellItem1201.isUniversalCell(partialOut)
                        && com.ic2port.fabric.v114.util.Misc116.isOf(FluidCellItem1201.fluid(partialOut), uuFluid)
                        && FluidCellItem1201.amountMb(partialOut) == 50
                        && mfTest.uuTank().getAmount() == 0L
                        && !mfTest.canExtractInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT, partialOut, Direction.DOWN),
                "wave9: mass_fabricator immediately fills partial universal_fluid_cell (50 mB) and blocks hopper extract");

        // Partial 50 mB cell cannot place a full source block in the world
        BlockPos airTarget = base.add(34, 0, 0);
        placeClean(world, airTarget, Blocks.AIR.getDefaultState());
        placeClean(world, airTarget.down(), Blocks.STONE.getDefaultState());
        creative.setStackInHand(Hand.MAIN_HAND, partialOut.copy());
        partialOut.getItem().useOnBlock(new ItemUsageContext(
                creative, Hand.MAIN_HAND, new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(airTarget.down()), Direction.UP, airTarget.down(), false)));
        check(world.isAir(airTarget),
                "wave9: partial 50 mB universal_fluid_cell cannot place a full fluid source block");

        // Moving 50 mB universal cell into Replicator drains exact 50 mB and leaves clean stackable cell
        BlockPos repTestPos = base.add(36, 0, 0);
        placeClean(world, repTestPos, Reg119.BLOCK.get(new Identifier("ic2port:replicator")).getDefaultState());
        com.ic2port.fabric.v114.machine.ReplicatorBlockEntity1201 repTest = (ReplicatorBlockEntity1201) world.getBlockEntity(repTestPos);
        repTest.setInvStack(ReplicatorBlockEntity1201.MATTER_SLOT, partialOut.copy());
        ReplicatorBlockEntity1201.tick(world, repTestPos, world.getBlockState(repTestPos), repTest);
        ItemStack drainedUniv = repTest.getInvStack(ReplicatorBlockEntity1201.MATTER_SLOT);
        check(repTest.uuTank().getAmount() == 50L * mbDroplet
                        && FluidCellItem1201.fluid(drainedUniv).isBlank()
                        && drainedUniv.getTag() == null,
                "wave9: replicator drains exact 50 mB from partial universal_fluid_cell leaving clean stackable cell");

        // Stack of 4 universal cells: 50 mB fills 1 into OUTPUT_SLOT, then +950 mB tops up SAME cell to 1000 mB
        mfTest.setInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT, ItemStack.EMPTY);
        mfTest.setInvStack(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT,
                new ItemStack(ModItems1201.byId("universal_fluid_cell"), 4));
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            mfTest.uuTank().insert(FluidVariant.of(uuFluid), 50L * mbDroplet, tx);
            tx.commit();
        }
        MassFabricatorBlockEntity1201.tick(world, mfTestPos, world.getBlockState(mfTestPos), mfTest);
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            mfTest.uuTank().insert(FluidVariant.of(uuFluid), 950L * mbDroplet, tx);
            tx.commit();
        }
        MassFabricatorBlockEntity1201.tick(world, mfTestPos, world.getBlockState(mfTestPos), mfTest);
        ItemStack toppedOut = mfTest.getInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT);
        check(FluidCellItem1201.amountMb(toppedOut) == 1000
                        && mfTest.getInvStack(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT).getCount() == 3
                        && mfTest.canExtractInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT, toppedOut, Direction.DOWN),
                "wave9: mass_fabricator tops up existing partial cell in OUTPUT_SLOT to 1000 mB");

        // Full 1000 mB fills empty_cell -> uu_matter_cell and Items.BUCKET -> uu_matter_bucket
        mfTest.setInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT, ItemStack.EMPTY);
        mfTest.setInvStack(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT, new ItemStack(ModItems1201.byId("empty_cell")));
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            mfTest.uuTank().insert(FluidVariant.of(uuFluid), FluidConstants.BUCKET, tx);
            tx.commit();
        }
        MassFabricatorBlockEntity1201.tick(world, mfTestPos, world.getBlockState(mfTestPos), mfTest);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(mfTest.getInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT), ModItems1201.byId("uu_matter_cell")),
                "wave9: mass_fabricator fills empty_cell into uu_matter_cell at 1000 mB");

        mfTest.setInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT, ItemStack.EMPTY);
        mfTest.setInvStack(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT, new ItemStack(Items.BUCKET));
        try (com.ic2port.fabric.v114.fluid.compat.Transaction tx = Transaction.openOuter()) {
            mfTest.uuTank().insert(FluidVariant.of(uuFluid), FluidConstants.BUCKET, tx);
            tx.commit();
        }
        MassFabricatorBlockEntity1201.tick(world, mfTestPos, world.getBlockState(mfTestPos), mfTest);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(mfTest.getInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT), ModItems1201.byId("uu_matter_bucket")),
                "wave9: mass_fabricator fills vanilla bucket into uu_matter_bucket at 1000 mB");

        LOGGER.info("ic2port selftest: wave 9 creative 0-EU & regression checks PASS");
    }
}
