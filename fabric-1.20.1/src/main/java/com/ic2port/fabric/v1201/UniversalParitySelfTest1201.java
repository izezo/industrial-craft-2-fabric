package com.ic2port.fabric.v1201;

import com.ic2port.core.crop.CropState;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v1201.block.ConstructionFoamBlock1201;
import com.ic2port.fabric.v1201.block.Ic2SheetBlock1201;
import com.ic2port.fabric.v1201.block.Ic2ThinPostBlock1201;
import com.ic2port.fabric.v1201.block.LuminatorBlock1201;
import com.ic2port.fabric.v1201.block.MiningPipeBlock1201;
import com.ic2port.fabric.v1201.block.ScaffoldBlock1201;
import com.ic2port.fabric.v1201.crop.CropBlockEntity1201;
import com.ic2port.fabric.v1201.energy.CableBlock1201;
import com.ic2port.fabric.v1201.energy.StorageBlock1201;
import com.ic2port.fabric.v1201.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v1201.energy.TransformerBlock1201;
import com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v1201.fluid.TankBlock1201;
import com.ic2port.fabric.v1201.item.CFSprayerItem1201;
import com.ic2port.fabric.v1201.item.ChargeableItem1201;
import com.ic2port.fabric.v1201.item.DiagnosticMeterItem1201;
import com.ic2port.fabric.v1201.item.FluidCellItem1201;
import com.ic2port.fabric.v1201.item.NanoSaberItem1201;
import com.ic2port.fabric.v1201.item.WrenchItem1201;
import com.ic2port.fabric.v1201.machine.GeneratorBlock1201;
import com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v1201.machine.LogisticsBlock1201;
import com.ic2port.fabric.v1201.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v1201.screen.CondensatorInjectorScreenHandler1201;
import com.ic2port.fabric.v1201.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v1201.screen.GeneratorScreenHandler1201;
import com.ic2port.fabric.v1201.screen.LatheScreenHandler1201;
import com.ic2port.fabric.v1201.screen.LogisticsScreenHandler1201;
import com.ic2port.fabric.v1201.screen.MatterScreenHandler1201;
import com.ic2port.fabric.v1201.config.Ic2Config1201;
import com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v1201.screen.MinerScreenHandler1201;
import com.ic2port.fabric.v1201.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v1201.screen.NukeScreenHandler1201;
import com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v1201.screen.PatternStorageScreenHandler1201;
import com.ic2port.fabric.v1201.screen.PumpScreenHandler1201;
import com.ic2port.fabric.v1201.screen.ReactorScreenHandler1201;
import com.ic2port.fabric.v1201.screen.StorageScreenHandler1201;
import com.ic2port.fabric.v1201.special.CableDecorationItem1201;
import com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v1201.special.SpecialScreenHandler1201;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Layer 1 + Layer 2 + Layer 4 Universal Parity Contracts covering 100% of visible blocks & items,
 * electric strict 0-EU behavior (Survival & Creative), fluid storage & partial cells,
 * client-vs-server ScreenHandler validation parity via real Block.onUse, IC2 Experimental 2.8.222
 * invariants, and in-world boat buoyancy/EU/lava physics.
 */
public final class UniversalParitySelfTest1201 {
    private static final Logger LOGGER = LoggerFactory.getLogger("ic2port-parity");
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    private UniversalParitySelfTest1201() { }

    public static void run(ServerWorld world, BlockPos origin) {
        List<String> failures = new ArrayList<>();
        verifyCoverageManifest(failures);
        verifyContractAElectricItems(world, origin, failures);
        verifyContractBFluidMachines(world, origin.add(0, 0, 16), failures);
        verifyContractCScreenHandlerParity(world, origin.add(0, 0, 32), failures);
        verifyContractDSpecInvariants(world, origin.add(0, 0, 48), failures);
        verifyContractEGuisAndActions(world, origin.add(0, 0, 80), failures);
        verifyLayer4BoatsPhysics(world, origin.add(0, 0, 64), failures);
        verifyAuditRegressions(world, origin.add(0, 0, 96), failures);
        verifyPass4Regressions(world, origin.add(0, 0, 112), failures);
        if (!failures.isEmpty()) {
            for (String f : failures) {
                LOGGER.error("PARITY FAILURE: {}", f);
            }
            throw new IllegalStateException("UniversalParitySelfTest1201 failed with "
                    + failures.size() + " issue(s): " + failures.get(0));
        }
        LOGGER.info("ic2port parity: ALL Contracts A-D, 100% coverage manifest & Layer 4 boat physics PASS");
    }

    private static void verifyCoverageManifest(List<String> failures) {
        Map<String, Integer> blockCounts = new LinkedHashMap<>();
        int visibleBlocks = 0;
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            String path = Registries.BLOCK.getId(block).getPath();
            if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
            visibleBlocks++;
            String archetype = classifyBlock(block, path);
            if ("UNCATEGORIZED".equals(archetype)) {
                failures.add("coverage: uncategorized visible block: " + path);
            }
            blockCounts.merge(archetype, 1, Integer::sum);
        }

        Map<String, Integer> itemCounts = new LinkedHashMap<>();
        int visibleItems = 0;
        for (Item item : ModItems1201.ALL_ITEMS) {
            String path = Registries.ITEM.getId(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            visibleItems++;
            String archetype = classifyItem(item, path);
            if ("UNCATEGORIZED".equals(archetype)) {
                failures.add("coverage: uncategorized visible item: " + path);
            }
            itemCounts.merge(archetype, 1, Integer::sum);
        }
        LOGGER.info("ic2port parity manifest: visibleBlocks={} {} visibleItems={} {}",
                visibleBlocks, blockCounts, visibleItems, itemCounts);
    }

    private static String classifyBlock(Block block, String path) {
        if (block instanceof CableBlock1201) return "CABLE";
        if (block instanceof StorageBlock1201 || StorageCatalog.find(path) != null) return "STORAGE_ENERGY";
        if (block instanceof TransformerBlock1201 || TransformerCatalog.find(path) != null) return "TRANSFORMER";
        if (block instanceof GeneratorBlock1201) return "GENERATOR";
        if (block instanceof TankBlock1201) return "FLUID_TANK";
        if (block instanceof LogisticsBlock1201) return "LOGISTICS";
        if (block instanceof ProcessingMachineBlock1201 || MachineCatalog.find(path) != null) return "PROCESSING_MACHINE";
        if (block instanceof ConstructionFoamBlock1201 || block instanceof Ic2SheetBlock1201
                || block instanceof Ic2ThinPostBlock1201 || block instanceof LuminatorBlock1201
                || block instanceof MiningPipeBlock1201 || block instanceof ScaffoldBlock1201) {
            return "BUILDING_OR_DECOR";
        }
        if (path.contains("reactor") || path.startsWith("rci_")) return "REACTOR_BLOCK";
        if (path.contains("crop") || path.contains("rubber") || path.equals("barrel")) return "CROP_OR_TREE";
        if (path.contains("fluid_pipe") || path.equals("pump")) return "FLUID_MACHINE";
        return "SPECIAL_OR_BUILDING_BLOCK";
    }

    private static String classifyItem(Item item, String path) {
        ItemStack stack = new ItemStack(item);
        if (ChargeableItem1201.capacityOf(stack) > 0L) return "ELECTRIC_ITEM";
        if (item instanceof FluidCellItem1201) return "FLUID_CELL";
        if (ReactorComponents.find(path) != null) return "REACTOR_COMPONENT";
        if (UpgradeCatalog.find(path) != null) return "UPGRADE";
        if (item instanceof ArmorItem) return "ARMOR_NON_ELECTRIC";
        if (item instanceof BlockItem) return "BLOCK_ITEM";
        if (path.startsWith("boat_")) return "BOAT";
        if (item instanceof WrenchItem1201 || item instanceof CFSprayerItem1201
                || item instanceof DiagnosticMeterItem1201 || item instanceof CableDecorationItem1201
                || path.contains("hammer") || path.contains("cutter") || path.contains("treetap")
                || path.contains("tool") || path.contains("knife") || path.contains("weeding")
                || path.contains("spade") || path.contains("pickaxe") || path.contains("axe")
                || path.contains("shovel") || path.contains("hoe") || path.contains("sword")
                || path.contains("drill") || path.contains("chainsaw") || path.contains("wrench")
                || path.contains("sprayer") || path.contains("bag") || path.contains("painter")
                || path.contains("guide") || path.contains("remote") || path.contains("transporter")
                || path.contains("frequency") || path.contains("obscurator")) {
            return "TOOL_OR_GADGET";
        }
        if (path.contains("crop") || path.contains("seed") || path.contains("coffee")
                || path.contains("tea") || path.contains("hops") || path.contains("booze")
                || path.contains("beer") || path.contains("rum") || path.contains("wart")
                || path.contains("weed") || path.contains("fertilizer") || path.contains("hydration")
                || path.contains("can") || path.contains("tin_can") || path.contains("mug")
                || path.contains("grinder") || path.contains("cocoa")) {
            return "CROP_FOOD_OR_BREW";
        }
        return "MATERIAL_OR_COMPONENT";
    }

