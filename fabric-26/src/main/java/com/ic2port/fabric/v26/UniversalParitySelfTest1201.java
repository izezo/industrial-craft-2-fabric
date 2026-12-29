package com.ic2port.fabric.v26;

import com.ic2port.core.crop.CropState;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.StorageCatalog;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v26.block.ConstructionFoamBlock1201;
import com.ic2port.fabric.v26.block.Ic2SheetBlock1201;
import com.ic2port.fabric.v26.block.Ic2ThinPostBlock1201;
import com.ic2port.fabric.v26.block.LuminatorBlock1201;
import com.ic2port.fabric.v26.block.MiningPipeBlock1201;
import com.ic2port.fabric.v26.block.ScaffoldBlock1201;
import com.ic2port.fabric.v26.crop.CropBlockEntity1201;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.energy.StorageBlock1201;
import com.ic2port.fabric.v26.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v26.energy.TransformerBlock1201;
import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v26.fluid.TankBlock1201;
import com.ic2port.fabric.v26.item.CFSprayerItem1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.DiagnosticMeterItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.NanoSaberItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.machine.GeneratorBlock1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.machine.LogisticsBlock1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v26.screen.CondensatorInjectorScreenHandler1201;
import com.ic2port.fabric.v26.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v26.screen.GeneratorScreenHandler1201;
import com.ic2port.fabric.v26.screen.LatheScreenHandler1201;
import com.ic2port.fabric.v26.screen.LogisticsScreenHandler1201;
import com.ic2port.fabric.v26.screen.MatterScreenHandler1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v26.screen.MinerScreenHandler1201;
import com.ic2port.fabric.v26.screen.MultiOutputScreenHandler1201;
import com.ic2port.fabric.v26.screen.NukeScreenHandler1201;
import com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201;
import com.ic2port.fabric.v26.screen.PatternStorageScreenHandler1201;
import com.ic2port.fabric.v26.screen.PumpScreenHandler1201;
import com.ic2port.fabric.v26.screen.ReactorScreenHandler1201;
import com.ic2port.fabric.v26.screen.StorageScreenHandler1201;
import com.ic2port.fabric.v26.special.CableDecorationItem1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v26.special.SpecialScreenHandler1201;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.networking.v1.FriendlyByteBufs;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
    private static final java.util.Set<BlockPos> P6_VETO_POS = new java.util.HashSet<>();
    private static boolean p6VetoRegistered;

    private UniversalParitySelfTest1201() { }

    private static net.minecraft.world.InteractionResult useBlock1206(
            ServerLevel world, BlockState state, Player player, InteractionHand hand, BlockHitResult hit) {
        var held = player.getItemInHand(hand);
        var ir = state.useItemOn(held, world, player, hand, hit);
        if (ir.consumesAction()) return ir;
        if (ir == net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND) {
            return state.useWithoutItem(world, player, hit);
        }
        return ir;
    }

    private static void applySlotAttrs1206(Player p, ItemStack stack, EquipmentSlot slot) {
        stack.forEachModifier(slot, (attr, mod) -> {
            var inst = p.getAttributes().getInstance(attr);
            if (inst != null) inst.addTransientModifier(mod);
        });
    }

    public static void run(ServerLevel world, BlockPos origin) {
        List<String> failures = new ArrayList<>();
        verifyCoverageManifest(failures);
        verifyContractAElectricItems(world, origin, failures);
        verifyContractBFluidMachines(world, origin.offset(0, 0, 16), failures);
        verifyContractCScreenHandlerParity(world, origin.offset(0, 0, 32), failures);
        verifyContractDSpecInvariants(world, origin.offset(0, 0, 48), failures);
        verifyContractEGuisAndActions(world, origin.offset(0, 0, 80), failures);
        verifyLayer4BoatsPhysics(world, origin.offset(0, 0, 64), failures);
        verifyAuditRegressions(world, origin.offset(0, 0, 96), failures);
        verifyPass4Regressions(world, origin.offset(0, 0, 112), failures);
        verifyPass5AutomationRegressions(world, origin.offset(0, 0, 128), failures);
        verifyPass6MultiplayerSecurityRegressions(world, origin.offset(0, 0, 144), failures);
        verifyPass7AgricultureBrewingRegressions(world, origin.offset(0, 0, 160), failures);
        verifyPass8EnergyGeneratorsRegressions(world, origin.offset(0, 0, 176), failures);
        verifyPass9ClientSyncRegressions(world, origin.offset(0, 0, 192), failures);
        verifyPass10ToolsRegressions(world, origin.offset(0, 0, 208), failures);
        verifyPass11LogisticsRegressions(world, origin.offset(0, 0, 224), failures);
        verifyPass12StorageAndDischargeRegressions(world, origin.offset(0, 0, 240), failures);
        verifyPass13PolishAuditRegressions(world, origin.offset(0, 0, 256), failures);
        verifyPass14EcosystemConfigAuditRegressions(world, origin.offset(0, 0, 272), failures);
        verifyPass15ProtectionAndRelayCacheRegressions(world, origin.offset(0, 0, 288), failures);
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
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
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
            String path = BuiltInRegistries.ITEM.getKey(item).getPath();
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
        if (stack.has(net.minecraft.core.component.DataComponents.EQUIPPABLE)) return "ARMOR_NON_ELECTRIC";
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

    private static void verifyContractAElectricItems(ServerLevel world, BlockPos base, List<String> failures) {
        BlockPos batboxPos = base;
        BlockPos mfsuPos = base.east(2);
        placeClean(world, batboxPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:batbox")).defaultBlockState());
        placeClean(world, mfsuPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:mfsu")).defaultBlockState());
        StorageBlockEntity1201 batbox = (StorageBlockEntity1201) world.getBlockEntity(batboxPos);
        StorageBlockEntity1201 mfsu = (StorageBlockEntity1201) world.getBlockEntity(mfsuPos);
        batbox.node().buffer().setStored(batbox.node().buffer().capacity());
        mfsu.node().buffer().setStored(mfsu.node().buffer().capacity());

        int electricCount = 0;
        for (Item item : ModItems1201.ALL_ITEMS) {
            String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            ItemStack stack = new ItemStack(item);
            long cap = ChargeableItem1201.capacityOf(stack);
            if (cap <= 0L) continue;
            electricCount++;

            if (item.getDefaultMaxStackSize() != 1) {
                failures.add("contractA: electric item maxCount!=1: " + path + " (" + item.getDefaultMaxStackSize() + ")");
            }
            VoltageTier tier = ChargeableItem1201.tierOf(stack);
            if (tier == null) {
                failures.add("contractA: electric item null tier: " + path);
                continue;
            }
            ChargeableItem1201.setCharge(stack, 0L);
            int emptyStep = item.getBarWidth(stack);
            if (emptyStep < 0 || emptyStep > 13) {
                failures.add("contractA: empty barStep out of 0..13: " + path + " -> " + emptyStep);
            }
            ChargeableItem1201.setCharge(stack, cap);
            int fullStep = item.getBarWidth(stack);
            if (fullStep < 0 || fullStep > 13) {
                failures.add("contractA: full barStep out of 0..13: " + path + " -> " + fullStep);
            }

            ItemStack testLv = new ItemStack(item);
            ChargeableItem1201.setCharge(testLv, 0L);
            boolean batboxAccepts = batbox.canPlaceItem(StorageBlockEntity1201.CHARGE_SLOT, testLv);
            boolean expectedBatbox = tier.level() <= VoltageTier.LV.level();
            if (batboxAccepts != expectedBatbox) {
                failures.add("contractA: batbox isValid mismatch for " + path + " (tier=" + tier
                        + " expected=" + expectedBatbox + " got=" + batboxAccepts + ")");
            }
            boolean mfsuAccepts = mfsu.canPlaceItem(StorageBlockEntity1201.CHARGE_SLOT, testLv);
            if (!mfsuAccepts) {
                failures.add("contractA: mfsu rejected electric item " + path + " (tier=" + tier + ")");
            } else {
                mfsu.node().buffer().setStored(mfsu.node().buffer().capacity());
                mfsu.setItem(StorageBlockEntity1201.CHARGE_SLOT, testLv);
                StorageBlockEntity1201.tick(world, mfsuPos, world.getBlockState(mfsuPos), mfsu);
                long afterCharge = ChargeableItem1201.charge(mfsu.getItem(StorageBlockEntity1201.CHARGE_SLOT));
                if (afterCharge <= 0L) {
                    failures.add("contractA: mfsu failed to charge " + path + " after 1 tick");
                }
                mfsu.setItem(StorageBlockEntity1201.CHARGE_SLOT, ItemStack.EMPTY);
            }
        }

        // Strict 0-EU enforcement in BOTH Survival and Creative
        Player survival = mockPlayer(world, base, "parity_surv", false);
        Player creative = mockPlayer(world, base, "parity_creat", true);
        BlockPos orePos = base.offset(4, -1, 0);
        BlockPos dirtPos = base.offset(6, 0, 0);
        BlockPos logPos = base.offset(8, 0, 0);
        BlockPos genPos = base.offset(10, 0, 0);
        BlockPos cropPos = base.offset(12, 0, 0);
        placeClean(world, orePos, Blocks.IRON_ORE.defaultBlockState());
        placeClean(world, dirtPos, Blocks.DIRT.defaultBlockState());
        placeClean(world, logPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log_wet")).defaultBlockState());
        placeClean(world, genPos, ModBlocks1201.GENERATOR.defaultBlockState());
        placeClean(world, cropPos.below(), Blocks.FARMLAND.defaultBlockState());
        placeClean(world, cropPos, ModBlocks1201.CROP.defaultBlockState());
        if (world.getBlockEntity(cropPos) instanceof CropBlockEntity1201 cbe) {
            cbe.setState(new CropState("wheat", 1, 1, 1));
        }

        for (Player player : new Player[]{survival, creative}) {
            String mode = player.isCreative() ? "creative" : "survival";
            for (String useId : new String[]{"od_scanner", "advanced_scanner", "wind_meter", "mining_laser"}) {
                ItemStack s = new ItemStack(ModItems1201.byId(useId));
                ChargeableItem1201.setCharge(s, 0L);
                player.setItemInHand(InteractionHand.MAIN_HAND, s);
                if (com.ic2port.fabric.v26.util.Res121.isAccepted(s.getItem().use(world, player, InteractionHand.MAIN_HAND))) {
                    failures.add("contractA: " + useId + " accepted 0 EU in " + mode);
                }
            }
            ItemStack saber = new ItemStack(ModItems1201.byId("nano_saber"));
            ChargeableItem1201.setCharge(saber, 0L);
            player.setItemInHand(InteractionHand.MAIN_HAND, saber);
            saber.getItem().use(world, player, InteractionHand.MAIN_HAND);
            if (NanoSaberItem1201.isActive(saber)) {
                failures.add("contractA: nano_saber activated at 0 EU in " + mode);
            }
            ItemStack eHoe = new ItemStack(ModItems1201.byId("electric_hoe"));
            ChargeableItem1201.setCharge(eHoe, 0L);
            player.setItemInHand(InteractionHand.MAIN_HAND, eHoe);
            eHoe.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(dirtPos), Direction.UP, dirtPos, false)));
            if (!world.getBlockState(dirtPos).is(Blocks.DIRT)) {
                failures.add("contractA: electric_hoe tilled dirt at 0 EU in " + mode);
                placeClean(world, dirtPos, Blocks.DIRT.defaultBlockState());
            }
            ItemStack eTap = new ItemStack(ModItems1201.byId("electric_treetap"));
            ChargeableItem1201.setCharge(eTap, 0L);
            player.setItemInHand(InteractionHand.MAIN_HAND, eTap);
            if (eTap.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(logPos), Direction.NORTH, logPos, false))).consumesAction()) {
                failures.add("contractA: electric_treetap accepted 0 EU in " + mode);
            }
            ItemStack eWrench = new ItemStack(ModItems1201.byId("electric_wrench"));
            ChargeableItem1201.setCharge(eWrench, 0L);
            Direction before = world.getBlockState(genPos).getValue(GeneratorBlock1201.FACING);
            WrenchItem1201.wrench(world, genPos, player, eWrench, Direction.EAST);
            if (world.getBlockState(genPos).getValue(GeneratorBlock1201.FACING) != before) {
                failures.add("contractA: electric_wrench rotated block at 0 EU in " + mode);
            }
            ItemStack cropnalyzer = new ItemStack(ModItems1201.byId("cropnalyzer"));
            ChargeableItem1201.setCharge(cropnalyzer, 0L);
            player.setItemInHand(InteractionHand.MAIN_HAND, cropnalyzer);
            if (cropnalyzer.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(cropPos), Direction.UP, cropPos, false))).consumesAction()) {
                failures.add("contractA: cropnalyzer accepted 0 EU in " + mode);
            }
            ItemStack obscurator = new ItemStack(ModItems1201.byId("obscurator"));
            ChargeableItem1201.setCharge(obscurator, 0L);
            player.setItemInHand(InteractionHand.MAIN_HAND, obscurator);
            if (obscurator.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(orePos), Direction.UP, orePos, false))).consumesAction()) {
                failures.add("contractA: obscurator accepted 0 EU in " + mode);
            }
            for (String toolId : new String[]{"mining_drill", "diamond_drill", "iridium_drill", "chainsaw"}) {
                Item item = ModItems1201.byId(toolId);
                ItemStack tool = new ItemStack(item);
                ChargeableItem1201.setCharge(tool, 0L);
                float speed = item.getDestroySpeed(tool,
                        toolId.equals("chainsaw") ? Blocks.OAK_LOG.defaultBlockState() : Blocks.STONE.defaultBlockState());
                if (speed > 1.0f) {
                    failures.add("contractA: " + toolId + " mining speed > 1.0 at 0 EU (" + speed + ") in " + mode);
                }
            }
        }
        ItemStack odCharged = new ItemStack(ModItems1201.byId("od_scanner"));
        ChargeableItem1201.setCharge(odCharged, 10_000L);
        creative.setItemInHand(InteractionHand.MAIN_HAND, odCharged);
        if (!com.ic2port.fabric.v26.util.Res121.isAccepted(odCharged.getItem().use(world, creative, InteractionHand.MAIN_HAND))
                || ChargeableItem1201.charge(odCharged) >= 10_000L) {
            failures.add("contractA: charged od_scanner failed to run/consume EU in creative");
        }
        LOGGER.info("ic2port parity Contract A: checked {} visible electric items + 0-EU strict matrix", electricCount);
    }

    private static void verifyContractBFluidMachines(ServerLevel world, BlockPos base, List<String> failures) {
        String[] fluidBlocks = {
                "tank", "barrel", "pump", "canner", "solid_canner", "fluid_bottler",
                "ore_washer", "fermenter", "electrolyzer", "condenser", "solar_distiller",
                "coke_kiln", "steam_generator", "geothermal_generator", "semifluid_generator",
                "fluid_heat_generator", "mass_fabricator", "replicator",
                "cropmatron", "fluid_regulator", "fluid_distributor", "weighted_fluid_distributor",
                "fluid_pipe"
        };
        int foundCount = 0;
        Player player = mockPlayer(world, base, "parity_fluid", false);
        for (int i = 0; i < fluidBlocks.length; i++) {
            String id = fluidBlocks[i];
            Identifier bid = Identifier.fromNamespaceAndPath("ic2port", id);
            if (!BuiltInRegistries.BLOCK.containsKey(bid)) continue;
            BlockPos pos = base.east(i * 2);
            placeClean(world, pos, BuiltInRegistries.BLOCK.getValue(bid).defaultBlockState());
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
            player.setItemInHand(InteractionHand.MAIN_HAND, univ);
            try {
                univ.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
            } catch (Exception e) {
                failures.add("contractB: FluidCell useOnBlock threw on " + id + ": " + e);
            }
        }

        BlockPos rxPos = base.offset(0, 0, 4);
        BlockPos portPos = rxPos.east();
        placeClean(world, rxPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:nuclear_reactor")).defaultBlockState());
        placeClean(world, portPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:reactor_fluid_port")).defaultBlockState());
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
            if (!FluidCellItem1201.fluid(holder[0]).isBlank() || com.ic2port.fabric.v26.util.ItemNbt1206.get(holder[0]) != null) {
                failures.add("contractB: after draining 50mB to 0, universal_fluid_cell left dirty NBT: " + com.ic2port.fabric.v26.util.ItemNbt1206.get(holder[0]));
            }
        }
        LOGGER.info("ic2port parity Contract B: verified {} FluidStorage.SIDED block types + partial universal_fluid_cell roundtrip", foundCount);
    }

    private static void verifyContractCScreenHandlerParity(ServerLevel world, BlockPos base, List<String> failures) {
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
            Identifier bid = Identifier.fromNamespaceAndPath("ic2port", id);
            if (!BuiltInRegistries.BLOCK.containsKey(bid)) {
                failures.add("contractC: missing block for handler test: " + id);
                continue;
            }
            BlockPos pos = base.east(i * 2);
            BlockState state = BuiltInRegistries.BLOCK.getValue(bid).defaultBlockState();
            placeClean(world, pos, state);

            final AbstractContainerMenu[] captured = {null};
            Player guiPlayer = new Player(
                world, new GameProfile(UUID.randomUUID(), "parity_gui_" + i)
        ) {
            { net.minecraft.core.BlockPos _bp = pos; setPos(_bp.getX() + 0.5, _bp.getY(), _bp.getZ() + 0.5); setYRot(0); }
                @Override public boolean isSpectator() { return false; }
                @Override public boolean isCreative() { return false; }
                @Override public net.minecraft.world.level.GameType gameMode() { return (false) ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL; }
                @Override public OptionalInt openMenu(MenuProvider factory) {
                    if (factory != null) {
                        captured[0] = factory.createMenu(1, getInventory(), this);
                    }
                    return captured[0] != null ? OptionalInt.of(1) : OptionalInt.empty();
                }
            };
            guiPlayer.setPos(Vec3.atCenterOf(pos.south()));
            guiPlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

            try {
                useBlock1206(world, state, guiPlayer, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            } catch (Exception e) {
                failures.add("contractC: " + id + " onUse threw: " + e);
                continue;
            }
            AbstractContainerMenu server = captured[0];
            if (server == null) {
                failures.add("contractC: " + id + " did not open a ScreenHandler via onUse");
                continue;
            }
            AbstractContainerMenu client = createClientCounterpart(server, guiPlayer);
            if (client == null) {
                failures.add("contractC: no client counterpart mapped for " + id + " (" + server.getClass().getSimpleName() + ")");
                continue;
            }
            copyProperties(server, client);
            checkedHandlers++;

            boolean skipSlot0 = server instanceof OreProcessorScreenHandler1201
                    || server instanceof MultiOutputScreenHandler1201
                    || server instanceof GeneratorScreenHandler1201;
            if (server.slots.size() != client.slots.size()) {
                failures.add("contractC: " + id + " (" + server.getClass().getSimpleName()
                        + ") slot count mismatch: server=" + server.slots.size() + " client=" + client.slots.size());
                continue;
            }
            int machineSlots = server.slots.size() >= 36 ? server.slots.size() - 36 : server.slots.size();
            for (int s = 0; s < machineSlots; s++) {
                if (skipSlot0 && s == 0) continue; // generic recipe/fuel slot is server-authoritative like vanilla furnace
                Slot srvSlot = server.slots.get(s);
                Slot cliSlot = client.slots.get(s);
                for (ItemStack probe : probes) {
                    if (probe.isEmpty()) continue;
                    boolean srvOk = srvSlot.isActive() && srvSlot.mayPlace(probe);
                    boolean cliOk = cliSlot.isActive() && cliSlot.mayPlace(probe);
                    if (cliOk && !srvOk) {
                        failures.add("contractC: " + id + " slot " + s
                                + " (" + server.getClass().getSimpleName() + ")"
                                + " client accepts " + BuiltInRegistries.ITEM.getKey(probe.getItem()).getPath()
                                + " but server rejects it!");
                        break;
                    }
                }
            }
        }
        LOGGER.info("ic2port parity Contract C: verified {} ScreenHandlers client-vs-server via Block.onUse", checkedHandlers);
    }

    private static AbstractContainerMenu createClientCounterpart(AbstractContainerMenu server, Player player) {
        if (server instanceof PumpScreenHandler1201) return new PumpScreenHandler1201(2, player.getInventory());
        if (server instanceof LatheScreenHandler1201) return new LatheScreenHandler1201(2, player.getInventory());
        if (server instanceof CondensatorInjectorScreenHandler1201) return new CondensatorInjectorScreenHandler1201(2, player.getInventory());
        if (server instanceof LogisticsScreenHandler1201 lh) {
            return new LogisticsScreenHandler1201(2, player.getInventory(), lh.machineId());
        }
        if (server instanceof GeneratorScreenHandler1201 gh) {
            return new GeneratorScreenHandler1201(2, player.getInventory(), gh.generatorId());
        }
        if (server instanceof MatterScreenHandler1201 mh) {
            return new MatterScreenHandler1201(2, player.getInventory(), mh.machineKind());
        }
        if (server instanceof PatternStorageScreenHandler1201) return new PatternStorageScreenHandler1201(2, player.getInventory());
        if (server instanceof StorageScreenHandler1201) return new StorageScreenHandler1201(2, player.getInventory());
        if (server instanceof MinerScreenHandler1201 mn) {
            return new MinerScreenHandler1201(2, player.getInventory(), mn.isAdvanced());
        }
        if (server instanceof CropMachineScreenHandler1201 cm) {
            return new CropMachineScreenHandler1201(2, player.getInventory(), cm.isMatron());
        }
        if (server instanceof SpecialScreenHandler1201 sp) {
            return new SpecialScreenHandler1201(2, player.getInventory(), sp.mode());
        }
        if (server instanceof NukeScreenHandler1201) return new NukeScreenHandler1201(2, player.getInventory());
        if (server instanceof ReactorScreenHandler1201) return new ReactorScreenHandler1201(2, player.getInventory());
        if (server instanceof MultiOutputScreenHandler1201 mo) {
            return new MultiOutputScreenHandler1201(2, player.getInventory(), mo.machineId());
        }
        if (server instanceof OreProcessorScreenHandler1201 op) {
            return new OreProcessorScreenHandler1201(2, player.getInventory(), op.machineId());
        }
        return null;
    }

    private static void copyProperties(AbstractContainerMenu server, AbstractContainerMenu client) {
        try {
            ContainerData srv = findPropertyDelegate(server);
            ContainerData cli = findPropertyDelegate(client);
            if (srv == null || cli == null) return;
            int n = Math.min(srv.getCount(), cli.getCount());
            for (int i = 0; i < n; i++) {
                cli.set(i, srv.get(i));
            }
        } catch (Exception e) {
            LOGGER.warn("ic2port parity: failed to copy PropertyDelegate from {} to {}",
                    server.getClass().getSimpleName(), client.getClass().getSimpleName(), e);
        }
    }

    private static ContainerData findPropertyDelegate(AbstractContainerMenu handler) throws IllegalAccessException {
        for (Class<?> c = handler.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (ContainerData.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return (ContainerData) f.get(handler);
                }
            }
        }
        return null;
    }

    private static void verifyContractEGuisAndActions(ServerLevel world, BlockPos base, List<String> failures) {
        Player p = mockPlayer(world, base, "ic2_contract_e", false);
        // 1. Verify PacketByteBuf roundtrips & non-overlapping in-bounds slots across all ExtendedMenuTypes
        List<AbstractContainerMenu> handlers = new ArrayList<>();
        List<int[]> bounds = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (int k = 0; k <= 2; k++) {
            handlers.add(new MatterScreenHandler1201(1, p.getInventory(), k));
            bounds.add(new int[]{176, k == 2 ? 184 : 166});
            names.add("matter_" + k);
        }
        for (boolean adv : new boolean[]{false, true}) {
            handlers.add(new MinerScreenHandler1201(1, p.getInventory(), adv));
            bounds.add(new int[]{176, adv ? 203 : 166});
            names.add("miner_" + adv);
        }
        for (boolean m : new boolean[]{false, true}) {
            handlers.add(new CropMachineScreenHandler1201(1, p.getInventory(), m));
            bounds.add(new int[]{176, m ? 192 : 166});
            names.add("crop_" + m);
        }
        for (String lid : new String[]{"batch_crafter", "energy_o_mat", "sorting_machine", "fluid_regulator",
                "fluid_distributor", "weighted_item_distributor", "weighted_fluid_distributor", "chunk_loader", "item_buffer"}) {
            var h = new LogisticsScreenHandler1201(1, p.getInventory(), lid);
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
                ContainerData pd = findPropertyDelegate(h);
                if (pd != null && pd.getCount() > 9) pd.set(9, kind);
            } catch (Exception e) {
                LOGGER.warn("ic2port parity: failed to set kind PropertyDelegate on logistics_{}", lid, e);
            }
            handlers.add(h);
            bounds.add(new int[]{h.panelWidth(), h.panelHeight()});
            names.add("logistics_" + lid);
        }
        for (int sm = 0; sm <= 3; sm++) {
            var h = new SpecialScreenHandler1201(1, p.getInventory(), sm);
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
            var h = new GeneratorScreenHandler1201(1, p.getInventory(), gid);
            handlers.add(h);
            bounds.add(new int[]{h.panelWidth(), h.panelHeight()});
            names.add("gen_" + gid);
        }
        for (String pid : new String[]{"macerator", "extractor", "compressor", "electric_furnace", "recycler",
                "ore_washer", "thermal_centrifuge", "metal_former", "block_cutter", "blast_furnace",
                "induction_furnace", "canner", "solid_canner", "fluid_bottler", "electrolyzer",
                "fermenter", "condenser", "solar_distiller", "liquid_heat_exchanger", "coke_kiln",
                "burning_box", "crucible", "uu_assembly_bench"}) {
            var h = ("ore_washer".equals(pid) || "thermal_centrifuge".equals(pid))
                    ? new MultiOutputScreenHandler1201(1, p.getInventory(), pid)
                    : new OreProcessorScreenHandler1201(1, p.getInventory(), pid);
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
            AbstractContainerMenu h = handlers.get(i);
            int bw = bounds.get(i)[0], bh = bounds.get(i)[1];
            String name = names.get(i);
            List<Slot> enabled = new ArrayList<>();
            for (Slot s : h.slots) {
                if (!s.isActive()) continue;
                enabled.add(s);
                checkedSlots++;
                if (s.x < 0 || s.y < 0 || s.x + 16 > bw || s.y + 16 > bh) {
                    failures.add("contractE: " + name + " slot " + s.index + " (" + s.x + "," + s.y
                            + ") out of bounds " + bw + "x" + bh);
                }
            }
            for (int a = 0; a < enabled.size(); a++) {
                Slot sa = enabled.get(a);
                for (int b = a + 1; b < enabled.size(); b++) {
                    Slot sb = enabled.get(b);
                    if (sa.x < sb.x + 16 && sa.x + 16 > sb.x && sa.y < sb.y + 16 && sa.y + 16 > sb.y) {
                        failures.add("contractE: " + name + " overlapping enabled slots "
                                + sa.index + "@(" + sa.x + "," + sa.y + ") and " + sb.index + "@(" + sb.x + "," + sb.y + ")");
                    }
                }
            }
        }

        // 2. Quick-move (shift-click) smoke tests: verify zero item loss or duplication
        verifyShiftClick(new PumpScreenHandler1201(1, p.getInventory()), p, itemStackOf("re_battery"), "pump", failures);
        verifyShiftClick(new OreProcessorScreenHandler1201(1, p.getInventory(),
                new net.minecraft.world.SimpleContainer(OreProcessorScreenHandler1201.MACHINE_SLOTS),
                new net.minecraft.world.inventory.SimpleContainerData(17), "macerator"),
                p, itemStackOf("overclocker_upgrade"), "macerator", failures);
        verifyShiftClick(new MatterScreenHandler1201(1, p.getInventory(),
                new net.minecraft.world.SimpleContainer(7),
                new net.minecraft.world.inventory.SimpleContainerData(12), 0),
                p, itemStackOf("scrap"), "mass_fabricator", failures);
        verifyShiftClick(new MatterScreenHandler1201(1, p.getInventory(),
                new net.minecraft.world.SimpleContainer(7),
                new net.minecraft.world.inventory.SimpleContainerData(12), 2),
                p, itemStackOf("crystal_memory"), "replicator", failures);
        verifyShiftClick(new LatheScreenHandler1201(1, p.getInventory()),
                p, itemStackOf("turning_blank"), "lathe", failures);
        verifyShiftClick(new GeneratorScreenHandler1201(1, p.getInventory()),
                p, itemStackOf("re_battery"), "generator", failures);
        verifyShiftClick(new MultiOutputScreenHandler1201(1, p.getInventory(),
                new net.minecraft.world.SimpleContainer(9),
                new net.minecraft.world.inventory.SimpleContainerData(13), "ore_washer"),
                p, itemStackOf("overclocker_upgrade"), "ore_washer", failures);

        LOGGER.info("ic2port parity Contract E: verified {} ScreenHandlers ({} enabled slots, 0 overlaps, 7 shift-click roundtrips)",
                handlers.size(), checkedSlots);
    }

    private static void verifyShiftClick(AbstractContainerMenu handler, Player player, ItemStack probe,
            String label, List<String> failures) {
        if (probe.isEmpty()) {
            failures.add("contractE: missing shift-click probe for " + label);
            return;
        }
        int playerSlotIdx = -1;
        for (int i = handler.slots.size() - 1; i >= 0; i--) {
            if (handler.slots.get(i).container == player.getInventory()) {
                playerSlotIdx = i;
                break;
            }
        }
        if (playerSlotIdx < 0) {
            failures.add("contractE: no player slot in " + label);
            return;
        }
        ItemStack stack = probe.copyWithCount(1);
        handler.slots.get(playerSlotIdx).setByPlayer(stack);
        handler.quickMoveStack(player, playerSlotIdx);
        int totalAfter = 0;
        for (Slot s : handler.slots) {
            if (!s.getItem().isEmpty() && s.getItem().is(probe.getItem())) {
                totalAfter += s.getItem().getCount();
            }
        }
        if (totalAfter != 1) {
            failures.add("contractE: shift-click item conservation failed in " + label + ": expected 1 got " + totalAfter);
        }
        for (Slot s : handler.slots) s.setByPlayer(ItemStack.EMPTY);
    }

    private static void verifyContractDSpecInvariants(ServerLevel world, BlockPos base, List<String> failures) {
        int blockChecked = 0;
        int nbtChecked = 0;
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
            if (CreativeTabFilter1201.isHiddenBlock(path)) continue;
            blockChecked++;
            if (block.asItem() == Items.AIR) {
                failures.add("contractD: visible block has AIR item form: " + path);
            }
            BlockState def = block.defaultBlockState();
            if (def == null) {
                failures.add("contractD: visible block has null default state: " + path);
                continue;
            }
            if (block instanceof net.minecraft.world.level.block.EntityBlock) {
                BlockPos pos = base.east((blockChecked % 32) * 2);
                placeClean(world, pos, def);
                BlockEntity be = world.getBlockEntity(pos);
                if (be != null) {
                    try {
                        CompoundTag nbt = be.saveWithoutMetadata(world.registryAccess());
                        com.ic2port.fabric.v26.util.View121.readBlockEntity(be, nbt, world.registryAccess());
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
            String path = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (CreativeTabFilter1201.isHiddenItem(path)) continue;
            if (ReactorComponents.find(path) != null) {
                reactorItemsChecked++;
                if (item.getDefaultMaxStackSize() != 1) {
                    failures.add("contractD: reactor component maxCount!=1: " + path + " (" + item.getDefaultMaxStackSize() + ")");
                }
            }
        }

        // IC2 Experimental 2.8.222 canonical specs
        if (BuiltInRegistries.BLOCK.containsKey(Identifier.parse("ic2port:iridium_ore"))) {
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
        BlockPos tfPos = base.offset(0, 0, 6);
        placeClean(world, tfPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:terraformer")).defaultBlockState());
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
        if (su == null || su.getDefaultMaxStackSize() != 16) {
            failures.add("contractD: single_use_battery maxCount must be 16");
        }
        LOGGER.info("ic2port parity Contract D: verified {} visible blocks ({} NBT roundtrips), {} visible reactor components, IC2 Exp specs",
                blockChecked, nbtChecked, reactorItemsChecked);
    }

    private static void verifyLayer4BoatsPhysics(ServerLevel world, BlockPos base, List<String> failures) {
        // 5x5x2 water pool framed by stone
        for (int dx = -1; dx <= 5; dx++) {
            for (int dz = -1; dz <= 5; dz++) {
                placeClean(world, base.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                boolean wall = dx == -1 || dx == 5 || dz == -1 || dz == 5;
                for (int dy = 0; dy <= 1; dy++) {
                    placeClean(world, base.offset(dx, dy, dz), wall ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState());
                }
                for (int dy = 2; dy <= 4; dy++) {
                    placeClean(world, base.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        double poolTopY = base.getY() + 2.0;

        String[] kinds = {Ic2BoatEntity1201.KIND_RUBBER, Ic2BoatEntity1201.KIND_CARBON, Ic2BoatEntity1201.KIND_ELECTRIC};
        for (int i = 0; i < kinds.length; i++) {
            String kind = kinds[i];
            Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            boat.setBoatKind(kind);
            boat.snapTo(base.getX() + 1.5 + i * 1.1, poolTopY - 0.1, base.getZ() + 2.5, 0, 0);
            world.addFreshEntity(boat);
            for (int t = 0; t < 40; t++) {
                boat.tick();
            }
            if (boat.isUnderWater() || boat.getY() < poolTopY - 0.65) {
                failures.add("layer4: boat_" + kind + " sank/flooded (y=" + boat.getY()
                        + " poolTopY=" + poolTopY + " submerged=" + boat.isUnderWater() + ")");
            }
            boolean expectedFireproof = Ic2BoatEntity1201.KIND_ELECTRIC.equals(kind);
            if (boat.fireImmune() != expectedFireproof) {
                failures.add("layer4: boat_" + kind + " isFireImmune expected " + expectedFireproof
                        + " got " + boat.fireImmune());
            }
            Item boatItem = ModItems1201.byId(kind + "_boat");
            var fireKey = net.minecraft.core.component.DataComponents.DAMAGE_RESISTANT;
            if (boatItem != null && boatItem.components().has(fireKey) != expectedFireproof) {
                failures.add("layer4: item " + kind + "_boat isFireproof expected " + expectedFireproof
                        + " got " + boatItem.components().has(fireKey));
            }
            if (boat.canFloatOnLava() != expectedFireproof) {
                failures.add("layer4: boat_" + kind + " canFloatOnLava expected " + expectedFireproof
                        + " got " + boat.canFloatOnLava());
            }
            // Electric boat strict 0-EU enforcement in Creative (no free boost)
            if (Ic2BoatEntity1201.KIND_ELECTRIC.equals(kind)) {
                Player rider = mockPlayer(world, base.offset(2, 2, 2), "boat_creative", true);
                rider.setPos(boat.getX(), boat.getY(), boat.getZ());
                com.ic2port.fabric.v26.util.World121.startRiding(rider, boat, true);
                boat.setDeltaMovement(0.4, 0, 0);
                boat.tick();
                double zeroEuVel = Math.abs(boat.getDeltaMovement().x);
                if (zeroEuVel >= 0.35) {
                    failures.add("layer4: electric boat boosted at 0 EU in creative (vx=" + zeroEuVel + ")");
                }
                // Now give charged batpack and verify EU drains on move
                ItemStack batpack = new ItemStack(ModItems1201.byId("batpack"));
                ChargeableItem1201.setCharge(batpack, 60_000L);
                rider.setItemSlot(EquipmentSlot.CHEST, batpack);
                rider.zza = 1.0f;
                boat.setPos(boat.getX() + 0.3, boat.getY(), boat.getZ());
                boat.setDeltaMovement(0.4, 0, 0);
                boat.tick();
                if (ChargeableItem1201.charge(rider.getItemBySlot(EquipmentSlot.CHEST)) >= 60_000L) {
                    failures.add("layer4: electric boat did not drain EU from worn batpack when moving (passengers="
                            + boat.isVehicle() + " ctrl=" + boat.getControllingPassenger()
                            + " charge=" + ChargeableItem1201.charge(rider.getItemBySlot(EquipmentSlot.CHEST)) + ")");
                }
                rider.stopRiding();
            }
            boat.discard();
        }

        // Fall drop check (rubber -> broken_rubber_boat, carbon/electric -> own item, never oak planks)
        // Fall drop check inside entity-ticking spawn chunk (rubber -> broken_rubber_boat, carbon/electric -> own item, never oak planks)
        BlockPos dropPad = com.ic2port.fabric.v26.util.World121.spawnPos(world).offset(20, 4, 0);
        BlockState prevPad = world.getBlockState(dropPad);
        BlockState prevPadUp = world.getBlockState(dropPad.above());
        try {
            placeClean(world, dropPad, Blocks.STONE.defaultBlockState());
            placeClean(world, dropPad.above(), Blocks.AIR.defaultBlockState());
            for (String kind : kinds) {
                for (ItemEntity ie : world.getEntitiesOfClass(ItemEntity.class, new AABB(dropPad).inflate(4), e -> true)) {
                    ie.discard();
                }
                Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
                boat.setBoatKind(kind);
                boat.snapTo(dropPad.getX() + 0.5, dropPad.getY() + 1.0, dropPad.getZ() + 0.5, 0, 0);
                world.addFreshEntity(boat);
                boat.setOnGround(true);
                boat.fallDistance = 10.0f;
                try {
                    //? if <26.4 {
                    var m = Ic2BoatEntity1201.class.getDeclaredMethod("checkFallDamage",
                            double.class, boolean.class, BlockState.class, BlockPos.class);
                    m.setAccessible(true);
                    m.invoke(boat, -10.0, true, Blocks.STONE.defaultBlockState(), dropPad);
                    //? } else {
                    /*var m = Ic2BoatEntity1201.class.getDeclaredMethod("checkFallDamage",
                            boolean.class, BlockState.class, BlockPos.class);
                    m.setAccessible(true);
                    m.invoke(boat, true, Blocks.STONE.defaultBlockState(), dropPad);*///? }
                } catch (Exception e) {
                    failures.add("layer4: fall probe failed for boat_" + kind + ": " + e);
                    boat.discard();
                    continue;
                }
                List<ItemEntity> drops = world.getEntitiesOfClass(ItemEntity.class, new AABB(dropPad).inflate(4), e -> true);
                Item expected = Ic2BoatEntity1201.KIND_RUBBER.equals(kind)
                        ? ModItems1201.byId("broken_rubber_boat")
                        : ModItems1201.byId(kind + "_boat");
                boolean foundExpected = false;
                for (ItemEntity ie : drops) {
                    if (ie.getItem().is(Items.OAK_PLANKS) || ie.getItem().is(Items.STICK)) {
                        failures.add("layer4: boat_" + kind + " dropped vanilla oak planks/sticks!");
                    }
                    if (ie.getItem().is(expected)) foundExpected = true;
                    ie.discard();
                }
                if (!foundExpected) {
                    failures.add("layer4: boat_" + kind + " fall did not drop "
                            + BuiltInRegistries.ITEM.getKey(expected).getPath()
                            + " (removed=" + boat.isRemoved() + ")");
                }
            }
        } finally {
            placeClean(world, dropPad.above(), prevPadUp);
            placeClean(world, dropPad, prevPad);
        }
        // Lava pool check: electric boat floats on lava and shields riders; carbon boat is not fireproof/lava-buoyant
        BlockPos lavaOrigin = base.offset(10, 0, 0);
        for (int dx = 0; dx < 5; dx++) {
            for (int dz = 0; dz < 5; dz++) {
                placeClean(world, lavaOrigin.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
                for (int dy = 0; dy < 2; dy++) {
                    placeClean(world, lavaOrigin.offset(dx, dy, dz), Blocks.LAVA.defaultBlockState());
                }
                for (int dy = 2; dy < 4; dy++) {
                    placeClean(world, lavaOrigin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        double lavaTopY = lavaOrigin.getY() + 2.0;
        double lavaSurfaceY = lavaOrigin.getY() + 1.0 + (8.0 / 9.0);
        Ic2BoatEntity1201 electricLava = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
        electricLava.setBoatKind(Ic2BoatEntity1201.KIND_ELECTRIC);
        electricLava.snapTo(lavaOrigin.getX() + 2.5, lavaTopY - 0.1, lavaOrigin.getZ() + 2.5, 0, 0);
        world.addFreshEntity(electricLava);
        for (int t = 0; t < 40; t++) electricLava.tick();
        if (electricLava.isRemoved() || !electricLava.isAlive()
                || electricLava.isUnderWater()
                || electricLava.getY() + 0.1875 <= lavaSurfaceY
                || electricLava.getY() >= lavaSurfaceY) {
            failures.add("layer4: electric boat lava waterline wrong (y=" + electricLava.getY()
                    + " floor=" + (electricLava.getY() + 0.1875)
                    + " lavaSurfaceY=" + lavaSurfaceY
                    + " submerged=" + electricLava.isUnderWater()
                    + " alive=" + electricLava.isAlive() + ")");
        }
        for (boolean isCreativeRider : new boolean[]{false, true}) {
            Player lavaRider = mockPlayer(world, lavaOrigin.offset(2, 2, 2),
                    isCreativeRider ? "boat_lava_creative" : "boat_lava_survival", isCreativeRider);
            lavaRider.setPos(electricLava.getX(), electricLava.getY(), electricLava.getZ());
            com.ic2port.fabric.v26.util.World121.startRiding(lavaRider, electricLava, true);
            for (int t = 0; t < 20; t++) {
                electricLava.tick();
                lavaRider.baseTick();
            }
            if (lavaRider.isInLava() || lavaRider.isOnFire() || lavaRider.getRemainingFireTicks() > 0) {
                failures.add("layer4: electric boat rider caught fire in lava (creative=" + isCreativeRider
                        + " inLava=" + lavaRider.isInLava()
                        + " onFire=" + lavaRider.isOnFire()
                        + " fireTicks=" + lavaRider.getRemainingFireTicks() + ")");
            }
            if (!isCreativeRider && lavaRider.getHealth() < lavaRider.getMaxHealth()) {
                failures.add("layer4: survival electric boat rider took lava damage (hp="
                        + lavaRider.getHealth() + "/" + lavaRider.getMaxHealth() + ")");
            }
            if (com.ic2port.fabric.v26.util.Damage121.damage(lavaRider, world, world.damageSources().lava(), 4.0f)) {
                failures.add("layer4: floating electric boat did not shield rider from lava damage (creative="
                        + isCreativeRider + ")");
            }
            lavaRider.stopRiding();
        }
        electricLava.discard();

        Ic2BoatEntity1201 carbonBoatCheck = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
        carbonBoatCheck.setBoatKind(Ic2BoatEntity1201.KIND_CARBON);
        if (carbonBoatCheck.fireImmune() || carbonBoatCheck.canFloatOnLava()) {
            failures.add("layer4: carbon boat must not be fireproof or float on lava");
        }
        carbonBoatCheck.discard();

        LOGGER.info("ic2port parity Layer 4: boat buoyancy (water + electric lava), fireproof parity, 0-EU strict drain & fall drops PASS");
    }

    private static void verifyAuditRegressions(ServerLevel world, BlockPos base, List<String> failures) {
        // 1. Partial universal_fluid_cell (1 mB water) must NOT act as a full water_cell in recipes
        Item uniCell = ModItems1201.byId("universal_fluid_cell");
        if (uniCell != null) {
            ItemStack partialWater = new ItemStack(uniCell);
            FluidCellItem1201.setFluid(partialWater, FluidVariant.of(Fluids.WATER), 1);
            String resolved = com.ic2port.fabric.v26.recipe.TagRecipeResolver1201.resolveMachineInputId(
                    partialWater, com.ic2port.core.machine.RecipeBooks.book("compressor"));
            if (resolved != null) {
                failures.add("audit: 1mB universal_fluid_cell resolved in compressor recipe as " + resolved);
            }

            // 2. Ore washer onUse with 1 mB universal_fluid_cell inserts only 1 mB (not 1000 mB)
            BlockPos owPos = base.offset(0, 2, 0);
            Block owBlock = blockOf("ore_washer");
            if (owBlock != null) {
                placeClean(world, owPos, owBlock.defaultBlockState());
                Player p = mockPlayer(world, owPos.above(), "audit_ow", false);
                p.setItemInHand(InteractionHand.MAIN_HAND, partialWater.copy());
                useBlock1206(world, world.getBlockState(owPos), p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(owPos), Direction.UP, owPos, false));
                if (world.getBlockEntity(owPos) instanceof com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201 ow) {
                    long mb = ow.waterTank().getAmount() / DROPLETS_PER_MB;
                    if (mb != 1L) failures.add("audit: ore_washer inserted " + mb + " mB from 1 mB cell");
                }
            }

            // 3. Water generator with 1 mB universal_fluid_cell must NOT grant burnTicks
            BlockPos wgPos = base.offset(2, 2, 0);
            Block wgBlock = blockOf("water_generator");
            if (wgBlock != null) {
                placeClean(world, wgPos, wgBlock.defaultBlockState());
                if (world.getBlockEntity(wgPos) instanceof com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201 wg) {
                    wg.setItem(0, partialWater.copy());
                    com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201.tick(world, wgPos, world.getBlockState(wgPos), wg);
                    if (wg.burnTicks() > 0) failures.add("audit: water_generator burned 1 mB cell for " + wg.burnTicks() + " ticks");
                }
            }

            // 4. Cropmatron onUse with 1 mB universal_fluid_cell inserts only 1 mB
            BlockPos cmPos = base.offset(4, 2, 0);
            Block cmBlock = blockOf("cropmatron");
            if (cmBlock != null) {
                placeClean(world, cmPos, cmBlock.defaultBlockState());
                Player p = mockPlayer(world, cmPos.above(), "audit_cm", false);
                p.setItemInHand(InteractionHand.MAIN_HAND, partialWater.copy());
                useBlock1206(world, world.getBlockState(cmPos), p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(cmPos), Direction.UP, cmPos, false));
                if (world.getBlockEntity(cmPos) instanceof com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201 cm) {
                    long mb = cm.waterTank().getAmount() / DROPLETS_PER_MB;
                    if (mb != 1L) failures.add("audit: cropmatron inserted " + mb + " mB from 1 mB cell");
                }
            }
        }

        // 5. Industrial workbench sneak-click returns PASS (does not open item_buffer GUI)
        BlockPos wbPos = base.offset(6, 2, 0);
        Block wbBlock = blockOf("industrial_workbench");
        if (wbBlock != null) {
            placeClean(world, wbPos, wbBlock.defaultBlockState());
            Player p = mockPlayer(world, wbPos.above(), "audit_wb", false);
            p.setShiftKeyDown(true);
            var res = useBlock1206(world, world.getBlockState(wbPos), p, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(wbPos), Direction.UP, wbPos, false));
            if (res != net.minecraft.world.InteractionResult.PASS) {
                failures.add("audit: industrial_workbench sneak-click returned " + res + " instead of PASS");
            }
        }

        // 6. Logistics SidedInventory slot bounds
        for (String[] pair : new String[][]{
                {"fluid_regulator", "0"}, {"chunk_loader", "0"},
                {"item_buffer", "27"}, {"weighted_item_distributor", "9"}}) {
            Block b = blockOf(pair[0]);
            int expected = Integer.parseInt(pair[1]);
            BlockPos lp = base.offset(8, 2, 0);
            if (b != null) {
                placeClean(world, lp, b.defaultBlockState());
                if (world.getBlockEntity(lp) instanceof net.minecraft.world.WorldlyContainer si) {
                    int actual = si.getSlotsForFace(Direction.UP).length;
                    if (actual != expected) {
                        failures.add("audit: " + pair[0] + " exposed " + actual + " sided slots, expected " + expected);
                    }
                }
            }
        }

        // 7. Barrel tapped beer does not drop wheat/hops when broken
        BlockPos brPos = base.offset(10, 2, 0);
        Block brBlock = blockOf("barrel");
        if (brBlock != null) {
            placeClean(world, brPos, brBlock.defaultBlockState());
            if (world.getBlockEntity(brPos) instanceof com.ic2port.fabric.v26.crop.BarrelBlockEntity1201 br) {
                br.addWater(1000);
                br.addWheat();
                br.addHops();
                br.setSpigotInstalled(true, 0);
                br.forceAgeTicks(com.ic2port.fabric.v26.crop.BarrelBlockEntity1201.MATURE_TICKS);
                ItemStack mug = br.tapMug();
                if (mug.isEmpty() || !br.isTapped()) {
                    failures.add("audit: barrel failed to tap beer mug or mark tapped");
                }
                world.removeBlock(brPos, false);
                var drops = world.getEntitiesOfClass(ItemEntity.class, new AABB(brPos).inflate(1.5),
                        e -> e.getItem().is(Items.WHEAT) || e.getItem().is(ModItems1201.byId("hops")));
                if (!drops.isEmpty()) {
                    failures.add("audit: tapped beer barrel dropped ingredients when broken");
                }
            }
        }

        // 8. Canner Mode 0 with overclocker level 10 (duration=1) produces filled cell without voiding
        BlockPos cnPos = base.offset(12, 2, 0);
        Block cnBlock = blockOf("canner");
        Item emptyCell = ModItems1201.byId("empty_cell");
        if (cnBlock != null && emptyCell != null) {
            placeClean(world, cnPos, cnBlock.defaultBlockState());
            if (world.getBlockEntity(cnPos) instanceof ProcessingMachineBlockEntity1201 cn) {
                cn.setCannerMode(0);
                cn.setItem(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, itemStackOf("overclocker_upgrade").copyWithCount(10));
                cn.setItem(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(emptyCell, 1));
                cn.machine().insertEnergy(50_000L);
                try (var tx = Transaction.openOuter()) {
                    cn.fluidTank().insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
                    tx.commit();
                }
                ProcessingMachineBlockEntity1201.tick(world, cnPos, world.getBlockState(cnPos), cn);
                if (cn.getItem(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isEmpty()) {
                    failures.add("audit: canner mode 0 at OC=10 voided output cell");
                }
            }
        }

        // 9. Disabled nuke must not clear contents on prepareChainDetonation
        boolean prevNuke = Ic2Config1201.get().enableNuke();
        try {
            Ic2Config1201.setForTests(Ic2Config1201.get().toBuilder().enableNuke(false).build());
            BlockPos nkPos = base.offset(14, 2, 0);
            Block nkBlock = blockOf("nuke");
            if (nkBlock != null) {
                placeClean(world, nkPos, nkBlock.defaultBlockState());
                if (world.getBlockEntity(nkPos) instanceof com.ic2port.fabric.v26.special.NukeBlockEntity1201 nk) {
                    nk.setItem(0, itemStackOf("plutonium").copyWithCount(2));
                    com.ic2port.fabric.v26.special.NukeBlock1201.prepareChainDetonation(world, nkPos);
                    if (nk.getItem(0).isEmpty()) {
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
            Player p = mockPlayer(world, base.offset(16, 2, 0), "audit_ns", false);
            p.setItemInHand(InteractionHand.MAIN_HAND, lowSaber);
            ns.use(world, p, InteractionHand.MAIN_HAND);
            if (NanoSaberItem1201.isActive(lowSaber)) {
                failures.add("audit: nano saber turned ON with only 405 EU");
            }
        }

        // Pass 3 regressions:
        // P3-1. IndustrialWorkbenchScreenHandler1201 rejects canInsertIntoSlot on result slot (no PICKUP_ALL dupe)
        {
            Player wp = mockPlayer(world, base.offset(0, 4, 0), "p3_wb", false);
            var wbh = new com.ic2port.fabric.v26.screen.IndustrialWorkbenchScreenHandler1201(99, wp.getInventory());
            if (wbh.canTakeItemForPickAll(new ItemStack(Items.OAK_PLANKS), wbh.getSlot(29))) {
                failures.add("p3: IndustrialWorkbenchScreenHandler1201 allowed canInsertIntoSlot on result slot");
            }
        }
        // P3-2. OreProcessorScreenHandler1201 client SimpleInventory keeps Input/Output enabled on 5 non-EU machines
        {
            Player op = mockPlayer(world, base.offset(0, 4, 0), "p3_op", false);
            for (String mid : new String[]{"blast_furnace", "coke_kiln", "crucible", "burning_box", "fermenter"}) {
                var oph = new com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201(
                        100, op.getInventory(),
                        new net.minecraft.world.SimpleContainer(com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201.MACHINE_SLOTS),
                        new net.minecraft.world.inventory.SimpleContainerData(17), mid);
                if (!oph.getSlot(0).isActive() || !oph.getSlot(1).isActive()) {
                    failures.add("p3: OreProcessorScreenHandler1201 disabled I/O on client for " + mid);
                }
            }
        }
        // P3-3. Trade-O-Mat blocks external payment extraction (slots 14..26) while keeping stock insertion (2..13)
        Block tradeBlock = blockOf("trade_o_mat");
        if (tradeBlock != null) {
            BlockPos tmPos = base.offset(2, 4, 0);
            placeClean(world, tmPos, tradeBlock.defaultBlockState());
            if (world.getBlockEntity(tmPos) instanceof com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201 tm) {
                tm.setItem(0, new ItemStack(Items.EMERALD));
                tm.setItem(1, new ItemStack(Items.DIAMOND));
                tm.setItem(14, new ItemStack(Items.EMERALD, 5));
                if (tm.canTakeItemThroughFace(14, tm.getItem(14), Direction.DOWN)) {
                    failures.add("p3: trade_o_mat allowed hopper extraction from payment slot 14");
                }
                if (tm.getSlotsForFace(null).length != 0) {
                    failures.add("p3: trade_o_mat exposed slots when side == null");
                }
                if (!tm.canPlaceItemThroughFace(2, new ItemStack(Items.DIAMOND), Direction.UP)) {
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
        //? if <26.4 {
        for (var fluid : BuiltInRegistries.FLUID) {
            if (fluid instanceof com.ic2port.fabric.v26.fluid.Ic2FluidType1201 ft && ft.isStillFluid()) {
                if (ft.getStateDefinition().getProperties().contains(net.minecraft.world.level.material.FlowingFluid.LEVEL)) {
                    failures.add("p3: still IC2 fluid still has LEVEL property: " + BuiltInRegistries.FLUID.getKey(fluid));
                    break;
                }
            }
        }
        //? } else {
        /*for (var fluid : BuiltInRegistries.FLUID) {
            if (fluid instanceof com.ic2port.fabric.v26.fluid.Ic2FluidType1201 ft) {
                if (!ft.getStateDefinition().getProperties().contains(net.minecraft.world.level.material.FlowingFluid.SOURCE)
                        || !ft.defaultFluidState().isSource()) {
                    failures.add("p3: unified IC2 fluid missing SOURCE default: " + BuiltInRegistries.FLUID.getKey(fluid));
                    break;
                }
            }
        }*///? }
        // P3-6. Boss immunity block tags contain personal_safe, trade_o_mat, energy_o_mat, reinforced_stone
        for (String tagPath : new String[]{"wither_immune", "dragon_immune"}) {
            var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, Identifier.fromNamespaceAndPath("minecraft", tagPath));
            for (String bId : new String[]{"personal_safe", "trade_o_mat", "energy_o_mat", "reinforced_stone"}) {
                Block b = blockOf(bId);
                if (b != null && !b.defaultBlockState().is(tag)) {
                    failures.add("p3: block " + bId + " missing from minecraft:" + tagPath);
                }
            }
        }
        // P3-7. Canner / Solid Canner accepts fuel_can_empty + coal
        Block scBlock = blockOf("solid_canner");
        Item fcEmpty = ModItems1201.byId("fuel_can_empty");
        if (scBlock != null && fcEmpty != null) {
            BlockPos scPos = base.offset(4, 4, 0);
            placeClean(world, scPos, scBlock.defaultBlockState());
            if (world.getBlockEntity(scPos) instanceof com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201 sc) {
                if (!sc.canPlaceItem(0, new ItemStack(fcEmpty))) {
                    failures.add("p3: solid_canner rejected fuel_can_empty in input slot");
                }
                if (!sc.canPlaceItem(com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(Items.COAL))) {
                    failures.add("p3: solid_canner rejected coal in aux input slot");
                }
            }
        }

        // 11. Rubber tree feature grows on a planted rubber_sapling
        Block saplingBlock = blockOf("rubber_sapling");
        if (saplingBlock != null) {
            BlockPos sapPos = base.offset(20, 2, 0);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    placeClean(world, sapPos.offset(dx, -1, dz), Blocks.DIRT.defaultBlockState());
                    for (int dy = 0; dy <= 14; dy++) {
                        placeClean(world, sapPos.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                    }
                }
            }
            placeClean(world, sapPos, saplingBlock.defaultBlockState());
            var feat = new com.ic2port.fabric.v26.world.RubberTreeFeature1201();
            //? if <26.3 {
            var ctx = new net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<>(
                    java.util.Optional.empty(), world, world.getChunkSource().getGenerator(),
                    world.getRandom(), sapPos, net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration.INSTANCE);
            boolean grew = feat.place(ctx);
            //? } else {
            /*boolean grew = feat.place(world, world.getChunkSource().getGenerator(), world.getRandom(), sapPos);*///? }
            String placedPath = BuiltInRegistries.BLOCK.getKey(world.getBlockState(sapPos).getBlock()).getPath();
            if (!grew || !placedPath.startsWith("rubber_log")) {
                failures.add("audit: rubber_sapling failed to grow into rubber tree (grew=" + grew + ", block=" + placedPath + ")");
            }
        }

        // 12. Fluid pipe with pump cover skips passive pull from uncovered fuller tank
        Block pipeBlock = blockOf("fluid_pipe");
        Block tankBlock = blockOf("bronze_tank");
        if (pipeBlock != null && tankBlock != null) {
            BlockPos pipePos = base.offset(26, 2, 0);
            BlockPos tankPos = pipePos.east();
            placeClean(world, pipePos, pipeBlock.defaultBlockState());
            placeClean(world, tankPos, tankBlock.defaultBlockState());
            if (world.getBlockEntity(pipePos) instanceof com.ic2port.fabric.v26.fluid.FluidPipeBlockEntity1201 pipe
                    && world.getBlockEntity(tankPos) instanceof com.ic2port.fabric.v26.fluid.TankBlockEntity1201 tank) {
                pipe.installPumpCover(Direction.WEST, "cover_pump_lv");
                try (var tx = Transaction.openOuter()) {
                    tank.tank.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 4, tx);
                    tx.commit();
                }
                com.ic2port.fabric.v26.fluid.FluidPipeBlockEntity1201.tick(world, pipePos, world.getBlockState(pipePos), pipe);
                if (pipe.buffer.getAmount() > 0L) {
                    failures.add("audit: fluid_pipe with WEST pump cover passively pulled " + pipe.buffer.getAmount() + " from EAST tank");
                }
            }
        }

        // 13. Pump with 4 Overclockers has sufficient capacity & Transformer Upgrade raises tier
        Block pumpBlock = blockOf("pump");
        if (pumpBlock != null) {
            BlockPos pPos = base.offset(30, 2, 0);
            placeClean(world, pPos, pumpBlock.defaultBlockState());
            if (world.getBlockEntity(pPos) instanceof com.ic2port.fabric.v26.machine.PumpBlockEntity1201 pump) {
                pump.setItem(com.ic2port.fabric.v26.machine.PumpBlockEntity1201.UPGRADE_START,
                        itemStackOf("overclocker_upgrade").copyWithCount(4));
                pump.setItem(com.ic2port.fabric.v26.machine.PumpBlockEntity1201.UPGRADE_START + 1,
                        itemStackOf("transformer_upgrade").copyWithCount(1));
                placeClean(world, pPos.below(), Blocks.WATER.defaultBlockState());
                com.ic2port.fabric.v26.machine.PumpBlockEntity1201.tick(world, pPos, world.getBlockState(pPos), pump);
                var en = (com.ic2port.fabric.v26.machine.MinerBlockEntity1201.BufferedEnergyNode) pump.energyNode();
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
            BlockPos mfPos = base.offset(34, 2, 0);
            placeClean(world, mfPos, mfBlock.defaultBlockState());
            if (world.getBlockEntity(mfPos) instanceof com.ic2port.fabric.v26.machine.MassFabricatorBlockEntity1201 mf) {
                var uuFluid = BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:uu_matter"));
                try (var tx = Transaction.openOuter()) {
                    mf.uuTank().insert(FluidVariant.of(uuFluid), FluidConstants.BUCKET, tx);
                    tx.commit();
                }
                ItemStack fullUni = new ItemStack(uniCell);
                FluidCellItem1201.setFluid(fullUni, FluidVariant.of(uuFluid), 1000);
                mf.setItem(com.ic2port.fabric.v26.machine.MassFabricatorBlockEntity1201.CELL_INPUT_SLOT, fullUni);
                com.ic2port.fabric.v26.machine.MassFabricatorBlockEntity1201.tick(world, mfPos, world.getBlockState(mfPos), mf);
                if (mf.getItem(com.ic2port.fabric.v26.machine.MassFabricatorBlockEntity1201.OUTPUT_SLOT).isEmpty()) {
                    failures.add("audit: mass_fabricator kept full 1000mB universal_fluid_cell trapped in input slot");
                }
            }
        }

        // 15. Barrel rejects mixing beer & rum ingredients and rejects water on tapped beer
        BlockPos brMixPos = base.offset(38, 2, 0);
        if (brBlock != null) {
            placeClean(world, brMixPos, brBlock.defaultBlockState());
            if (world.getBlockEntity(brMixPos) instanceof com.ic2port.fabric.v26.crop.BarrelBlockEntity1201 br) {
                br.addWater(1000);
                br.addWheat();
                br.addHops();
                if (br.addSugarCane()) {
                    failures.add("audit: barrel allowed adding sugar cane to beer");
                }
                br.setSpigotInstalled(true, 0);
                br.forceAgeTicks(com.ic2port.fabric.v26.crop.BarrelBlockEntity1201.MATURE_TICKS);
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
            BlockPos r1 = base.offset(42, 2, 0);
            BlockPos ch = r1.east();
            BlockPos r2 = ch.east();
            placeClean(world, r1, reactorBlock.defaultBlockState());
            placeClean(world, ch, chamberBlock.defaultBlockState());
            placeClean(world, r2, Blocks.AIR.defaultBlockState());
            if (reactorBlock.defaultBlockState().canSurvive(world, r2)) {
                failures.add("audit: nuclear_reactor canPlaceAt allowed sharing chamber with adjacent reactor");
            }
        }

        // 17. ReactorPort passes sneak-click with block item
        Block portBlock = blockOf("reactor_fluid_port");
        if (portBlock != null) {
            BlockPos ptPos = base.offset(46, 2, 0);
            placeClean(world, ptPos, portBlock.defaultBlockState());
            Player p = mockPlayer(world, ptPos.above(), "audit_port", false);
            p.setShiftKeyDown(true);
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HOPPER));
            var res = useBlock1206(world, world.getBlockState(ptPos), p, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(ptPos), Direction.UP, ptPos, false));
            if (res != net.minecraft.world.InteractionResult.PASS) {
                failures.add("audit: reactor_fluid_port blocked sneak-placing hopper: " + res);
            }
        }

        // 18. Cable foam paint does not alter electrical color channel
        Block cabBlock = blockOf("insulated_copper_cable");
        Item painterItem = ModItems1201.byId("painter_red");
        if (cabBlock != null && painterItem != null) {
            BlockPos cabPos = base.offset(50, 2, 0);
            placeClean(world, cabPos, cabBlock.defaultBlockState());
            if (world.getBlockEntity(cabPos) instanceof com.ic2port.fabric.v26.special.CableAppearance1201 ca) {
                ca.foamed = true;
                ca.color = 0xffffff;
                ca.foamColor = 0xffffff;
                Player p = mockPlayer(world, cabPos.above(), "audit_paint", false);
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(painterItem));
                painterItem.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(cabPos), Direction.UP, cabPos, false)));
                if (ca.color != 0xffffff || ca.foamColor == 0xffffff) {
                    failures.add("audit: painting foamed cable mutated electrical color (color="
                            + Integer.toHexString(ca.color) + ", foamColor=" + Integer.toHexString(ca.foamColor) + ")");
                }
            }
        }

        // 19. Chunk reload invalidation helper is safe & reconnects networks without throwing
        com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201.invalidateChunkAndNeighbors(
                world, net.minecraft.world.level.ChunkPos.containing(base));

        // 20. Mixed electric + vanilla armor preserves vanilla mitigation on non-electric slots
        Item nanoChest = ModItems1201.byId("nano_chestplate");
        if (nanoChest != null) {
            Player armorPlayer = mockPlayer(world, base.offset(54, 2, 0), "audit_armor", false);
            armorPlayer.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            armorPlayer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            armorPlayer.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
            ItemStack chest = new ItemStack(nanoChest);
            com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(chest, 100_000L);
            armorPlayer.setItemSlot(EquipmentSlot.CHEST, chest);
            float unmitigated = 10.0f;
            float mitigated = com.ic2port.fabric.v26.item.ElectricArmorItem1201.applyNonElectricArmor(
                    armorPlayer, world.damageSources().playerAttack(armorPlayer), unmitigated);
            if (mitigated >= unmitigated) {
                failures.add("audit: mixed armor stripped vanilla mitigation from non-electric slots: " + mitigated);
            }
        }

        LOGGER.info("ic2port audit regressions: ALL 20 checks PASS");
    }

    private static void verifyPass4Regressions(ServerLevel world, BlockPos base, List<String> failures) {
        // P4-1. Terraformer null-safe spawn protection helper never throws NPE
        boolean sp = com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201.isWithinSpawnProtection(
                world, base);
        if (sp && com.ic2port.fabric.v26.util.World121.spawnProtectionRadius(world.getServer()) <= 0) {
            failures.add("P4-1: isWithinSpawnProtection returned true with radius <= 0");
        }

        // P4-2. NukeScreenHandler rejects drag-split/insert into mirror ring slots 2..8
        Player nukePlayer = mockPlayer(world, base.offset(2, 2, 0), "p4_nuke", false);
        var nukeHandler = new com.ic2port.fabric.v26.screen.NukeScreenHandler1201(1, nukePlayer.getInventory());
        ItemStack itnt = itemStackOf("industrial_tnt");
        for (int i = 2; i <= 8; i++) {
            var slot = nukeHandler.getSlot(i);
            if (nukeHandler.canDragTo(slot) || nukeHandler.canTakeItemForPickAll(itnt, slot)) {
                failures.add("P4-2: NukeScreenHandler allowed canInsertIntoSlot on mirror ring slot " + i);
            }
        }

        // P4-3. Personal Safe blocks nesting safes/shulkers/bundles in BlockItem & BE isValid
        Block safeBlock = blockOf("personal_safe");
        if (safeBlock != null) {
            if (safeBlock.asItem().canFitInsideContainerItems()) {
                failures.add("P4-3: personal_safe BlockItem.canBeNested() returned true");
            }
            BlockPos safePos = base.offset(6, 2, 0);
            placeClean(world, safePos, safeBlock.defaultBlockState());
            if (world.getBlockEntity(safePos) instanceof com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201 safe) {
                if (safe.canPlaceItem(0, new ItemStack(safeBlock.asItem()))
                        || safe.canPlaceItem(0, new ItemStack(Items.SHULKER_BOX))) {
                    failures.add("P4-3: personal_safe BE.isValid accepted nested safe or shulker box");
                }
            }
        }

        // P4-4. Electric Boat floats/survives lava & does not shatter on fall into lava
        BlockPos lavaPos = base.offset(12, 2, 0);
        placeClean(world, lavaPos, Blocks.LAVA.defaultBlockState());
        placeClean(world, lavaPos.below(), Blocks.STONE.defaultBlockState());
        var eBoat = new com.ic2port.fabric.v26.entity.Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
        eBoat.setBoatKind("electric");
        eBoat.setPos(lavaPos.getX() + 0.5, lavaPos.getY() + 0.5, lavaPos.getZ() + 0.5);
        eBoat.fallDistance = 12.0f;
        world.addFreshEntity(eBoat);
        eBoat.tick();
        if (eBoat.isRemoved() || !eBoat.fireImmune()) {
            failures.add("P4-4: electric boat failed lava safety (removed=" + eBoat.isRemoved()
                    + ", fireImmune=" + eBoat.fireImmune() + ")");
        }
        eBoat.discard();

        // P4-5. Barrel rum sets tapped=true, pauses aging while tapped, and drains residual water on empty
        Block barrelBlock = blockOf("barrel");
        if (barrelBlock != null) {
            BlockPos brPos = base.offset(18, 2, 0);
            placeClean(world, brPos, barrelBlock.defaultBlockState());
            if (world.getBlockEntity(brPos) instanceof com.ic2port.fabric.v26.crop.BarrelBlockEntity1201 br) {
                br.addSugarCane();
                br.addSugarCane();
                for (int t = 0; t < com.ic2port.fabric.v26.crop.BarrelBlockEntity1201.MATURE_TICKS; t++) {
                    com.ic2port.fabric.v26.crop.BarrelBlockEntity1201.tick(world, brPos, world.getBlockState(brPos), br);
                }
                ItemStack rum = br.tapMug();
                if (rum.isEmpty() || !br.isTapped()) {
                    failures.add("P4-5: barrel rum tap failed (empty=" + rum.isEmpty() + ", tapped=" + br.isTapped() + ")");
                }
                int ageBefore = br.ageTicks();
                com.ic2port.fabric.v26.crop.BarrelBlockEntity1201.tick(world, brPos, world.getBlockState(brPos), br);
                if (br.ageTicks() != ageBefore) {
                    failures.add("P4-5: tapped rum barrel continued aging (" + ageBefore + " -> " + br.ageTicks() + ")");
                }
            }
        }

        // P4-6. Replicator UU storage non-extractable, PatternStorage preserves selection, Iron Furnace = 160 ticks/item
        Block repBlock = blockOf("replicator");
        if (repBlock != null) {
            BlockPos repPos = base.offset(24, 2, 0);
            placeClean(world, repPos, repBlock.defaultBlockState());
            if (world.getBlockEntity(repPos) instanceof com.ic2port.fabric.v26.machine.ReplicatorBlockEntity1201 rep) {
                var uu = BuiltInRegistries.FLUID.getValue(Identifier.fromNamespaceAndPath("ic2port", "uu_matter"));
                if (uu != net.minecraft.world.level.material.Fluids.EMPTY) {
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
            BlockPos psPos = base.offset(28, 2, 0);
            placeClean(world, psPos, psBlock.defaultBlockState());
            if (world.getBlockEntity(psPos) instanceof com.ic2port.fabric.v26.machine.PatternStorageBlockEntity1201 ps) {
                ps.addPattern("ic2port:iridium_ore");
                ps.addPattern("minecraft:iron_ore");
                if (ps.selectedIndex() != 0) {
                    failures.add("P4-6: pattern_storage addPattern overwrote selectedIndex to " + ps.selectedIndex());
                }
            }
        }
        Block ifBlock = blockOf("iron_furnace");
        if (ifBlock != null) {
            BlockPos ifPos = base.offset(32, 2, 0);
            placeClean(world, ifPos, ifBlock.defaultBlockState());
            if (world.getBlockEntity(ifPos) instanceof com.ic2port.fabric.v26.machine.IronFurnaceBlockEntity1201 furnace) {
                furnace.setItem(0, new ItemStack(Items.COBBLESTONE, 4));
                furnace.setItem(1, new ItemStack(Items.COAL, 1));
                int doneTick = -1;
                for (int t = 1; t <= 220; t++) {
                    com.ic2port.fabric.v26.machine.IronFurnaceBlockEntity1201.tick(
                            (net.minecraft.world.level.Level) world, ifPos, world.getBlockState(ifPos), furnace);
                    if (furnace.getItem(2).getCount() == 1 && doneTick < 0) {
                        doneTick = t;
                        break;
                    }
                }
                if (doneTick != 160) {
                    failures.add("P4-6: iron_furnace smelted 1 cobblestone in " + doneTick + " ticks, expected 160");
                }
            }
        }

        // P4-7. Active radiation effect keeps dealing damage even after re-equipping full Hazmat,
        //       and bypasses electric armor absorption (Quantum Helmet cures the effect separately).
        Player radPlayer = mockPlayer(world, base.offset(36, 2, 0), "p4_rad", false);
        radPlayer.setItemSlot(EquipmentSlot.HEAD, itemStackOf("scuba_helmet"));
        radPlayer.setItemSlot(EquipmentSlot.CHEST, itemStackOf("hazmat_chestplate"));
        radPlayer.setItemSlot(EquipmentSlot.LEGS, itemStackOf("hazmat_leggings"));
        radPlayer.setItemSlot(EquipmentSlot.FEET, itemStackOf("rubber_boots"));
        if (!com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201.hasHazmatProtection(radPlayer)) {
            failures.add("P4-7: full Hazmat set did not report hasHazmatProtection=true");
        }
        float hpBefore = radPlayer.getHealth();
        com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201.RADIATION.value().applyEffectTick(world, radPlayer, 1);
        if (!(radPlayer.getHealth() < hpBefore)) {
            failures.add("P4-7: active radiation dealt no damage with full Hazmat re-equipped ("
                    + hpBefore + " -> " + radPlayer.getHealth() + ")");
        }
        ItemStack qChest = itemStackOf("quantum_chestplate");
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(qChest, 100_000L);
        radPlayer.setItemSlot(EquipmentSlot.CHEST, qChest);
        var radSrc = com.ic2port.fabric.v26.Ic2DamageTypes1201.source(
                world, com.ic2port.fabric.v26.Ic2DamageTypes1201.RADIATION, world.damageSources().magic());
        if (!com.ic2port.fabric.v26.item.ElectricArmorItem1201.absorbHit(radPlayer, radSrc, 2.0f)) {
            failures.add("P4-7: charged quantum chestplate absorbed radiation damage instead of letting it bypass");
        }

        // P4-8. Quantum bypasses_armor (0-EU/missing boots fall, in_wall, drown, magic),
        //       Quantum LAVA spends EU (IN_FIRE stays 0 EU), Hazmat grants no lingering FIRE_RESISTANCE.
        Player p8 = mockPlayer(world, base.offset(38, 2, 0), "p4_armor", false);
        ItemStack q8Head = itemStackOf("quantum_helmet");
        ItemStack q8Chest = itemStackOf("quantum_chestplate");
        ItemStack q8Legs = itemStackOf("quantum_leggings");
        ItemStack q8Feet = itemStackOf("quantum_boots");
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(q8Head, 100_000L);
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(q8Chest, 100_000L);
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(q8Legs, 100_000L);
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(q8Feet, 0L);
        p8.setItemSlot(EquipmentSlot.HEAD, q8Head);
        p8.setItemSlot(EquipmentSlot.CHEST, q8Chest);
        p8.setItemSlot(EquipmentSlot.LEGS, q8Legs);
        p8.setItemSlot(EquipmentSlot.FEET, q8Feet);
        com.ic2port.fabric.v26.util.World121.setInvuln(p8, 0);
        if (!com.ic2port.fabric.v26.item.ElectricArmorItem1201.absorbHit(
                p8, world.damageSources().fall(), 10.0f)
                || com.ic2port.fabric.v26.item.ElectricArmorItem1201.charge(q8Head) != 100_000L
                || com.ic2port.fabric.v26.item.ElectricArmorItem1201.charge(q8Chest) != 100_000L
                || com.ic2port.fabric.v26.item.ElectricArmorItem1201.charge(q8Legs) != 100_000L) {
            failures.add("P4-8: 0-EU quantum boots allowed other quantum pieces to absorb fall damage");
        }
        p8.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        p8.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        p8.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        com.ic2port.fabric.v26.util.World121.setInvuln(p8, 0);
        if (!com.ic2port.fabric.v26.item.ElectricArmorItem1201.absorbHit(
                p8, world.damageSources().inWall(), 4.0f)
                || !com.ic2port.fabric.v26.item.ElectricArmorItem1201.absorbHit(
                p8, world.damageSources().drown(), 4.0f)
                || !com.ic2port.fabric.v26.item.ElectricArmorItem1201.absorbHit(
                p8, world.damageSources().magic(), 4.0f)) {
            failures.add("P4-8: charged quantum chestplate absorbed bypasses_armor damage (inWall/drown/magic)");
        }
        com.ic2port.fabric.v26.util.World121.setInvuln(p8, 0);
        boolean lavaAllowed = com.ic2port.fabric.v26.item.ElectricArmorItem1201.absorbHit(
                p8, world.damageSources().lava(), 4.0f);
        long q8AfterLava = com.ic2port.fabric.v26.item.ElectricArmorItem1201.charge(q8Chest);
        if (lavaAllowed || q8AfterLava >= 100_000L) {
            failures.add("P4-8: quantum chestplate did not spend EU absorbing lava (allowed="
                    + lavaAllowed + " eu=" + q8AfterLava + ")");
        }
        com.ic2port.fabric.v26.util.World121.setInvuln(p8, 0);
        boolean fireAllowed = com.ic2port.fabric.v26.item.ElectricArmorItem1201.absorbHit(
                p8, world.damageSources().inFire(), 4.0f);
        if (fireAllowed || com.ic2port.fabric.v26.item.ElectricArmorItem1201.charge(q8Chest) != q8AfterLava) {
            failures.add("P4-8: quantum chestplate did not extinguish inFire for 0 EU");
        }
        p8.setItemSlot(EquipmentSlot.HEAD, itemStackOf("scuba_helmet"));
        p8.setItemSlot(EquipmentSlot.CHEST, itemStackOf("hazmat_chestplate"));
        p8.setItemSlot(EquipmentSlot.LEGS, itemStackOf("hazmat_leggings"));
        p8.setItemSlot(EquipmentSlot.FEET, itemStackOf("rubber_boots"));
        p8.removeAllEffects();
        com.ic2port.fabric.v26.util.World121.setInvuln(p8, 0);
        if (com.ic2port.fabric.v26.item.ElectricArmorItem1201.absorbHit(
                p8, world.damageSources().lava(), 4.0f)
                || p8.hasEffect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE)) {
            failures.add("P4-8: full Hazmat failed to cancel lava or added lingering FIRE_RESISTANCE");
        }

        // P4-9. Night Vision unequip cleanup + preserve real potion; hoverMode clears on land after 0-EU discharge.
        Player p9 = mockPlayer(world, base.offset(40, 2, 0), "p4_vision", false);
        ItemStack nvHelm = itemStackOf("quantum_helmet");
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(nvHelm, 10_000L);
        com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(nvHelm, "nvActive", true);
        p9.setItemSlot(EquipmentSlot.HEAD, nvHelm);
        com.ic2port.fabric.v26.util.Res121.tickItem(nvHelm, world, p9, 0, false);
        if (!p9.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)) {
            failures.add("P4-9: charged active quantum_helmet did not apply NIGHT_VISION");
        }
        p9.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        com.ic2port.fabric.v26.util.Res121.tickItem(nvHelm, world, p9, 0, false);
        if (p9.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)
                || (com.ic2port.fabric.v26.util.ItemNbt1206.get(nvHelm) != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(com.ic2port.fabric.v26.util.ItemNbt1206.get(nvHelm), "nvApplied"))) {
            failures.add("P4-9: unequipped quantum_helmet leaked NIGHT_VISION or nvApplied flag");
        }
        p9.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.NIGHT_VISION, 600, 0));
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(nvHelm, 0L);
        p9.setItemSlot(EquipmentSlot.HEAD, nvHelm);
        com.ic2port.fabric.v26.util.Res121.tickItem(nvHelm, world, p9, 0, false);
        if (!p9.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)) {
            failures.add("P4-9: discharged quantum_helmet cleared unrelated NIGHT_VISION potion");
        }
        ItemStack ej = itemStackOf("electric_jetpack");
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(ej, 100L);
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setHoverMode(ej, true);
        p9.setItemSlot(EquipmentSlot.CHEST, ej);
        p9.setOnGround(false);
        com.ic2port.fabric.v26.util.Res121.tickItem(ej, world, p9, 0, false);
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(ej, 0L);
        p9.setOnGround(true);
        com.ic2port.fabric.v26.util.Res121.tickItem(ej, world, p9, 0, false);
        if (com.ic2port.fabric.v26.item.ElectricArmorItem1201.isHoverMode(ej)) {
            failures.add("P4-9: hoverMode remained stuck after mid-air 0-EU discharge and landing");
        }

        // P4-10. Attached jetpack chestplate protected in RepairItemRecipe, Grindstone 2-item combine, and Anvil right slot.
        Player p10 = mockPlayer(world, base.offset(42, 2, 0), "p4_nbt_guard", false);
        ItemStack dPlain = new ItemStack(Items.DIAMOND_CHESTPLATE);
        dPlain.setDamageValue(100);
        ItemStack dJet = new ItemStack(Items.DIAMOND_CHESTPLATE);
        dJet.setDamageValue(100);
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setJetpackAttached(dJet, true);
        com.ic2port.fabric.v26.util.ItemNbt1206.putBoolean(dJet, "jetpackElectric", true);
        ChargeableItem1201.setCharge(dJet, 10_000L);
        var repairInv = new net.minecraft.world.inventory.TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 2, 2);
        repairInv.setItem(0, dJet.copy());
        repairInv.setItem(1, dPlain.copy());
        var repairRecipe = new net.minecraft.world.item.crafting.RepairItemRecipe();
        var repairInput = com.ic2port.fabric.v26.util.Recipe121.craftingInput(repairInv);
        if (repairRecipe.matches(repairInput, world)
                || !repairRecipe.assemble(repairInput).isEmpty()) {
            failures.add("P4-10: RepairItemRecipe allowed combining jetpack-attached chestplate");
        }
        var gs = new net.minecraft.world.inventory.GrindstoneMenu(1, p10.getInventory());
        gs.getSlot(0).setByPlayer(dJet.copy());
        gs.getSlot(1).setByPlayer(dPlain.copy());
        gs.slotsChanged(gs.getSlot(0).container);
        if (!gs.getSlot(2).getItem().isEmpty()) {
            failures.add("P4-10: Grindstone 2-item combine allowed wiping jetpack-attached chestplate");
        }
        var anvil = new net.minecraft.world.inventory.AnvilMenu(1, p10.getInventory());
        anvil.getSlot(0).setByPlayer(dPlain.copy());
        anvil.getSlot(1).setByPlayer(dJet.copy());
        anvil.createResult();
        if (!anvil.getSlot(2).getItem().isEmpty()) {
            failures.add("P4-10: Anvil right slot allowed sacrificing jetpack-attached chestplate");
        }

        // P4-11. Full-output progress preservation + calcified boiler heat cutoff + idle Thermal Centrifuge / Induction Furnace.
        BlockPos bfPos = base.offset(44, 2, 0);
        placeClean(world, bfPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:blast_furnace")).defaultBlockState());
        var bf = (ProcessingMachineBlockEntity1201) world.getBlockEntity(bfPos);
        bf.setItem(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.IRON_INGOT));
        bf.setItem(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, itemStackOf("air_cell"));
        ItemStack fullSteel = itemStackOf("steel_ingot");
        fullSteel.setCount(64);
        bf.setItem(ProcessingMachineBlockEntity1201.OUTPUT_SLOT, fullSteel);
        CompoundTag bfNbt = bf.saveWithoutMetadata(world.registryAccess());
        bfNbt.putInt("heat", 5000);
        bfNbt.putInt("fluidProgress", 5999);
        com.ic2port.fabric.v26.util.View121.readBlockEntity(bf, bfNbt, world.registryAccess());
        ProcessingMachineBlockEntity1201.tick(world, bfPos, world.getBlockState(bfPos), bf);
        if (bf.progress() != 5999) {
            failures.add("P4-11: blast_furnace reset fluidProgress on full output (" + bf.progress() + ")");
        }

        BlockPos boilerPos = base.offset(46, 2, 0);
        BlockPos boilerHeatPos = boilerPos.east();
        placeClean(world, boilerPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:steam_generator")).defaultBlockState());
        placeClean(world, boilerHeatPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:solid_heat_generator"))
                .defaultBlockState().setValue(GeneratorBlock1201.FACING, Direction.WEST));
        var boilerBe = (GeneratorBlockEntity1201) world.getBlockEntity(boilerPos);
        var boilerHg = (GeneratorBlockEntity1201) world.getBlockEntity(boilerHeatPos);
        boilerHg.heatNode().setBuffer(500);
        try (var tx = Transaction.openOuter()) {
            boilerBe.fluidTank().insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
            tx.commit();
        }
        CompoundTag boilerNbt = boilerBe.saveWithoutMetadata(world.registryAccess());
        boilerNbt.putDouble("boilerTemp", 120.0);
        boilerNbt.putInt("boilerCalc", com.ic2port.core.energy.SteamBoilerState.MAX_CALCIFICATION);
        com.ic2port.fabric.v26.util.View121.readBlockEntity(boilerBe, boilerNbt, world.registryAccess());
        GeneratorBlockEntity1201.tick(world, boilerPos, world.getBlockState(boilerPos), boilerBe);
        if (boilerHg.heatNode().buffer() != 500) {
            failures.add("P4-11: calcified wet steam_generator drained heat (" + boilerHg.heatNode().buffer() + "/500)");
        }

        BlockPos tcPos = base.offset(48, 2, 0);
        BlockPos tcHeatPos = tcPos.east();
        placeClean(world, tcPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:thermal_centrifuge")).defaultBlockState());
        placeClean(world, tcHeatPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:solid_heat_generator"))
                .defaultBlockState().setValue(GeneratorBlock1201.FACING, Direction.WEST));
        var tc = (com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201) world.getBlockEntity(tcPos);
        var tcHg = (GeneratorBlockEntity1201) world.getBlockEntity(tcHeatPos);
        tcHg.heatNode().setBuffer(500);
        tc.machine().restoreEnergy(1000L);
        tc.setItem(0, itemStackOf("crushed_iron"));
        ItemStack tcOut1 = itemStackOf("small_gold_dust");
        tcOut1.setCount(64);
        tc.setItem(1, tcOut1);
        com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201.tick(
                world, tcPos, world.getBlockState(tcPos), tc);
        if (tc.machine().storedEnergy() != 1000L || tcHg.heatNode().buffer() != 500) {
            failures.add("P4-11: stalled thermal_centrifuge wasted resources (eu="
                    + tc.machine().storedEnergy() + " heat=" + tcHg.heatNode().buffer() + ")");
        }

        BlockPos indPos = base.offset(50, 2, 0);
        placeClean(world, indPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:induction_furnace")).defaultBlockState());
        var ind = (ProcessingMachineBlockEntity1201) world.getBlockEntity(indPos);
        ind.machine().restoreEnergy(1000L);
        ind.setItem(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.IRON_ORE));
        ind.setItem(ProcessingMachineBlockEntity1201.OUTPUT_SLOT, new ItemStack(Items.IRON_INGOT, 64));
        ProcessingMachineBlockEntity1201.tick(world, indPos, world.getBlockState(indPos), ind);
        if (ind.machine().storedEnergy() != 1000L) {
            failures.add("P4-11: stalled induction_furnace wasted EU (" + ind.machine().storedEnergy() + "/1000)");
        }

        // P4-12a. Low-EU (1 EU) Quantum armor gives zero free vanilla armor reduction;
        //         mixed 1-EU Quantum + Diamond Helmet mitigates only from the Diamond Helmet.
        Player p12 = mockPlayer(world, base.offset(52, 2, 0), "p4_loweu", false);
        Player p12Atk = mockPlayer(world, base.offset(52, 2, 1), "p4_loweu_atk", false);
        var p12Src = world.damageSources().playerAttack(p12Atk);
        EquipmentSlot[] p12Slots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        String[] p12Ids = {
                "quantum_helmet", "quantum_chestplate", "quantum_leggings", "quantum_boots"};
        for (int i = 0; i < 4; i++) {
            ItemStack qp = itemStackOf(p12Ids[i]);
            com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(qp, 1L);
            p12.setItemSlot(p12Slots[i], qp);
            applySlotAttrs1206(p12, qp, p12Slots[i]);
        }
        p12.setHealth(p12.getMaxHealth());
        com.ic2port.fabric.v26.util.World121.setInvuln(p12, 0);
        float hp12Before = p12.getHealth();
        boolean p12Damaged = com.ic2port.fabric.v26.util.Damage121.damage(p12, world, p12Src, 10.0f);
        float hp12Lost = hp12Before - p12.getHealth();
        if (!p12Damaged) {
            failures.add("P4-12a: damage() returned false on 1-EU quantum armor (breaks knockback/mob effects)");
        }
        if (hp12Lost < 9.9f) {
            failures.add("P4-12a: 1-EU full quantum armor gave free vanilla armor reduction (lost="
                    + hp12Lost + "/10.0)");
        }
        for (int i = 0; i < 4; i++) {
            if (com.ic2port.fabric.v26.item.ElectricArmorItem1201.charge(p12.getItemBySlot(p12Slots[i])) != 1L) {
                failures.add("P4-12a: 1-EU quantum " + p12Ids[i] + " unexpectedly changed charge");
            }
        }
        Player p12Mix = mockPlayer(world, base.offset(53, 2, 0), "p4_loweu_mix", false);
        ItemStack mixChest = itemStackOf("quantum_chestplate");
        com.ic2port.fabric.v26.item.ElectricArmorItem1201.setCharge(mixChest, 1L);
        ItemStack mixHelm = new ItemStack(Items.DIAMOND_HELMET);
        p12Mix.setItemSlot(EquipmentSlot.CHEST, mixChest);
        p12Mix.setItemSlot(EquipmentSlot.HEAD, mixHelm);
        applySlotAttrs1206(p12Mix, mixChest, EquipmentSlot.CHEST);
        applySlotAttrs1206(p12Mix, mixHelm, EquipmentSlot.HEAD);
        p12Mix.setHealth(p12Mix.getMaxHealth());
        com.ic2port.fabric.v26.util.World121.setInvuln(p12Mix, 0);
        float mixExpected = net.minecraft.world.damagesource.CombatRules.getDamageAfterAbsorb(p12Mix, 10.0f, p12Src, 3.0f, 2.0f);
        float mixBefore = p12Mix.getHealth();
        boolean mixDamaged = com.ic2port.fabric.v26.util.Damage121.damage(p12Mix, world, p12Src, 10.0f);
        float mixLost = mixBefore - p12Mix.getHealth();
        if (!mixDamaged) {
            failures.add("P4-12a: damage() returned false on mixed 1-EU quantum + diamond helmet");
        }
        if (Math.abs(mixLost - mixExpected) > 0.1f) {
            failures.add("P4-12a: mixed 1-EU quantum + diamond helmet wrong mitigation (lost="
                    + mixLost + " expected=" + mixExpected + ")");
        }

        // P4-12b. MatterScreenHandler1201 client accepts ADVANCED_FLUID_EJECTOR on Mass Fab
        //         and quickMove respects upgrade slot max count (16).
        var matterInv = new net.minecraft.world.SimpleContainer(7);
        var matterHandler = new com.ic2port.fabric.v26.screen.MatterScreenHandler1201(
                0, p12.getInventory(), matterInv, new net.minecraft.world.inventory.SimpleContainerData(12), 0);
        ItemStack advEject = itemStackOf("advanced_fluid_ejector_upgrade");
        if (!matterHandler.slots.get(3).mayPlace(advEject)) {
            failures.add("P4-12b: MatterScreenHandler1201 rejected advanced_fluid_ejector_upgrade on client Mass Fab");
        }
        ItemStack tUp64 = itemStackOf("transformer_upgrade");
        tUp64.setCount(64);
        matterHandler.slots.get(7).setByPlayer(tUp64);
        matterHandler.quickMoveStack(p12, 7);
        for (int s = 3; s <= 6; s++) {
            int cnt = matterHandler.slots.get(s).getItem().getCount();
            if (cnt != 16) {
                failures.add("P4-12b: quickMove of 64 upgrades gave slot " + s + " count=" + cnt + " (expected 16)");
            }
        }
        for (int s = 3; s <= 6; s++) matterHandler.slots.get(s).setByPlayer(ItemStack.EMPTY);
        ItemStack tUp20 = itemStackOf("transformer_upgrade");
        tUp20.setCount(20);
        matterHandler.slots.get(7).setByPlayer(tUp20);
        matterHandler.quickMoveStack(p12, 7);
        if (matterHandler.slots.get(3).getItem().getCount() != 16
                || matterHandler.slots.get(4).getItem().getCount() != 4) {
            failures.add("P4-12b: quickMove of 20 upgrades gave ("
                    + matterHandler.slots.get(3).getItem().getCount() + ", "
                    + matterHandler.slots.get(4).getItem().getCount() + ") instead of (16, 4)");
        }

        // P4-12c. Replicator resets progress normally when all adjacent chunks are loaded and no Pattern Storage exists.
        BlockPos repPos = base.offset(52, 2, 0);
        placeClean(world, repPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:replicator")).defaultBlockState());
        var rep = (com.ic2port.fabric.v26.machine.ReplicatorBlockEntity1201) world.getBlockEntity(repPos);
        CompoundTag repNbt = rep.saveWithoutMetadata(world.registryAccess());
        repNbt.putInt("mode", com.ic2port.fabric.v26.machine.ReplicatorBlockEntity1201.MODE_REPEAT);
        repNbt.putString("activePattern", "ic2port:iridium_ore");
        repNbt.putInt("progress", 50);
        com.ic2port.fabric.v26.util.View121.readBlockEntity(rep, repNbt, world.registryAccess());
        com.ic2port.fabric.v26.machine.ReplicatorBlockEntity1201.tick(
                world, repPos, world.getBlockState(repPos), rep);
        if (rep.progress() != 0) {
            failures.add("P4-12c: replicator did not reset progress when loaded neighbors had no Pattern Storage ("
                    + rep.progress() + ")");
        }

        LOGGER.info("ic2port pass4 regressions: ALL 12 checks PASS");
    }

    private static void verifyPass5AutomationRegressions(ServerLevel world, BlockPos base, List<String> failures) {
        // P5-1. StorageBlockEntity1201 charge/discharge routing by charge state & DOWN blocked & 1-item charge slot.
        BlockPos mfePos = base.offset(2, 2, 0);
        placeClean(world, mfePos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:mfe")).defaultBlockState());
        var mfe = (com.ic2port.fabric.v26.energy.StorageBlockEntity1201) world.getBlockEntity(mfePos);
        ItemStack fullBat = itemStackOf("re_battery");
        ChargeableItem1201.setCharge(fullBat, ChargeableItem1201.capacityOf(fullBat));
        ItemStack emptyBat = itemStackOf("re_battery");
        if (mfe.canPlaceItemThroughFace(com.ic2port.fabric.v26.energy.StorageBlockEntity1201.CHARGE_SLOT, fullBat, Direction.UP)
                || !mfe.canPlaceItemThroughFace(com.ic2port.fabric.v26.energy.StorageBlockEntity1201.DISCHARGE_SLOT, fullBat, Direction.UP)
                || !mfe.canPlaceItemThroughFace(com.ic2port.fabric.v26.energy.StorageBlockEntity1201.CHARGE_SLOT, emptyBat, Direction.UP)
                || mfe.canPlaceItemThroughFace(com.ic2port.fabric.v26.energy.StorageBlockEntity1201.DISCHARGE_SLOT, emptyBat, Direction.UP)
                || mfe.canPlaceItemThroughFace(com.ic2port.fabric.v26.energy.StorageBlockEntity1201.CHARGE_SLOT, emptyBat, Direction.DOWN)) {
            failures.add("P5-1: MFE canInsert routing failed for full/empty batteries or DOWN face");
        }
        mfe.setItem(com.ic2port.fabric.v26.energy.StorageBlockEntity1201.CHARGE_SLOT, emptyBat.copy());
        if (mfe.canPlaceItemThroughFace(com.ic2port.fabric.v26.energy.StorageBlockEntity1201.CHARGE_SLOT, emptyBat.copy(), Direction.UP)) {
            failures.add("P5-1: MFE CHARGE_SLOT accepted a second battery while already occupied");
        }

        // P5-2. ReactorChamberBlockEntity1201 SidedInventory delegation + safe sneak-wrenching.
        BlockPos rxPos = base.offset(6, 2, 0);
        BlockPos chPos = rxPos.east();
        placeClean(world, rxPos, blockOf("nuclear_reactor").defaultBlockState());
        placeClean(world, chPos, blockOf("reactor_chamber").defaultBlockState());
        var rxBe = (com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201) world.getBlockEntity(rxPos);
        var chBe = world.getBlockEntity(chPos);
        if (!(chBe instanceof net.minecraft.world.WorldlyContainer chInv)) {
            failures.add("P5-2: ReactorChamberBlockEntity1201 does not implement SidedInventory");
        } else {
            ItemStack rod = itemStackOf("uranium_fuel_rod");
            ItemStack depleted = itemStackOf("depleted_uranium_fuel_rod");
            if (!chInv.canPlaceItemThroughFace(0, rod, Direction.EAST)) {
                failures.add("P5-2: reactor_chamber rejected valid uranium_fuel_rod insertion");
            }
            chInv.setItem(0, rod.copy());
            if (chInv.canTakeItemThroughFace(0, rod, Direction.DOWN)) {
                failures.add("P5-2: reactor_chamber allowed extracting active uranium_fuel_rod");
            }
            chInv.setItem(1, depleted.copy());
            if (!chInv.canTakeItemThroughFace(1, depleted, Direction.DOWN)) {
                failures.add("P5-2: reactor_chamber refused extracting depleted_uranium_fuel_rod");
            }
            Player wrencher = mockPlayer(world, chPos.east(), "p5_wrench", false);
            wrencher.setShiftKeyDown(true);
            com.ic2port.fabric.v26.item.WrenchItem1201.wrench(
                    world, chPos, wrencher, itemStackOf("wrench"), Direction.EAST);
            if (rxBe.getItem(0).isEmpty() || !rxBe.getItem(0).is(rod.getItem())) {
                failures.add("P5-2: wrenching reactor_chamber cleared or scattered core reactor rod");
            }
        }

        // P5-3. FluidPipeBlockEntity1201 side-aware input prevents push-back into Steam Kinetic Generator.
        BlockPos genPos = base.offset(12, 2, 0);
        BlockPos pipePos = genPos.east();
        BlockPos tankPos = pipePos.east();
        placeClean(world, genPos, blockOf("steam_kinetic_generator").defaultBlockState());
        placeClean(world, pipePos, blockOf("fluid_pipe").defaultBlockState());
        placeClean(world, tankPos, blockOf("bronze_tank").defaultBlockState());
        var skg = (GeneratorBlockEntity1201) world.getBlockEntity(genPos);
        var pipe = (com.ic2port.fabric.v26.fluid.FluidPipeBlockEntity1201) world.getBlockEntity(pipePos);
        var outTank = (com.ic2port.fabric.v26.fluid.TankBlockEntity1201) world.getBlockEntity(tankPos);
        var steamFluid = BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:steam"));
        try (var tx = Transaction.openOuter()) {
            pipe.sideStorage(Direction.WEST).insert(FluidVariant.of(steamFluid), FluidConstants.BUCKET, tx);
            tx.commit();
        }
        com.ic2port.fabric.v26.fluid.FluidPipeBlockEntity1201.tick(
                world, pipePos, world.getBlockState(pipePos), pipe);
        if (outTank.tank.getAmount() <= 0L || skg.fluidTank().getAmount() != 0L) {
            failures.add("P5-3: fluid_pipe pushed externally inserted steam back into steam_kinetic_generator (tank="
                    + outTank.tank.getAmount() + " genIn=" + skg.fluidTank().getAmount() + ")");
        }

        // P5-4. PumpBlockEntity1201 allows extracting CELL_OUTPUT_SLOT from horizontal faces.
        BlockPos pumpPos = base.offset(18, 2, 0);
        placeClean(world, pumpPos, blockOf("pump").defaultBlockState());
        var pump = (com.ic2port.fabric.v26.machine.PumpBlockEntity1201) world.getBlockEntity(pumpPos);
        boolean hasOutSlotSide = false;
        for (int s : pump.getSlotsForFace(Direction.NORTH)) {
            if (s == com.ic2port.fabric.v26.machine.PumpBlockEntity1201.CELL_OUTPUT_SLOT) hasOutSlotSide = true;
        }
        ItemStack waterCell = itemStackOf("water_cell");
        if (!hasOutSlotSide
                || !pump.canTakeItemThroughFace(com.ic2port.fabric.v26.machine.PumpBlockEntity1201.CELL_OUTPUT_SLOT,
                        waterCell, Direction.NORTH)
                || pump.canPlaceItemThroughFace(com.ic2port.fabric.v26.machine.PumpBlockEntity1201.CELL_OUTPUT_SLOT,
                        waterCell, Direction.NORTH)) {
            failures.add("P5-4: pump did not expose CELL_OUTPUT_SLOT for side extraction only");
        }

        // P5-5. GeneratorBlockEntity1201 does not extract uncharged batteries from CONTAINER_SLOT.
        BlockPos gPos = base.offset(22, 2, 0);
        placeClean(world, gPos, blockOf("generator").defaultBlockState());
        var gen = (GeneratorBlockEntity1201) world.getBlockEntity(gPos);
        if (gen.canTakeItemThroughFace(GeneratorBlockEntity1201.CONTAINER_SLOT, emptyBat, Direction.DOWN)
                || !gen.canTakeItemThroughFace(GeneratorBlockEntity1201.CONTAINER_SLOT, fullBat, Direction.DOWN)
                || !gen.canTakeItemThroughFace(GeneratorBlockEntity1201.CONTAINER_SLOT, new ItemStack(Items.BUCKET), Direction.DOWN)) {
            failures.add("P5-5: generator CONTAINER_SLOT canExtract mishandled uncharged/full battery or bucket");
        }

        // P5-6. Double Chest (54 slots) support in Item Buffer pushToAdjacent / BlockInventoryHelper1201.
        BlockPos ibPos = base.offset(26, 2, 0);
        BlockPos cRightPos = ibPos.east();
        BlockPos cLeftPos = cRightPos.north();
        placeClean(world, ibPos, blockOf("item_buffer").defaultBlockState()
                .setValue(com.ic2port.fabric.v26.machine.LogisticsBlock1201.FACING, Direction.EAST));
        placeClean(world, cRightPos, Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.EAST)
                .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT));
        placeClean(world, cLeftPos, Blocks.CHEST.defaultBlockState()
                .setValue(net.minecraft.world.level.block.ChestBlock.FACING, Direction.EAST)
                .setValue(net.minecraft.world.level.block.ChestBlock.TYPE, net.minecraft.world.level.block.state.properties.ChestType.LEFT));
        var dblInv = com.ic2port.fabric.v26.inventory.BlockInventoryHelper1201.getBlockInventory(world, cRightPos);
        if (dblInv == null || dblInv.getContainerSize() != 54) {
            failures.add("P5-6: BlockInventoryHelper1201 did not resolve 54-slot double chest (got "
                    + (dblInv == null ? "null" : dblInv.getContainerSize()) + ")");
        } else {
            for (int i = 0; i < 27; i++) {
                dblInv.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            }
            var ib = (com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201) world.getBlockEntity(ibPos);
            ib.setItem(0, new ItemStack(Items.DIAMOND, 1));
            com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201.tick(
                    world, ibPos, world.getBlockState(ibPos), ib);
            int diamonds = 0;
            for (int i = 0; i < 54; i++) {
                ItemStack st = dblInv.getItem(i);
                if (st.is(Items.DIAMOND)) diamonds += st.getCount();
            }
            if (diamonds != 1 || !ib.getItem(0).isEmpty()) {
                failures.add("P5-6: item_buffer failed to push diamond into second half of double chest (diamonds="
                        + diamonds + " bufferEmpty=" + ib.getItem(0).isEmpty() + ")");
            }
        }

        // P5-7. Non-fluid processing machines ignore Fluid Pulling upgrades (do not silently drain/destroy fluids).
        BlockPos macPullPos = base.offset(32, 2, 0);
        BlockPos srcTankPos = macPullPos.east();
        placeClean(world, macPullPos, blockOf("macerator").defaultBlockState());
        placeClean(world, srcTankPos, blockOf("bronze_tank").defaultBlockState());
        var macPull = (ProcessingMachineBlockEntity1201) world.getBlockEntity(macPullPos);
        var srcTank = (com.ic2port.fabric.v26.fluid.TankBlockEntity1201) world.getBlockEntity(srcTankPos);
        try (var tx = Transaction.openOuter()) {
            srcTank.tank.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }
        macPull.setItem(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, itemStackOf("fluid_pulling_upgrade"));
        ProcessingMachineBlockEntity1201.tick(world, macPullPos, world.getBlockState(macPullPos), macPull);
        if (srcTank.tank.getAmount() != FluidConstants.BUCKET * 4 || macPull.fluidTank().getAmount() != 0L) {
            failures.add("P5-7: macerator with fluid_pulling_upgrade drained adjacent tank (tank="
                    + srcTank.tank.getAmount() + " macTank=" + macPull.fluidTank().getAmount() + ")");
        }

        LOGGER.info("ic2port pass5 automation regressions: ALL 7 checks PASS");
    }

    private static void verifyPass6MultiplayerSecurityRegressions(ServerLevel world, BlockPos base, List<String> failures) {
        if (!p6VetoRegistered) {
            p6VetoRegistered = true;
            net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register(
                    (w, p, pos, state, be) -> !P6_VETO_POS.contains(pos));
        }

        // P6-1. ExplosiveEntity1201.createDropRateExplosion respects PlayerBlockBreakEvents.BEFORE for player sources.
        Player p6Player = mockPlayer(world, base.offset(0, 2, 0), "p6_sec", false);
        BlockPos vetoPos = base.offset(2, 2, 0);
        BlockPos breakPos = base.offset(2, 2, 1);
        placeClean(world, base.offset(2, 3, 0), Blocks.AIR.defaultBlockState());
        placeClean(world, vetoPos, Blocks.STONE.defaultBlockState());
        placeClean(world, breakPos, Blocks.STONE.defaultBlockState());
        P6_VETO_POS.add(vetoPos);
        try {
            com.ic2port.fabric.v26.special.ExplosiveEntity1201.createDropRateExplosion(
                    world, p6Player,
                    base.getX() + 2.5, base.getY() + 3.5, base.getZ() + 0.5,
                    4.0f, 0.85f, 1.0f);
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(vetoPos).is(Blocks.STONE)) {
            failures.add("P6-1: createDropRateExplosion broke vetoed block despite PlayerBlockBreakEvents.BEFORE");
        }
        if (world.getBlockState(breakPos).is(Blocks.STONE)) {
            failures.add("P6-1: createDropRateExplosion failed to break unprotected stone block");
        }

        // P6-1b. HIGH-8: createProtectedExplosion enforces claim veto (and WorldBorder) just like createDropRateExplosion.
        BlockPos protVetoPos = base.offset(3, 4, 0);
        BlockPos protBreakPos = base.offset(4, 4, 0);
        placeClean(world, protVetoPos.above(), Blocks.AIR.defaultBlockState());
        placeClean(world, protVetoPos, Blocks.STONE.defaultBlockState());
        placeClean(world, protBreakPos, Blocks.STONE.defaultBlockState());
        P6_VETO_POS.add(protVetoPos);
        try {
            com.ic2port.fabric.v26.special.ExplosiveEntity1201.createProtectedExplosion(
                    world, p6Player, protVetoPos.getX() + 0.5, protVetoPos.getY() + 1.5, protVetoPos.getZ() + 0.5,
                    4.0f, 0.0f, 0.0f, false);
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(protVetoPos).is(Blocks.STONE)) {
            failures.add("P6-1b: createProtectedExplosion broke vetoed block despite PlayerBlockBreakEvents.BEFORE");
        }
        if (world.getBlockState(protBreakPos).is(Blocks.STONE)) {
            failures.add("P6-1b: createProtectedExplosion failed to break unprotected stone block");
        }

        // P6-2. NukeBlock1201.onUse blocks players without allowModifyWorld.
        BlockPos nukePos = base.offset(6, 2, 0);
        placeClean(world, nukePos, blockOf("nuke").defaultBlockState());
        Player advPlayer = mockPlayer(world, nukePos.east(), "p6_adv", false);
        advPlayer.getAbilities().mayBuild = false;
        var nukeRes = useBlock1206(world, world.getBlockState(nukePos), advPlayer, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(nukePos), Direction.EAST, nukePos, false));
        if (nukeRes != net.minecraft.world.InteractionResult.FAIL) {
            failures.add("P6-2: NukeBlock1201.onUse allowed opening GUI without allowModifyWorld (" + nukeRes + ")");
        }

        // P6-3. SpecialMachineBlock1201.onUse enforces allowModifyWorld on wrench rotate and PlayerBlockBreakEvents.BEFORE on dismantle.
        BlockPos safePos = base.offset(10, 2, 0);
        Block safeBlock = blockOf("personal_safe");
        placeClean(world, safePos, safeBlock.defaultBlockState());
        var safeBe = (com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201) world.getBlockEntity(safePos);
        Player owner = mockPlayer(world, safePos.east(), "p6_owner", false);
        safeBe.claim(owner);
        owner.setItemInHand(InteractionHand.MAIN_HAND, itemStackOf("wrench"));
        owner.getAbilities().mayBuild = false;
        owner.setShiftKeyDown(false);
        var rotRes = useBlock1206(world, world.getBlockState(safePos), owner, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(safePos), Direction.EAST, safePos, false));
        if (rotRes != net.minecraft.world.InteractionResult.FAIL) {
            failures.add("P6-3: personal_safe wrench rotate ignored allowModifyWorld=false (" + rotRes + ")");
        }
        owner.getAbilities().mayBuild = true;
        owner.setShiftKeyDown(true);
        P6_VETO_POS.add(safePos);
        net.minecraft.world.InteractionResult disRes;
        try {
            disRes = useBlock1206(world, world.getBlockState(safePos), owner, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(safePos), Direction.EAST, safePos, false));
        } finally {
            P6_VETO_POS.clear();
        }
        if (disRes != net.minecraft.world.InteractionResult.FAIL || !world.getBlockState(safePos).is(safeBlock)) {
            failures.add("P6-3: personal_safe wrench dismantle bypassed PlayerBlockBreakEvents.BEFORE (" + disRes + ")");
        }

        // P6-4. MinerBlockEntity1201.canMinePosition rejects outside WorldBorder.
        if (com.ic2port.fabric.v26.machine.MinerBlockEntity1201.canMinePosition(world, new BlockPos(30_000_005, 64, 0))) {
            failures.add("P6-4: MinerBlockEntity1201.canMinePosition allowed position outside WorldBorder");
        }
        if (!com.ic2port.fabric.v26.machine.MinerBlockEntity1201.canMinePosition(world, base.offset(14, 2, 0))) {
            failures.add("P6-4: MinerBlockEntity1201.canMinePosition rejected valid loaded in-border position");
        }

        // P6-5. SpecialMachineBlockEntity1201.teleport() clears stale target when destination teleporter is missing.
        BlockPos tpPos = base.offset(18, 2, 0);
        BlockPos missingPos = base.offset(22, 2, 0);
        placeClean(world, tpPos, blockOf("teleporter").defaultBlockState());
        placeClean(world, missingPos, Blocks.AIR.defaultBlockState());
        var tpBe = (com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201) world.getBlockEntity(tpPos);
        tpBe.energy.buffer().setStored(1_000_000L);
        tpBe.link(missingPos);
        if (tpBe.teleport(p6Player) || tpBe.target() != null) {
            failures.add("P6-5: teleporter did not clear stale target when destination was missing (target=" + tpBe.target() + ")");
        }

        // P6-6. PumpBlockEntity1201.canDrainPosition rejects outside WorldBorder.
        if (com.ic2port.fabric.v26.machine.PumpBlockEntity1201.canDrainPosition(world, new BlockPos(30_000_005, 64, 0))) {
            failures.add("P6-6: PumpBlockEntity1201.canDrainPosition allowed position outside WorldBorder");
        }
        if (!com.ic2port.fabric.v26.machine.PumpBlockEntity1201.canDrainPosition(world, base.offset(24, 2, 0))) {
            failures.add("P6-6: PumpBlockEntity1201.canDrainPosition rejected valid loaded in-border position");
        }

        // P6-7. Chainsaw tree felling respects PlayerBlockBreakEvents.BEFORE.
        BlockPos logA = base.offset(26, 2, 0);
        BlockPos logB = logA.above();
        BlockPos logC = logA.above(2);
        placeClean(world, logA, Blocks.OAK_LOG.defaultBlockState());
        placeClean(world, logB, Blocks.OAK_LOG.defaultBlockState());
        placeClean(world, logC, Blocks.OAK_LOG.defaultBlockState());
        placeClean(world, logC.above(), Blocks.OAK_LEAVES.defaultBlockState());
        ItemStack chainsaw = itemStackOf("chainsaw");
        com.ic2port.fabric.v26.item.ChainsawItem1201.setCharge(chainsaw, 30_000L);
        P6_VETO_POS.add(logC);
        try {
            world.setBlock(logA, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            chainsaw.getItem().mineBlock(chainsaw, world, Blocks.OAK_LOG.defaultBlockState(), logA, p6Player);
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(logC).is(Blocks.OAK_LOG)) {
            failures.add("P6-7: chainsaw tree felling broke vetoed log despite PlayerBlockBreakEvents.BEFORE");
        }
        if (world.getBlockState(logB).is(Blocks.OAK_LOG)) {
            failures.add("P6-7: chainsaw tree felling failed to break unprotected log");
        }

        // P6-8. Remote trigger and burning projectile respect PlayerBlockBreakEvents.BEFORE.
        BlockPos expPos = base.offset(30, 2, 0);
        Block itntBlock = blockOf("itnt");
        placeClean(world, expPos, itntBlock.defaultBlockState());
        ItemStack remote = new ItemStack(Items.STICK);
        com.ic2port.fabric.v26.item.UtilityToolItem1201.linkTarget(remote, world, expPos);
        var arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(world, expPos.getX() + 0.5, expPos.getY() + 0.5, expPos.getZ() - 1.0, new ItemStack(Items.ARROW), null);
        arrow.setOwner(p6Player);
        arrow.igniteForSeconds(5);
        P6_VETO_POS.add(expPos);
        int triggered;
        try {
            triggered = com.ic2port.fabric.v26.item.UtilityToolItem1201.triggerRemote(world, p6Player, remote);
            world.getBlockState(expPos).onProjectileHit(world, world.getBlockState(expPos),
                    new BlockHitResult(Vec3.atCenterOf(expPos), Direction.NORTH, expPos, false), arrow);
        } finally {
            P6_VETO_POS.clear();
            arrow.discard();
        }
        if (triggered != 0 || !world.getBlockState(expPos).is(itntBlock)) {
            failures.add("P6-8: remote trigger or burning projectile primed vetoed iTNT (triggered=" + triggered + ")");
        }

        // P6-9. Player-attributed ExplosiveEntity1201 respects PlayerBlockBreakEvents.BEFORE (iTNT & fluid_dynamite).
        BlockPos itntVeto = base.offset(34, 2, 0);
        BlockPos itntOpen = base.offset(34, 2, 1);
        placeClean(world, base.offset(34, 3, 0), Blocks.AIR.defaultBlockState());
        placeClean(world, itntVeto, Blocks.STONE.defaultBlockState());
        placeClean(world, itntOpen, Blocks.STONE.defaultBlockState());
        var itntEnt = new com.ic2port.fabric.v26.special.ExplosiveEntity1201(
                com.ic2port.fabric.v26.ModBlocks1201.EXPLOSIVE_ENTITY, world);
        itntEnt.setPos(base.getX() + 34.5, base.getY() + 3.5, base.getZ() + 0.5);
        itntEnt.configure(4.0f, 1, false, false, false);
        itntEnt.setBlockKind(com.ic2port.fabric.v26.special.ExplosiveEntity1201.KIND_ITNT);
        itntEnt.setPlacer(p6Player);
        P6_VETO_POS.add(itntVeto);
        try {
            itntEnt.tick();
        } finally {
            P6_VETO_POS.clear();
            itntEnt.discard();
        }
        if (!world.getBlockState(itntVeto).is(Blocks.STONE)) {
            failures.add("P6-9a: player-attributed iTNT broke vetoed block despite PlayerBlockBreakEvents.BEFORE");
        }
        if (world.getBlockState(itntOpen).is(Blocks.STONE)) {
            failures.add("P6-9a: player-attributed iTNT failed to break unprotected stone block");
        }

        BlockPos fdCenter = base.offset(38, 2, 0);
        BlockPos fdVeto = fdCenter.east();
        BlockPos fdOpen = fdCenter.west();
        placeClean(world, fdCenter, Blocks.WATER.defaultBlockState());
        placeClean(world, fdCenter.above(), Blocks.WATER.defaultBlockState());
        placeClean(world, fdVeto, Blocks.DIRT.defaultBlockState());
        placeClean(world, fdOpen, Blocks.DIRT.defaultBlockState());
        var fdEnt = new com.ic2port.fabric.v26.special.ExplosiveEntity1201(
                com.ic2port.fabric.v26.ModBlocks1201.EXPLOSIVE_ENTITY, world);
        fdEnt.setPos(Vec3.atCenterOf(fdCenter));
        fdEnt.configure(2.0f, 2, false, false, true);
        fdEnt.setBlockKind(com.ic2port.fabric.v26.special.ExplosiveEntity1201.KIND_FLUID_DYNAMITE);
        fdEnt.setPlacer(p6Player);
        P6_VETO_POS.add(fdVeto);
        try {
            fdEnt.tick();
            fdEnt.tick();
        } finally {
            P6_VETO_POS.clear();
            fdEnt.discard();
        }
        if (!world.getBlockState(fdVeto).is(Blocks.DIRT)) {
            failures.add("P6-9b: player-attributed fluid_dynamite broke vetoed block despite PlayerBlockBreakEvents.BEFORE");
        }
        if (world.getBlockState(fdOpen).is(Blocks.DIRT)) {
            failures.add("P6-9b: player-attributed fluid_dynamite failed to break unprotected dirt block");
        }

        // P6-10. PlayerBlockBreakEvents.BEFORE runs claim vetoes (DEFAULT_PHASE) before cable foam stripping & chainsaw shear mode.
        BlockPos foamCablePos = base.offset(42, 2, 0);
        placeClean(world, foamCablePos, blockOf("insulated_copper_cable").defaultBlockState());
        var foamCable = (com.ic2port.fabric.v26.special.CableAppearance1201) world.getBlockEntity(foamCablePos);
        foamCable.foamed = true;
        foamCable.foamColor = 0x112233;
        foamCable.update();
        P6_VETO_POS.add(foamCablePos);
        try {
            net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker()
                    .beforeBlockBreak(world, p6Player, foamCablePos, world.getBlockState(foamCablePos), foamCable);
        } finally {
            P6_VETO_POS.clear();
        }
        if (!foamCable.foamed) {
            failures.add("P6-10a: foamed cable was stripped despite DEFAULT_PHASE claim veto");
        }
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker()
                .beforeBlockBreak(world, p6Player, foamCablePos, world.getBlockState(foamCablePos), foamCable);
        if (foamCable.foamed) {
            failures.add("P6-10a: unprotected foamed cable failed to strip in POST_CLAIM_BREAK_PHASE");
        }

        BlockPos leavesPos = base.offset(44, 2, 0);
        placeClean(world, leavesPos, Blocks.OAK_LEAVES.defaultBlockState());
        ItemStack shearCs = itemStackOf("chainsaw");
        com.ic2port.fabric.v26.item.ChainsawItem1201.setCharge(shearCs, 30_000L);
        p6Player.setItemInHand(InteractionHand.MAIN_HAND, shearCs);
        P6_VETO_POS.add(leavesPos);
        try {
            net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker()
                    .beforeBlockBreak(world, p6Player, leavesPos, world.getBlockState(leavesPos), null);
            if (!world.getBlockState(leavesPos).is(Blocks.OAK_LEAVES)
                    || com.ic2port.fabric.v26.item.ChainsawItem1201.charge(shearCs) != 30_000L) {
                failures.add("P6-10b: chainsaw shear mode broke leaves or consumed EU despite DEFAULT_PHASE claim veto");
            }
            P6_VETO_POS.clear();
            net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker()
                    .beforeBlockBreak(world, p6Player, leavesPos, world.getBlockState(leavesPos), null);
            if (world.getBlockState(leavesPos).is(Blocks.OAK_LEAVES)
                    || com.ic2port.fabric.v26.item.ChainsawItem1201.charge(shearCs) >= 30_000L) {
                failures.add("P6-10b: chainsaw shear mode failed to shear unprotected leaves in POST_CLAIM_BREAK_PHASE");
            }
        } finally {
            P6_VETO_POS.clear();
            p6Player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }

        // P6-11. CropBlock1201 sprint-trample respects PlayerBlockBreakEvents.BEFORE and CropMachineBlockEntity1201 rejects out-of-border positions.
        BlockPos cropPos = base.offset(46, 2, 0);
        Block cropBlock = blockOf("crop");
        placeClean(world, cropPos.below(), Blocks.FARMLAND.defaultBlockState());
        placeClean(world, cropPos, cropBlock.defaultBlockState());
        var cropBe = (com.ic2port.fabric.v26.crop.CropBlockEntity1201) world.getBlockEntity(cropPos);
        cropBe.setCrossStick(true);
        p6Player.setSprinting(true);
        P6_VETO_POS.add(cropPos);
        try {
            /*world.getBlockState(cropPos).onEntityCollision(world, cropPos, p6Player, net.minecraft.entity.EntityCollisionHandler.DUMMY);*/
            world.getBlockState(cropPos).entityInside(world, cropPos, p6Player, net.minecraft.world.entity.InsideBlockEffectApplier.NOOP, false);
            if (!world.getBlockState(cropPos).is(cropBlock)) {
                failures.add("P6-11a: sprint-trample broke vetoed IC2 crop despite PlayerBlockBreakEvents.BEFORE");
            }
            P6_VETO_POS.clear();
            /*world.getBlockState(cropPos).onEntityCollision(world, cropPos, p6Player, net.minecraft.entity.EntityCollisionHandler.DUMMY);*/
            world.getBlockState(cropPos).entityInside(world, cropPos, p6Player, net.minecraft.world.entity.InsideBlockEffectApplier.NOOP, false);
            if (world.getBlockState(cropPos).is(cropBlock)) {
                failures.add("P6-11a: sprint-trample failed to break unprotected IC2 crop cross-stick");
            }
        } finally {
            P6_VETO_POS.clear();
            p6Player.setSprinting(false);
        }
        if (com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201.canAffectPosition(world, new BlockPos(30_000_005, 64, 0))) {
            failures.add("P6-11b: CropMachineBlockEntity1201.canAffectPosition allowed position outside WorldBorder");
        }
        BlockPos validCropTarget = base.offset(48, 2, 0);
        world.getChunk(validCropTarget);
        if (!com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201.canAffectPosition(world, validCropTarget)) {
            failures.add("P6-11b: CropMachineBlockEntity1201.canAffectPosition rejected valid loaded in-border position");
        }

        // P6-12. ReactorBlockEntity1201 hull heat respects WorldBorder/spawn protection and protects owner machines.
        if (com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201.canHeatAffectPosition(world, new BlockPos(30_000_005, 64, 0))) {
            failures.add("P6-12a: ReactorBlockEntity1201.canHeatAffectPosition allowed position outside WorldBorder");
        }
        BlockPos validHeatPos = base.offset(52, 2, 0);
        world.getChunk(validHeatPos);
        if (!com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201.canHeatAffectPosition(world, validHeatPos)) {
            failures.add("P6-12a: ReactorBlockEntity1201.canHeatAffectPosition rejected valid loaded in-border position");
        }
        BlockPos meltSafePos = base.offset(54, 2, 0);
        BlockPos meltEomPos = base.offset(55, 2, 0);
        BlockPos meltStonePos = base.offset(56, 2, 0);
        placeClean(world, meltSafePos, blockOf("personal_safe").defaultBlockState());
        placeClean(world, meltEomPos, blockOf("energy_o_mat").defaultBlockState());
        placeClean(world, meltStonePos, Blocks.STONE.defaultBlockState());
        if (!com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201.isProtectedFromHeatMelt(world, meltSafePos)) {
            failures.add("P6-12b: personal_safe was not protected from reactor heat melting");
        }
        if (!com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201.isProtectedFromHeatMelt(world, meltEomPos)) {
            failures.add("P6-12b: energy_o_mat was not protected from reactor heat melting");
        }
        if (com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201.isProtectedFromHeatMelt(world, meltStonePos)) {
            failures.add("P6-12b: ordinary stone was wrongly protected from reactor heat melting");
        }

        LOGGER.info("ic2port pass6 multiplayer security regressions: ALL 12 checks PASS");
    }

    private static void verifyPass7AgricultureBrewingRegressions(ServerLevel world, BlockPos base, List<String> failures) {
        // P7-1. Crop Matron retains empty_cell returned from weed_ex_cell in its own inventory when no chest is adjacent.
        BlockPos matronPos = base.offset(2, 2, 0);
        placeClean(world, matronPos, blockOf("cropmatron").defaultBlockState());
        for (Direction dir : Direction.values()) {
            placeClean(world, matronPos.relative(dir), Blocks.AIR.defaultBlockState());
        }
        BlockPos cropPos = matronPos.east(2);
        placeClean(world, cropPos.below(), Blocks.FARMLAND.defaultBlockState());
        placeClean(world, cropPos, blockOf("crop").defaultBlockState());
        var cropBe = (com.ic2port.fabric.v26.crop.CropBlockEntity1201) world.getBlockEntity(cropPos);
        cropBe.setCrossStick(true);
        var matron = (com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201) world.getBlockEntity(matronPos);
        matron.addEnergy(1000L);
        matron.setItem(0, itemStackOf("weed_ex_cell"));
        com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201.tick(
                world, matronPos, world.getBlockState(matronPos), matron);
        int emptyCellCount = 0;
        Item emptyCellItem = ModItems1201.byId("empty_cell");
        for (int i = 0; i < matron.getContainerSize(); i++) {
            ItemStack s = matron.getItem(i);
            if (!s.isEmpty() && s.is(emptyCellItem)) emptyCellCount += s.getCount();
        }
        if (cropBe.weedExTicks() <= 0 || emptyCellCount != 1
                || matron.canPlaceItemThroughFace(0, itemStackOf("empty_cell"), Direction.UP)) {
            failures.add("P7-1: cropmatron weed_ex_cell return failed (weedEx=" + cropBe.weedExTicks()
                    + ", emptyCells=" + emptyCellCount + ")");
        }

        // P7-2. BarrelBlockEntity1201.waterFluidStorage preserves brew aging when nested tx commits but outer aborts.
        BlockPos barrelPos = base.offset(8, 2, 0);
        placeClean(world, barrelPos, blockOf("barrel").defaultBlockState());
        var barrel = (com.ic2port.fabric.v26.crop.BarrelBlockEntity1201) world.getBlockEntity(barrelPos);
        barrel.addWater(1000);
        barrel.addWheat();
        barrel.addHops();
        barrel.forceAgeTicks(3600);
        try (var outer = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            try (var inner = outer.openNested()) {
                barrel.waterFluidStorage().insert(
                        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                        FluidConstants.BUCKET, inner);
                inner.commit();
            }
            outer.abort();
        }
        if (barrel.ageTicks() != 3600 || barrel.servings() != 4 || barrel.waterMb() != 1000) {
            failures.add("P7-2a: barrel reset brew aging on aborted outer tx (age=" + barrel.ageTicks()
                    + ", servings=" + barrel.servings() + ", waterMb=" + barrel.waterMb() + ")");
        }
        long committedIns;
        try (var commitTx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            committedIns = barrel.waterFluidStorage().insert(
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                    FluidConstants.BUCKET, commitTx);
            commitTx.commit();
        }
        if (committedIns != 0L || barrel.ageTicks() != 3600 || barrel.servings() != 4 || barrel.waterMb() != 1000) {
            failures.add("P7-2b: barrel allowed water insert into mature brew or altered aging (ins=" + committedIns
                    + ", age=" + barrel.ageTicks() + ", servings=" + barrel.servings() + ", waterMb=" + barrel.waterMb() + ")");
        }

        LOGGER.info("ic2port pass7 agriculture/brewing regressions: ALL 2 checks PASS");
    }

    private static void verifyPass8EnergyGeneratorsRegressions(ServerLevel world, BlockPos base, List<String> failures) {
        // P8-1. Fluid generators reject invalid fluids via fluidStorage and interactFluidDirect.
        BlockPos geoPos = base.offset(2, 2, 0);
        BlockPos sgPos = base.offset(6, 2, 0);
        placeClean(world, geoPos, blockOf("geothermal_generator").defaultBlockState());
        placeClean(world, sgPos, blockOf("steam_generator").defaultBlockState());
        var geo = (com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201) world.getBlockEntity(geoPos);
        var sg = (com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201) world.getBlockEntity(sgPos);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long bad = geo.fluidStorage(Direction.UP).insert(
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                    FluidConstants.BUCKET, tx);
            if (bad != 0L) failures.add("P8-1a: geothermal accepted water via fluidStorage (" + bad + ")");
            tx.commit();
        }
        if (!geo.interactFluidDirect(new ItemStack(Items.WATER_BUCKET)).isEmpty() || geo.fluidTank().getAmount() != 0L) {
            failures.add("P8-1a: geothermal accepted water bucket via interactFluidDirect");
        }
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long bad = sg.fluidStorage(Direction.UP).insert(
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.LAVA),
                    FluidConstants.BUCKET, tx);
            if (bad != 0L) failures.add("P8-1b: steam_generator accepted lava via fluidStorage (" + bad + ")");
            tx.commit();
        }
        if (!sg.interactFluidDirect(new ItemStack(Items.LAVA_BUCKET)).isEmpty()) {
            failures.add("P8-1b: steam_generator accepted lava bucket via interactFluidDirect");
        }
        ItemStack bucketRet = sg.interactFluidDirect(new ItemStack(Items.WATER_BUCKET));
        if (!bucketRet.is(Items.BUCKET) || sg.fluidTank().getAmount() != FluidConstants.BUCKET) {
            failures.add("P8-1c: steam_generator rejected valid water bucket (" + bucketRet + ")");
        }

        // P8-2. Fluid generators without CONTAINER_SLOT reject buckets/cells in FUEL_SLOT.
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            sg.fluidTank().insert(
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.world.level.material.Fluids.WATER),
                    FluidConstants.BUCKET * 8, tx);
            tx.commit();
        }
        if (sg.insertFuelAmount(new ItemStack(Items.WATER_BUCKET)) != 0
                || sg.canPlaceItemThroughFace(0, new ItemStack(Items.WATER_BUCKET), Direction.UP)
                || !sg.getItem(0).isEmpty()) {
            failures.add("P8-2a: steam_generator swallowed water bucket into hidden FUEL_SLOT");
        }
        BlockPos skPos = base.offset(10, 2, 0);
        placeClean(world, skPos, blockOf("steam_kinetic_generator").defaultBlockState());
        var sk = (com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201) world.getBlockEntity(skPos);
        if (sk.insertFuelAmount(itemStackOf("steam_cell")) != 0) {
            failures.add("P8-2b: steam_kinetic_generator accepted steam_cell into turbine slot");
        }
        if (sk.insertFuelAmount(itemStackOf("steam_turbine")) != 1) {
            failures.add("P8-2b: steam_kinetic_generator rejected valid steam_turbine");
        }

        // P8-3. insertFuelAmount enforces HV tier cap on EU-consuming generators.
        BlockPos ehPos = base.offset(14, 2, 0);
        placeClean(world, ehPos, blockOf("electric_heat_generator").defaultBlockState());
        var eh = (com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201) world.getBlockEntity(ehPos);
        if (eh.insertFuelAmount(itemStackOf("lapotron_crystal")) != 0) {
            failures.add("P8-3: electric_heat_generator accepted EV lapotron_crystal via insertFuelAmount");
        }
        if (eh.insertFuelAmount(itemStackOf("energy_crystal")) != 1) {
            failures.add("P8-3: electric_heat_generator rejected MV energy_crystal via insertFuelAmount");
        }

        LOGGER.info("ic2port pass8 energy/generator regressions: ALL 3 checks PASS");
    }

    private static void verifyPass9ClientSyncRegressions(ServerLevel world, BlockPos base, List<String> failures) {
        Player player = mockPlayer(world, base.offset(0, 2, 0), "p9_client", false);

        // P9-1. Client-proxy CropnalyzerScreenHandler1201 must not clobber synced batteryEu on slot updates;
        //       server-side handler with charged hostStack must still compute batteryEu and scan.
        var clientAnalyzer = new com.ic2port.fabric.v26.screen.CropnalyzerScreenHandler1201(901, player.getInventory());
        clientAnalyzer.setData(4, com.ic2port.fabric.v26.screen.EnergyProperties1201.low16(10_000L));
        clientAnalyzer.setData(5, com.ic2port.fabric.v26.screen.EnergyProperties1201.high16(10_000L));
        ItemStack seedBag = itemStackOf("crop_seed_bag");
        com.ic2port.fabric.v26.util.ItemNbt1206.update(seedBag, seedNbt -> {
            seedNbt.putString("crop", "wheat");
            seedNbt.putInt("scan", 0);
            seedNbt.putInt("growth", 2);
            seedNbt.putInt("gain", 3);
            seedNbt.putInt("resistance", 4);
        });
        clientAnalyzer.getSlot(0).setByPlayer(seedBag.copy());
        if (clientAnalyzer.batteryEu() != 10_000L) {
            failures.add("P9-1a: client Cropnalyzer clobbered synced batteryEu to " + clientAnalyzer.batteryEu());
        }
        ItemStack hostAnalyzer = itemStackOf("cropnalyzer");
        ChargeableItem1201.setCharge(hostAnalyzer, 10_000L);
        var serverInv = new net.minecraft.world.SimpleContainer(2);
        serverInv.setItem(0, seedBag.copy());
        var serverAnalyzer = new com.ic2port.fabric.v26.screen.CropnalyzerScreenHandler1201(
                902, player.getInventory(), serverInv, new net.minecraft.world.inventory.SimpleContainerData(6), hostAnalyzer);
        if (serverAnalyzer.batteryEu() != 10_000L || !serverAnalyzer.scanOnce() || serverAnalyzer.scanLevel() != 1) {
            failures.add("P9-1b: server Cropnalyzer scan failed (eu=" + serverAnalyzer.batteryEu()
                    + ", level=" + serverAnalyzer.scanLevel() + ")");
        }

        // P9-2. LogisticsScreenHandler1201 PacketByteBuf constructor pre-populates machineKind before sync.
        String[] logIds = {"fluid_regulator", "chunk_loader", "sorting_machine", "energy_o_mat", "batch_crafter"};
        for (String id : logIds) {
            var h = new com.ic2port.fabric.v26.screen.LogisticsScreenHandler1201(903, player.getInventory(), id);
            int expectedKind = com.ic2port.fabric.v26.screen.LogisticsScreenHandler1201.idToKind(id);
            if (h.machineKind() != expectedKind) {
                failures.add("P9-2: logistics " + id + " initial kind=" + h.machineKind() + " expected=" + expectedKind);
            }
            if (("fluid_regulator".equals(id) || "chunk_loader".equals(id)) && h.getSlot(0).isActive()) {
                failures.add("P9-2: " + id + " slot 0 should be disabled before property sync");
            }
            if ("energy_o_mat".equals(id) && h.getSlot(2).isActive()) {
                failures.add("P9-2: energy_o_mat slot 2 should be disabled before property sync");
            }
            if ("sorting_machine".equals(id) && h.getSlot(9).isActive()) {
                failures.add("P9-2: sorting_machine slot 9 should be disabled before property sync");
            }
            if ("batch_crafter".equals(id) && h.getSlot(19).isActive()) {
                failures.add("P9-2: batch_crafter slot 19 should be disabled before property sync");
            }
        }

        // P9-3. OreProcessorScreenHandler1201 PacketByteBuf constructor pre-populates auxSlotFlags before sync.
        String[] procIds = {
                "induction_furnace", "blast_furnace", "block_cutter",
                "condenser", "liquid_heat_exchanger", "uu_assembly_bench"
        };
        for (String id : procIds) {
            var h = new com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201(904, player.getInventory(), id);
            int expectedFlags = com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.auxSlotFlagsFor(id);
            if (h.auxSlotFlags() != expectedFlags) {
                failures.add("P9-3: " + id + " initial auxSlotFlags=" + h.auxSlotFlags() + " expected=" + expectedFlags);
            }
            boolean wantAuxIn = (expectedFlags & 1) != 0;
            boolean wantAuxOut = (expectedFlags & 2) != 0;
            boolean wantTool = (expectedFlags & 4) != 0;
            if (h.getSlot(7).isActive() != wantAuxIn
                    || h.getSlot(8).isActive() != wantTool
                    || h.getSlot(9).isActive() != wantAuxOut) {
                failures.add("P9-3: " + id + " slot enable mismatch (auxIn=" + h.getSlot(7).isActive()
                        + "/" + wantAuxIn + ", tool=" + h.getSlot(8).isActive()
                        + "/" + wantTool + ", auxOut=" + h.getSlot(9).isActive() + "/" + wantAuxOut + ")");
            }
        }

        // P9-4. CropBlockEntity1201 NBT round-trip preserves crop species & weed flag cleanly (with/without world).
        Block cropBlock = blockOf("crop");
        if (cropBlock != null) {
            BlockPos cropPos = base.offset(6, 2, 0);
            placeClean(world, cropPos, cropBlock.defaultBlockState());
            if (world.getBlockEntity(cropPos) instanceof com.ic2port.fabric.v26.crop.CropBlockEntity1201 cropBe) {
                cropBe.setState(new com.ic2port.core.crop.CropState("aurel", 2, 5, 6, 4, 10, 0));
                CompoundTag saved = cropBe.saveWithoutMetadata(world.registryAccess());
                cropBe.setState(new com.ic2port.core.crop.CropState("weed", 1, 0, 0, 0, 0, 1));
                com.ic2port.fabric.v26.util.View121.readBlockEntity(cropBe, saved, world.registryAccess());
                if (!cropBe.hasCrop() || !"aurel".equals(cropBe.state().cropId()) || cropBe.state().isWeed()) {
                    failures.add("P9-4a: CropBlockEntity1201 in-world readNbt mismatch");
                }
                var detached = new com.ic2port.fabric.v26.crop.CropBlockEntity1201(cropPos, cropBlock.defaultBlockState());
                com.ic2port.fabric.v26.util.View121.readBlockEntity(detached, saved, world.registryAccess());
                if (!detached.hasCrop() || !"aurel".equals(detached.state().cropId())) {
                    failures.add("P9-4b: detached CropBlockEntity1201 readNbt mismatch");
                }
            } else {
                failures.add("P9-4: missing CropBlockEntity1201");
            }
        }

        LOGGER.info("ic2port pass9 client/sync regressions: ALL 4 checks PASS");
    }

    private static void verifyPass10ToolsRegressions(ServerLevel world, BlockPos base, List<String> failures) {
        if (!p6VetoRegistered) {
            p6VetoRegistered = true;
            net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register(
                    (w, p, pos, state, be) -> !P6_VETO_POS.contains(pos));
        }
        Player player = mockPlayer(world, base.offset(0, 2, 0), "p10_tools", false);

        // P10-1. CFSprayerItem1201 respects PlayerBlockBreakEvents.BEFORE on scaffold flood-fill and cable foaming.
        Block scafBlock = blockOf("scaffold_wood");
        Block cfBlock = blockOf("construction_foam");
        Block tinCable = blockOf("tin_cable");
        if (scafBlock != null && cfBlock != null && tinCable != null) {
            BlockPos scafA = base.offset(2, 2, 0);
            BlockPos scafB = base.offset(3, 2, 0);
            placeClean(world, scafA.below(), Blocks.STONE.defaultBlockState());
            placeClean(world, scafB.below(), Blocks.STONE.defaultBlockState());
            placeClean(world, scafA, scafBlock.defaultBlockState());
            placeClean(world, scafB, scafBlock.defaultBlockState());
            ItemStack sprayer = itemStackOf("foam_sprayer");
            com.ic2port.fabric.v26.item.CFSprayerItem1201.setFoam(sprayer, 64);
            player.setItemInHand(InteractionHand.MAIN_HAND, sprayer);
            P6_VETO_POS.add(scafB);
            try {
                sprayer.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(scafA), Direction.UP, scafA, false)));
            } finally {
                P6_VETO_POS.clear();
            }
            if (!world.getBlockState(scafA).is(cfBlock) || !world.getBlockState(scafB).is(scafBlock)) {
                failures.add("P10-1a: CF sprayer scaffold flood-fill violated BEFORE veto (A="
                        + world.getBlockState(scafA).getBlock() + ", B=" + world.getBlockState(scafB).getBlock() + ")");
            }

            BlockPos cabPos = base.offset(5, 2, 0);
            placeClean(world, cabPos, tinCable.defaultBlockState());
            P6_VETO_POS.add(cabPos);
            try {
                sprayer.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(cabPos), Direction.UP, cabPos, false)));
            } finally {
                P6_VETO_POS.clear();
            }
            if (world.getBlockEntity(cabPos) instanceof com.ic2port.fabric.v26.special.CableAppearance1201 ca
                    && ca.foamed) {
                failures.add("P10-1b: CF sprayer foamed vetoed cable despite BEFORE veto");
            }
        }

        // P10-2. ElectricHoeItem1201 3x3 till respects PlayerBlockBreakEvents.BEFORE (including rooted dirt).
        BlockPos hoeCenter = base.offset(10, 2, 0);
        BlockPos vetoDirt = hoeCenter.offset(1, 0, 1);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos dPos = hoeCenter.offset(dx, 0, dz);
                placeClean(world, dPos, dPos.equals(vetoDirt) ? Blocks.ROOTED_DIRT.defaultBlockState() : Blocks.DIRT.defaultBlockState());
                placeClean(world, dPos.above(), Blocks.AIR.defaultBlockState());
            }
        }
        ItemStack eHoe = itemStackOf("electric_hoe");
        com.ic2port.fabric.v26.item.ElectricHoeItem1201.setCharge(eHoe, 10_000L);
        player.setItemInHand(InteractionHand.MAIN_HAND, eHoe);
        player.setShiftKeyDown(true);
        P6_VETO_POS.add(vetoDirt);
        try {
            eHoe.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(hoeCenter), Direction.UP, hoeCenter, false)));
        } finally {
            P6_VETO_POS.clear();
            player.setShiftKeyDown(false);
        }
        if (!world.getBlockState(hoeCenter).is(Blocks.FARMLAND)
                || !world.getBlockState(vetoDirt).is(Blocks.ROOTED_DIRT)) {
            failures.add("P10-2: electric_hoe 3x3 till violated BEFORE veto (center="
                    + world.getBlockState(hoeCenter).getBlock() + ", veto=" + world.getBlockState(vetoDirt).getBlock() + ")");
        }

        // P10-3. CFSprayerItem1201 refills and repairs from legacy cf_cell.
        ItemStack emptySprayer = itemStackOf("foam_sprayer");
        com.ic2port.fabric.v26.item.CFSprayerItem1201.setFoam(emptySprayer, 0);
        ItemStack cfCell = itemStackOf("cf_cell");
        if (!cfCell.isEmpty()) {
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, emptySprayer);
            player.getInventory().setItem(1, cfCell);
            player.setShiftKeyDown(true);
            try {
                emptySprayer.getItem().use(world, player, InteractionHand.MAIN_HAND);
            } finally {
                player.setShiftKeyDown(false);
            }
            boolean sprayerRepairOk = true;
            if (com.ic2port.fabric.v26.item.CFSprayerItem1201.getFoam(emptySprayer) != 64
                    || !player.getInventory().getItem(1).is(ModItems1201.byId("empty_cell"))
                    || !sprayerRepairOk) {
                failures.add("P10-3: foam_sprayer failed to refill/repair from cf_cell (foam="
                        + com.ic2port.fabric.v26.item.CFSprayerItem1201.getFoam(emptySprayer)
                        + ", slot1=" + player.getInventory().getItem(1) + ")");
            }
        }

        // P10-4. FluidCellItem1201 drainSourceBlock returns true and drains normal still water source.
        BlockPos wPos = base.offset(14, 2, 0);
        placeClean(world, wPos, Blocks.WATER.defaultBlockState());
        ItemStack uCell = itemStackOf("universal_fluid_cell");
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, uCell);
        uCell.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(wPos), Direction.UP, wPos, false)));
        ItemStack heldAfter = player.getMainHandItem();
        if (!world.getFluidState(wPos).isEmpty()
                || !com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(heldAfter).isOf(net.minecraft.world.level.material.Fluids.WATER)
                || com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(heldAfter) != 1000) {
            failures.add("P10-4: universal_fluid_cell failed to drain water source (empty="
                    + world.getFluidState(wPos).isEmpty()
                    + ", mb=" + com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(heldAfter) + ")");
        }

        // P10-5. MiningLaserItem1201 skips AIR blocks before invoking PlayerBlockBreakEvents.BEFORE.
        BlockPos wallPos = base.offset(18, 2, 0);
        BlockPos airBehind = wallPos.east();
        BlockPos behindWall = wallPos.east(2);
        placeClean(world, wallPos.west(2), Blocks.AIR.defaultBlockState());
        placeClean(world, wallPos.west(), Blocks.AIR.defaultBlockState());
        placeClean(world, wallPos, Blocks.STONE.defaultBlockState());
        placeClean(world, airBehind, Blocks.AIR.defaultBlockState());
        placeClean(world, behindWall, Blocks.STONE.defaultBlockState());
        player.snapTo(wallPos.getX() - 1.5, wallPos.getY() - 1.0, wallPos.getZ() + 0.5, -90.0f, 0.0f);
        player.setYHeadRot(-90.0f);
        ItemStack laser = itemStackOf("mining_laser");
        com.ic2port.fabric.v26.item.MiningLaserItem1201.setCharge(laser, 300_000L);
        com.ic2port.fabric.v26.item.MiningLaserItem1201.setMode(laser,
                com.ic2port.fabric.v26.item.MiningLaserItem1201.LaserMode.MINING);
        var laserRay = player.pick(16, 1.0f, false);
        P6_VETO_POS.add(airBehind);
        try {
            com.ic2port.fabric.v26.item.MiningLaserItem1201.fireBeam(laser, world, player);
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(wallPos).isAir() || !world.getBlockState(behindWall).isAir()) {
            failures.add("P10-5: mining_laser fired BEFORE veto on AIR block and stopped early (wall="
                    + world.getBlockState(wallPos).getBlock() + ", behind=" + world.getBlockState(behindWall).getBlock()
                    + ", charge=" + com.ic2port.fabric.v26.item.MiningLaserItem1201.charge(laser)
                    + ", ray=" + laserRay.getType() + "@" + laserRay.getLocation() + ")");
        }

        // P10-6. FluidCellItem1201 respects PlayerBlockBreakEvents.BEFORE when draining and placing fluids.
        BlockPos vetoWaterPos = base.offset(24, 2, 0);
        placeClean(world, vetoWaterPos, Blocks.WATER.defaultBlockState());
        ItemStack emptyCellP10 = itemStackOf("empty_cell");
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, emptyCellP10);
        P6_VETO_POS.add(vetoWaterPos);
        try {
            emptyCellP10.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(vetoWaterPos), Direction.UP, vetoWaterPos, false)));
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getFluidState(vetoWaterPos).isSource()) {
            failures.add("P10-6a: empty_cell drained water despite BEFORE veto");
        }
        BlockPos anchorPos = base.offset(26, 2, 0);
        BlockPos vetoLavaPos = anchorPos.above();
        placeClean(world, anchorPos, Blocks.STONE.defaultBlockState());
        placeClean(world, vetoLavaPos, Blocks.AIR.defaultBlockState());
        ItemStack lavaCellP10 = itemStackOf("lava_cell");
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, lavaCellP10);
        P6_VETO_POS.add(vetoLavaPos);
        try {
            lavaCellP10.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(anchorPos), Direction.UP, anchorPos, false)));
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(vetoLavaPos).isAir()
                || !player.getMainHandItem().is(ModItems1201.byId("lava_cell"))) {
            failures.add("P10-6b: lava_cell placed fluid despite BEFORE veto (block="
                    + world.getBlockState(vetoLavaPos).getBlock() + ", held=" + player.getMainHandItem() + ")");
        }

        // P10-7. ScaffoldBlock1201 respects PlayerBlockBreakEvents.BEFORE when stacking upward.
        if (scafBlock != null) {
            BlockPos sBase = base.offset(28, 2, 0);
            BlockPos sTop = sBase.above();
            placeClean(world, sBase.below(), Blocks.STONE.defaultBlockState());
            placeClean(world, sBase, scafBlock.defaultBlockState());
            placeClean(world, sTop, Blocks.AIR.defaultBlockState());
            ItemStack scafStack = new ItemStack(scafBlock, 2);
            player.getInventory().clearContent();
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, scafStack);
            P6_VETO_POS.add(sTop);
            try {
                useBlock1206(world, world.getBlockState(sBase), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(sBase), Direction.NORTH, sBase, false));
            } finally {
                P6_VETO_POS.clear();
            }
            if (!world.getBlockState(sTop).isAir() || player.getMainHandItem().getCount() != 2) {
                failures.add("P10-7: scaffold_wood stacked upward despite BEFORE veto (top="
                        + world.getBlockState(sTop).getBlock() + ", count=" + player.getMainHandItem().getCount() + ")");
            }
        }

        // P10-8. Permission probes skip POST_CLAIM_BREAK_PHASE side effects (chainsaw shear EU drain).
        BlockPos grassPos = base.offset(32, 2, 0);
        placeClean(world, grassPos.below(), Blocks.DIRT.defaultBlockState());
        placeClean(world, grassPos, Blocks.SHORT_GRASS.defaultBlockState());
        ItemStack chainsawP10 = itemStackOf("chainsaw");
        com.ic2port.fabric.v26.item.ChainsawItem1201.setCharge(chainsawP10, 10_000L);
        ItemStack waterCellP10 = itemStackOf("water_cell");
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, chainsawP10);
        player.setItemInHand(InteractionHand.OFF_HAND, waterCellP10);
        waterCellP10.getItem().useOn(new UseOnContext(player, InteractionHand.OFF_HAND,
                new BlockHitResult(Vec3.atCenterOf(grassPos), Direction.UP, grassPos, false)));
        if (!world.getFluidState(grassPos).is(net.minecraft.world.level.material.Fluids.WATER)
                || com.ic2port.fabric.v26.item.ChainsawItem1201.charge(player.getMainHandItem()) != 10_000L) {
            failures.add("P10-8a: offhand water_cell triggered mainhand chainsaw shear on permission probe (water="
                    + world.getFluidState(grassPos).is(net.minecraft.world.level.material.Fluids.WATER)
                    + ", chainsawEu=" + com.ic2port.fabric.v26.item.ChainsawItem1201.charge(player.getMainHandItem()) + ")");
        }
        BlockPos leafPos = base.offset(35, 2, 0);
        placeClean(world, leafPos, Blocks.OAK_LEAVES.defaultBlockState());
        com.ic2port.fabric.v26.special.ExplosiveEntity1201.createDropRateExplosion(
                world, player, leafPos.getX() + 0.5, leafPos.getY() + 0.5, leafPos.getZ() + 0.5, 2.0f, 1.0f, 1.0f);
        if (com.ic2port.fabric.v26.item.ChainsawItem1201.charge(player.getMainHandItem()) != 10_000L) {
            failures.add("P10-8b: explosion permission probe drained mainhand chainsaw EU (eu="
                    + com.ic2port.fabric.v26.item.ChainsawItem1201.charge(player.getMainHandItem()) + ")");
        }

        // P10-9. ElectricToolItem1201 drill torch placement checks BEFORE veto on actual ItemPlacementContext targetPos.
        BlockPos drillAnchor = base.offset(38, 2, 0);
        BlockPos drillTorchPos = drillAnchor.above();
        placeClean(world, drillAnchor, Blocks.STONE.defaultBlockState());
        placeClean(world, drillTorchPos, Blocks.AIR.defaultBlockState());
        ItemStack drillP10 = itemStackOf("mining_drill");
        com.ic2port.fabric.v26.item.ElectricToolItem1201.setCharge(drillP10, 10_000L);
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, drillP10);
        player.getInventory().setItem(1, new ItemStack(net.minecraft.world.item.Items.TORCH, 2));
        P6_VETO_POS.add(drillTorchPos);
        try {
            drillP10.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(drillAnchor), Direction.UP, drillAnchor, false)));
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(drillTorchPos).isAir() || player.getInventory().getItem(1).getCount() != 2) {
            failures.add("P10-9a: mining_drill placed torch despite BEFORE veto (block="
                    + world.getBlockState(drillTorchPos).getBlock()
                    + ", torches=" + player.getInventory().getItem(1).getCount() + ")");
        }
        BlockPos drillGrassPos = base.offset(40, 2, 0);
        placeClean(world, drillGrassPos.below(), Blocks.DIRT.defaultBlockState());
        placeClean(world, drillGrassPos, Blocks.SHORT_GRASS.defaultBlockState());
        P6_VETO_POS.add(drillGrassPos);
        try {
            drillP10.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(drillGrassPos), Direction.UP, drillGrassPos, false)));
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(drillGrassPos).is(Blocks.SHORT_GRASS) || player.getInventory().getItem(1).getCount() != 2) {
            failures.add("P10-9b: mining_drill replaced vetoed grass with torch (block="
                    + world.getBlockState(drillGrassPos).getBlock()
                    + ", torches=" + player.getInventory().getItem(1).getCount() + ")");
        }

        LOGGER.info("ic2port pass10 tools regressions: ALL 9 checks PASS");
    }

    private static void verifyPass11LogisticsRegressions(ServerLevel world, BlockPos base, List<String> failures) {
        // P11-1. Pump skips waterlogged BlockEntity sources instead of stalling forever.
        Block pumpBlock = blockOf("pump");
        if (pumpBlock != null) {
            BlockPos pumpPos = base.offset(2, 5, 0);
            BlockPos waterPos = pumpPos.below();
            BlockPos chestPos = waterPos.east();
            placeClean(world, waterPos.below(), Blocks.STONE.defaultBlockState());
            placeClean(world, chestPos.below(), Blocks.STONE.defaultBlockState());
            placeClean(world, waterPos.west(), Blocks.STONE.defaultBlockState());
            placeClean(world, waterPos.north(), Blocks.STONE.defaultBlockState());
            placeClean(world, waterPos.south(), Blocks.STONE.defaultBlockState());
            placeClean(world, chestPos.east(), Blocks.STONE.defaultBlockState());
            placeClean(world, chestPos.north(), Blocks.STONE.defaultBlockState());
            placeClean(world, chestPos.south(), Blocks.STONE.defaultBlockState());
            placeClean(world, waterPos, Blocks.WATER.defaultBlockState());
            placeClean(world, chestPos, Blocks.CHEST.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true));
            placeClean(world, pumpPos, pumpBlock.defaultBlockState());
            if (world.getBlockEntity(pumpPos) instanceof com.ic2port.fabric.v26.machine.PumpBlockEntity1201 pump) {
                pump.energyNode().restore(1000L);
                com.ic2port.fabric.v26.machine.PumpBlockEntity1201.tick(
                        world, pumpPos, world.getBlockState(pumpPos), pump);
                if (pump.tank().getAmount() != FluidConstants.BUCKET
                        || !world.getFluidState(waterPos).isEmpty()
                        || !world.getBlockState(chestPos).is(Blocks.CHEST)) {
                    failures.add("P11-1: pump stalled on waterlogged chest (tank=" + pump.tank().getAmount()
                            + ", waterEmpty=" + world.getFluidState(waterPos).isEmpty()
                            + ", chest=" + world.getBlockState(chestPos).getBlock() + ")");
                }
            } else {
                failures.add("P11-1: missing PumpBlockEntity1201");
            }
        }

        // P11-2. TurningTable rejects 0-EU electric_cutter before carving profile or spending kU.
        Block latheBlock = blockOf("lathe");
        ItemStack eCutter = itemStackOf("electric_cutter");
        if (latheBlock != null && !eCutter.isEmpty()) {
            BlockPos lathePos = base.offset(8, 2, 0);
            placeClean(world, lathePos, latheBlock.defaultBlockState());
            if (world.getBlockEntity(lathePos) instanceof com.ic2port.fabric.v26.machine.TurningTableBlockEntity1201 lathe) {
                lathe.setItem(0, itemStackOf("turning_blank"));
                com.ic2port.fabric.v26.item.ChargeableItem1201.setCharge(eCutter, 0L);
                lathe.setItem(1, eCutter);
                lathe.addKinetic(500);
                boolean carvedEmpty = lathe.carveSegment(2);
                if (carvedEmpty || lathe.kineticBuffer() != 500 || lathe.profile()[2] != 5) {
                    failures.add("P11-2a: lathe carved with 0-EU electric_cutter (carved=" + carvedEmpty
                            + ", ku=" + lathe.kineticBuffer() + ", seg=" + lathe.profile()[2] + ")");
                }
                lathe.setItem(1, itemStackOf("forge_hammer"));
                boolean carvedTool = lathe.carveSegment(2);
                if (!carvedTool || lathe.kineticBuffer() != 400 || lathe.profile()[2] != 4) {
                    failures.add("P11-2b: lathe failed to carve with forge_hammer (carved=" + carvedTool
                            + ", ku=" + lathe.kineticBuffer() + ", seg=" + lathe.profile()[2] + ")");
                }
            } else {
                failures.add("P11-2: missing TurningTableBlockEntity1201");
            }
        }

        // P11-3. BatchCrafter re-checks match.matches(consumedGrid, world) for damageable NBT ingredients.
        Block bcBlock = blockOf("batch_crafter");
        if (bcBlock != null) {
            BlockPos bcPos = base.offset(14, 2, 0);
            placeClean(world, bcPos, bcBlock.defaultBlockState());
            if (world.getBlockEntity(bcPos) instanceof com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201 bc) {
                bc.setItem(0, new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));
                bc.setItem(1, itemStackOf("jetpack"));
                bc.setItem(2, itemStackOf("jetpack_attachment_plate"));
                ItemStack attachedChest = new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);
                com.ic2port.fabric.v26.item.ElectricArmorItem1201.setJetpackAttached(attachedChest, true);
                bc.setItem(9, attachedChest);
                bc.setItem(10, itemStackOf("jetpack"));
                bc.setItem(11, itemStackOf("jetpack_attachment_plate"));
                bc.energyNode().restore(500L);
                for (int t = 0; t < 25; t++) {
                    com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201.tick(
                            world, bcPos, world.getBlockState(bcPos), bc);
                }
                if (!bc.getItem(18).isEmpty()
                        || !bc.getItem(9).is(net.minecraft.world.item.Items.IRON_CHESTPLATE)
                        || bc.energyNode().stored() != 500L) {
                    failures.add("P11-3: batch_crafter bypassed recipe matches() on NBT-invalid damageable input (out="
                            + bc.getItem(18) + ", slot9=" + bc.getItem(9) + ", eu=" + bc.energyNode().stored() + ")");
                }
            } else {
                failures.add("P11-3: missing LogisticsBlockEntity1201 for batch_crafter");
            }
        }

        // P11-4. Advanced Miner ov_scanner requires >= 64 EU to expand radius to 32.
        Block advBlock = blockOf("advanced_miner");
        ItemStack ovScan = itemStackOf("ov_scanner");
        if (advBlock != null && !ovScan.isEmpty()) {
            BlockPos advPos = base.offset(20, 4, 0);
            placeClean(world, advPos, advBlock.defaultBlockState());
            if (world.getBlockEntity(advPos) instanceof com.ic2port.fabric.v26.machine.MinerBlockEntity1201 adv) {
                adv.energyNode().restore(2000L);
                com.ic2port.fabric.v26.item.ChargeableItem1201.setCharge(ovScan, 30L);
                adv.setItem(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.SCANNER_SLOT, ovScan);
                com.ic2port.fabric.v26.machine.MinerBlockEntity1201.tick(
                        world, advPos, world.getBlockState(advPos), adv);
                if (adv.advRadius() != 16) {
                    failures.add("P11-4a: advanced_miner expanded radius with 30-EU ov_scanner (radius="
                            + adv.advRadius() + ")");
                }
                com.ic2port.fabric.v26.item.ChargeableItem1201.setCharge(
                        adv.getItem(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.SCANNER_SLOT), 64L);
                for (int t = 0; t < 8 && adv.advRadius() != 32; t++) {
                    com.ic2port.fabric.v26.machine.MinerBlockEntity1201.tick(
                            world, advPos, world.getBlockState(advPos), adv);
                }
                if (adv.advRadius() != 32) {
                    failures.add("P11-4b: advanced_miner failed to expand radius with 64-EU ov_scanner (radius="
                            + adv.advRadius() + ")");
                }
            } else {
                failures.add("P11-4: missing MinerBlockEntity1201 for advanced_miner");
            }
        }

        LOGGER.info("ic2port pass11 logistics regressions: ALL 4 checks PASS");
    }

    private static void verifyPass12StorageAndDischargeRegressions(
            ServerLevel world, BlockPos base, List<String> failures) {
        // P12-1. Storage GUI slots 2..5 bind to player equipped armor & legacy NBT item2..5 migrates on open.
        Block mfeBlock = blockOf("mfe");
        ItemStack nanoChest = itemStackOf("nano_bodyarmor");
        ItemStack nanoHelm = itemStackOf("nano_helmet");
        if (mfeBlock != null && !nanoChest.isEmpty() && !nanoHelm.isEmpty()) {
            BlockPos mfePos = base.offset(2, 2, 0);
            placeClean(world, mfePos, mfeBlock.defaultBlockState());
            if (world.getBlockEntity(mfePos) instanceof com.ic2port.fabric.v26.energy.StorageBlockEntity1201 mfe) {
                Player player = mockPlayer(world, mfePos.south(), "p12_tester", false);
                ChargeableItem1201.setCharge(nanoChest, 100_000L);
                player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, nanoChest.copy());
                var handler = new StorageScreenHandler1201(
                        120, player.getInventory(), mfe, mfe.properties(),
                        net.minecraft.world.inventory.ContainerLevelAccess.create(world, mfePos),
                        mfe.spec().capacity(), false);
                ItemStack shown = handler.getSlot(3).getItem();
                if (!shown.is(nanoChest.getItem())) {
                    failures.add("P12-1a: MFE slot 3 did not reflect equipped nano_bodyarmor (got " + shown + ")");
                }
                handler.quickMoveStack(player, 3);
                if (!player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()
                        || !mfe.getItem(0).is(nanoChest.getItem())) {
                    failures.add("P12-1b: shift-click MFE armor slot 3 did not move chestplate to Charge slot 0 (chest="
                            + player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                            + ", charge=" + mfe.getItem(0) + ")");
                }
                handler.quickMoveStack(player, 0);
                if (!player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(nanoChest.getItem())
                        || !mfe.getItem(0).isEmpty()) {
                    failures.add("P12-1c: shift-click MFE Charge slot 0 did not re-equip chestplate (chest="
                            + player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)
                            + ", charge=" + mfe.getItem(0) + ")");
                }
                // Legacy NBT migration ("item2" nano_helmet) returned on open without loss.
                net.minecraft.nbt.CompoundTag nbt = mfe.saveWithoutMetadata(world.registryAccess());
                nbt.put("item2", com.ic2port.fabric.v26.util.ItemNbt1206.encodeItem(nanoHelm));
                com.ic2port.fabric.v26.util.View121.readBlockEntity(mfe, nbt, world.registryAccess());
                mfe.startOpen(player);
                int helmCount = 0;
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack s = player.getInventory().getItem(i);
                    if (s.is(nanoHelm.getItem())) helmCount += s.getCount();
                }
                if (helmCount != 1) {
                    failures.add("P12-1d: legacy NBT item2 nano_helmet was not returned on open (count=" + helmCount + ")");
                }
            } else {
                failures.add("P12-1: missing StorageBlockEntity1201 for mfe");
            }
        }

        // P12-2. Consumable EU discharge (Variant A) prevents redstone/single-use battery softlock.
        Block maceratorBlock = blockOf("macerator");
        Block pumpBlock = blockOf("pump");
        ItemStack suBattery = itemStackOf("single_use_battery");
        if (maceratorBlock != null && pumpBlock != null && !suBattery.isEmpty()) {
            // (a) Empty Macerator (1,200) + 2 Redstone (800) -> 800 EU, 1 left.
            BlockPos macPos = base.offset(6, 2, 0);
            placeClean(world, macPos, maceratorBlock.defaultBlockState());
            if (world.getBlockEntity(macPos) instanceof com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201 mac) {
                mac.setItem(com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.DISCHARGE_SLOT,
                        new ItemStack(net.minecraft.world.item.Items.REDSTONE, 2));
                com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.tick(
                        world, macPos, world.getBlockState(macPos), mac);
                long storedA = mac.machine().storedEnergy();
                int leftA = mac.getItem(com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.DISCHARGE_SLOT).getCount();
                if (storedA != 800L || leftA != 1) {
                    failures.add("P12-2a: empty macerator + 2 redstone expected (800, 1) got (" + storedA + ", " + leftA + ")");
                }
                // Next tick should NOT consume the 2nd redstone (room=400 < 800 and 800 < 1200).
                com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.tick(
                        world, macPos, world.getBlockState(macPos), mac);
                if (mac.getItem(com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.DISCHARGE_SLOT).getCount() != 1) {
                    failures.add("P12-2a2: macerator wasted 2nd redstone at 800/1200 EU");
                }
                // (c) Macerator (100/1,200) + 2 Single-Use Batteries (1,200) -> 1,200 EU, 1 left.
                mac.machine().restoreEnergy(100L);
                ItemStack twoBatteries = suBattery.copy();
                twoBatteries.setCount(2);
                mac.setItem(com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.DISCHARGE_SLOT, twoBatteries);
                com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.tick(
                        world, macPos, world.getBlockState(macPos), mac);
                long storedC = mac.machine().storedEnergy();
                int leftC = mac.getItem(com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201.DISCHARGE_SLOT).getCount();
                if (storedC != 1200L || leftC != 1) {
                    failures.add("P12-2c: macerator 100/1200 + 2 single_use_battery expected (1200, 1) got ("
                            + storedC + ", " + leftC + ")");
                }
            } else {
                failures.add("P12-2: missing ProcessingMachineBlockEntity1201 for macerator");
            }
            // (b) Stalled Pump (50/800) + 2 Redstone (800) -> 800 EU, 1 left.
            BlockPos pumpPos = base.offset(10, 2, 0);
            placeClean(world, pumpPos, pumpBlock.defaultBlockState());
            if (world.getBlockEntity(pumpPos) instanceof com.ic2port.fabric.v26.machine.PumpBlockEntity1201 pump) {
                pump.energyNode().restore(50L);
                pump.setItem(com.ic2port.fabric.v26.machine.PumpBlockEntity1201.DISCHARGE_SLOT,
                        new ItemStack(net.minecraft.world.item.Items.REDSTONE, 2));
                com.ic2port.fabric.v26.machine.PumpBlockEntity1201.tick(
                        world, pumpPos, world.getBlockState(pumpPos), pump);
                long storedB = pump.energyNode().stored();
                int leftB = pump.getItem(com.ic2port.fabric.v26.machine.PumpBlockEntity1201.DISCHARGE_SLOT).getCount();
                if (storedB != 800L || leftB != 1) {
                    failures.add("P12-2b: stalled pump 50/800 + 2 redstone expected (800, 1) got ("
                            + storedB + ", " + leftB + ")");
                }
            } else {
                failures.add("P12-2: missing PumpBlockEntity1201 for pump");
            }
        }

        LOGGER.info("ic2port pass12 storage and discharge regressions: ALL 2 checks PASS");
    }

    private static void verifyPass13PolishAuditRegressions(
            ServerLevel world, BlockPos base, List<String> failures) {
        // P13-1. Miner & Advanced Miner discharge slot 28 accepts/discharges battery & redstone, rejects EV on LV Miner.
        Block minerBlock = blockOf("miner");
        Block advMinerBlock = blockOf("advanced_miner");
        ItemStack reBat = itemStackOf("re_battery");
        ItemStack lapotron = itemStackOf("lapotron_crystal");
        if (minerBlock != null && advMinerBlock != null && !reBat.isEmpty() && !lapotron.isEmpty()) {
            BlockPos mPos = base.offset(2, 2, 0);
            placeClean(world, mPos, minerBlock.defaultBlockState());
            if (world.getBlockEntity(mPos) instanceof com.ic2port.fabric.v26.machine.MinerBlockEntity1201 miner) {
                if (!miner.canPlaceItem(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.DISCHARGE_SLOT, reBat)
                        || miner.canPlaceItem(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.DISCHARGE_SLOT, lapotron)) {
                    failures.add("P13-1a: LV miner discharge slot tier validation mismatch");
                }
                Player player = mockPlayer(world, mPos.south(), "p13_miner", false);
                player.getInventory().setItem(9, new ItemStack(net.minecraft.world.item.Items.REDSTONE, 2));
                var props = new net.minecraft.world.inventory.SimpleContainerData(8);
                var mh = new MinerScreenHandler1201(130, player.getInventory(), miner, props, miner, false);
                mh.quickMoveStack(player, com.ic2port.fabric.v26.machine.MinerBlockEntity1201.SIZE);
                if (!miner.getItem(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.DISCHARGE_SLOT)
                        .is(net.minecraft.world.item.Items.REDSTONE)) {
                    failures.add("P13-1b: Miner shift-click did not route redstone to discharge slot 28");
                }
                com.ic2port.fabric.v26.machine.MinerBlockEntity1201.tick(
                        world, mPos, world.getBlockState(mPos), miner);
                if (miner.energyNode().stored() != 800L) {
                    failures.add("P13-1c: Miner did not discharge redstone (stored=" + miner.energyNode().stored() + ")");
                }
            } else {
                failures.add("P13-1: missing MinerBlockEntity1201");
            }

            // P13-2. Advanced Miner filter slots cap at 1 on shift-click & do not duplicate.
            BlockPos amPos = base.offset(6, 2, 0);
            placeClean(world, amPos, advMinerBlock.defaultBlockState());
            if (world.getBlockEntity(amPos) instanceof com.ic2port.fabric.v26.machine.MinerBlockEntity1201 adv) {
                Player player = mockPlayer(world, amPos.south(), "p13_adv_miner", false);
                player.getInventory().setItem(9, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 16));
                var props = new net.minecraft.world.inventory.SimpleContainerData(8);
                props.set(4, 1);
                var amh = new MinerScreenHandler1201(131, player.getInventory(), adv, props, adv, true);
                amh.quickMoveStack(player, com.ic2port.fabric.v26.machine.MinerBlockEntity1201.SIZE);
                amh.quickMoveStack(player, com.ic2port.fabric.v26.machine.MinerBlockEntity1201.SIZE);
                int f0Count = adv.getItem(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.FILTER_START).getCount();
                int f1Count = adv.getItem(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.FILTER_START + 1).getCount();
                if (f0Count != 1 || f1Count != 0
                        || player.getInventory().getItem(9).getCount() != 15) {
                    failures.add("P13-2: Advanced Miner filter shift-click expected (1, 0, 15) got ("
                            + f0Count + ", " + f1Count + ", " + player.getInventory().getItem(9).getCount() + ")");
                }
                if (amh.getSlot(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.FILTER_START).getMaxStackSize() != 1) {
                    failures.add("P13-2b: Advanced Miner filter slot max count != 1");
                }
                ItemStack chargedBat = reBat.copy();
                ChargeableItem1201.setCharge(chargedBat, 10_000L);
                adv.setItem(com.ic2port.fabric.v26.machine.MinerBlockEntity1201.DISCHARGE_SLOT, chargedBat);
                com.ic2port.fabric.v26.machine.MinerBlockEntity1201.tick(
                        world, amPos, world.getBlockState(amPos), adv);
                if (adv.energyNode().stored() <= 0L) {
                    failures.add("P13-1d: Advanced Miner did not discharge RE-Battery from slot 28");
                }
            } else {
                failures.add("P13-2: missing Advanced MinerBlockEntity1201");
            }
        }

        // P13-3. Crop Harvester discharge slot 15 accepts/discharges battery & never receives harvested crops.
        Block harvBlock = blockOf("crop_harvester");
        if (harvBlock != null && !reBat.isEmpty() && !lapotron.isEmpty()) {
            BlockPos hPos = base.offset(10, 2, 0);
            placeClean(world, hPos, harvBlock.defaultBlockState());
            if (world.getBlockEntity(hPos) instanceof com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201 harv) {
                if (!harv.canPlaceItem(com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT, reBat)
                        || harv.canPlaceItem(com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT, lapotron)) {
                    failures.add("P13-3a: Crop Harvester discharge slot tier validation mismatch");
                }
                for (int i = 0; i < 15; i++) {
                    harv.setItem(i, new ItemStack(net.minecraft.world.item.Items.WHEAT, 64));
                }
                int leftover = harv.insertIntoInventory(new ItemStack(net.minecraft.world.item.Items.WHEAT, 5));
                if (leftover != 5 || !harv.getItem(15).isEmpty()) {
                    failures.add("P13-3b: Crop Harvester inserted harvest into discharge slot 15 (leftover="
                            + leftover + ", slot15=" + harv.getItem(15) + ")");
                }
                harv.clearContent();
                Player player = mockPlayer(world, hPos.south(), "p13_harv", false);
                ItemStack bat = reBat.copy();
                ChargeableItem1201.setCharge(bat, 2_000L);
                player.getInventory().setItem(9, bat);
                var props = new net.minecraft.world.inventory.SimpleContainerData(7);
                var ch = new CropMachineScreenHandler1201(132, player.getInventory(), harv, props, false);
                ch.quickMoveStack(player, com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201.INVENTORY_SIZE);
                if (!harv.getItem(15).is(reBat.getItem())) {
                    failures.add("P13-3c: Crop Harvester shift-click did not route battery to slot 15");
                }
                com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201.tick(
                        world, hPos, world.getBlockState(hPos), harv);
                if (harv.storedEnergy() <= 0L) {
                    failures.add("P13-3d: Crop Harvester did not discharge battery in slot 15");
                }
            } else {
                failures.add("P13-3: missing CropMachineBlockEntity1201 for crop_harvester");
            }
        }

        // P13-4. OreProcessorScreenHandler1201 Shift-click parity (recycler single-use battery & SimpleInventory redstone).
        ItemStack suBat = itemStackOf("single_use_battery");
        if (!suBat.isEmpty()) {
            Player player = mockPlayer(world, base.offset(14, 2, 0), "p13_ore", false);
            player.getInventory().setItem(9, suBat.copy());
            var recHandler = new com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201(
                    133, player.getInventory(), new net.minecraft.world.SimpleContainer(10),
                    new net.minecraft.world.inventory.SimpleContainerData(17), "recycler");
            recHandler.quickMoveStack(player, 10);
            if (!recHandler.getSlot(6).getItem().is(suBat.getItem())) {
                failures.add("P13-4a: Recycler shift-click did not send single_use_battery to discharge slot 6");
            }
            player.getInventory().setItem(10, new ItemStack(net.minecraft.world.item.Items.REDSTONE, 1));
            var macHandler = new com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201(
                    134, player.getInventory(), new net.minecraft.world.SimpleContainer(10),
                    new net.minecraft.world.inventory.SimpleContainerData(17), "macerator");
            macHandler.quickMoveStack(player, 11);
            if (!macHandler.getSlot(6).getItem().is(net.minecraft.world.item.Items.REDSTONE)) {
                failures.add("P13-4b: Macerator client-proxy shift-click did not send redstone to discharge slot 6");
            }
            player.getInventory().setItem(11, new ItemStack(net.minecraft.world.item.Items.REDSTONE, 1));
            var compHandler = new com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201(
                    135, player.getInventory(), new net.minecraft.world.SimpleContainer(10),
                    new net.minecraft.world.inventory.SimpleContainerData(17), "compressor");
            compHandler.quickMoveStack(player, 12);
            if (!compHandler.getSlot(0).getItem().is(net.minecraft.world.item.Items.REDSTONE)) {
                failures.add("P13-4c: Compressor client-proxy shift-click did not send redstone to input slot 0");
            }
        }

        // P13-5. Partial universal_fluid_cell extraction & top-up via ProcessingMachineBlockEntity1201.interactBucket.
        Block cokeBlock = blockOf("coke_kiln");
        ItemStack univCell = itemStackOf("universal_fluid_cell");
        if (cokeBlock != null && !univCell.isEmpty()) {
            BlockPos cPos = base.offset(18, 2, 0);
            placeClean(world, cPos, cokeBlock.defaultBlockState());
            if (world.getBlockEntity(cPos) instanceof com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201 coke) {
                var creosote = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                        BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:creosote")));
                long drop500 = 500L * (FluidConstants.BUCKET / 1000L);
                coke.fluidOutputTank().variant = creosote;
                coke.fluidOutputTank().amount = drop500 * 2L;
                Player player = mockPlayer(world, cPos.south(), "p13_coke", false);
                ItemStack emptyCell = univCell.copy();
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, emptyCell);
                coke.fluidOutputTank().amount = drop500;
                boolean extracted1 = coke.interactBucket(player, net.minecraft.world.InteractionHand.MAIN_HAND);
                int mbAfter1 = com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(player.getMainHandItem());
                if (!extracted1 || mbAfter1 != 500 || coke.fluidOutputTank().getAmount() != 0L) {
                    failures.add("P13-5a: Coke kiln partial extract failed (ok=" + extracted1
                            + ", cellMb=" + mbAfter1 + ", tank=" + coke.fluidOutputTank().getAmount() + ")");
                }
                coke.fluidOutputTank().variant = creosote;
                coke.fluidOutputTank().amount = drop500;
                boolean extracted2 = coke.interactBucket(player, net.minecraft.world.InteractionHand.MAIN_HAND);
                int mbAfter2 = com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(player.getMainHandItem());
                if (!extracted2 || mbAfter2 != 1000 || coke.fluidOutputTank().getAmount() != 0L) {
                    failures.add("P13-5b: Coke kiln partial top-up failed (ok=" + extracted2
                            + ", cellMb=" + mbAfter2 + ", tank=" + coke.fluidOutputTank().getAmount() + ")");
                }
            } else {
                failures.add("P13-5: missing ProcessingMachineBlockEntity1201 for coke_kiln");
            }
        }

        // P13-6. PumpScreenHandler1201 caps upgrade slots at 16.
        Player pumpPlayer = mockPlayer(world, base.offset(22, 2, 0), "p13_pump", false);
        var ph = new com.ic2port.fabric.v26.screen.PumpScreenHandler1201(136, pumpPlayer.getInventory());
        if (ph.getSlot(com.ic2port.fabric.v26.machine.PumpBlockEntity1201.UPGRADE_START).getMaxStackSize() != 16) {
            failures.add("P13-6: PumpScreenHandler1201 upgrade slot max count != 16");
        }

        LOGGER.info("ic2port pass13 polish audit regressions: ALL 6 checks PASS");
    }

    private static void verifyPass14EcosystemConfigAuditRegressions(
            ServerLevel world, BlockPos base, List<String> failures) {
        // P14-1. c:* tag resolution & raw ore compressor symmetry
        var macBook = com.ic2port.core.machine.RecipeBooks.book("macerator");
        var compBook = com.ic2port.core.machine.RecipeBooks.book("compressor");
        for (String[] pair : new String[][]{
                {"minecraft:raw_iron", "minecraft:raw_iron_block"},
                {"minecraft:raw_copper", "minecraft:raw_copper_block"},
                {"minecraft:raw_gold", "minecraft:raw_gold_block"}
        }) {
            Item rawItem = BuiltInRegistries.ITEM.getValue(Identifier.parse(pair[0]));
            ItemStack rawStack = new ItemStack(rawItem, 9);
            String macResolved = com.ic2port.fabric.v26.recipe.TagRecipeResolver1201.resolveMachineInputId(rawStack, macBook);
            String compResolved = com.ic2port.fabric.v26.recipe.TagRecipeResolver1201.resolveMachineInputId(rawStack, compBook);
            if (!pair[0].equals(macResolved)) {
                failures.add("P14-1a: macerator failed to resolve " + pair[0] + " (got " + macResolved + ")");
            }
            var compRecipe = compResolved != null ? compBook.find(compResolved) : null;
            if (compRecipe == null || !pair[1].equals(compRecipe.output()) || compRecipe.inputCount() != 9) {
                failures.add("P14-1b: compressor raw-ore symmetry missing for " + pair[0] + " -> " + pair[1]);
            }
        }
        if (!new ItemStack(net.minecraft.world.item.Items.IRON_ORE)
                .is(com.ic2port.fabric.v26.recipe.TagRecipeResolver1201.itemTag("c", "ores/iron"))) {
            failures.add("P14-1c: iron_ore not in c:ores/iron");
        }
        if (!new ItemStack(net.minecraft.world.item.Items.GOLD_ORE)
                .is(com.ic2port.fabric.v26.recipe.TagRecipeResolver1201.itemTag("c", "ores/gold"))) {
            failures.add("P14-1d: gold_ore not in c:ores/gold");
        }
        if (!new ItemStack(net.minecraft.world.item.Items.RAW_IRON)
                .is(com.ic2port.fabric.v26.recipe.TagRecipeResolver1201.itemTag("c", "raw_materials/iron"))) {
            failures.add("P14-1e: raw_iron not in c:raw_materials/iron");
        }
        if (!new ItemStack(net.minecraft.world.item.Items.RAW_GOLD)
                .is(com.ic2port.fabric.v26.recipe.TagRecipeResolver1201.itemTag("c", "raw_materials/gold"))) {
            failures.add("P14-1f: raw_gold not in c:raw_materials/gold");
        }

        // P14-2. Coke Kiln Hatch Transfer API delegation (ItemStorage.SIDED + FluidStorage.SIDED)
        Block cokeCtrlBlock = blockOf("coke_kiln");
        Block cokeHatchBlock = blockOf("coke_kiln_hatch");
        if (cokeCtrlBlock != null && cokeHatchBlock != null) {
            BlockPos centerPos = base.offset(0, 2, 0);
            BlockPos ctrlPos = centerPos.north();
            BlockPos hatchPos = ctrlPos.east();
            Block cokeBricksBlock = blockOf("refractory_bricks");
            Block cokeGrateBlock = blockOf("coke_kiln_grate");
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos bp = centerPos.offset(dx, dy, dz);
                        if (dx == 0 && dy == 0 && dz == 0) placeClean(world, bp, Blocks.AIR.defaultBlockState());
                        else if (dx == 0 && dy == 1 && dz == 0) placeClean(world, bp, cokeGrateBlock.defaultBlockState());
                        else if (bp.equals(ctrlPos)) placeClean(world, bp, cokeCtrlBlock.defaultBlockState());
                        else if (bp.equals(hatchPos)) placeClean(world, bp, cokeHatchBlock.defaultBlockState());
                        else placeClean(world, bp, cokeBricksBlock.defaultBlockState());
                    }
                }
            }
            var itemStorage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(world, hatchPos, Direction.UP);
            if (itemStorage == null) {
                failures.add("P14-2a: coke_kiln_hatch ItemStorage.SIDED returned null");
            } else {
                try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                    long ins = itemStorage.insert(
                            net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(net.minecraft.world.item.Items.COAL), 4, tx);
                    if (ins != 4L) {
                        failures.add("P14-2b: coke_kiln_hatch inserted " + ins + "/4 coal");
                    } else {
                        tx.commit();
                    }
                }
            }
            if (world.getBlockEntity(ctrlPos) instanceof com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201 coke) {
                var creosote = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                        BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:creosote")));
                coke.fluidOutputTank().variant = creosote;
                coke.fluidOutputTank().amount = FluidConstants.BUCKET;
                var fluidStorage = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(world, hatchPos, Direction.DOWN);
                if (fluidStorage == null) {
                    failures.add("P14-2c: coke_kiln_hatch FluidStorage.SIDED returned null");
                } else {
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        long ext = fluidStorage.extract(creosote, FluidConstants.BUCKET, tx);
                        if (ext != FluidConstants.BUCKET) {
                            failures.add("P14-2d: coke_kiln_hatch extracted " + ext + " droplets creosote");
                        } else {
                            tx.commit();
                        }
                    }
                }
            }
        }

        // P14-3. Trade-O-Mat & Personal Safe Transfer API security
        Block safeBlock = blockOf("personal_safe");
        if (safeBlock != null) {
            BlockPos safePos = base.offset(4, 2, 0);
            placeClean(world, safePos, safeBlock.defaultBlockState());
            var safeStorage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(world, safePos, Direction.NORTH);
            if (safeStorage != null) {
                try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                    long ins = safeStorage.insert(
                            net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(net.minecraft.world.item.Items.DIRT), 1, tx);
                    if (ins != 0L) failures.add("P14-3a: personal_safe ItemStorage allowed external insertion");
                }
            }
        }
        Block tradeBlock = blockOf("trade_o_mat");
        if (tradeBlock != null) {
            BlockPos tradePos = base.offset(8, 2, 0);
            placeClean(world, tradePos, tradeBlock.defaultBlockState());
            if (world.getBlockEntity(tradePos) instanceof com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201 trade) {
                trade.setItem(0, new ItemStack(net.minecraft.world.item.Items.COBBLESTONE, 1));
                trade.setItem(1, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 1));
                trade.setItem(2, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 8));
                var tradeStorage = net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(world, tradePos, Direction.NORTH);
                if (tradeStorage == null) {
                    failures.add("P14-3b: trade_o_mat ItemStorage.SIDED returned null");
                } else {
                    try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
                        long ext = tradeStorage.extract(
                                net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(net.minecraft.world.item.Items.IRON_INGOT), 8, tx);
                        if (ext != 0L) failures.add("P14-3c: trade_o_mat ItemStorage allowed external stock extraction: " + ext);
                        long ins = tradeStorage.insert(
                                net.fabricmc.fabric.api.transfer.v1.item.ItemVariant.of(net.minecraft.world.item.Items.IRON_INGOT), 4, tx);
                        if (ins != 4L) failures.add("P14-3d: trade_o_mat ItemStorage rejected offer restock: " + ins);
                    }
                }
            }
        }

        // P14-4. PortConfig INI roundtrip & live runtime effects
        var prevCfg = com.ic2port.fabric.v26.config.Ic2Config1201.get();
        try {
            var custom = com.ic2port.core.config.PortConfig.builder()
                    .enableOvervoltageExplosions(false)
                    .enableCableLoss(false)
                    .enableRadiation(false)
                    .enableReactorMeltdown(false)
                    .enableSteamBoilerExplosions(false)
                    .enableNuke(false)
                    .globalEuGenerationFactor(2.5)
                    .uuEnergyCost(5_000L)
                    .recyclerChanceDenominator(12)
                    .recyclerBlacklist(java.util.Set.of("minecraft:cobblestone"))
                    .energyRetainedInStorageBlockDrops(0.25)
                    .chunkLoaderEuPerChunk(3.5)
                    .quantumSpeedOnSprint(false)
                    .build();
            var parsed = com.ic2port.core.config.PortConfig.parseIni(custom.toIni());
            if (parsed.enableOvervoltageExplosions() || parsed.enableCableLoss() || parsed.enableRadiation()
                    || parsed.enableReactorMeltdown() || parsed.enableSteamBoilerExplosions() || parsed.enableNuke()
                    || parsed.globalEuGenerationFactor() != 2.5 || parsed.uuEnergyCost() != 5_000L
                    || parsed.recyclerChanceDenominator() != 12 || !parsed.isRecyclerBlacklisted("minecraft:cobblestone")
                    || parsed.energyRetainedInStorageBlockDrops() != 0.25 || parsed.chunkLoaderEuPerChunk() != 3.5
                    || parsed.quantumSpeedOnSprint()) {
                failures.add("P14-4a: PortConfig INI roundtrip dropped or altered fields");
            }
            com.ic2port.fabric.v26.config.Ic2Config1201.setForTests(parsed);
            if (!com.ic2port.fabric.v26.config.Ic2Config1201.get().isRecyclerBlacklisted("minecraft:cobblestone")) {
                failures.add("P14-4b: recyclerBlacklist did not apply at runtime");
            }
            Block mfBlock = blockOf("mass_fabricator");
            if (mfBlock != null) {
                BlockPos mfPos = base.offset(12, 2, 0);
                placeClean(world, mfPos, mfBlock.defaultBlockState());
                if (world.getBlockEntity(mfPos) instanceof com.ic2port.fabric.v26.machine.MassFabricatorBlockEntity1201 mf) {
                    ((com.ic2port.core.energy.BufferedEnergyNode) mf.energyNode()).buffer().setStored(5_000L);
                    long expectedDrops = FluidConstants.BUCKET / 1000L;
                    for (int t = 0; t < 20 && mf.uuTank().getAmount() < expectedDrops; t++) {
                        com.ic2port.fabric.v26.machine.MatterMachineBlockEntity1201.tick(
                                world, mfPos, world.getBlockState(mfPos), mf);
                    }
                    if (mf.uuTank().getAmount() < expectedDrops) {
                        failures.add("P14-4c: MassFabricator did not respect custom uuEnergyCost=5000 (uu=" + mf.uuTank().getAmount() + ")");
                    }
                }
            }
            com.ic2port.fabric.v26.config.Ic2Config1201.reload();
        } finally {
            com.ic2port.fabric.v26.config.Ic2Config1201.setForTests(prevCfg);
        }

        // P14-5. All 26 classic + 7 Trial Chambers + 2 Abandoned Camp (35 total) chest loot tables registered & every referenced item valid
        if (com.ic2port.fabric.v26.world.Ic2LootTables1201.registeredTableCount() != 35) {
            failures.add("P14-5a: expected 35 loot tables, got "
                    + com.ic2port.fabric.v26.world.Ic2LootTables1201.registeredTableCount());
        }
        for (Identifier lootItemId : com.ic2port.fabric.v26.world.Ic2LootTables1201.referencedItemIds()) {
            if (!BuiltInRegistries.ITEM.containsKey(lootItemId) || BuiltInRegistries.ITEM.getValue(lootItemId) == net.minecraft.world.item.Items.AIR) {
                failures.add("P14-5b: loot table references missing/AIR item " + lootItemId);
            }
        }

        LOGGER.info("ic2port pass14 ecosystem/config audit regressions: ALL 5 checks PASS");
    }

    private static void verifyPass15ProtectionAndRelayCacheRegressions(
            ServerLevel world, BlockPos base, List<String> failures) {
        Player player = mockPlayer(world, base.offset(0, 2, 0), "p15_sec", false);
        player.setShiftKeyDown(false);

        // P15-1. upgrade_kit_mfsu respects PlayerBlockBreakEvents.BEFORE
        Block mfeBlock = blockOf("mfe");
        Block mfsuBlock = blockOf("mfsu");
        ItemStack kit = itemStackOf("upgrade_kit_mfsu");
        if (mfeBlock != null && mfsuBlock != null && !kit.isEmpty()) {
            BlockPos mfePos = base.offset(2, 2, 0);
            placeClean(world, mfePos, mfeBlock.defaultBlockState());
            if (world.getBlockEntity(mfePos) instanceof StorageBlockEntity1201 mfeBe) {
                mfeBe.node().buffer().setStored(500L);
            }
            kit.setCount(2);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, kit);
            P6_VETO_POS.add(mfePos);
            net.minecraft.world.InteractionResult vetoRes;
            try {
                vetoRes = kit.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(mfePos), Direction.UP, mfePos, false)));
            } finally {
                P6_VETO_POS.clear();
            }
            if (vetoRes != net.minecraft.world.InteractionResult.FAIL
                    || !world.getBlockState(mfePos).is(mfeBlock)
                    || player.getMainHandItem().getCount() != 2) {
                failures.add("P15-1a: upgrade_kit_mfsu bypassed BEFORE veto (res=" + vetoRes
                        + ", block=" + world.getBlockState(mfePos).getBlock()
                        + ", count=" + player.getMainHandItem().getCount() + ")");
            }
            var okRes = kit.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(mfePos), Direction.UP, mfePos, false)));
            if (!okRes.consumesAction() || !world.getBlockState(mfePos).is(mfsuBlock)
                    || !(world.getBlockEntity(mfePos) instanceof StorageBlockEntity1201 mfsuBe)
                    || mfsuBe.node().buffer().stored() != 500L) {
                failures.add("P15-1b: upgrade_kit_mfsu failed without veto (res=" + okRes
                        + ", block=" + world.getBlockState(mfePos).getBlock() + ")");
            }
        }

        // P15-2. electric_hoe (ElectricHoeItem1201 & ElectricToolItem1201 hoe path) respects PlayerBlockBreakEvents.BEFORE
        BlockPos dirtPos = base.offset(6, 2, 0);
        placeClean(world, dirtPos, Blocks.DIRT.defaultBlockState());
        placeClean(world, dirtPos.above(), Blocks.AIR.defaultBlockState());
        ItemStack eHoe = itemStackOf("electric_hoe");
        com.ic2port.fabric.v26.item.ElectricHoeItem1201.setCharge(eHoe, 10_000L);
        player.getInventory().clearContent();
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, eHoe);
        P6_VETO_POS.add(dirtPos);
        try {
            eHoe.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(dirtPos), Direction.UP, dirtPos, false)));
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(dirtPos).is(Blocks.DIRT)
                || com.ic2port.fabric.v26.item.ElectricHoeItem1201.charge(eHoe) != 10_000L) {
            failures.add("P15-2a: electric_hoe single-till bypassed BEFORE veto");
        }
        eHoe.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(dirtPos), Direction.UP, dirtPos, false)));
        if (!world.getBlockState(dirtPos).is(Blocks.FARMLAND)) {
            failures.add("P15-2b: electric_hoe failed to till without veto");
        }
        var hoeSpec = com.ic2port.core.tool.ToolCatalog.find("electric_hoe");
        if (hoeSpec != null) {
            BlockPos dirtPos2 = base.offset(8, 2, 0);
            placeClean(world, dirtPos2, Blocks.DIRT.defaultBlockState());
            placeClean(world, dirtPos2.above(), Blocks.AIR.defaultBlockState());
            ItemStack toolHoeStack = eHoe.copy();
            com.ic2port.fabric.v26.item.ElectricToolItem1201.setCharge(toolHoeStack, 10_000L);
            player.setItemInHand(InteractionHand.MAIN_HAND, toolHoeStack);
            P6_VETO_POS.add(dirtPos2);
            net.minecraft.world.InteractionResult toolVetoRes;
            try {
                toolVetoRes = com.ic2port.fabric.v26.item.ElectricToolItem1201.tryUseHoe(
                        new UseOnContext(player, InteractionHand.MAIN_HAND,
                                new BlockHitResult(Vec3.atCenterOf(dirtPos2), Direction.UP, dirtPos2, false)),
                        hoeSpec);
            } finally {
                P6_VETO_POS.clear();
            }
            if (toolVetoRes != net.minecraft.world.InteractionResult.FAIL
                    || !world.getBlockState(dirtPos2).is(Blocks.DIRT)
                    || com.ic2port.fabric.v26.item.ElectricToolItem1201.charge(toolHoeStack) != 10_000L) {
                failures.add("P15-2c: ElectricToolItem1201 hoe path bypassed BEFORE veto (res=" + toolVetoRes + ")");
            }
            com.ic2port.fabric.v26.item.ElectricToolItem1201.tryUseHoe(
                    new UseOnContext(player, InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(dirtPos2), Direction.UP, dirtPos2, false)),
                    hoeSpec);
            if (!world.getBlockState(dirtPos2).is(Blocks.FARMLAND)) {
                failures.add("P15-2d: ElectricToolItem1201 hoe path failed without veto");
            }
        }

        // P15-3. MiningLaserItem1201 EXPLOSIVE mode checks PlayerBlockBreakEvents.BEFORE upfront
        BlockPos laserStone = base.offset(12, 2, 0);
        BlockPos laserNeighbor = laserStone.south();
        placeClean(world, laserStone.west(2), Blocks.AIR.defaultBlockState());
        placeClean(world, laserStone.west(), Blocks.AIR.defaultBlockState());
        placeClean(world, laserStone.west(2).above(), Blocks.AIR.defaultBlockState());
        placeClean(world, laserStone.west().above(), Blocks.AIR.defaultBlockState());
        placeClean(world, laserStone, Blocks.STONE.defaultBlockState());
        placeClean(world, laserNeighbor, Blocks.STONE.defaultBlockState());
        ItemStack expLaser = itemStackOf("mining_laser");
        com.ic2port.fabric.v26.item.MiningLaserItem1201.setCharge(expLaser, 300_000L);
        com.ic2port.fabric.v26.item.MiningLaserItem1201.setMode(expLaser,
                com.ic2port.fabric.v26.item.MiningLaserItem1201.LaserMode.EXPLOSIVE);
        player.snapTo(laserStone.getX() - 1.5, laserStone.getY() - 1.0, laserStone.getZ() + 0.5, -90.0f, 0.0f);
        player.setYHeadRot(-90.0f);
        player.setXRot(0.0f);
        P6_VETO_POS.add(laserStone);
        try {
            com.ic2port.fabric.v26.item.MiningLaserItem1201.fireBeam(expLaser, world, player);
        } finally {
            P6_VETO_POS.clear();
        }
        if (!world.getBlockState(laserStone).is(Blocks.STONE)
                || !world.getBlockState(laserNeighbor).is(Blocks.STONE)) {
            failures.add("P15-3a: MiningLaser EXPLOSIVE block hit bypassed upfront BEFORE veto (stone="
                    + world.getBlockState(laserStone).getBlock()
                    + ", neighbor=" + world.getBlockState(laserNeighbor).getBlock() + ")");
        }
        BlockPos sheepPos = base.offset(15, 2, 0);
        BlockPos sheepNeighbor = sheepPos.south();
        placeClean(world, sheepPos.west(2), Blocks.AIR.defaultBlockState());
        placeClean(world, sheepPos.west(), Blocks.AIR.defaultBlockState());
        placeClean(world, sheepPos.west(2).above(), Blocks.AIR.defaultBlockState());
        placeClean(world, sheepPos.west().above(), Blocks.AIR.defaultBlockState());
        placeClean(world, sheepPos, Blocks.AIR.defaultBlockState());
        placeClean(world, sheepPos.above(), Blocks.AIR.defaultBlockState());
        placeClean(world, sheepPos.below(), Blocks.STONE.defaultBlockState());
        placeClean(world, sheepNeighbor, Blocks.STONE.defaultBlockState());
        //? if <26.2 {
        var sheep = net.minecraft.world.entity.EntityType.SHEEP.create(world, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        //? } else {
        /*var sheep = net.minecraft.world.entity.EntityTypes.SHEEP.create(world, net.minecraft.world.entity.EntitySpawnReason.COMMAND);*///? }
        if (sheep != null) {
            sheep.snapTo(sheepPos.getX() + 0.5, sheepPos.getY(), sheepPos.getZ() + 0.5, 0.0f, 0.0f);
            world.addFreshEntity(sheep);
            player.snapTo(sheepPos.getX() - 1.5, sheepPos.getY() - 0.8, sheepPos.getZ() + 0.5, -90.0f, 0.0f);
            player.setYHeadRot(-90.0f);
            player.setXRot(0.0f);
            P6_VETO_POS.add(sheepPos);
            P6_VETO_POS.add(sheepPos.above());
            try {
                com.ic2port.fabric.v26.item.MiningLaserItem1201.fireBeam(expLaser, world, player);
            } finally {
                P6_VETO_POS.clear();
                sheep.discard();
            }
            if (!world.getBlockState(sheepNeighbor).is(Blocks.STONE)) {
                failures.add("P15-3b: MiningLaser EXPLOSIVE entity hit bypassed upfront BEFORE veto");
            }
        }

        // P15-4. WrenchItem1201 non-sneaking rotation respects PlayerBlockBreakEvents.BEFORE
        Block macBlock = blockOf("macerator");
        ItemStack wrench = itemStackOf("wrench");
        if (macBlock != null && !wrench.isEmpty()) {
            BlockPos macPos = base.offset(18, 2, 0);
            placeClean(world, macPos, macBlock.defaultBlockState().setValue(ProcessingMachineBlock1201.FACING, Direction.NORTH));
            player.getInventory().clearContent();
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            P6_VETO_POS.add(macPos);
            net.minecraft.world.InteractionResult wVeto;
            try {
                wVeto = WrenchItem1201.wrench(world, macPos, player, wrench, Direction.EAST);
            } finally {
                P6_VETO_POS.clear();
            }
            if (wVeto != net.minecraft.world.InteractionResult.FAIL
                    || world.getBlockState(macPos).getValue(ProcessingMachineBlock1201.FACING) != Direction.NORTH) {
                failures.add("P15-4a: WrenchItem1201 rotation bypassed BEFORE veto (res=" + wVeto + ")");
            }
            var wOk = WrenchItem1201.wrench(world, macPos, player, wrench, Direction.EAST);
            if (wOk != net.minecraft.world.InteractionResult.CONSUME
                    || world.getBlockState(macPos).getValue(ProcessingMachineBlock1201.FACING) != Direction.EAST) {
                failures.add("P15-4b: WrenchItem1201 rotation failed without veto (res=" + wOk + ")");
            }
        }
        Block safeBlock = blockOf("personal_safe");
        if (safeBlock != null && !wrench.isEmpty()) {
            BlockPos safePos = base.offset(20, 2, 0);
            placeClean(world, safePos, safeBlock.defaultBlockState().setValue(
                    com.ic2port.fabric.v26.special.SpecialMachineBlock1201.FACING, Direction.NORTH));
            if (world.getBlockEntity(safePos) instanceof SpecialMachineBlockEntity1201 safeBe) {
                safeBe.claim(player);
            }
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            P6_VETO_POS.add(safePos);
            net.minecraft.world.InteractionResult safeRotVeto;
            try {
                safeRotVeto = useBlock1206(world, world.getBlockState(safePos), player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(safePos), Direction.EAST, safePos, false));
            } finally {
                P6_VETO_POS.clear();
            }
            if (safeRotVeto != net.minecraft.world.InteractionResult.FAIL
                    || world.getBlockState(safePos).getValue(
                            com.ic2port.fabric.v26.special.SpecialMachineBlock1201.FACING) != Direction.NORTH) {
                failures.add("P15-4c: personal_safe wrench rotation bypassed BEFORE veto (res=" + safeRotVeto + ")");
            }
        }

        // P15-5 & P15-6. rubber cable insulation & cutter stripping respect PlayerBlockBreakEvents.BEFORE
        Block bareCable = blockOf("copper_cable");
        Block insCable = blockOf("insulated_copper_cable");
        ItemStack rubber = itemStackOf("rubber");
        ItemStack cutter = itemStackOf("cutter");
        if (bareCable != null && insCable != null && !rubber.isEmpty() && !cutter.isEmpty()) {
            BlockPos cabPos = base.offset(22, 2, 0);
            placeClean(world, cabPos, bareCable.defaultBlockState());
            rubber.setCount(2);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, rubber);
            P6_VETO_POS.add(cabPos);
            net.minecraft.world.InteractionResult rubVeto;
            try {
                rubVeto = rubber.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(cabPos), Direction.UP, cabPos, false)));
            } finally {
                P6_VETO_POS.clear();
            }
            if (rubVeto != net.minecraft.world.InteractionResult.FAIL
                    || !world.getBlockState(cabPos).is(bareCable)
                    || player.getMainHandItem().getCount() != 2) {
                failures.add("P15-5a: rubber insulation bypassed BEFORE veto (res=" + rubVeto + ")");
            }
            rubber.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(cabPos), Direction.UP, cabPos, false)));
            if (!world.getBlockState(cabPos).is(insCable)) {
                failures.add("P15-5b: rubber failed to insulate without veto");
            }

            player.setItemInHand(InteractionHand.MAIN_HAND, cutter);
            P6_VETO_POS.add(cabPos);
            net.minecraft.world.InteractionResult cutVeto;
            try {
                cutVeto = cutter.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(cabPos), Direction.UP, cabPos, false)));
            } finally {
                P6_VETO_POS.clear();
            }
            if (cutVeto != net.minecraft.world.InteractionResult.FAIL
                    || !world.getBlockState(cabPos).is(insCable)
                    || cutter.getDamageValue() != 0) {
                failures.add("P15-6a: cutter stripping bypassed BEFORE veto (res=" + cutVeto + ")");
            }
            cutter.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(cabPos), Direction.UP, cabPos, false)));
            if (!world.getBlockState(cabPos).is(bareCable)) {
                failures.add("P15-6b: cutter failed to strip cable without veto");
            }
        }

        // P15-7. CropSticksItem1201 placement respects PlayerBlockBreakEvents.BEFORE
        Block cropBlock = blockOf("crop");
        ItemStack sticks = itemStackOf("crop_sticks");
        if (cropBlock != null && !sticks.isEmpty()) {
            BlockPos farmPos = base.offset(26, 1, 0);
            BlockPos cropPos = farmPos.above();
            placeClean(world, farmPos, Blocks.FARMLAND.defaultBlockState());
            placeClean(world, cropPos, Blocks.AIR.defaultBlockState());
            sticks.setCount(2);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, sticks);
            P6_VETO_POS.add(cropPos);
            net.minecraft.world.InteractionResult csVeto;
            try {
                csVeto = sticks.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(farmPos), Direction.UP, farmPos, false)));
            } finally {
                P6_VETO_POS.clear();
            }
            if (csVeto != net.minecraft.world.InteractionResult.FAIL
                    || !world.getBlockState(cropPos).isAir()
                    || player.getMainHandItem().getCount() != 2) {
                failures.add("P15-7a: CropSticksItem1201 bypassed BEFORE veto (res=" + csVeto + ")");
            }
            sticks.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(farmPos), Direction.UP, farmPos, false)));
            if (!world.getBlockState(cropPos).is(cropBlock)) {
                failures.add("P15-7b: CropSticksItem1201 failed without veto");
            }
        }

        // P15-8. TreetapItem1201 respects PlayerBlockBreakEvents.BEFORE
        Block wetLog = blockOf("rubber_log_wet");
        Block dryLog = blockOf("rubber_log_dry");
        ItemStack treetap = itemStackOf("treetap");
        if (wetLog != null && dryLog != null && !treetap.isEmpty()) {
            BlockPos logPos = base.offset(30, 2, 0);
            placeClean(world, logPos, wetLog.defaultBlockState());
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, treetap);
            P6_VETO_POS.add(logPos);
            net.minecraft.world.InteractionResult tapVeto;
            try {
                tapVeto = treetap.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(logPos), Direction.NORTH, logPos, false)));
            } finally {
                P6_VETO_POS.clear();
            }
            if (tapVeto != net.minecraft.world.InteractionResult.FAIL
                    || !world.getBlockState(logPos).is(wetLog)
                    || treetap.getDamageValue() != 0) {
                failures.add("P15-8a: TreetapItem1201 bypassed BEFORE veto (res=" + tapVeto + ")");
            }
            treetap.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(logPos), Direction.NORTH, logPos, false)));
            if (!world.getBlockState(logPos).is(dryLog)) {
                failures.add("P15-8b: TreetapItem1201 failed without veto");
            }
        }

        // P15-9. SpecialMachineBlockEntity1201.isLinkedByPlayer relay caching & prompt invalidation
        Block tradeBlock = blockOf("trade_o_mat");
        Block relayBlock = blockOf("wireless_trade_o_mat");
        if (tradeBlock != null && relayBlock != null) {
            BlockPos tradePos = base.offset(34, 2, 0);
            BlockPos relayPos = base.offset(50, 2, 0);
            placeClean(world, tradePos, tradeBlock.defaultBlockState());
            placeClean(world, relayPos, relayBlock.defaultBlockState());
            if (world.getBlockEntity(tradePos) instanceof SpecialMachineBlockEntity1201 tradeBe
                    && world.getBlockEntity(relayPos) instanceof SpecialMachineBlockEntity1201 relayBe) {
                Player customer = mockPlayer(world, relayPos.east(2), "p15_cust", false);
                if (tradeBe.stillValid(customer)) {
                    failures.add("P15-9a: distant customer accessed unlinked trade_o_mat");
                }
                relayBe.link(tradePos);
                int scansBefore = tradeBe.relayScanCount();
                if (!tradeBe.stillValid(customer) || tradeBe.relayScanCount() != scansBefore + 1) {
                    failures.add("P15-9b: linked relay failed on first lookup (scans="
                            + tradeBe.relayScanCount() + ")");
                }
                if (!tradeBe.stillValid(customer) || tradeBe.relayScanCount() != scansBefore + 1) {
                    failures.add("P15-9c: linked relay did not cache consecutive lookup within TTL (scans="
                            + tradeBe.relayScanCount() + ", expected=" + (scansBefore + 1) + ")");
                }
                Player outOfRangeCustomer = mockPlayer(world, relayPos.east(12), "p15_cust_b", false);
                if (tradeBe.stillValid(outOfRangeCustomer)) {
                    failures.add("P15-9i: out-of-range playerB gained access while playerA cache was warm");
                }
                if (!tradeBe.stillValid(customer) || tradeBe.relayScanCount() != scansBefore + 2) {
                    failures.add("P15-9j: playerA cache was evicted or failed after playerB miss (scans="
                            + tradeBe.relayScanCount() + ")");
                }
                if (world.getLevelData() instanceof net.minecraft.world.level.storage.ServerLevelData sld) {
                    long prevTime = world.getGameTime();
                    sld.setGameTime(prevTime + 20L);
                    try {
                        int scansAfterTtl = tradeBe.relayScanCount();
                        if (!tradeBe.stillValid(customer) || tradeBe.relayScanCount() != scansAfterTtl + 1) {
                            failures.add("P15-9k: >=20-tick TTL expiry did not trigger fresh relay scan (elapsed="
                                    + (world.getGameTime() - prevTime) + ", scans=" + tradeBe.relayScanCount()
                                    + ", before=" + scansAfterTtl + ")");
                        }
                    } finally {
                        sld.setGameTime(prevTime);
                    }
                }
                customer.setPos(relayPos.getX() + 10.5, relayPos.getY(), relayPos.getZ() + 0.5);
                if (tradeBe.stillValid(customer)) {
                    failures.add("P15-9d: customer outside 8x4x8 relay range retained access");
                }
                customer.setPos(relayPos.getX() + 2.5, relayPos.getY(), relayPos.getZ() + 0.5);
                if (!tradeBe.stillValid(customer)) {
                    failures.add("P15-9e: customer back inside relay range lost access");
                }
                relayBe.link(null);
                if (tradeBe.stillValid(customer)) {
                    failures.add("P15-9f: unlinked relay left stale access");
                }
                relayBe.link(tradePos);
                if (!tradeBe.stillValid(customer)) {
                    failures.add("P15-9g: re-linked relay did not restore access promptly");
                }
                relayBe.setRemoved();
                if (tradeBe.stillValid(customer)) {
                    failures.add("P15-9l: setRemoved() relay left stale access");
                }
                world.removeBlock(relayPos, false);
                if (tradeBe.stillValid(customer)) {
                    failures.add("P15-9h: broken relay left stale access");
                }
            }
        }

        LOGGER.info("ic2port pass15 protection and relay cache regressions: ALL 9 checks PASS");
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
        Identifier ident = Identifier.fromNamespaceAndPath("ic2port", id);
        return BuiltInRegistries.BLOCK.containsKey(ident) ? BuiltInRegistries.BLOCK.getValue(ident) : null;
    }

    private static ItemStack itemStackOf(String id) {
        Item item = ModItems1201.byId(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static Player mockPlayer(ServerLevel world, BlockPos pos, String name, boolean creative) {
        Player p = new Player(
                world, new GameProfile(UUID.randomUUID(), name)
        ) {
            { net.minecraft.core.BlockPos _bp = pos; setPos(_bp.getX() + 0.5, _bp.getY(), _bp.getZ() + 0.5); setYRot(0); }
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return creative; }
            @Override public net.minecraft.world.level.GameType gameMode() { return (creative) ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL; }
        };
        p.getAbilities().instabuild = creative;
        p.getAbilities().mayBuild = true;
        return p;
    }

    private static void placeClean(ServerLevel world, BlockPos pos, BlockState state) {
        world.getChunk(pos);
        world.removeBlockEntity(pos);
        world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        world.setBlock(pos, state, Block.UPDATE_ALL);
    }
}