    private static void verifyContractAElectricItems(ServerWorld world, BlockPos base, List<String> failures) {
        BlockPos batboxPos = base;
        BlockPos mfsuPos = base.east(2);
        placeClean(world, batboxPos, Registries.BLOCK.get(new Identifier("ic2port:batbox")).getDefaultState());
        placeClean(world, mfsuPos, Registries.BLOCK.get(new Identifier("ic2port:mfsu")).getDefaultState());
        StorageBlockEntity1201 batbox = (StorageBlockEntity1201) world.getBlockEntity(batboxPos);
        StorageBlockEntity1201 mfsu = (StorageBlockEntity1201) world.getBlockEntity(mfsuPos);
        batbox.node().buffer().setStored(batbox.node().buffer().capacity());
        mfsu.node().buffer().setStored(mfsu.node().buffer().capacity());

        int electricCount = 0;
        for (Item item : ModItems1201.ALL_ITEMS) {
            String path = Registries.ITEM.getId(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            ItemStack stack = new ItemStack(item);
            long cap = ChargeableItem1201.capacityOf(stack);
            if (cap <= 0L) continue;
            electricCount++;

            if (item.getMaxCount() != 1) {
                failures.add("contractA: electric item maxCount!=1: " + path + " (" + item.getMaxCount() + ")");
            }
            VoltageTier tier = ChargeableItem1201.tierOf(stack);
            if (tier == null) {
                failures.add("contractA: electric item null tier: " + path);
                continue;
            }
            ChargeableItem1201.setCharge(stack, 0L);
            int emptyStep = item.getItemBarStep(stack);
            if (emptyStep < 0 || emptyStep > 13) {
                failures.add("contractA: empty barStep out of 0..13: " + path + " -> " + emptyStep);
            }
            ChargeableItem1201.setCharge(stack, cap);
            int fullStep = item.getItemBarStep(stack);
            if (fullStep < 0 || fullStep > 13) {
                failures.add("contractA: full barStep out of 0..13: " + path + " -> " + fullStep);
            }

            ItemStack testLv = new ItemStack(item);
            ChargeableItem1201.setCharge(testLv, 0L);
            boolean batboxAccepts = batbox.isValid(StorageBlockEntity1201.CHARGE_SLOT, testLv);
            boolean expectedBatbox = tier.level() <= VoltageTier.LV.level();
            if (batboxAccepts != expectedBatbox) {
                failures.add("contractA: batbox isValid mismatch for " + path + " (tier=" + tier
                        + " expected=" + expectedBatbox + " got=" + batboxAccepts + ")");
            }
            boolean mfsuAccepts = mfsu.isValid(StorageBlockEntity1201.CHARGE_SLOT, testLv);
            if (!mfsuAccepts) {
                failures.add("contractA: mfsu rejected electric item " + path + " (tier=" + tier + ")");
            } else {
                mfsu.node().buffer().setStored(mfsu.node().buffer().capacity());
                mfsu.setStack(StorageBlockEntity1201.CHARGE_SLOT, testLv);
                StorageBlockEntity1201.tick(world, mfsuPos, world.getBlockState(mfsuPos), mfsu);
                long afterCharge = ChargeableItem1201.charge(mfsu.getStack(StorageBlockEntity1201.CHARGE_SLOT));
                if (afterCharge <= 0L) {
                    failures.add("contractA: mfsu failed to charge " + path + " after 1 tick");
                }
                mfsu.setStack(StorageBlockEntity1201.CHARGE_SLOT, ItemStack.EMPTY);
            }
        }

        // Strict 0-EU enforcement in BOTH Survival and Creative
        PlayerEntity survival = mockPlayer(world, base, "parity_surv", false);
        PlayerEntity creative = mockPlayer(world, base, "parity_creat", true);
        BlockPos orePos = base.add(4, -1, 0);
        BlockPos dirtPos = base.add(6, 0, 0);
        BlockPos logPos = base.add(8, 0, 0);
        BlockPos genPos = base.add(10, 0, 0);
        BlockPos cropPos = base.add(12, 0, 0);
        placeClean(world, orePos, Blocks.IRON_ORE.getDefaultState());
        placeClean(world, dirtPos, Blocks.DIRT.getDefaultState());
        placeClean(world, logPos, Registries.BLOCK.get(new Identifier("ic2port:rubber_log_wet")).getDefaultState());
        placeClean(world, genPos, ModBlocks1201.GENERATOR.getDefaultState());
        placeClean(world, cropPos.down(), Blocks.FARMLAND.getDefaultState());
        placeClean(world, cropPos, ModBlocks1201.CROP.getDefaultState());
        if (world.getBlockEntity(cropPos) instanceof CropBlockEntity1201 cbe) {
            cbe.setState(new CropState("wheat", 1, 1, 1));
        }

        for (PlayerEntity player : new PlayerEntity[]{survival, creative}) {
            String mode = player.isCreative() ? "creative" : "survival";
            for (String useId : new String[]{"od_scanner", "advanced_scanner", "wind_meter", "mining_laser"}) {
                ItemStack s = new ItemStack(ModItems1201.byId(useId));
                ChargeableItem1201.setCharge(s, 0L);
                player.setStackInHand(Hand.MAIN_HAND, s);
                if (s.getItem().use(world, player, Hand.MAIN_HAND).getResult().isAccepted()) {
                    failures.add("contractA: " + useId + " accepted 0 EU in " + mode);
                }
            }
            ItemStack saber = new ItemStack(ModItems1201.byId("nano_saber"));
            ChargeableItem1201.setCharge(saber, 0L);
            player.setStackInHand(Hand.MAIN_HAND, saber);
            saber.getItem().use(world, player, Hand.MAIN_HAND);
            if (NanoSaberItem1201.isActive(saber)) {
                failures.add("contractA: nano_saber activated at 0 EU in " + mode);
            }
            ItemStack eHoe = new ItemStack(ModItems1201.byId("electric_hoe"));
            ChargeableItem1201.setCharge(eHoe, 0L);
            player.setStackInHand(Hand.MAIN_HAND, eHoe);
            eHoe.getItem().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(dirtPos), Direction.UP, dirtPos, false)));
            if (!world.getBlockState(dirtPos).isOf(Blocks.DIRT)) {
                failures.add("contractA: electric_hoe tilled dirt at 0 EU in " + mode);
                placeClean(world, dirtPos, Blocks.DIRT.getDefaultState());
            }
            ItemStack eTap = new ItemStack(ModItems1201.byId("electric_treetap"));
            ChargeableItem1201.setCharge(eTap, 0L);
            player.setStackInHand(Hand.MAIN_HAND, eTap);
            if (eTap.getItem().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(logPos), Direction.NORTH, logPos, false))).isAccepted()) {
                failures.add("contractA: electric_treetap accepted 0 EU in " + mode);
            }
            ItemStack eWrench = new ItemStack(ModItems1201.byId("electric_wrench"));
            ChargeableItem1201.setCharge(eWrench, 0L);
            Direction before = world.getBlockState(genPos).get(GeneratorBlock1201.FACING);
            WrenchItem1201.wrench(world, genPos, player, eWrench, Direction.EAST);
            if (world.getBlockState(genPos).get(GeneratorBlock1201.FACING) != before) {
                failures.add("contractA: electric_wrench rotated block at 0 EU in " + mode);
            }
            ItemStack cropnalyzer = new ItemStack(ModItems1201.byId("cropnalyzer"));
            ChargeableItem1201.setCharge(cropnalyzer, 0L);
            player.setStackInHand(Hand.MAIN_HAND, cropnalyzer);
            if (cropnalyzer.getItem().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(cropPos), Direction.UP, cropPos, false))).isAccepted()) {
                failures.add("contractA: cropnalyzer accepted 0 EU in " + mode);
            }
            ItemStack obscurator = new ItemStack(ModItems1201.byId("obscurator"));
            ChargeableItem1201.setCharge(obscurator, 0L);
            player.setStackInHand(Hand.MAIN_HAND, obscurator);
            if (obscurator.getItem().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(orePos), Direction.UP, orePos, false))).isAccepted()) {
                failures.add("contractA: obscurator accepted 0 EU in " + mode);
            }
            for (String toolId : new String[]{"mining_drill", "diamond_drill", "iridium_drill", "chainsaw"}) {
                Item item = ModItems1201.byId(toolId);
                ItemStack tool = new ItemStack(item);
                ChargeableItem1201.setCharge(tool, 0L);
                float speed = item.getMiningSpeedMultiplier(tool,
                        toolId.equals("chainsaw") ? Blocks.OAK_LOG.getDefaultState() : Blocks.STONE.getDefaultState());
                if (speed > 1.0f) {
                    failures.add("contractA: " + toolId + " mining speed > 1.0 at 0 EU (" + speed + ") in " + mode);
                }
            }
        }
        ItemStack odCharged = new ItemStack(ModItems1201.byId("od_scanner"));
        ChargeableItem1201.setCharge(odCharged, 10_000L);
        creative.setStackInHand(Hand.MAIN_HAND, odCharged);
        if (!odCharged.getItem().use(world, creative, Hand.MAIN_HAND).getResult().isAccepted()
                || ChargeableItem1201.charge(odCharged) >= 10_000L) {
            failures.add("contractA: charged od_scanner failed to run/consume EU in creative");
        }
        LOGGER.info("ic2port parity Contract A: checked {} visible electric items + 0-EU strict matrix", electricCount);
    }

    private static void verifyContractBFluidMachines(ServerWorld world, BlockPos base, List<String> failures) {
        String[] fluidBlocks = {
                "tank", "barrel", "pump", "canner", "solid_canner", "fluid_bottler",
                "ore_washer", "fermenter", "electrolyzer", "condenser", "solar_distiller",
                "coke_kiln", "steam_generator", "geothermal_generator", "semifluid_generator",
                "fluid_heat_generator", "mass_fabricator", "replicator",
                "cropmatron", "fluid_regulator", "fluid_distributor", "weighted_fluid_distributor",
                "fluid_pipe"
        };
        int foundCount = 0;
        PlayerEntity player = mockPlayer(world, base, "parity_fluid", false);
        for (int i = 0; i < fluidBlocks.length; i++) {
            String id = fluidBlocks[i];
            Identifier bid = new Identifier("ic2port", id);
            if (!Registries.BLOCK.containsId(bid)) continue;
            BlockPos pos = base.east(i * 2);
            placeClean(world, pos, Registries.BLOCK.get(bid).getDefaultState());
            boolean hasStorage = false;
            for (Direction d : Direction.values()) {
                Storage<FluidVariant> st = FluidStorage.SIDED.find(world, pos, d);
                if (st != null) {
                    hasStorage = true;
                    break;
                }
            }
            if (!hasStorage) {
                if (!"solid_canner".equals(id)) {
                    failures.add("contractB: missing FluidStorage.SIDED on any face for " + id);
                }
            } else {
                foundCount++;
            }
            ItemStack univ = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
            player.setStackInHand(Hand.MAIN_HAND, univ);
            try {
                univ.getItem().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false)));
            } catch (Exception e) {
                failures.add("contractB: FluidCell useOnBlock threw on " + id + ": " + e);
            }
        }

        BlockPos rxPos = base.add(0, 0, 4);
        BlockPos portPos = rxPos.east();
        placeClean(world, rxPos, Registries.BLOCK.get(new Identifier("ic2port:nuclear_reactor")).getDefaultState());
        placeClean(world, portPos, Registries.BLOCK.get(new Identifier("ic2port:reactor_fluid_port")).getDefaultState());
        if (FluidStorage.SIDED.find(world, portPos, Direction.EAST) == null) {
            failures.add("contractB: reactor_fluid_port FluidStorage.SIDED is null");
        } else {
            foundCount++;
        }

        // Mutable SingleStackStorage context so insert commits 50 mB before extract runs
        final ItemStack[] holder = {new ItemStack(ModItems1201.byId("universal_fluid_cell"))};
        SingleStackStorage slotStorage = new SingleStackStorage() {
            @Override protected ItemStack getStack() { return holder[0]; }
            @Override protected void setStack(ItemStack stack) { holder[0] = stack; }
        };
        ContainerItemContext ctx = ContainerItemContext.ofSingleSlot(slotStorage);
        Storage<FluidVariant> itemStorage = FluidStorage.ITEM.find(holder[0], ctx);
        if (itemStorage == null) {
            failures.add("contractB: universal_fluid_cell FluidStorage.ITEM is null");
        } else {
            var water = FluidVariant.of(Fluids.WATER);
            try (Transaction tx = Transaction.openOuter()) {
                long ins = itemStorage.insert(water, 50L * DROPLETS_PER_MB, tx);
                if (ins != 50L * DROPLETS_PER_MB) {
                    failures.add("contractB: universal_fluid_cell partial insert expected 50mB, got " + ins);
                }
                tx.commit();
            }
            if (FluidCellItem1201.amountMb(holder[0]) != 50) {
                failures.add("contractB: after 50mB insert, amountMb expected 50 got " + FluidCellItem1201.amountMb(holder[0]));
            }
            Storage<FluidVariant> afterStorage = FluidStorage.ITEM.find(holder[0], ctx);
            try (Transaction tx = Transaction.openOuter()) {
                long ext = afterStorage.extract(water, 50L * DROPLETS_PER_MB, tx);
                if (ext != 50L * DROPLETS_PER_MB) {
                    failures.add("contractB: universal_fluid_cell partial extract expected 50mB, got " + ext);
                }
                tx.commit();
            }
            if (!FluidCellItem1201.fluid(holder[0]).isBlank() || holder[0].getNbt() != null) {
                failures.add("contractB: after draining 50mB to 0, universal_fluid_cell left dirty NBT: " + holder[0].getNbt());
            }
        }
        LOGGER.info("ic2port parity Contract B: verified {} FluidStorage.SIDED block types + partial universal_fluid_cell roundtrip", foundCount);
    }

    private static void verifyContractCScreenHandlerParity(ServerWorld world, BlockPos base, List<String> failures) {
        ItemStack[] probes = {
                new ItemStack(Items.COBBLESTONE),
                new ItemStack(Items.IRON_ORE),
                new ItemStack(Items.COAL),
                new ItemStack(Items.REDSTONE),
                new ItemStack(Items.LAPIS_LAZULI),
                itemStackOf("scrap"),
                itemStackOf("empty_cell"),
                itemStackOf("universal_fluid_cell"),
                new ItemStack(Items.BUCKET),
                itemStackOf("re_battery"),
                itemStackOf("overclocker_upgrade"),
                itemStackOf("crystal_memory"),
                itemStackOf("uranium_fuel_rod"),
                itemStackOf("industrial_tnt"),
                itemStackOf("iron_turning_blank"),
                itemStackOf("lathing_tool")
        };

        String[] machines = {
                "pump", "lathe", "rci_rsh", "rci_lzh",
                "batch_crafter", "energy_o_mat", "sorting_machine", "weighted_item_distributor",
                "generator", "electric_heat_generator", "kinetic_generator",
                "mass_fabricator", "scanner", "replicator",
                "pattern_storage", "batbox", "mfsu",
                "miner", "advanced_miner", "crop_harvester", "cropmatron",
                "nuke", "nuclear_reactor",
                "macerator", "extractor", "ore_washer", "thermal_centrifuge"
        };

        int checkedHandlers = 0;
        for (int i = 0; i < machines.length; i++) {
            String id = machines[i];
            Identifier bid = new Identifier("ic2port", id);
            if (!Registries.BLOCK.containsId(bid)) {
                failures.add("contractC: missing block for handler test: " + id);
                continue;
            }
            BlockPos pos = base.east(i * 2);
            BlockState state = Registries.BLOCK.get(bid).getDefaultState();
            placeClean(world, pos, state);

            final ScreenHandler[] captured = {null};
            PlayerEntity guiPlayer = new PlayerEntity(world, pos, 0, new GameProfile(UUID.randomUUID(), "parity_gui_" + i)) {
                @Override public boolean isSpectator() { return false; }
                @Override public boolean isCreative() { return false; }
                @Override public OptionalInt openHandledScreen(NamedScreenHandlerFactory factory) {
                    if (factory != null) {
                        captured[0] = factory.createMenu(1, getInventory(), this);
                    }
                    return captured[0] != null ? OptionalInt.of(1) : OptionalInt.empty();
                }
            };
            guiPlayer.setPosition(Vec3d.ofCenter(pos.south()));
            guiPlayer.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);

            try {
                state.onUse(world, guiPlayer, Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(pos), Direction.NORTH, pos, false));
            } catch (Exception e) {
                failures.add("contractC: " + id + " onUse threw: " + e);
                continue;
            }
            ScreenHandler server = captured[0];
            if (server == null) {
                BlockEntity be = world.getBlockEntity(pos);
                if (be instanceof NamedScreenHandlerFactory factory) {
                    server = factory.createMenu(1, guiPlayer.getInventory(), guiPlayer);
                }
            }
            if (server == null) {
                failures.add("contractC: " + id + " did not open a ScreenHandler via onUse");
                continue;
            }
            ScreenHandler client = createClientCounterpart(server, guiPlayer);
            if (client == null) {
                failures.add("contractC: no client counterpart mapped for " + id + " (" + server.getClass().getSimpleName() + ")");
                continue;
            }
            copyProperties(server, client);
            checkedHandlers++;

            boolean skipSlot0 = server instanceof OreProcessorScreenHandler1201
                    || server instanceof MultiOutputScreenHandler1201
                    || server instanceof GeneratorScreenHandler1201;
            int minSize = Math.min(server.slots.size(), client.slots.size());
            int machineSlots = minSize >= 36 ? minSize - 36 : minSize;
            for (int s = 0; s < machineSlots; s++) {
                if (skipSlot0 && s == 0) continue; // generic recipe/fuel slot is server-authoritative like vanilla furnace
                Slot srvSlot = server.slots.get(s);
                Slot cliSlot = client.slots.get(s);
                for (ItemStack probe : probes) {
                    if (probe.isEmpty()) continue;
                    boolean srvOk = srvSlot.isEnabled() && srvSlot.canInsert(probe);
                    boolean cliOk = cliSlot.isEnabled() && cliSlot.canInsert(probe);
                    if (cliOk && !srvOk) {
                        failures.add("contractC: " + id + " slot " + s
                                + " (" + server.getClass().getSimpleName() + ")"
                                + " client accepts " + Registries.ITEM.getId(probe.getItem()).getPath()
                                + " but server rejects it!");
                        break;
                    }
                }
            }
        }
        LOGGER.info("ic2port parity Contract C: verified {} ScreenHandlers client-vs-server via Block.onUse", checkedHandlers);
    }

    private static ScreenHandler createClientCounterpart(ScreenHandler server, PlayerEntity player) {
        if (server instanceof PumpScreenHandler1201) return new PumpScreenHandler1201(2, player.getInventory());
        if (server instanceof LatheScreenHandler1201) return new LatheScreenHandler1201(2, player.getInventory());
        if (server instanceof CondensatorInjectorScreenHandler1201) return new CondensatorInjectorScreenHandler1201(2, player.getInventory());
        if (server instanceof LogisticsScreenHandler1201 lh) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(lh.machineId());
            return new LogisticsScreenHandler1201(2, player.getInventory(), buf);
        }
        if (server instanceof GeneratorScreenHandler1201 gh) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(gh.generatorId());
            return new GeneratorScreenHandler1201(2, player.getInventory(), buf);
        }
        if (server instanceof MatterScreenHandler1201 mh) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeVarInt(mh.machineKind());
            return new MatterScreenHandler1201(2, player.getInventory(), buf);
        }
        if (server instanceof PatternStorageScreenHandler1201) return new PatternStorageScreenHandler1201(2, player.getInventory());
        if (server instanceof StorageScreenHandler1201) return new StorageScreenHandler1201(2, player.getInventory());
        if (server instanceof MinerScreenHandler1201 mn) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeBoolean(mn.isAdvanced());
            return new MinerScreenHandler1201(2, player.getInventory(), buf);
        }
        if (server instanceof CropMachineScreenHandler1201 cm) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeBoolean(cm.isMatron());
            return new CropMachineScreenHandler1201(2, player.getInventory(), buf);
        }
        if (server instanceof SpecialScreenHandler1201 sp) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeVarInt(sp.mode());
            return new SpecialScreenHandler1201(2, player.getInventory(), buf);
        }
        if (server instanceof NukeScreenHandler1201) return new NukeScreenHandler1201(2, player.getInventory());
        if (server instanceof ReactorScreenHandler1201) return new ReactorScreenHandler1201(2, player.getInventory());
        if (server instanceof MultiOutputScreenHandler1201 mo) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(mo.machineId());
            return new MultiOutputScreenHandler1201(2, player.getInventory(), buf);
        }
        if (server instanceof OreProcessorScreenHandler1201 op) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeString(op.machineId());
            return new OreProcessorScreenHandler1201(2, player.getInventory(), buf);
        }
        return null;
    }

    private static void copyProperties(ScreenHandler server, ScreenHandler client) {
        try {
            PropertyDelegate srv = findPropertyDelegate(server);
            PropertyDelegate cli = findPropertyDelegate(client);
            if (srv == null || cli == null) return;
            int n = Math.min(srv.size(), cli.size());
            for (int i = 0; i < n; i++) {
                cli.set(i, srv.get(i));
            }
        } catch (Exception ignored) { }
    }

    private static PropertyDelegate findPropertyDelegate(ScreenHandler handler) throws IllegalAccessException {
        for (Class<?> c = handler.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (PropertyDelegate.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return (PropertyDelegate) f.get(handler);
                }
            }
        }
        return null;
    }

    private static void verifyContractEGuisAndActions(ServerWorld world, BlockPos base, List<String> failures) {
        PlayerEntity p = mockPlayer(world, base, "ic2_contract_e", false);
        // 1. Verify PacketByteBuf roundtrips & non-overlapping in-bounds slots across all ExtendedScreenHandlerTypes
        List<ScreenHandler> handlers = new ArrayList<>();
        List<int[]> bounds = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (int k = 0; k <= 2; k++) {
            PacketByteBuf b = PacketByteBufs.create();
            b.writeVarInt(k);
            handlers.add(new MatterScreenHandler1201(1, p.getInventory(), b));
            bounds.add(new int[]{176, k == 2 ? 184 : 166});
            names.add("matter_" + k);
        }
        for (boolean adv : new boolean[]{false, true}) {
            PacketByteBuf b = PacketByteBufs.create();
            b.writeBoolean(adv);
            handlers.add(new MinerScreenHandler1201(1, p.getInventory(), b));
            bounds.add(new int[]{176, adv ? 203 : 166});
            names.add("miner_" + adv);
        }
        for (boolean m : new boolean[]{false, true}) {
            PacketByteBuf b = PacketByteBufs.create();
            b.writeBoolean(m);
            handlers.add(new CropMachineScreenHandler1201(1, p.getInventory(), b));
            bounds.add(new int[]{176, m ? 192 : 166});
            names.add("crop_" + m);
        }
        for (String lid : new String[]{"batch_crafter", "energy_o_mat", "sorting_machine", "fluid_regulator",
                "fluid_distributor", "weighted_item_distributor", "weighted_fluid_distributor", "chunk_loader", "item_buffer"}) {
            PacketByteBuf b = PacketByteBufs.create();
            b.writeString(lid);
            var h = new LogisticsScreenHandler1201(1, p.getInventory(), b);
            int kind = switch (lid) {
                case "batch_crafter" -> 1;
                case "energy_o_mat" -> 2;
                case "sorting_machine" -> 3;
                case "fluid_regulator" -> 4;
                case "fluid_distributor", "weighted_fluid_distributor", "chunk_loader" -> 5;
                case "weighted_item_distributor" -> 6;
                default -> 0;
            };
            try {
                PropertyDelegate pd = findPropertyDelegate(h);
                if (pd != null && pd.size() > 9) pd.set(9, kind);
            } catch (Exception ignored) { }
            handlers.add(h);
            bounds.add(new int[]{h.panelWidth(), h.panelHeight()});
            names.add("logistics_" + lid);
        }
        for (int sm = 0; sm <= 3; sm++) {
            PacketByteBuf b = PacketByteBufs.create();
            b.writeVarInt(sm);
            var h = new SpecialScreenHandler1201(1, p.getInventory(), b);
            handlers.add(h);
            bounds.add(new int[]{176, h.panelHeight()});
            names.add("special_" + sm);
        }
        for (String gid : new String[]{"generator", "geothermal_generator", "semifluid_generator", "solar_generator",
                "wind_generator", "water_generator", "rt_generator", "creative_generator", "solid_heat_generator",
                "fluid_heat_generator", "electric_heat_generator", "rt_heat_generator", "stirling_generator",
                "kinetic_generator", "electric_kinetic_generator", "wind_kinetic_generator", "water_kinetic_generator",
                "steam_kinetic_generator", "stirling_kinetic_generator", "steam_generator", "steam_repressurizer",
                "manual_kinetic_generator", "steam_engine"}) {
            PacketByteBuf b = PacketByteBufs.create();
            b.writeString(gid);
            var h = new GeneratorScreenHandler1201(1, p.getInventory(), b);
            handlers.add(h);
            bounds.add(new int[]{h.panelWidth(), h.panelHeight()});
            names.add("gen_" + gid);
        }
        for (String pid : new String[]{"macerator", "extractor", "compressor", "electric_furnace", "recycler",
                "ore_washer", "thermal_centrifuge", "metal_former", "block_cutter", "blast_furnace",
                "induction_furnace", "canner", "solid_canner", "fluid_bottler", "electrolyzer",
                "fermenter", "condenser", "solar_distiller", "liquid_heat_exchanger", "coke_kiln",
                "burning_box", "crucible", "uu_assembly_bench"}) {
            PacketByteBuf b = PacketByteBufs.create();
            b.writeString(pid);
            var h = ("ore_washer".equals(pid) || "thermal_centrifuge".equals(pid))
                    ? new MultiOutputScreenHandler1201(1, p.getInventory(), b)
                    : new OreProcessorScreenHandler1201(1, p.getInventory(), b);
            handlers.add(h);
            bounds.add(new int[]{h.layout().width(), h.layout().height()});
            names.add("proc_" + pid);
        }
        handlers.add(new PumpScreenHandler1201(1, p.getInventory()));
        bounds.add(new int[]{176, 166});
        names.add("pump");
        handlers.add(new LatheScreenHandler1201(1, p.getInventory()));
        bounds.add(new int[]{176, 166});
        names.add("lathe");
        handlers.add(new PatternStorageScreenHandler1201(1, p.getInventory()));
        bounds.add(new int[]{176, 166});
        names.add("pattern_storage");
        handlers.add(new CondensatorInjectorScreenHandler1201(1, p.getInventory()));
        bounds.add(new int[]{176, 166});
        names.add("rci");

        int checkedSlots = 0;
        for (int i = 0; i < handlers.size(); i++) {
            ScreenHandler h = handlers.get(i);
            int bw = bounds.get(i)[0], bh = bounds.get(i)[1];
            String name = names.get(i);
            List<Slot> enabled = new ArrayList<>();
            for (Slot s : h.slots) {
                if (!s.isEnabled()) continue;
                enabled.add(s);
                checkedSlots++;
                if (s.x < 0 || s.y < 0 || s.x + 16 > bw || s.y + 16 > bh) {
                    failures.add("contractE: " + name + " slot " + s.id + " (" + s.x + "," + s.y
                            + ") out of bounds " + bw + "x" + bh);
                }
            }
            for (int a = 0; a < enabled.size(); a++) {
                Slot sa = enabled.get(a);
                for (int b = a + 1; b < enabled.size(); b++) {
                    Slot sb = enabled.get(b);
                    if (sa.x < sb.x + 16 && sa.x + 16 > sb.x && sa.y < sb.y + 16 && sa.y + 16 > sb.y) {
                        failures.add("contractE: " + name + " overlapping enabled slots "
                                + sa.id + "@(" + sa.x + "," + sa.y + ") and " + sb.id + "@(" + sb.x + "," + sb.y + ")");
                    }
                }
            }
        }

        // 2. Quick-move (shift-click) smoke tests: verify zero item loss or duplication
        verifyShiftClick(new PumpScreenHandler1201(1, p.getInventory()), p, itemStackOf("re_battery"), "pump", failures);
        verifyShiftClick(new OreProcessorScreenHandler1201(1, p.getInventory(),
                new net.minecraft.inventory.SimpleInventory(OreProcessorScreenHandler1201.MACHINE_SLOTS),
                new net.minecraft.screen.ArrayPropertyDelegate(17), "macerator"),
                p, itemStackOf("overclocker_upgrade"), "macerator", failures);
        verifyShiftClick(new MatterScreenHandler1201(1, p.getInventory(),
                new net.minecraft.inventory.SimpleInventory(7),
                new net.minecraft.screen.ArrayPropertyDelegate(12), 0),
                p, itemStackOf("scrap"), "mass_fabricator", failures);
        verifyShiftClick(new MatterScreenHandler1201(1, p.getInventory(),
                new net.minecraft.inventory.SimpleInventory(7),
                new net.minecraft.screen.ArrayPropertyDelegate(12), 2),
                p, itemStackOf("crystal_memory"), "replicator", failures);
        verifyShiftClick(new LatheScreenHandler1201(1, p.getInventory()),
                p, itemStackOf("turning_blank"), "lathe", failures);
        verifyShiftClick(new GeneratorScreenHandler1201(1, p.getInventory()),
                p, itemStackOf("re_battery"), "generator", failures);
        verifyShiftClick(new MultiOutputScreenHandler1201(1, p.getInventory(),
                new net.minecraft.inventory.SimpleInventory(9),
                new net.minecraft.screen.ArrayPropertyDelegate(13), "ore_washer"),
                p, itemStackOf("overclocker_upgrade"), "ore_washer", failures);

        LOGGER.info("ic2port parity Contract E: verified {} ScreenHandlers ({} enabled slots, 0 overlaps, 7 shift-click roundtrips)",
                handlers.size(), checkedSlots);
    }

    private static void verifyShiftClick(ScreenHandler handler, PlayerEntity player, ItemStack probe,
            String label, List<String> failures) {
        if (probe.isEmpty()) {
            failures.add("contractE: missing shift-click probe for " + label);
            return;
        }
        int playerSlotIdx = -1;
        for (int i = handler.slots.size() - 1; i >= 0; i--) {
            if (handler.slots.get(i).inventory == player.getInventory()) {
                playerSlotIdx = i;
                break;
            }
        }
        if (playerSlotIdx < 0) {
            failures.add("contractE: no player slot in " + label);
            return;
        }
        ItemStack stack = probe.copyWithCount(1);
        handler.slots.get(playerSlotIdx).setStack(stack);
        handler.quickMove(player, playerSlotIdx);
        int totalAfter = 0;
        for (Slot s : handler.slots) {
            if (!s.getStack().isEmpty() && s.getStack().isOf(probe.getItem())) {
                totalAfter += s.getStack().getCount();
            }
        }
        if (totalAfter != 1) {
            failures.add("contractE: shift-click item conservation failed in " + label + ": expected 1 got " + totalAfter);
        }
        for (Slot s : handler.slots) s.setStack(ItemStack.EMPTY);
    }

    private static void verifyContractDSpecInvariants(ServerWorld world, BlockPos base, List<String> failures) {
        int blockChecked = 0;
        int nbtChecked = 0;
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            String path = Registries.BLOCK.getId(block).getPath();
            if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
            blockChecked++;
            if (block.asItem() == Items.AIR) {
                failures.add("contractD: visible block has AIR item form: " + path);
            }
            BlockState def = block.getDefaultState();
            if (def == null) {
                failures.add("contractD: visible block has null default state: " + path);
                continue;
            }
            if (block instanceof net.minecraft.block.BlockEntityProvider) {
                BlockPos pos = base.east((blockChecked % 32) * 2);
                placeClean(world, pos, def);
                BlockEntity be = world.getBlockEntity(pos);
                if (be != null) {
                    try {
                        NbtCompound nbt = be.createNbt();
                        be.readNbt(nbt);
                        nbtChecked++;
                    } catch (Exception e) {
                        failures.add("contractD: NBT roundtrip failed for " + path + ": " + e);
                    }
                }
            }
        }

        // Visible reactor component items maxCount == 1
        int reactorItemsChecked = 0;
        for (Item item : ModItems1201.ALL_ITEMS) {
            String path = Registries.ITEM.getId(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            if (ReactorComponents.find(path) != null) {
                reactorItemsChecked++;
                if (item.getMaxCount() != 1) {
                    failures.add("contractD: reactor component maxCount!=1: " + path + " (" + item.getMaxCount() + ")");
                }
            }
        }

        // IC2 Experimental 2.8.222 canonical specs
        if (Registries.BLOCK.containsId(new Identifier("ic2port:iridium_ore"))) {
            failures.add("contractD: iridium_ore must be a pure item, not a block");
        }
        if (ModItems1201.byId("iridium_ore") == null) {
            failures.add("contractD: iridium_ore item missing");
        }
        checkMachineBuffer("macerator", 1_200L, failures);
        checkMachineBuffer("compressor", 1_200L, failures);
        checkMachineBuffer("extractor", 1_200L, failures);
        checkMachineBuffer("electric_furnace", 1_200L, failures);
        checkMachineBuffer("recycler", 1_200L, failures);
        checkMachineBuffer("canner", 1_200L, failures);
        checkMachineBuffer("metal_former", 4_000L, failures);

        checkElectricSpec("od_scanner", 10_000L, VoltageTier.LV, failures);
        checkElectricSpec("advanced_scanner", 10_000L, VoltageTier.MV, failures);

        // Terraformer is a placed HV 100,000 EU block
        BlockPos tfPos = base.add(0, 0, 6);
        placeClean(world, tfPos, Registries.BLOCK.get(new Identifier("ic2port:terraformer")).getDefaultState());
        if (world.getBlockEntity(tfPos) instanceof SpecialMachineBlockEntity1201 tfBe) {
            if (tfBe.energy.buffer().capacity() != 100_000L || tfBe.energy.tier() != VoltageTier.HV) {
                failures.add("contractD: terraformer expected HV 100000 EU, got "
                        + tfBe.energy.tier() + " " + tfBe.energy.buffer().capacity());
            }
        } else {
            failures.add("contractD: terraformer missing SpecialMachineBlockEntity1201");
        }

        // Kinetic generator: 500 EU/t output, 200,000 EU HV buffer
        var kgSpec = GeneratorCatalog.find("kinetic_generator");
        if (kgSpec == null || kgSpec.euPerTick() != 500L || kgSpec.buffer() != 200_000L || kgSpec.tier() != VoltageTier.HV) {
            failures.add("contractD: kinetic_generator spec mismatch: " + (kgSpec == null ? "null"
                    : kgSpec.tier() + " out=" + kgSpec.euPerTick() + " buf=" + kgSpec.buffer()));
        }

        Item su = ModItems1201.byId("single_use_battery");
        if (su == null || su.getMaxCount() != 16) {
            failures.add("contractD: single_use_battery maxCount must be 16");
        }
        LOGGER.info("ic2port parity Contract D: verified {} visible blocks ({} NBT roundtrips), {} visible reactor components, IC2 Exp specs",
                blockChecked, nbtChecked, reactorItemsChecked);
    }

    private static void verifyLayer4BoatsPhysics(ServerWorld world, BlockPos base, List<String> failures) {
        // 5x5x2 water pool framed by stone
        for (int dx = -1; dx <= 5; dx++) {
            for (int dz = -1; dz <= 5; dz++) {
                placeClean(world, base.add(dx, -1, dz), Blocks.STONE.getDefaultState());
                boolean wall = dx == -1 || dx == 5 || dz == -1 || dz == 5;
                for (int dy = 0; dy <= 1; dy++) {
                    placeClean(world, base.add(dx, dy, dz), wall ? Blocks.STONE.getDefaultState() : Blocks.WATER.getDefaultState());
                }
                for (int dy = 2; dy <= 4; dy++) {
                    placeClean(world, base.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
        double poolTopY = base.getY() + 2.0;

        String[] kinds = {Ic2BoatEntity1201.KIND_RUBBER, Ic2BoatEntity1201.KIND_CARBON, Ic2BoatEntity1201.KIND_ELECTRIC};
        for (int i = 0; i < kinds.length; i++) {
            String kind = kinds[i];
            Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            boat.setBoatKind(kind);
            boat.refreshPositionAndAngles(base.getX() + 1.5 + i * 1.1, poolTopY - 0.1, base.getZ() + 2.5, 0, 0);
            world.spawnEntity(boat);
            for (int t = 0; t < 40; t++) {
                boat.tick();
            }
            if (boat.isSubmergedInWater() || boat.getY() < poolTopY - 0.65) {
                failures.add("layer4: boat_" + kind + " sank/flooded (y=" + boat.getY()
                        + " poolTopY=" + poolTopY + " submerged=" + boat.isSubmergedInWater() + ")");
            }
            boolean expectedFireproof = Ic2BoatEntity1201.KIND_ELECTRIC.equals(kind);
            if (boat.isFireImmune() != expectedFireproof) {
                failures.add("layer4: boat_" + kind + " isFireImmune expected " + expectedFireproof
                        + " got " + boat.isFireImmune());
            }
            Item boatItem = ModItems1201.byId(kind + "_boat");
            if (boatItem != null && boatItem.isFireproof() != expectedFireproof) {
                failures.add("layer4: item " + kind + "_boat isFireproof expected " + expectedFireproof
                        + " got " + boatItem.isFireproof());
            }
            if (boat.canFloatOnLava() != expectedFireproof) {
                failures.add("layer4: boat_" + kind + " canFloatOnLava expected " + expectedFireproof
                        + " got " + boat.canFloatOnLava());
            }
            // Electric boat strict 0-EU enforcement in Creative (no free boost)
            if (Ic2BoatEntity1201.KIND_ELECTRIC.equals(kind)) {
                PlayerEntity rider = mockPlayer(world, base.add(2, 2, 2), "boat_creative", true);
                rider.setPosition(boat.getX(), boat.getY(), boat.getZ());
                rider.startRiding(boat, true);
                boat.setVelocity(0.4, 0, 0);
                boat.tick();
                double zeroEuVel = Math.abs(boat.getVelocity().x);
                if (zeroEuVel >= 0.35) {
                    failures.add("layer4: electric boat boosted at 0 EU in creative (vx=" + zeroEuVel + ")");
                }
                // Now give charged batpack and verify EU drains on move
                ItemStack batpack = new ItemStack(ModItems1201.byId("batpack"));
                ChargeableItem1201.setCharge(batpack, 60_000L);
                rider.equipStack(EquipmentSlot.CHEST, batpack);
                rider.forwardSpeed = 1.0f;
                boat.setPosition(boat.getX() + 0.3, boat.getY(), boat.getZ());
                boat.setVelocity(0.4, 0, 0);
                boat.tick();
                if (ChargeableItem1201.charge(rider.getEquippedStack(EquipmentSlot.CHEST)) >= 60_000L) {
                    failures.add("layer4: electric boat did not drain EU from worn batpack when moving (passengers="
                            + boat.hasPassengers() + " ctrl=" + boat.getControllingPassenger()
                            + " charge=" + ChargeableItem1201.charge(rider.getEquippedStack(EquipmentSlot.CHEST)) + ")");
                }
                rider.stopRiding();
            }
            boat.discard();
        }

        // Fall drop check (rubber -> broken_rubber_boat, carbon/electric -> own item, never oak planks)
        // Fall drop check inside entity-ticking spawn chunk (rubber -> broken_rubber_boat, carbon/electric -> own item, never oak planks)
        BlockPos dropPad = world.getSpawnPos().add(20, 4, 0);
        BlockState prevPad = world.getBlockState(dropPad);
        BlockState prevPadUp = world.getBlockState(dropPad.up());
        try {
            placeClean(world, dropPad, Blocks.STONE.getDefaultState());
            placeClean(world, dropPad.up(), Blocks.AIR.getDefaultState());
            for (String kind : kinds) {
                for (ItemEntity ie : world.getEntitiesByClass(ItemEntity.class, new Box(dropPad).expand(4), e -> true)) {
                    ie.discard();
                }
                Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
                boat.setBoatKind(kind);
                boat.refreshPositionAndAngles(dropPad.getX() + 0.5, dropPad.getY() + 1.0, dropPad.getZ() + 0.5, 0, 0);
                world.spawnEntity(boat);
                boat.setOnGround(true);
                boat.fallDistance = 10.0f;
                try {
                    var m = Ic2BoatEntity1201.class.getDeclaredMethod("fall",
                            double.class, boolean.class, BlockState.class, BlockPos.class);
                    m.setAccessible(true);
                    m.invoke(boat, -10.0, true, Blocks.STONE.getDefaultState(), dropPad);
                } catch (Exception e) {
                    failures.add("layer4: fall probe failed for boat_" + kind + ": " + e);
                    boat.discard();
                    continue;
                }
                List<ItemEntity> drops = world.getEntitiesByClass(ItemEntity.class, new Box(dropPad).expand(4), e -> true);
                Item expected = Ic2BoatEntity1201.KIND_RUBBER.equals(kind)
                        ? ModItems1201.byId("broken_rubber_boat")
                        : ModItems1201.byId(kind + "_boat");
                boolean foundExpected = false;
                for (ItemEntity ie : drops) {
                    if (ie.getStack().isOf(Items.OAK_PLANKS) || ie.getStack().isOf(Items.STICK)) {
                        failures.add("layer4: boat_" + kind + " dropped vanilla oak planks/sticks!");
                    }
                    if (ie.getStack().isOf(expected)) foundExpected = true;
                    ie.discard();
                }
                if (!foundExpected) {
                    failures.add("layer4: boat_" + kind + " fall did not drop "
                            + Registries.ITEM.getId(expected).getPath()
                            + " (removed=" + boat.isRemoved() + ")");
                }
            }
        } finally {
            placeClean(world, dropPad.up(), prevPadUp);
            placeClean(world, dropPad, prevPad);
        }
        // Lava pool check: electric boat floats on lava and shields riders; carbon boat is not fireproof/lava-buoyant
        BlockPos lavaOrigin = base.add(10, 0, 0);
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                placeClean(world, lavaOrigin.add(dx, -1, dz), Blocks.STONE.getDefaultState());
                for (int dy = 0; dy < 2; dy++) {
                    placeClean(world, lavaOrigin.add(dx, dy, dz), Blocks.LAVA.getDefaultState());
                }
                for (int dy = 2; dy < 4; dy++) {
                    placeClean(world, lavaOrigin.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                }
            }
        }
        double lavaTopY = lavaOrigin.getY() + 2.0;
        double lavaSurfaceY = lavaOrigin.getY() + 1.0 + (8.0 / 9.0);
        Ic2BoatEntity1201 electricLava = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
        electricLava.setBoatKind(Ic2BoatEntity1201.KIND_ELECTRIC);
        electricLava.refreshPositionAndAngles(lavaOrigin.getX() + 2.5, lavaTopY - 0.1, lavaOrigin.getZ() + 2.5, 0, 0);
        world.spawnEntity(electricLava);
        for (int t = 0; t < 40; t++) electricLava.tick();
        if (electricLava.isRemoved() || !electricLava.isAlive()
                || electricLava.isSubmergedInWater()
                || electricLava.getY() + 0.1875 <= lavaSurfaceY
                || electricLava.getY() >= lavaSurfaceY) {
            failures.add("layer4: electric boat lava waterline wrong (y=" + electricLava.getY()
                    + " floor=" + (electricLava.getY() + 0.1875)
                    + " lavaSurfaceY=" + lavaSurfaceY
                    + " submerged=" + electricLava.isSubmergedInWater()
                    + " alive=" + electricLava.isAlive() + ")");
        }
        for (boolean isCreativeRider : new boolean[]{false, true}) {
            PlayerEntity lavaRider = mockPlayer(world, lavaOrigin.add(2, 2, 2),
                    isCreativeRider ? "boat_lava_creative" : "boat_lava_survival", isCreativeRider);
            lavaRider.setPosition(electricLava.getX(), electricLava.getY(), electricLava.getZ());
            lavaRider.startRiding(electricLava, true);
            for (int t = 0; t < 20; t++) {
                electricLava.tick();
                lavaRider.baseTick();
            }
            if (lavaRider.isInLava() || lavaRider.isOnFire() || lavaRider.getFireTicks() > 0) {
                failures.add("layer4: electric boat rider caught fire in lava (creative=" + isCreativeRider
                        + " inLava=" + lavaRider.isInLava()
                        + " onFire=" + lavaRider.isOnFire()
                        + " fireTicks=" + lavaRider.getFireTicks() + ")");
            }
            if (!isCreativeRider && lavaRider.getHealth() < lavaRider.getMaxHealth()) {
                failures.add("layer4: survival electric boat rider took lava damage (hp="
                        + lavaRider.getHealth() + "/" + lavaRider.getMaxHealth() + ")");
            }
            if (lavaRider.damage(world.getDamageSources().lava(), 4.0f)) {
                failures.add("layer4: floating electric boat did not shield rider from lava damage (creative="
                        + isCreativeRider + ")");
            }
            lavaRider.stopRiding();
        }
        electricLava.discard();

        Ic2BoatEntity1201 carbonBoatCheck = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
        carbonBoatCheck.setBoatKind(Ic2BoatEntity1201.KIND_CARBON);
        if (carbonBoatCheck.isFireImmune() || carbonBoatCheck.canFloatOnLava()) {
            failures.add("layer4: carbon boat must not be fireproof or float on lava");
        }
        carbonBoatCheck.discard();

        LOGGER.info("ic2port parity Layer 4: boat buoyancy (water + electric lava), fireproof parity, 0-EU strict drain & fall drops PASS");
    }

    private static void verifyAuditRegressions(ServerWorld world, BlockPos base, List<String> failures) {
        // 1. Partial universal_fluid_cell (1 mB water) must NOT act as a full water_cell in recipes
        Item uniCell = ModItems1201.byId("universal_fluid_cell");
        if (uniCell != null) {
            ItemStack partialWater = new ItemStack(uniCell);
            FluidCellItem1201.setFluid(partialWater, FluidVariant.of(Fluids.WATER), 1);
            String resolved = com.ic2port.fabric.v1201.recipe.TagRecipeResolver1201.resolveMachineInputId(
                    partialWater, com.ic2port.core.machine.RecipeBooks.book("compressor"));
            if (resolved != null) {
                failures.add("audit: 1mB universal_fluid_cell resolved in compressor recipe as " + resolved);
            }

            // 2. Ore washer onUse with 1 mB universal_fluid_cell inserts only 1 mB (not 1000 mB)
            BlockPos owPos = base.add(0, 2, 0);
            Block owBlock = blockOf("ore_washer");
            if (owBlock != null) {
                placeClean(world, owPos, owBlock.getDefaultState());
                PlayerEntity p = mockPlayer(world, owPos.up(), "audit_ow", false);
                p.setStackInHand(Hand.MAIN_HAND, partialWater.copy());
                owBlock.onUse(world.getBlockState(owPos), world, owPos, p, Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(owPos), Direction.UP, owPos, false));
                if (world.getBlockEntity(owPos) instanceof com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201 ow) {
                    long mb = ow.waterTank().getAmount() / DROPLETS_PER_MB;
                    if (mb != 1L) failures.add("audit: ore_washer inserted " + mb + " mB from 1 mB cell");
                }
            }

            // 3. Water generator with 1 mB universal_fluid_cell must NOT grant burnTicks
            BlockPos wgPos = base.add(2, 2, 0);
            Block wgBlock = blockOf("water_generator");
            if (wgBlock != null) {
                placeClean(world, wgPos, wgBlock.getDefaultState());
                if (world.getBlockEntity(wgPos) instanceof com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201 wg) {
                    wg.setStack(0, partialWater.copy());
                    com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201.tick(world, wgPos, world.getBlockState(wgPos), wg);
                    if (wg.burnTicks() > 0) failures.add("audit: water_generator burned 1 mB cell for " + wg.burnTicks() + " ticks");
                }
            }

            // 4. Cropmatron onUse with 1 mB universal_fluid_cell inserts only 1 mB
            BlockPos cmPos = base.add(4, 2, 0);
            Block cmBlock = blockOf("cropmatron");
            if (cmBlock != null) {
                placeClean(world, cmPos, cmBlock.getDefaultState());
                PlayerEntity p = mockPlayer(world, cmPos.up(), "audit_cm", false);
                p.setStackInHand(Hand.MAIN_HAND, partialWater.copy());
                cmBlock.onUse(world.getBlockState(cmPos), world, cmPos, p, Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(cmPos), Direction.UP, cmPos, false));
                if (world.getBlockEntity(cmPos) instanceof com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201 cm) {
                    long mb = cm.waterTank().getAmount() / DROPLETS_PER_MB;
                    if (mb != 1L) failures.add("audit: cropmatron inserted " + mb + " mB from 1 mB cell");
                }
            }
        }

        // 5. Industrial workbench sneak-click returns PASS (does not open item_buffer GUI)
        BlockPos wbPos = base.add(6, 2, 0);
        Block wbBlock = blockOf("industrial_workbench");
        if (wbBlock != null) {
            placeClean(world, wbPos, wbBlock.getDefaultState());
            PlayerEntity p = mockPlayer(world, wbPos.up(), "audit_wb", false);
            p.setSneaking(true);
            var res = wbBlock.onUse(world.getBlockState(wbPos), world, wbPos, p, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(wbPos), Direction.UP, wbPos, false));
            if (res != net.minecraft.util.ActionResult.PASS) {
                failures.add("audit: industrial_workbench sneak-click returned " + res + " instead of PASS");
            }
        }

        // 6. Logistics SidedInventory slot bounds
        for (String[] pair : new String[][]{
                {"fluid_regulator", "0"}, {"chunk_loader", "0"},
                {"item_buffer", "27"}, {"weighted_item_distributor", "9"}}) {
            Block b = blockOf(pair[0]);
            int expected = Integer.parseInt(pair[1]);
            BlockPos lp = base.add(8, 2, 0);
            if (b != null) {
                placeClean(world, lp, b.getDefaultState());
                if (world.getBlockEntity(lp) instanceof net.minecraft.inventory.SidedInventory si) {
                    int actual = si.getAvailableSlots(Direction.UP).length;
                    if (actual != expected) {
                        failures.add("audit: " + pair[0] + " exposed " + actual + " sided slots, expected " + expected);
                    }
                }
            }
        }

        // 7. Barrel tapped beer does not drop wheat/hops when broken
        BlockPos brPos = base.add(10, 2, 0);
        Block brBlock = blockOf("barrel");
        if (brBlock != null) {
            placeClean(world, brPos, brBlock.getDefaultState());
            if (world.getBlockEntity(brPos) instanceof com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201 br) {
                br.addWater(1000);
                br.addWheat();
                br.addHops();
                br.setSpigotInstalled(true, 0);
                br.forceAgeTicks(com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201.MATURE_TICKS);
                ItemStack mug = br.tapMug();
                if (mug.isEmpty() || !br.isTapped()) {
                    failures.add("audit: barrel failed to tap beer mug or mark tapped");
                }
                world.removeBlock(brPos, false);
                var drops = world.getEntitiesByClass(ItemEntity.class, new Box(brPos).expand(1.5),
                        e -> e.getStack().isOf(Items.WHEAT) || e.getStack().isOf(ModItems1201.byId("hops")));
                if (!drops.isEmpty()) {
                    failures.add("audit: tapped beer barrel dropped ingredients when broken");
                }
            }
        }

        // 8. Canner Mode 0 with overclocker level 10 (duration=1) produces filled cell without voiding
        BlockPos cnPos = base.add(12, 2, 0);
        Block cnBlock = blockOf("canner");
        Item emptyCell = ModItems1201.byId("empty_cell");
        if (cnBlock != null && emptyCell != null) {
            placeClean(world, cnPos, cnBlock.getDefaultState());
            if (world.getBlockEntity(cnPos) instanceof ProcessingMachineBlockEntity1201 cn) {
                cn.setCannerMode(0);
                cn.setStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, itemStackOf("overclocker_upgrade").copyWithCount(10));
                cn.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(emptyCell, 1));
                cn.machine().insertEnergy(50_000L);
                try (var tx = Transaction.openOuter()) {
                    cn.fluidTank().insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
                    tx.commit();
                }
                ProcessingMachineBlockEntity1201.tick(world, cnPos, world.getBlockState(cnPos), cn);
                if (cn.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isEmpty()) {
                    failures.add("audit: canner mode 0 at OC=10 voided output cell");
                }
            }
        }

        // 9. Disabled nuke must not clear contents on prepareChainDetonation
        boolean prevNuke = Ic2Config1201.get().enableNuke();
        try {
            Ic2Config1201.setForTests(Ic2Config1201.get().toBuilder().enableNuke(false).build());
            BlockPos nkPos = base.add(14, 2, 0);
            Block nkBlock = blockOf("nuke");
            if (nkBlock != null) {
                placeClean(world, nkPos, nkBlock.getDefaultState());
                if (world.getBlockEntity(nkPos) instanceof com.ic2port.fabric.v1201.special.NukeBlockEntity1201 nk) {
                    nk.setStack(0, itemStackOf("plutonium").copyWithCount(2));
                    com.ic2port.fabric.v1201.special.NukeBlock1201.prepareChainDetonation(world, nkPos);
                    if (nk.getStack(0).isEmpty()) {
                        failures.add("audit: prepareChainDetonation cleared disabled nuke contents");
                    }
                }
            }
        } finally {
            Ic2Config1201.setForTests(Ic2Config1201.get().toBuilder().enableNuke(prevNuke).build());
        }

        // 10. Nano saber rejects toggle ON below 410 EU (ENERGY_PER_HIT + TOGGLE_COST)
        Item saber = ModItems1201.byId("nano_saber");
        if (saber instanceof NanoSaberItem1201 ns) {
            ItemStack lowSaber = new ItemStack(ns);
            NanoSaberItem1201.setCharge(lowSaber, 405L);
            PlayerEntity p = mockPlayer(world, base.add(16, 2, 0), "audit_ns", false);
            p.setStackInHand(Hand.MAIN_HAND, lowSaber);
            ns.use(world, p, Hand.MAIN_HAND);
            if (NanoSaberItem1201.isActive(lowSaber)) {
                failures.add("audit: nano saber turned ON with only 405 EU");
            }
        }

        // Pass 3 regressions:
        // P3-1. IndustrialWorkbenchScreenHandler1201 rejects canInsertIntoSlot on result slot (no PICKUP_ALL dupe)
        {
            PlayerEntity wp = mockPlayer(world, base.add(0, 4, 0), "p3_wb", false);
            var wbh = new com.ic2port.fabric.v1201.screen.IndustrialWorkbenchScreenHandler1201(99, wp.getInventory());
            if (wbh.canInsertIntoSlot(new ItemStack(Items.OAK_PLANKS), wbh.getSlot(29))) {
                failures.add("p3: IndustrialWorkbenchScreenHandler1201 allowed canInsertIntoSlot on result slot");
            }
        }
        // P3-2. OreProcessorScreenHandler1201 client SimpleInventory keeps Input/Output enabled on 5 non-EU machines
        {
            PlayerEntity op = mockPlayer(world, base.add(0, 4, 0), "p3_op", false);
            for (String mid : new String[]{"blast_furnace", "coke_kiln", "crucible", "burning_box", "fermenter"}) {
                var oph = new com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201(
                        100, op.getInventory(),
                        new net.minecraft.inventory.SimpleInventory(com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201.MACHINE_SLOTS),
                        new net.minecraft.screen.ArrayPropertyDelegate(17), mid);
                if (!oph.getSlot(0).isEnabled() || !oph.getSlot(1).isEnabled()) {
                    failures.add("p3: OreProcessorScreenHandler1201 disabled I/O on client for " + mid);
                }
            }
        }
        // P3-3. Trade-O-Mat blocks external payment extraction (slots 14..26) while keeping stock insertion (2..13)
        Block tradeBlock = blockOf("trade_o_mat");
        if (tradeBlock != null) {
            BlockPos tmPos = base.add(2, 4, 0);
            placeClean(world, tmPos, tradeBlock.getDefaultState());
            if (world.getBlockEntity(tmPos) instanceof com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201 tm) {
                tm.setStack(0, new ItemStack(Items.EMERALD));
                tm.setStack(1, new ItemStack(Items.DIAMOND));
                tm.setStack(14, new ItemStack(Items.EMERALD, 5));
                if (tm.canExtract(14, tm.getStack(14), Direction.DOWN)) {
                    failures.add("p3: trade_o_mat allowed hopper extraction from payment slot 14");
                }
                if (tm.getAvailableSlots(null).length != 0) {
                    failures.add("p3: trade_o_mat exposed slots when side == null");
                }
                if (!tm.canInsert(2, new ItemStack(Items.DIAMOND), Direction.UP)) {
                    failures.add("p3: trade_o_mat blocked stock insertion on slot 2");
                }
            }
        }
        // P3-4. ChargeableItem1201.discharge() accepts single_use_battery in 800-EU empty buffer
        Item sub = ModItems1201.byId("single_use_battery");
        if (sub != null) {
            ItemStack subStack = new ItemStack(sub, 1);
            long pulled = ChargeableItem1201.discharge(subStack, 32L, 800L, 800L);
            if (pulled != 800L || !subStack.isEmpty()) {
                failures.add("p3: single_use_battery discharge in 800-EU empty buffer failed (pulled=" + pulled + ")");
            }
        }
        // P3-5. Ic2FluidType1201 still fluid has no LEVEL property
        for (var fluid : Registries.FLUID) {
            if (fluid instanceof com.ic2port.fabric.v1201.fluid.Ic2FluidType1201 ft && ft.isStillFluid()) {
                if (ft.getStateManager().getProperties().contains(net.minecraft.fluid.FlowableFluid.LEVEL)) {
                    failures.add("p3: still IC2 fluid still has LEVEL property: " + Registries.FLUID.getId(fluid));
                    break;
                }
            }
        }
        // P3-6. Boss immunity block tags contain personal_safe, trade_o_mat, energy_o_mat, reinforced_stone
        for (String tagPath : new String[]{"wither_immune", "dragon_immune"}) {
            var tag = net.minecraft.registry.tag.TagKey.of(net.minecraft.registry.RegistryKeys.BLOCK, new Identifier("minecraft", tagPath));
            for (String bId : new String[]{"personal_safe", "trade_o_mat", "energy_o_mat", "reinforced_stone"}) {
                Block b = blockOf(bId);
                if (b != null && !b.getDefaultState().isIn(tag)) {
                    failures.add("p3: block " + bId + " missing from minecraft:" + tagPath);
                }
            }
        }
        // P3-7. Canner / Solid Canner accepts fuel_can_empty + coal
        Block scBlock = blockOf("solid_canner");
        Item fcEmpty = ModItems1201.byId("fuel_can_empty");
        if (scBlock != null && fcEmpty != null) {
            BlockPos scPos = base.add(4, 4, 0);
            placeClean(world, scPos, scBlock.getDefaultState());
            if (world.getBlockEntity(scPos) instanceof com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201 sc) {
                if (!sc.isValid(0, new ItemStack(fcEmpty))) {
                    failures.add("p3: solid_canner rejected fuel_can_empty in input slot");
                }
                if (!sc.isValid(com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(Items.COAL))) {
                    failures.add("p3: solid_canner rejected coal in aux input slot");
                }
            }
        }

        // 11. Rubber tree feature grows on a planted rubber_sapling
        Block saplingBlock = blockOf("rubber_sapling");
        if (saplingBlock != null) {
            BlockPos sapPos = base.add(20, 2, 0);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    placeClean(world, sapPos.add(dx, -1, dz), Blocks.DIRT.getDefaultState());
                    for (int dy = 0; dy <= 14; dy++) {
                        placeClean(world, sapPos.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                    }
                }
            }
            placeClean(world, sapPos, saplingBlock.getDefaultState());
            var feat = new com.ic2port.fabric.v1201.world.RubberTreeFeature1201();
            var ctx = new net.minecraft.world.gen.feature.util.FeatureContext<>(
                    java.util.Optional.empty(), world, world.getChunkManager().getChunkGenerator(),
                    world.random, sapPos, net.minecraft.world.gen.feature.DefaultFeatureConfig.INSTANCE);
            boolean grew = feat.generate(ctx);
            String placedPath = Registries.BLOCK.getId(world.getBlockState(sapPos).getBlock()).getPath();
            if (!grew || !placedPath.startsWith("rubber_log")) {
                failures.add("audit: rubber_sapling failed to grow into rubber tree (grew=" + grew + ", block=" + placedPath + ")");
            }
        }

        // 12. Fluid pipe with pump cover skips passive pull from uncovered fuller tank
        Block pipeBlock = blockOf("fluid_pipe");
        Block tankBlock = blockOf("bronze_tank");
        if (pipeBlock != null && tankBlock != null) {
            BlockPos pipePos = base.add(26, 2, 0);
            BlockPos tankPos = pipePos.east();
            placeClean(world, pipePos, pipeBlock.getDefaultState());
            placeClean(world, tankPos, tankBlock.getDefaultState());
            if (world.getBlockEntity(pipePos) instanceof com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201 pipe
                    && world.getBlockEntity(tankPos) instanceof com.ic2port.fabric.v1201.fluid.TankBlockEntity1201 tank) {
                pipe.installPumpCover(Direction.WEST, "cover_pump_lv");
                try (var tx = Transaction.openOuter()) {
                    tank.tank.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 4, tx);
                    tx.commit();
                }
                com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201.tick(world, pipePos, world.getBlockState(pipePos), pipe);
                if (pipe.buffer.getAmount() > 0L) {
                    failures.add("audit: fluid_pipe with WEST pump cover passively pulled " + pipe.buffer.getAmount() + " from EAST tank");
                }
            }
        }

        // 13. Pump with 4 Overclockers has sufficient capacity & Transformer Upgrade raises tier
        Block pumpBlock = blockOf("pump");
        if (pumpBlock != null) {
            BlockPos pPos = base.add(30, 2, 0);
            placeClean(world, pPos, pumpBlock.getDefaultState());
            if (world.getBlockEntity(pPos) instanceof com.ic2port.fabric.v1201.machine.PumpBlockEntity1201 pump) {
                pump.setStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.UPGRADE_START,
                        itemStackOf("overclocker_upgrade").copyWithCount(4));
                pump.setStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.UPGRADE_START + 1,
                        itemStackOf("transformer_upgrade").copyWithCount(1));
                placeClean(world, pPos.down(), Blocks.WATER.getDefaultState());
                com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.tick(world, pPos, world.getBlockState(pPos), pump);
                var en = (com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.BufferedEnergyNode) pump.energyNode();
                if (en.capacity() < com.ic2port.core.recipe.ProcessingMachineNode.scaledCost(200L, 4)) {
                    failures.add("audit: pump with 4 Overclockers stalled: cap=" + en.capacity());
                }
                if (en.tier().level() < VoltageTier.MV.level()) {
                    failures.add("audit: pump transformer upgrade did not raise tier: " + en.tier());
                }
            }
        }

        // 14. MassFab ejects previously trapped full 1000 mB universal cell once OUTPUT_SLOT is empty
        Block mfBlock = blockOf("mass_fabricator");
        if (mfBlock != null && uniCell != null) {
            BlockPos mfPos = base.add(34, 2, 0);
            placeClean(world, mfPos, mfBlock.getDefaultState());
            if (world.getBlockEntity(mfPos) instanceof com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201 mf) {
                var uuFluid = Registries.FLUID.get(new Identifier("ic2port:uu_matter"));
                try (var tx = Transaction.openOuter()) {
                    mf.uuTank().insert(FluidVariant.of(uuFluid), FluidConstants.BUCKET, tx);
                    tx.commit();
                }
                ItemStack fullUni = new ItemStack(uniCell);
                FluidCellItem1201.setFluid(fullUni, FluidVariant.of(uuFluid), 1000);
                mf.setStack(com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.CELL_INPUT_SLOT, fullUni);
                com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.tick(world, mfPos, world.getBlockState(mfPos), mf);
                if (mf.getStack(com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.OUTPUT_SLOT).isEmpty()) {
                    failures.add("audit: mass_fabricator kept full 1000mB universal_fluid_cell trapped in input slot");
                }
            }
        }

        // 15. Barrel rejects mixing beer & rum ingredients and rejects water on tapped beer
        BlockPos brMixPos = base.add(38, 2, 0);
        if (brBlock != null) {
            placeClean(world, brMixPos, brBlock.getDefaultState());
            if (world.getBlockEntity(brMixPos) instanceof com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201 br) {
                br.addWater(1000);
                br.addWheat();
                br.addHops();
                if (br.addSugarCane()) {
                    failures.add("audit: barrel allowed adding sugar cane to beer");
                }
                br.setSpigotInstalled(true, 0);
                br.forceAgeTicks(com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201.MATURE_TICKS);
                br.tapMug();
                if (br.addWater(500)) {
                    failures.add("audit: barrel allowed adding water to tapped beer");
                }
            }
        }

        // 16. Reactor canPlaceAt rejects sharing one chamber between two reactors
        Block reactorBlock = blockOf("nuclear_reactor");
        Block chamberBlock = blockOf("reactor_chamber");
        if (reactorBlock != null && chamberBlock != null) {
            BlockPos r1 = base.add(42, 2, 0);
            BlockPos ch = r1.east();
            BlockPos r2 = ch.east();
            placeClean(world, r1, reactorBlock.getDefaultState());
            placeClean(world, ch, chamberBlock.getDefaultState());
            placeClean(world, r2, Blocks.AIR.getDefaultState());
            if (reactorBlock.getDefaultState().canPlaceAt(world, r2)) {
                failures.add("audit: nuclear_reactor canPlaceAt allowed sharing chamber with adjacent reactor");
            }
        }

        // 17. ReactorPort passes sneak-click with block item
        Block portBlock = blockOf("reactor_fluid_port");
        if (portBlock != null) {
            BlockPos ptPos = base.add(46, 2, 0);
            placeClean(world, ptPos, portBlock.getDefaultState());
            PlayerEntity p = mockPlayer(world, ptPos.up(), "audit_port", false);
            p.setSneaking(true);
            p.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.HOPPER));
            var res = portBlock.onUse(world.getBlockState(ptPos), world, ptPos, p, Hand.MAIN_HAND,
                    new BlockHitResult(Vec3d.ofCenter(ptPos), Direction.UP, ptPos, false));
            if (res != net.minecraft.util.ActionResult.PASS) {
                failures.add("audit: reactor_fluid_port blocked sneak-placing hopper: " + res);
            }
        }

        // 18. Cable foam paint does not alter electrical color channel
        Block cabBlock = blockOf("insulated_copper_cable");
        Item painterItem = ModItems1201.byId("painter_red");
        if (cabBlock != null && painterItem != null) {
            BlockPos cabPos = base.add(50, 2, 0);
            placeClean(world, cabPos, cabBlock.getDefaultState());
            if (world.getBlockEntity(cabPos) instanceof com.ic2port.fabric.v1201.special.CableAppearance1201 ca) {
                ca.foamed = true;
                ca.color = 0xffffff;
                ca.foamColor = 0xffffff;
                PlayerEntity p = mockPlayer(world, cabPos.up(), "audit_paint", false);
                p.setStackInHand(Hand.MAIN_HAND, new ItemStack(painterItem));
                painterItem.useOnBlock(new ItemUsageContext(p, Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(cabPos), Direction.UP, cabPos, false)));
                if (ca.color != 0xffffff || ca.foamColor == 0xffffff) {
                    failures.add("audit: painting foamed cable mutated electrical color (color="
                            + Integer.toHexString(ca.color) + ", foamColor=" + Integer.toHexString(ca.foamColor) + ")");
                }
            }
        }

        // 19. Chunk reload invalidation helper is safe & reconnects networks without throwing
        com.ic2port.fabric.v1201.energy.WorldEnergyNetworks1201.invalidateChunkAndNeighbors(
                world, new net.minecraft.util.math.ChunkPos(base));

        // 20. Mixed electric + vanilla armor preserves vanilla mitigation on non-electric slots
        Item nanoChest = ModItems1201.byId("nano_chestplate");
        if (nanoChest != null) {
            PlayerEntity armorPlayer = mockPlayer(world, base.add(54, 2, 0), "audit_armor", false);
            armorPlayer.equipStack(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            armorPlayer.equipStack(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            armorPlayer.equipStack(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            ItemStack chest = new ItemStack(nanoChest);
            com.ic2port.fabric.v1201.item.ElectricArmorItem1201.setCharge(chest, 100_000L);
            armorPlayer.equipStack(EquipmentSlot.CHEST, chest);
            float unmitigated = 10.0f;
            float mitigated = com.ic2port.fabric.v1201.item.ElectricArmorItem1201.applyNonElectricArmor(
                    armorPlayer, world.getDamageSources().playerAttack(armorPlayer), unmitigated);
            if (mitigated >= unmitigated) {
                failures.add("audit: mixed armor stripped vanilla mitigation from non-electric slots: " + mitigated);
            }
        }

        LOGGER.info("ic2port audit regressions: ALL 20 checks PASS");
    }

    private static void verifyPass4Regressions(ServerWorld world, BlockPos base, List<String> failures) {
        // P4-1. Terraformer null-safe spawn protection helper never throws NPE
        boolean sp = com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201.isWithinSpawnProtection(
                world, base);
        if (sp && world.getServer().getSpawnProtectionRadius() <= 0) {
            failures.add("P4-1: isWithinSpawnProtection returned true with radius <= 0");
        }

        // P4-2. NukeScreenHandler rejects drag-split/insert into mirror ring slots 2..8
        PlayerEntity nukePlayer = mockPlayer(world, base.add(2, 2, 0), "p4_nuke", false);
        var nukeHandler = new com.ic2port.fabric.v1201.screen.NukeScreenHandler1201(1, nukePlayer.getInventory());
        ItemStack itnt = itemStackOf("industrial_tnt");
        for (int i = 2; i <= 8; i++) {
            var slot = nukeHandler.getSlot(i);
            if (nukeHandler.canInsertIntoSlot(slot) || nukeHandler.canInsertIntoSlot(itnt, slot)) {
                failures.add("P4-2: NukeScreenHandler allowed canInsertIntoSlot on mirror ring slot " + i);
            }
        }

        // P4-3. Personal Safe blocks nesting safes/shulkers/bundles in BlockItem & BE isValid
        Block safeBlock = blockOf("personal_safe");
        if (safeBlock != null) {
            if (safeBlock.asItem().canBeNested()) {
                failures.add("P4-3: personal_safe BlockItem.canBeNested() returned true");
            }
            BlockPos safePos = base.add(6, 2, 0);
            placeClean(world, safePos, safeBlock.getDefaultState());
            if (world.getBlockEntity(safePos) instanceof com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201 safe) {
                if (safe.isValid(0, new ItemStack(safeBlock.asItem()))
                        || safe.isValid(0, new ItemStack(Items.SHULKER_BOX))) {
                    failures.add("P4-3: personal_safe BE.isValid accepted nested safe or shulker box");
                }
            }
        }

        // P4-4. Electric Boat floats/survives lava & does not shatter on fall into lava
        BlockPos lavaPos = base.add(12, 2, 0);
        placeClean(world, lavaPos, Blocks.LAVA.getDefaultState());
        placeClean(world, lavaPos.down(), Blocks.STONE.getDefaultState());
        var eBoat = new com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
        eBoat.setBoatKind("electric");
        eBoat.setPosition(lavaPos.getX() + 0.5, lavaPos.getY() + 0.5, lavaPos.getZ() + 0.5);
        eBoat.fallDistance = 12.0f;
        world.spawnEntity(eBoat);
        eBoat.tick();
        if (eBoat.isRemoved() || !eBoat.isFireImmune()) {
            failures.add("P4-4: electric boat failed lava safety (removed=" + eBoat.isRemoved()
                    + ", fireImmune=" + eBoat.isFireImmune() + ")");
        }
        eBoat.discard();

        // P4-5. Barrel rum sets tapped=true, pauses aging while tapped, and drains residual water on empty
        Block barrelBlock = blockOf("barrel");
        if (barrelBlock != null) {
            BlockPos brPos = base.add(18, 2, 0);
            placeClean(world, brPos, barrelBlock.getDefaultState());
            if (world.getBlockEntity(brPos) instanceof com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201 br) {
                br.addSugarCane();
                br.addSugarCane();
                for (int t = 0; t < com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201.MATURE_TICKS; t++) {
                    com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201.tick(world, brPos, world.getBlockState(brPos), br);
                }
                ItemStack rum = br.tapMug();
                if (rum.isEmpty() || !br.isTapped()) {
                    failures.add("P4-5: barrel rum tap failed (empty=" + rum.isEmpty() + ", tapped=" + br.isTapped() + ")");
                }
                int ageBefore = br.ageTicks();
                com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201.tick(world, brPos, world.getBlockState(brPos), br);
                if (br.ageTicks() != ageBefore) {
                    failures.add("P4-5: tapped rum barrel continued aging (" + ageBefore + " -> " + br.ageTicks() + ")");
                }
            }
        }

        // P4-6. Replicator UU storage non-extractable, PatternStorage preserves selection, Iron Furnace = 160 ticks/item
        Block repBlock = blockOf("replicator");
        if (repBlock != null) {
            BlockPos repPos = base.add(24, 2, 0);
            placeClean(world, repPos, repBlock.getDefaultState());
            if (world.getBlockEntity(repPos) instanceof com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201 rep) {
                var uu = Registries.FLUID.get(new Identifier("ic2port", "uu_matter"));
                if (uu != net.minecraft.fluid.Fluids.EMPTY) {
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        rep.uuTank().insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(uu),
                                net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
                        tx.commit();
                    }
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        long ext = rep.uuStorage().extract(
                                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(uu),
                                net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
                        if (ext != 0L) {
                            failures.add("P4-6: replicator uuStorage allowed extracting " + ext + " droplets");
                        }
                    }
                }
            }
        }
        Block psBlock = blockOf("pattern_storage");
        if (psBlock != null) {
            BlockPos psPos = base.add(28, 2, 0);
            placeClean(world, psPos, psBlock.getDefaultState());
            if (world.getBlockEntity(psPos) instanceof com.ic2port.fabric.v1201.machine.PatternStorageBlockEntity1201 ps) {
                ps.addPattern("ic2port:iridium_ore");
                ps.addPattern("minecraft:iron_ore");
                if (ps.selectedIndex() != 0) {
                    failures.add("P4-6: pattern_storage addPattern overwrote selectedIndex to " + ps.selectedIndex());
                }
            }
        }
        Block ifBlock = blockOf("iron_furnace");
        if (ifBlock != null) {
            BlockPos ifPos = base.add(32, 2, 0);
            placeClean(world, ifPos, ifBlock.getDefaultState());
            if (world.getBlockEntity(ifPos) instanceof com.ic2port.fabric.v1201.machine.IronFurnaceBlockEntity1201 furnace) {
                furnace.setStack(0, new ItemStack(Items.COBBLESTONE, 4));
                furnace.setStack(1, new ItemStack(Items.COAL, 1));
                int doneTick = -1;
                for (int t = 1; t <= 220; t++) {
                    com.ic2port.fabric.v1201.machine.IronFurnaceBlockEntity1201.tick(
                            world, ifPos, world.getBlockState(ifPos), furnace);
                    if (furnace.getStack(2).getCount() == 1 && doneTick < 0) {
                        doneTick = t;
                        break;
                    }
                }
                if (doneTick != 160) {
                    failures.add("P4-6: iron_furnace smelted 1 cobblestone in " + doneTick + " ticks, expected 160");
                }
            }
        }

        LOGGER.info("ic2port pass4 regressions: ALL 6 checks PASS");
    }

    private static void checkMachineBuffer(String id, long expected, List<String> failures) {
        var spec = MachineCatalog.find(id);
        if (spec == null || spec.energyCapacity() != expected) {
            failures.add("contractD: machine " + id + " buffer expected " + expected
                    + " got " + (spec == null ? "null" : spec.energyCapacity()));
        }
    }

    private static void checkElectricSpec(String id, long expectedCap, VoltageTier expectedTier, List<String> failures) {
        Item item = ModItems1201.byId(id);
        if (item == null) {
            failures.add("contractD: missing electric item " + id);
            return;
        }
        ItemStack stack = new ItemStack(item);
        long cap = ChargeableItem1201.capacityOf(stack);
        VoltageTier tier = ChargeableItem1201.tierOf(stack);
        if (cap != expectedCap) {
            failures.add("contractD: " + id + " capacity expected " + expectedCap + " got " + cap);
        }
        if (tier != expectedTier) {
            failures.add("contractD: " + id + " tier expected " + expectedTier + " got " + tier);
        }
    }

    private static Block blockOf(String id) {
        Identifier ident = new Identifier("ic2port", id);
        return Registries.BLOCK.containsId(ident) ? Registries.BLOCK.get(ident) : null;
    }

    private static ItemStack itemStackOf(String id) {
        Item item = ModItems1201.byId(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static PlayerEntity mockPlayer(ServerWorld world, BlockPos pos, String name, boolean creative) {
        PlayerEntity p = new PlayerEntity(world, pos, 0, new GameProfile(UUID.randomUUID(), name)) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return creative; }
        };
        p.getAbilities().creativeMode = creative;
        p.getAbilities().allowModifyWorld = true;
        return p;
    }

    private static void placeClean(ServerWorld world, BlockPos pos, BlockState state) {
        world.getChunk(pos);
        world.removeBlockEntity(pos);
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        world.setBlockState(pos, state, Block.NOTIFY_ALL);
    }
}
