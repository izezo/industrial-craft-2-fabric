package com.ic2port.fabric.v26;

import com.ic2port.fabric.v26.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201;
import com.ic2port.fabric.v26.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v26.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.machine.MassFabricatorBlockEntity1201;
import com.ic2port.fabric.v26.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.PumpBlockEntity1201;
import com.ic2port.fabric.v26.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v26.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v26.screen.StorageBoxScreenHandler1201;
import com.ic2port.fabric.v26.special.NukeBlockEntity1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Automated GUI item-conservation fuzzer, 2-player concurrency fuzzer,
 * transactional fluid storage fuzzer, and mid-operation NBT roundtrip stress suite.
 * Run via {@code -Pic2portFuzzTest=true :fabric-1.20.1:runServer}.
 */
public final class FuzzAndStressSelfTest1201 {
    private static final Logger LOGGER = LoggerFactory.getLogger("ic2port-fuzz");
    private static final long SEED = 0x1C2F022L;

    private FuzzAndStressSelfTest1201() { }

    private static net.minecraft.world.InteractionResult useBlock1206(
            ServerLevel world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        var state = world.getBlockState(pos);
        var held = player.getItemInHand(hand);
        var ir = state.useItemOn(held, world, player, hand, hit);
        if (ir.consumesAction()) return ir;
        if (ir == net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND) {
            return state.useWithoutItem(world, player, hit);
        }
        return ir;
    }

    public static void run(ServerLevel world, BlockPos origin) {
        long startNs = System.nanoTime();
        Random rng = new Random(SEED);
        List<String> failures = new ArrayList<>();

        int totalClicks = fuzzAllServerScreenHandlers(world, origin, rng, failures);
        int concurrentClicks = fuzzTwoPlayerConcurrency(world, origin.offset(0, 0, 64), rng, failures);
        int fluidChecks = fuzzFluidTransactions(world, origin.offset(0, 0, 128), rng, failures);
        int nbtChecks = stressMidOperationNbtRoundtrip(world, origin.offset(0, 0, 192), failures);
        int adversarialChecks = stressAdversarialAndLegacyNbt(world, origin.offset(0, 0, 256), failures);

        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        if (!failures.isEmpty()) {
            LOGGER.error("ic2port fuzz: FAILED with {} issue(s) ({} ms):", failures.size(), elapsedMs);
            int limit = Math.min(40, failures.size());
            for (int i = 0; i < limit; i++) {
                LOGGER.error("  [{}] {}", i + 1, failures.get(i));
            }
            if (failures.size() > limit) {
                LOGGER.error("  ... and {} more failure(s)", failures.size() - limit);
            }
            throw new IllegalStateException("FuzzAndStressSelfTest1201 failed with "
                    + failures.size() + " issue(s): " + failures.get(0));
        }
        LOGGER.info("ic2port fuzz: ALL SUITES PASS (guiClicks={}, concurrentClicks={}, fluidChecks={}, nbtChecks={}, adversarialChecks={}, {} ms)",
                totalClicks, concurrentClicks, fluidChecks, nbtChecks, adversarialChecks, elapsedMs);
    }

    // -------------------------------------------------------------------------
    // Suite 1: GUI Item-Conservation & Security Fuzzer
    // -------------------------------------------------------------------------

    private static int fuzzAllServerScreenHandlers(ServerLevel world, BlockPos base, Random rng, List<String> failures) {
        String[] blockIds = {
                "macerator", "canner", "coke_kiln",
                "ore_washer", "thermal_centrifuge",
                "generator", "steam_generator", "wind_kinetic_generator",
                "batbox", "mfsu", "lv_transformer",
                "nuclear_reactor", "rci_rsh",
                "mass_fabricator", "scanner", "replicator", "pattern_storage",
                "miner", "advanced_miner", "pump", "lathe",
                "item_buffer", "batch_crafter", "sorting_machine", "energy_o_mat",
                "industrial_workbench",
                "nuke", "iridium_storage_box", "personal_safe", "trade_o_mat",
                "terraformer", "cropmatron", "crop_harvester"
        };

        int totalClicks = 0;
        int col = 0;
        for (String id : blockIds) {
            Block block = blockOf(id);
            if (block == null) {
                failures.add("fuzz-gui: missing block " + id);
                continue;
            }
            BlockPos pos = base.offset((col % 8) * 6, 4, (col / 8) * 6);
            col++;
            clearEntitiesNear(world, pos, 8.0);
            placeClean(world, pos, block.defaultBlockState());
            if ("nuclear_reactor".equals(id)) {
                for (Direction d : Direction.values()) {
                    Block chamber = blockOf("reactor_chamber");
                    if (chamber != null) placeClean(world, pos.relative(d), chamber.defaultBlockState());
                }
            }
            BlockEntity be = world.getBlockEntity(pos);
            Container backing;
            boolean noBackingInv = false;
            if (be instanceof Container inv) {
                backing = inv;
            } else if ("lv_transformer".equals(id)) {
                backing = new net.minecraft.world.SimpleContainer(0);
                noBackingInv = true;
            } else {
                failures.add("fuzz-gui: " + id + " BE is not an Inventory (" + be + ")");
                continue;
            }

            CapturingPlayer player = new CapturingPlayer(world, pos, "fuzz_" + id);
            if ("trade_o_mat".equals(id) && be instanceof SpecialMachineBlockEntity1201 sp) {
                sp.claim(player);
            } else if ("energy_o_mat".equals(id) && be instanceof LogisticsBlockEntity1201 log) {
                log.claim(player);
            } else if ("personal_safe".equals(id) && be instanceof SpecialMachineBlockEntity1201 sp) {
                sp.claim(player);
            }

            boolean isWorkbench = "industrial_workbench".equals(id);
            boolean isCropnalyzer = false;
            seedPlayerInventory(player, isWorkbench);

            // Seed backing inventory lightly for trade_o_mat customer check later
            if ("trade_o_mat".equals(id)) {
                backing.setItem(0, new ItemStack(Items.COBBLESTONE, 1));
                backing.setItem(1, itemStackOf("iron_ore", 1));
                backing.setItem(2, itemStackOf("iron_ore", 16));
            }

            useBlock1206(world, pos, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            AbstractContainerMenu handler = player.capturedHandler;
            if (handler == null) {
                failures.add("fuzz-gui: " + id + " failed to open ScreenHandler via onUse");
                continue;
            }

            int realLimit = backing.getContainerSize();
            boolean useDirectBacking = true;
            if ("sorting_machine".equals(id)) {
                realLimit = 9; // slots 18..24 are ghost filters
            }
            // Also seed a few items into backing directly if it's a container
            if ("nuke".equals(id)) {
                backing.setItem(NukeBlockEntity1201.FUEL_SLOT, itemStackOf("uranium_235", 4));
                backing.setItem(NukeBlockEntity1201.EXPLOSIVE_SLOT, itemStackOf("industrial_tnt", 8));
            } else if ("iridium_storage_box".equals(id)) {
                backing.setItem(0, new ItemStack(Items.COBBLESTONE, 32));
                backing.setItem(60, itemStackOf("tin_ingot", 16));
                backing.setItem(120, itemStackOf("copper_ingot", 16));
            }

            Map<String, Integer> baseline = snapshotMultiset(
                    player, handler, backing, realLimit, !noBackingInv, pos, world, null);
            totalClicks += runRandomClicks(id, world, pos, player, handler, backing, realLimit,
                    !noBackingInv, null, baseline, 1000, rng, failures);
            handler.removed(player);

            // Extra security invariants
            if ("personal_safe".equals(id)) {
                for (int i = 0; i < backing.getContainerSize(); i++) {
                    ItemStack st = backing.getItem(i);
                    String p = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
                    if (!st.isEmpty() && ("personal_safe".equals(p) || "personal_chest".equals(p)
                            || "shulker_box".equals(p) || !st.getItem().canFitInsideContainerItems())) {
                        failures.add("fuzz-security: personal_safe accepted forbidden nested item " + p + " at slot " + i);
                    }
                }
            }
            if ("trade_o_mat".equals(id)) {
                // Now open as a non-owner customer and verify slots 0..26 never change
                CapturingPlayer customer = new CapturingPlayer(world, pos, "fuzz_customer");
                seedPlayerInventory(customer, false);
                Map<String, Integer> tradeBefore = snapshotInventoryOnly(backing, 0, backing.getContainerSize());
                useBlock1206(world, pos, customer, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                AbstractContainerMenu cHandler = customer.capturedHandler;
                if (cHandler == null) {
                    failures.add("fuzz-gui: trade_o_mat customer failed to open ScreenHandler");
                } else {
                    Map<String, Integer> cBaseline = snapshotMultiset(
                            customer, cHandler, backing, backing.getContainerSize(), true, pos, world, null);
                    totalClicks += runRandomClicks("trade_o_mat_customer", world, pos, customer, cHandler,
                            backing, backing.getContainerSize(), true, null, cBaseline, 150, rng, failures);
                    Map<String, Integer> tradeAfter = snapshotInventoryOnly(backing, 0, backing.getContainerSize());
                    if (!tradeBefore.equals(tradeAfter)) {
                        failures.add("fuzz-security: trade_o_mat customer mutated shop inventory! before="
                                + diffSummary(tradeBefore, tradeAfter));
                    }
                    cHandler.removed(customer);
                }
            }
        }

        // Portable item GUIs: containment_box, tool_box, cropnalyzer
        String[] portableIds = {"containment_box", "tool_box", "cropnalyzer"};
        for (String pid : portableIds) {
            BlockPos pos = base.offset((col % 8) * 6, 4, (col / 8) * 6);
            col++;
            clearEntitiesNear(world, pos, 8.0);
            Item hostItem = ModItems1201.byId(pid);
            if (hostItem == null) {
                failures.add("fuzz-gui: missing portable item " + pid);
                continue;
            }
            CapturingPlayer player = new CapturingPlayer(world, pos, "fuzz_" + pid);
            seedPlayerInventory(player, false);
            ItemStack hostStack = new ItemStack(hostItem);
            if ("cropnalyzer".equals(pid)) {
                ChargeableItem1201.setCharge(hostStack, 10_000L);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, hostStack);
            hostItem.use(world, player, InteractionHand.MAIN_HAND);
            AbstractContainerMenu handler = player.capturedHandler;
            if (handler == null) {
                failures.add("fuzz-gui: portable " + pid + " failed to open ScreenHandler");
                continue;
            }
            Container containerInv = findContainerInventory(handler, player.getInventory());
            if (containerInv == null) {
                failures.add("fuzz-gui: portable " + pid + " has no non-player backing inventory");
                handler.removed(player);
                continue;
            }
            Map<String, Integer> baseline = snapshotMultiset(
                    player, handler, containerInv, containerInv.getContainerSize(), true, pos, world, hostItem);
            totalClicks += runRandomClicks("portable_" + pid, world, pos, player, handler,
                    containerInv, containerInv.getContainerSize(), true, hostItem, baseline, 1000, rng, failures);

            // Security invariants for portable boxes
            if ("tool_box".equals(pid)) {
                if (!player.getMainHandItem().is(hostItem)) {
                    failures.add("fuzz-security: open tool_box left main hand! held=" + player.getMainHandItem());
                }
                for (int i = 0; i < containerInv.getContainerSize(); i++) {
                    ItemStack st = containerInv.getItem(i);
                    if (st.getItem() instanceof UtilityToolItem1201 u && u.kind() == UtilityToolItem1201.Kind.TOOLBOX) {
                        failures.add("fuzz-security: tool_box accepted nested tool_box at slot " + i);
                    }
                }
            } else if ("containment_box".equals(pid)) {
                if (!player.getMainHandItem().is(hostItem)) {
                    failures.add("fuzz-security: open containment_box left main hand! held=" + player.getMainHandItem());
                }
                for (int i = 0; i < containerInv.getContainerSize(); i++) {
                    ItemStack st = containerInv.getItem(i);
                    if (!st.isEmpty() && !RadiationStatusEffect1201.isRadioactiveItem(st)) {
                        failures.add("fuzz-security: containment_box accepted non-radioactive item "
                                + BuiltInRegistries.ITEM.getKey(st.getItem()) + " at slot " + i);
                    }
                }
            }
            handler.removed(player);
        }

        // Off-hand tool_box / containment_box security check
        for (String pid : new String[]{"containment_box", "tool_box"}) {
            BlockPos pos = base.offset((col % 8) * 6, 4, (col / 8) * 6);
            col++;
            clearEntitiesNear(world, pos, 8.0);
            Item hostItem = ModItems1201.byId(pid);
            if (hostItem == null) continue;
            CapturingPlayer player = new CapturingPlayer(world, pos, "fuzz_off_" + pid);
            seedPlayerInventory(player, false);
            ItemStack hostStack = new ItemStack(hostItem);
            player.setItemInHand(InteractionHand.OFF_HAND, hostStack);
            hostItem.use(world, player, InteractionHand.OFF_HAND);
            AbstractContainerMenu handler = player.capturedHandler;
            if (handler == null) {
                failures.add("fuzz-gui: offhand " + pid + " failed to open ScreenHandler");
                continue;
            }
            Container containerInv = findContainerInventory(handler, player.getInventory());
            if (containerInv == null) {
                handler.removed(player);
                continue;
            }
            Map<String, Integer> baseline = snapshotMultiset(
                    player, handler, containerInv, containerInv.getContainerSize(), true, pos, world, hostItem);
            totalClicks += runRandomClicks("offhand_" + pid, world, pos, player, handler,
                    containerInv, containerInv.getContainerSize(), true, hostItem, baseline, 400, rng, failures);
            if (!player.getOffhandItem().is(hostItem)) {
                failures.add("fuzz-security: offhand " + pid + " left off hand! held=" + player.getOffhandItem());
            }
            handler.removed(player);
        }

        LOGGER.info("ic2port fuzz suite 1 (GUI item conservation): {} clicks across {} GUIs",
                totalClicks, blockIds.length + 1 + portableIds.length + 2);
        return totalClicks;
    }

    // -------------------------------------------------------------------------
    // Suite 2: 2-Player Concurrent GUI Fuzz
    // -------------------------------------------------------------------------

    private static int fuzzTwoPlayerConcurrency(ServerLevel world, BlockPos base, Random rng, List<String> failures) {
        String[] sharedIds = {
                "iridium_storage_box", "nuke", "nuclear_reactor",
                "industrial_workbench", "batch_crafter", "macerator",
                "mfsu", "personal_safe", "miner", "advanced_miner",
                "crop_harvester", "sorting_machine"
        };
        int clicks = 0;
        for (int idx = 0; idx < sharedIds.length; idx++) {
            String id = sharedIds[idx];
            Block block = blockOf(id);
            if (block == null) {
                failures.add("fuzz-2p: missing block " + id);
                continue;
            }
            BlockPos pos = base.offset((idx % 6) * 8, 4, (idx / 6) * 8);
            clearEntitiesNear(world, pos, 8.0);
            placeClean(world, pos, block.defaultBlockState());
            BlockEntity be = world.getBlockEntity(pos);
            if (!(be instanceof Container backing)) {
                failures.add("fuzz-2p: " + id + " BE not inventory");
                continue;
            }
            CapturingPlayer p1 = new CapturingPlayer(world, pos, "fuzz_p1_" + id);
            CapturingPlayer p2 = new CapturingPlayer(world, pos, "fuzz_p2_" + id);
            boolean noCraft = "industrial_workbench".equals(id);
            seedPlayerInventory(p1, noCraft);
            seedPlayerInventory(p2, noCraft);
            if ("mfsu".equals(id)) {
                ItemStack qHelm = itemStackOf("quantum_helmet", 1);
                ChargeableItem1201.setCharge(qHelm, 500_000L);
                p1.setItemSlot(EquipmentSlot.HEAD, qHelm);
                ItemStack qChest = itemStackOf("quantum_chestplate", 1);
                ChargeableItem1201.setCharge(qChest, 1_000_000L);
                p1.setItemSlot(EquipmentSlot.CHEST, qChest);
                backing.setItem(0, itemStackOf("lapotron_crystal", 1));
                backing.setItem(1, itemStackOf("energy_crystal", 1));
            }
            if ("personal_safe".equals(id) && be instanceof SpecialMachineBlockEntity1201 safe) {
                safe.claim(p1);
                // First verify unauthorized player cannot open the safe
                useBlock1206(world, pos, p2, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                if (p2.capturedHandler != null) {
                    failures.add("fuzz-2p: unauthorized p2 opened personal_safe owned by p1");
                    p2.capturedHandler.removed(p2);
                    p2.capturedHandler = null;
                }
                safe.addAllowedPlayer(p2.getUUID());
            }

            useBlock1206(world, pos, p1, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            useBlock1206(world, pos, p2, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            AbstractContainerMenu h1 = p1.capturedHandler;
            AbstractContainerMenu h2 = p2.capturedHandler;
            if (h1 == null || h2 == null) {
                failures.add("fuzz-2p: " + id + " failed to open both ScreenHandlers");
                continue;
            }

            int realLimit = "sorting_machine".equals(id) ? 9 : backing.getContainerSize();
            Map<String, Integer> baseline = snapshotTwoPlayer(p1, h1, p2, h2, backing, realLimit, pos, world);
            for (int step = 0; step < 200; step++) {
                boolean first = (step & 1) == 0;
                CapturingPlayer actor = first ? p1 : p2;
                AbstractContainerMenu active = first ? h1 : h2;
                if ("iridium_storage_box".equals(id) && first && rng.nextInt(10) == 0
                        && h1 instanceof StorageBoxScreenHandler1201 sb) {
                    try {
                        java.lang.reflect.Field pf = StorageBoxScreenHandler1201.class.getDeclaredField("properties");
                        pf.setAccessible(true);
                        net.minecraft.world.inventory.ContainerData pd = (net.minecraft.world.inventory.ContainerData) pf.get(sb);
                        int nextPage = rng.nextInt(sb.pageCount());
                        pd.set(0, nextPage);
                    } catch (Throwable ignored) { }
                }
                ClickOp op = nextRandomOp(active, rng);
                try {
                    op.apply(active, actor);
                } catch (Throwable t) {
                    failures.add("fuzz-2p: crash on " + id + " step=" + step + " op=" + op + ": " + t
                            + (t.getCause() != null ? " cause=" + t.getCause() : ""));
                    break;
                }
                clicks++;
                String countErr = checkMaxCounts(actor, active, backing);
                if (countErr != null) {
                    failures.add("fuzz-2p: invalid stack count on " + id + " step=" + step + " op=" + op + ": " + countErr);
                    break;
                }
                Map<String, Integer> now = snapshotTwoPlayer(p1, h1, p2, h2, backing, realLimit, pos, world);
                if (!baseline.equals(now)) {
                    failures.add("fuzz-2p: item conservation violated on " + id + " step=" + step
                            + " player=" + (first ? "p1" : "p2") + " op=" + op
                            + " diff=" + diffSummary(baseline, now));
                    break;
                }
            }
            h1.removed(p1);
            h2.removed(p2);
        }
        LOGGER.info("ic2port fuzz suite 2 (2-player concurrency): {} interleaved clicks across {} GUIs",
                clicks, sharedIds.length);
        return clicks;
    }

    // -------------------------------------------------------------------------
    // Suite 3: Transactional Fluid Storage Fuzz
    // -------------------------------------------------------------------------

    private static int fuzzFluidTransactions(ServerLevel world, BlockPos base, Random rng, List<String> failures) {
        String[] fluidBlocks = {
                "bronze_tank", "iridium_tank", "fluid_pipe", "pump",
                "fluid_distributor", "fluid_regulator", "weighted_fluid_distributor",
                "canner", "fermenter", "electrolyzer", "condenser", "solar_distiller",
                "coke_kiln", "ore_washer", "geothermal_generator", "semifluid_generator",
                "steam_generator", "mass_fabricator", "replicator", "barrel", "nuclear_reactor"
        };
        List<FluidVariant> fluids = new ArrayList<>();
        fluids.add(FluidVariant.of(Fluids.WATER));
        fluids.add(FluidVariant.of(Fluids.LAVA));
        for (String fid : new String[]{"uu_matter", "coolant", "biomass", "distilled_water", "biogas"}) {
            Identifier ident = Identifier.fromNamespaceAndPath("ic2port", fid);
            if (BuiltInRegistries.FLUID.containsKey(ident)) {
                Fluid f = BuiltInRegistries.FLUID.getValue(ident);
                if (f != Fluids.EMPTY) fluids.add(FluidVariant.of(f));
            }
        }

        Direction[] sides = {null, Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
        int checks = 0;

        for (int i = 0; i < fluidBlocks.length; i++) {
            String id = fluidBlocks[i];
            Block block = blockOf(id);
            if (block == null) continue;
            BlockPos pos = base.offset((i % 7) * 4, 4, (i / 7) * 4);
            placeClean(world, pos, block.defaultBlockState());

            for (Direction side : sides) {
                Storage<FluidVariant> storage = FluidStorage.SIDED.find(world, pos, side);
                if (storage == null) continue;
                checks++;
                Map<FluidVariant, Long> before = snapshotFluidStorage(storage);
                try (Transaction outer = Transaction.openOuter()) {
                    try (Transaction nested = outer.openNested()) {
                        for (int k = 0; k < 4; k++) {
                            FluidVariant fv = fluids.get(rng.nextInt(fluids.size()));
                            long amt = (1 + rng.nextInt(2000)) * (FluidConstants.BUCKET / 1000L);
                            if (rng.nextBoolean()) {
                                storage.insert(fv, amt, nested);
                            } else {
                                storage.extract(fv, amt, nested);
                            }
                        }
                        nested.commit();
                    }
                    // Intentionally abort outer transaction
                    outer.abort();
                } catch (Throwable t) {
                    failures.add("fuzz-fluid: crash on " + id + " side=" + side + ": " + t);
                    continue;
                }
                Map<FluidVariant, Long> after = snapshotFluidStorage(storage);
                if (!before.equals(after)) {
                    failures.add("fuzz-fluid: aborted outer tx mutated " + id + " side=" + side
                            + " before=" + before + " after=" + after);
                }
            }
        }

        // universal_fluid_cell item fluid storage nested-tx abort
        ItemStack uCell = itemStackOf("universal_fluid_cell", 1);
        if (!uCell.isEmpty()) {
            checks++;
            Storage<FluidVariant> cellStorage = FluidCellItem1201.storageFor(uCell, ContainerItemContext.withConstant(uCell));
            Map<FluidVariant, Long> before = snapshotFluidStorage(cellStorage);
            try (Transaction outer = Transaction.openOuter()) {
                try (Transaction nested = outer.openNested()) {
                    cellStorage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET / 2, nested);
                    nested.commit();
                }
                outer.abort();
            }
            Map<FluidVariant, Long> after = snapshotFluidStorage(cellStorage);
            if (!before.equals(after)) {
                failures.add("fuzz-fluid: aborted outer tx mutated universal_fluid_cell: before=" + before + " after=" + after);
            }
        }

        // 50 random StorageUtil.move steps between two tanks -> exact droplet conservation
        Block tankBlock = blockOf("iridium_tank");
        if (tankBlock != null) {
            BlockPos posA = base.offset(0, 4, 24);
            BlockPos posB = base.offset(2, 4, 24);
            placeClean(world, posA, tankBlock.defaultBlockState());
            placeClean(world, posB, tankBlock.defaultBlockState());
            var tA = (TankBlockEntity1201) world.getBlockEntity(posA);
            var tB = (TankBlockEntity1201) world.getBlockEntity(posB);
            long initial = FluidConstants.BUCKET * 7L + 333L * (FluidConstants.BUCKET / 1000L);
            try (Transaction tx = Transaction.openOuter()) {
                tA.tank.insert(FluidVariant.of(Fluids.WATER), initial, tx);
                tx.commit();
            }
            for (int step = 0; step < 50; step++) {
                checks++;
                long moveAmt = (1 + rng.nextInt(2500)) * (FluidConstants.BUCKET / 1000L);
                if (rng.nextBoolean()) {
                    StorageUtil.move(tA.tank, tB.tank, v -> true, moveAmt, null);
                } else {
                    StorageUtil.move(tB.tank, tA.tank, v -> true, moveAmt, null);
                }
                long sum = tA.tank.getAmount() + tB.tank.getAmount();
                if (sum != initial) {
                    failures.add("fuzz-fluid: tank move conservation failed at step " + step
                            + " (A=" + tA.tank.getAmount() + ", B=" + tB.tank.getAmount() + ", expectedSum=" + initial + ")");
                    break;
                }
            }
        }

        LOGGER.info("ic2port fuzz suite 3 (fluid transactions): {} checks executed", checks);
        return checks;
    }

    // -------------------------------------------------------------------------
    // Suite 4: Mid-Operation NBT Save/Load Stress
    // -------------------------------------------------------------------------

    private static int stressMidOperationNbtRoundtrip(ServerLevel world, BlockPos base, List<String> failures) {
        String[] ids = {
                "macerator", "ore_washer", "thermal_centrifuge", "steam_generator",
                "nuclear_reactor", "batch_crafter", "pump", "miner", "advanced_miner",
                "lathe", "coke_kiln", "iridium_storage_box", "personal_safe",
                "iridium_tank", "barrel"
        };
        int checks = 0;
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i];
            Block block = blockOf(id);
            if (block == null) {
                failures.add("stress-nbt: missing block " + id);
                continue;
            }
            BlockPos pos = base.offset((i % 5) * 6, 4, (i / 5) * 6);
            BlockState state = block.defaultBlockState();
            placeClean(world, pos, state);
            BlockEntity be = world.getBlockEntity(pos);
            if (be == null) {
                failures.add("stress-nbt: null BE for " + id);
                continue;
            }

            // Populate state per archetype
            if (be instanceof ProcessingMachineBlockEntity1201 proc) {
                proc.machine().insertEnergy(500L);
                proc.insertInput(itemStackOf("iron_ore", 8));
                proc.setItem(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, itemStackOf("overclocker_upgrade", 2));
                for (int t = 0; t < 15; t++) ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), proc);
            } else if (be instanceof MultiOutputMachineBlockEntity1201 multi) {
                multi.setItem(MultiOutputMachineBlockEntity1201.INPUT_SLOT, itemStackOf("crushed_iron", 8));
                multi.setItem(MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START, itemStackOf("overclocker_upgrade", 1));
                for (int t = 0; t < 15; t++) MultiOutputMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), multi);
            } else if (be instanceof GeneratorBlockEntity1201 gen) {
                gen.setItem(0, new ItemStack(Items.COAL, 8));
                for (int t = 0; t < 15; t++) GeneratorBlockEntity1201.tick(world, pos, world.getBlockState(pos), gen);
            } else if (be instanceof ReactorBlockEntity1201 rx) {
                rx.setItem(0, itemStackOf("uranium_fuel_rod", 1));
                rx.setItem(1, itemStackOf("heat_vent", 1));
                for (int t = 0; t < 15; t++) ReactorBlockEntity1201.tick(world, pos, world.getBlockState(pos), rx);
            } else if (be instanceof LogisticsBlockEntity1201 bc) {
                bc.setItem(0, itemStackOf("iron_ore", 1));
                bc.setItem(9, itemStackOf("iron_ore", 8));
                bc.energyNode().restore(1000L);
                for (int t = 0; t < 15; t++) LogisticsBlockEntity1201.tick(world, pos, world.getBlockState(pos), bc);
            } else if (be instanceof PumpBlockEntity1201 pump) {
                pump.energyNode().restore(800L);
                pump.setItem(PumpBlockEntity1201.CELL_INPUT_SLOT, itemStackOf("empty_cell", 4));
                try (Transaction tx = Transaction.openOuter()) {
                    pump.tank().insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 2, tx);
                    tx.commit();
                }
                for (int t = 0; t < 15; t++) PumpBlockEntity1201.tick(world, pos, world.getBlockState(pos), pump);
            } else if (be instanceof MinerBlockEntity1201 miner) {
                miner.energyNode().restore(2000L);
                miner.setItem(MinerBlockEntity1201.DRILL_SLOT, itemStackOf("mining_drill", 1));
                miner.setItem(MinerBlockEntity1201.PIPE_SLOT, itemStackOf("mining_pipe", 8));
                for (int t = 0; t < 15; t++) MinerBlockEntity1201.tick(world, pos, world.getBlockState(pos), miner);
            } else if (be instanceof TurningTableBlockEntity1201 lathe) {
                lathe.setItem(0, itemStackOf("turning_blank", 2));
                lathe.setItem(1, itemStackOf("forge_hammer", 1));
                lathe.addKinetic(600);
                lathe.carveSegment(2);
                for (int t = 0; t < 15; t++) TurningTableBlockEntity1201.tick(world, pos, world.getBlockState(pos), lathe);
            } else if (be instanceof TankBlockEntity1201 tank) {
                try (Transaction tx = Transaction.openOuter()) {
                    tank.tank.insert(FluidVariant.of(Fluids.LAVA), FluidConstants.BUCKET * 5, tx);
                    tx.commit();
                }
            } else if (be instanceof BarrelBlockEntity1201 barrel) {
                try (Transaction tx = Transaction.openOuter()) {
                    barrel.waterTank().insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET * 2, tx);
                    tx.commit();
                }
            } else if (be instanceof Container inv) {
                inv.setItem(0, itemStackOf("tin_ingot", 17));
                if (inv.getContainerSize() > 12) inv.setItem(12, itemStackOf("copper_ingot", 23));
            }

            try {
                CompoundTag saved = be.saveWithoutMetadata(world.registryAccess());
                Map<String, Integer> itemsBefore = (be instanceof Container inv)
                        ? snapshotInventoryOnly(inv, 0, inv.getContainerSize()) : Map.of();

                BlockEntity fresh = ((net.minecraft.world.level.block.EntityBlock) block)
                        .newBlockEntity(pos, world.getBlockState(pos));
                if (fresh == null) {
                    failures.add("stress-nbt: createBlockEntity returned null for " + id);
                    continue;
                }
                fresh.setLevel(world);
                com.ic2port.fabric.v26.util.View121.readBlockEntity(fresh, saved, world.registryAccess());
                CompoundTag resaved = fresh.saveWithoutMetadata(world.registryAccess());
                Map<String, Integer> itemsAfter = (fresh instanceof Container inv)
                        ? snapshotInventoryOnly(inv, 0, inv.getContainerSize()) : Map.of();
                if (!itemsBefore.equals(itemsAfter)) {
                    failures.add("stress-nbt: " + id + " lost/mutated items on NBT roundtrip: diff="
                            + diffSummary(itemsBefore, itemsAfter));
                }
                if (be instanceof TankBlockEntity1201 t1 && fresh instanceof TankBlockEntity1201 t2) {
                    if (t1.tank.getAmount() != t2.tank.getAmount() || !t1.tank.getResource().equals(t2.tank.getResource())) {
                        failures.add("stress-nbt: " + id + " tank mismatch after NBT roundtrip");
                    }
                }
                if (be instanceof StorageBlockEntity1201 s1 && fresh instanceof StorageBlockEntity1201 s2) {
                    if (s1.node().buffer().stored() != s2.node().buffer().stored()) {
                        failures.add("stress-nbt: " + id + " EU mismatch after NBT roundtrip");
                    }
                }
                if (be instanceof ProcessingMachineBlockEntity1201 p1 && fresh instanceof ProcessingMachineBlockEntity1201 p2) {
                    if (p1.machine().storedEnergy() != p2.machine().storedEnergy()
                            || p1.machine().progress() != p2.machine().progress()) {
                        failures.add("stress-nbt: " + id + " energy/progress mismatch after NBT roundtrip");
                    }
                }
                if (be instanceof ReactorBlockEntity1201 r1 && fresh instanceof ReactorBlockEntity1201 r2) {
                    if (r1.state().heat() != r2.state().heat()) {
                        failures.add("stress-nbt: " + id + " reactor heat mismatch after NBT roundtrip");
                    }
                }
                if (resaved.isEmpty()) {
                    failures.add("stress-nbt: " + id + " resaved NBT is empty");
                }
                checks++;
            } catch (Throwable t) {
                failures.add("stress-nbt: crash on " + id + ": " + t);
            }
        }
        LOGGER.info("ic2port fuzz suite 4 (mid-operation NBT roundtrip): {} block entities verified", checks);
        return checks;
    }

    // -------------------------------------------------------------------------
    // Suite 5: Adversarial / Empty / Legacy NBT Compatibility Stress
    // -------------------------------------------------------------------------

    private static int stressAdversarialAndLegacyNbt(ServerLevel world, BlockPos base, List<String> failures) {
        int checks = 0;
        int col = 0;
        CompoundTag hostileNeg = buildHostileNbt(true);
        CompoundTag hostileMax = buildHostileNbt(false);

        // 5A: Empty & hostile NBT on EVERY registered BlockEntityProvider block
        for (Block block : ModBlocks1201.ALL_BLOCKS) {
            if (!(block instanceof EntityBlock provider)) continue;
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!"ic2port".equals(id.getNamespace())) continue;
            String path = id.getPath();
            BlockPos pos = base.offset((col % 16) * 2, 4, (col / 16) * 2);
            col++;
            try {
                BlockState state = block.defaultBlockState();
                world.getChunk(pos);
                world.removeBlockEntity(pos);
                world.setBlock(pos, state, Block.UPDATE_CLIENTS);
                BlockEntity be = world.getBlockEntity(pos);
                if (be == null) {
                    be = provider.newBlockEntity(pos, state);
                    if (be != null) be.setLevel(world);
                }
                if (be == null) continue;

                // Pass 1: empty NBT
                com.ic2port.fabric.v26.util.View121.readBlockEntity(be, new CompoundTag(), world.registryAccess());
                be.saveWithoutMetadata(world.registryAccess());
                checks++;

                // Pass 2: hostile negative / NaN / out-of-range NBT
                com.ic2port.fabric.v26.util.View121.readBlockEntity(be, hostileNeg.copy(), world.registryAccess());
                verifyBlockEntityInvariants(path, world, pos, be, "hostileNeg", failures);
                be.saveWithoutMetadata(world.registryAccess());
                checks++;

                // Pass 3: hostile max / Infinity / huge fluid NBT
                com.ic2port.fabric.v26.util.View121.readBlockEntity(be, hostileMax.copy(), world.registryAccess());
                verifyBlockEntityInvariants(path, world, pos, be, "hostileMax", failures);
                be.saveWithoutMetadata(world.registryAccess());
                checks++;
            } catch (Throwable t) {
                failures.add("stress-adv-nbt: crash on BE " + path + ": " + t
                        + (t.getCause() != null ? " cause=" + t.getCause() : ""));
            } finally {
                world.removeBlockEntity(pos);
                world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        // 5B: Explicit legacy NBT migration checks
        BlockPos legBase = base.offset(0, 8, 48);
        checks += verifyLegacyNbtMigrations(world, legBase, failures);

        // 5C: Portable & block-item hostile NBT checks
        checks += verifyPortableItemHostileNbt(world, legBase.offset(16, 0, 0), failures);

        LOGGER.info("ic2port fuzz suite 5 (adversarial & legacy NBT): {} checks across {} BE blocks", checks, col);
        return checks;
    }

    private static CompoundTag buildHostileNbt(boolean negativeMode) {
        CompoundTag nbt = new CompoundTag();
        long badLong = negativeMode ? -99_999L : Long.MAX_VALUE;
        int badInt = negativeMode ? -50_000 : 999_999;
        long badFluid = negativeMode ? -50_000L : 999_999_999_999L;

        nbt.putLong("energy", badLong);
        nbt.putLong("stored", badLong);
        nbt.putLong("available", badLong);
        nbt.putLong("consumerStored", badLong);
        nbt.putLong("invested", badLong);
        nbt.putLong("amplifier", badLong);
        nbt.putLong("creditedEu", badLong);
        nbt.putLong("euPerTrade", badLong);
        nbt.putLong("lastCycleEu", badLong);

        nbt.putInt("heat", badInt);
        nbt.putInt("heatBuffer", badInt);
        nbt.putInt("kinetic", badInt);
        nbt.putInt("kineticBuffer", badInt);
        nbt.putInt("kineticOutputRate", badInt);
        nbt.putInt("progress", badInt);
        nbt.putInt("auxProgress", badInt);
        nbt.putInt("recyclerProgress", badInt);
        nbt.putInt("fermenterCycle", badInt);
        nbt.putInt("fluidProgress", badInt);
        nbt.putInt("burnTicks", badInt);
        nbt.putInt("totalBurnTicks", badInt);
        nbt.putInt("burningTicks", badInt);
        nbt.putInt("burningDuration", badInt);
        nbt.putInt("fluidHeatRate", badInt);
        nbt.putInt("semifluidRate", badInt);
        nbt.putInt("machineMode", badInt);
        nbt.putInt("mode", badInt);
        nbt.putInt("redstoneMode", badInt);
        nbt.putInt("selectedSortDir", badInt);
        nbt.putInt("sortSelDir", badInt);
        nbt.putInt("defaultDir", badInt);
        nbt.putInt("rateMb", badInt);
        nbt.putInt("pipeRateMb", badInt);
        nbt.putInt("chunkRadius", badInt);
        nbt.putInt("forcedRadius", badInt);
        nbt.putInt("scanCooldown", badInt);
        nbt.putInt("wheat", badInt);
        nbt.putInt("hops", badInt);
        nbt.putInt("sugarCane", badInt);
        nbt.putInt("ageTicks", badInt);
        nbt.putInt("servings", badInt);
        nbt.putInt("batchWaterMb", badInt);
        nbt.putInt("spigotDamage", badInt);
        nbt.putInt("fertilizerTicks", badInt);
        nbt.putInt("hydrationTicks", badInt);
        nbt.putInt("weedExTicks", badInt);
        nbt.putInt("chambers", badInt);
        nbt.putInt("tickCounter", badInt);
        nbt.putInt("fuel", badInt);
        nbt.putInt("advRadius", badInt);
        nbt.putInt("target", badInt);
        nbt.putInt("cursor", badInt);
        nbt.putInt("cooldown", badInt);
        nbt.putInt("openers", badInt);
        nbt.putInt("selected", badInt);
        nbt.putInt("repairedTotal", badInt);
        nbt.putInt("speedCounter", badInt);

        nbt.putIntArray("priority", new int[]{999, -5, 42, -1, 100, 7});
        nbt.putIntArray("profile", new int[]{-10, 99, 0, 1000, -1});

        nbt.putDouble("boilerTemp", negativeMode ? Double.NaN : Double.POSITIVE_INFINITY);
        nbt.putInt("boilerPressure", badInt);
        nbt.putInt("boilerRate", badInt);
        nbt.putInt("boilerCalc", badInt);
        nbt.putDouble("boilerHeatBuffer", negativeMode ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY);

        CompoundTag badTank = new CompoundTag();
        CompoundTag badVariant = new CompoundTag();
        badVariant.putString("fluid", "minecraft:water");
        badTank.put("variant", badVariant);
        badTank.putLong("amount", badFluid);
        for (String tk : new String[]{"tank", "fluidTank", "fluidOutputTank", "fluidByproductTank",
                "waterTank", "uuTank", "buffer", "coolantTank", "hotCoolantTank"}) {
            nbt.put(tk, badTank.copy());
        }

        ListTag badItems = new ListTag();
        CompoundTag slotNeg = new CompoundTag();
        slotNeg.putByte("Slot", (byte) -1);
        slotNeg.putString("id", "minecraft:dirt");
        slotNeg.putByte("Count", (byte) 1);
        badItems.add(slotNeg);
        CompoundTag slotHuge = new CompoundTag();
        slotHuge.putByte("Slot", (byte) 250);
        slotHuge.putString("id", "ic2port:nonexistent_item");
        slotHuge.putByte("Count", (byte) 1);
        badItems.add(slotHuge);
        nbt.put("Items", badItems.copy());
        nbt.put("items", badItems.copy());
        nbt.put("upgrades", badItems.copy());
        nbt.put("components", badItems.copy());
        nbt.put("extras", badItems.copy());
        nbt.put("filters", badItems.copy());
        nbt.put("sortFilters", badItems.copy());

        CompoundTag badCrop = new CompoundTag();
        badCrop.putString("id", "invalid_crop");
        badCrop.putInt("stage", badInt);
        badCrop.putInt("growth", badInt);
        badCrop.putInt("gain", badInt);
        badCrop.putInt("resistance", badInt);
        badCrop.putInt("nutrients", badInt);
        badCrop.putInt("weedLevel", badInt);
        badCrop.putInt("humidity", badInt);
        badCrop.putInt("airQuality", badInt);
        badCrop.putInt("weedExTicks", badInt);
        nbt.put("crop", badCrop);

        ListTag badPatterns = new ListTag();
        badPatterns.add(StringTag.valueOf("invalid:item"));
        badPatterns.add(StringTag.valueOf(""));
        nbt.put("patterns", badPatterns);

        ListTag badAllowed = new ListTag();
        badAllowed.add(StringTag.valueOf("not-a-uuid"));
        nbt.put("allowedPlayers", badAllowed);

        return nbt;
    }

    private static void verifyBlockEntityInvariants(String path, ServerLevel world, BlockPos pos,
            BlockEntity be, String mode, List<String> failures) {
        if (be instanceof StorageBlockEntity1201 st) {
            long e = st.node().buffer().stored();
            if (e < 0L || e > st.node().buffer().capacity()) {
                failures.add("stress-adv-nbt[" + mode + "]: " + path + " energy out of bounds: " + e);
            }
        } else if (be instanceof GeneratorBlockEntity1201 gen) {
            long e = gen.storedEnergy();
            if (e < 0L || e > gen.energyCapacity()) {
                failures.add("stress-adv-nbt[" + mode + "]: " + path + " gen energy out of bounds: " + e);
            }
            checkTankBounds(path + ".fluidTank", gen.fluidTank().getAmount(), gen.fluidTank().getCapacity(), mode, failures);
            checkTankBounds(path + ".fluidOutputTank", gen.fluidOutputTank().getAmount(), gen.fluidOutputTank().getCapacity(), mode, failures);
        } else if (be instanceof LogisticsBlockEntity1201 log) {
            long e = log.energyNode().stored();
            if (e < 0L || e > log.energyNode().capacity()) {
                failures.add("stress-adv-nbt[" + mode + "]: " + path + " log energy out of bounds: " + e);
            }
            checkTankBounds(path + ".tank", log.tank().getAmount(), log.tank().getCapacity(), mode, failures);
        } else if (be instanceof TankBlockEntity1201 tk) {
            checkTankBounds(path + ".tank", tk.tank.getAmount(), tk.tank.getCapacity(), mode, failures);
        } else if (be instanceof BarrelBlockEntity1201 br) {
            checkTankBounds(path + ".waterTank", br.waterTank().getAmount(), br.waterTank().getCapacity(), mode, failures);
        } else if (be instanceof CropMachineBlockEntity1201 cm) {
            checkTankBounds(path + ".waterTank", cm.waterTank().getAmount(), cm.waterTank().getCapacity(), mode, failures);
        } else if (be instanceof PumpBlockEntity1201 pm) {
            checkTankBounds(path + ".tank", pm.tank().getAmount(), pm.tank().getCapacity(), mode, failures);
        } else if (be instanceof MassFabricatorBlockEntity1201 mf) {
            checkTankBounds(path + ".uuTank", mf.uuTank().getAmount(), mf.uuTank().getCapacity(), mode, failures);
        } else if (be instanceof ReplicatorBlockEntity1201 rp) {
            checkTankBounds(path + ".uuTank", rp.uuTank().getAmount(), rp.uuTank().getCapacity(), mode, failures);
        } else if (be instanceof ReactorBlockEntity1201 rx) {
            if (rx.state().heat() < 0L) {
                failures.add("stress-adv-nbt[" + mode + "]: " + path + " negative reactor heat: " + rx.state().heat());
            }
        }
        // Generic sided fluid storage check (covers ProcessingMachine, FluidPipe, etc.)
        for (Direction side : new Direction[]{null, Direction.UP, Direction.DOWN, Direction.NORTH}) {
            Storage<FluidVariant> storage = FluidStorage.SIDED.find(world, pos, side);
            if (storage == null) continue;
            for (StorageView<FluidVariant> view : storage) {
                long amt = view.getAmount();
                long cap = view.getCapacity();
                if (amt < 0L || (cap > 0L && amt > cap)) {
                    failures.add("stress-adv-nbt[" + mode + "]: " + path + " sided fluid out of bounds: "
                            + amt + "/" + cap + " side=" + side);
                }
            }
        }
    }

    private static void checkTankBounds(String label, long amount, long capacity, String mode, List<String> failures) {
        if (amount < 0L || (capacity > 0L && amount > capacity)) {
            failures.add("stress-adv-nbt[" + mode + "]: " + label + " amount out of bounds: " + amount + "/" + capacity);
        }
    }

    private static int verifyLegacyNbtMigrations(ServerLevel world, BlockPos base, List<String> failures) {
        int checks = 0;

        // 1. MFE legacy armor slots "item2".."item5"
        BlockPos mfePos = base;
        Block mfeBlock = blockOf("mfe");
        if (mfeBlock != null) {
            placeClean(world, mfePos, mfeBlock.defaultBlockState());
            BlockEntity be = world.getBlockEntity(mfePos);
            if (be instanceof StorageBlockEntity1201 mfe) {
                CompoundTag leg = new CompoundTag();
                leg.putLong("stored", 123_456L);
                String[] armorIds = {"quantum_helmet", "quantum_chestplate", "quantum_leggings", "quantum_boots"};
                for (int i = 0; i < 4; i++) {
                    ItemStack st = itemStackOf(armorIds[i], 1);
                    leg.put("item" + (2 + i), com.ic2port.fabric.v26.util.ItemNbt1206.encodeItem(st));
                }
                com.ic2port.fabric.v26.util.View121.readBlockEntity(mfe, leg, world.registryAccess());
                CapturingPlayer opener = new CapturingPlayer(world, mfePos, "legacy_mfe_user");
                mfe.startOpen(opener);
                int received = 0;
                for (int i = 0; i < opener.getInventory().getContainerSize(); i++) {
                    ItemStack s = opener.getInventory().getItem(i);
                    if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().startsWith("quantum_")) {
                        received += s.getCount();
                    }
                }
                for (ItemStack d : opener.dropped) {
                    if (!d.isEmpty() && BuiltInRegistries.ITEM.getKey(d.getItem()).getPath().startsWith("quantum_")) {
                        received += d.getCount();
                    }
                }
                if (received != 4) {
                    failures.add("stress-legacy: MFE legacyArmor migration delivered " + received + "/4 pieces");
                }
                checks++;
            }
            world.removeBlockEntity(mfePos);
            world.setBlock(mfePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        // 2. Miner legacy 28-element items list
        BlockPos minerPos = base.offset(4, 0, 0);
        Block minerBlock = blockOf("miner");
        if (minerBlock != null) {
            placeClean(world, minerPos, minerBlock.defaultBlockState());
            BlockEntity be = world.getBlockEntity(minerPos);
            if (be instanceof MinerBlockEntity1201 miner) {
                CompoundTag leg = new CompoundTag();
                leg.putLong("energy", 5000L);
                ListTag list = new ListTag();
                for (int i = 0; i < 28; i++) {
                    ItemStack st = (i == MinerBlockEntity1201.DRILL_SLOT) ? itemStackOf("mining_drill", 1)
                            : (i == MinerBlockEntity1201.PIPE_SLOT) ? itemStackOf("mining_pipe", 12) : ItemStack.EMPTY;
                    list.add(st.isEmpty() ? new CompoundTag() : com.ic2port.fabric.v26.util.ItemNbt1206.encodeItem(st));
                }
                leg.put("items", list);
                com.ic2port.fabric.v26.util.View121.readBlockEntity(miner, leg, world.registryAccess());
                if (!miner.getItem(MinerBlockEntity1201.DRILL_SLOT).is(ModItems1201.byId("mining_drill"))) {
                    failures.add("stress-legacy: Miner 28-slot migration lost drill slot");
                }
                if (miner.getItem(MinerBlockEntity1201.PIPE_SLOT).getCount() != 12) {
                    failures.add("stress-legacy: Miner 28-slot migration lost pipe count");
                }
                if (!miner.getItem(28).isEmpty()) {
                    failures.add("stress-legacy: Miner 28-slot migration left slot 28 non-empty");
                }
                checks++;
            }
            world.removeBlockEntity(minerPos);
            world.setBlock(minerPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        // 3. Replicator legacy "uuMatter" int without uuTank
        BlockPos repPos = base.offset(8, 0, 0);
        Block repBlock = blockOf("replicator");
        if (repBlock != null) {
            placeClean(world, repPos, repBlock.defaultBlockState());
            BlockEntity be = world.getBlockEntity(repPos);
            if (be instanceof ReplicatorBlockEntity1201 rep) {
                CompoundTag leg = new CompoundTag();
                leg.putInt("uuMatter", 2500);
                com.ic2port.fabric.v26.util.View121.readBlockEntity(rep, leg, world.registryAccess());
                long expected = 2500L * (FluidConstants.BUCKET / 1000L);
                if (rep.uuTank().getAmount() != expected) {
                    failures.add("stress-legacy: Replicator uuMatter migration expected " + expected
                            + " droplets, got " + rep.uuTank().getAmount());
                }
                checks++;
            }
            world.removeBlockEntity(repPos);
            world.setBlock(repPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        // 4. Nuke legacy explosive slots 2..4
        BlockPos nukePos = base.offset(12, 0, 0);
        Block nukeBlock = blockOf("nuke");
        if (nukeBlock != null) {
            placeClean(world, nukePos, nukeBlock.defaultBlockState());
            BlockEntity be = world.getBlockEntity(nukePos);
            if (be instanceof NukeBlockEntity1201 nuke) {
                CompoundTag leg = new CompoundTag();
                ListTag list = new ListTag();
                for (int s = 2; s <= 4; s++) {
                    CompoundTag entry = com.ic2port.fabric.v26.util.ItemNbt1206.encodeItem(itemStackOf("industrial_tnt", 4));
                    entry.putByte("Slot", (byte) s);
                    list.add(entry);
                }
                leg.put("Items", list);
                com.ic2port.fabric.v26.util.View121.readBlockEntity(nuke, leg, world.registryAccess());
                if (nuke.getItem(NukeBlockEntity1201.EXPLOSIVE_SLOT).getCount() != 12) {
                    failures.add("stress-legacy: Nuke legacy slots 2..4 expected 12 ITNT, got "
                            + nuke.getItem(NukeBlockEntity1201.EXPLOSIVE_SLOT).getCount());
                }
                checks++;
            }
            world.removeBlockEntity(nukePos);
            world.setBlock(nukePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        return checks;
    }

    private static int verifyPortableItemHostileNbt(ServerLevel world, BlockPos pos, List<String> failures) {
        String[] ids = {
                "tool_box", "containment_box", "cropnalyzer", "universal_fluid_cell",
                "crystal_memory", "crop_seed_bag", "mfsu", "iron_tank"
        };
        int checks = 0;
        for (String id : ids) {
            Item item = ModItems1201.byId(id);
            if (item == null) {
                Identifier ident = Identifier.fromNamespaceAndPath("ic2port", id);
                if (BuiltInRegistries.ITEM.containsKey(ident)) {
                    Item candidate = BuiltInRegistries.ITEM.getValue(ident);
                    if (candidate != Items.AIR) item = candidate;
                }
            }
            if (item == null) {
                failures.add("stress-adv-item: missing item " + id);
                continue;
            }
            for (boolean hostile : new boolean[]{false, true}) {
                try {
                    ItemStack stack = new ItemStack(item);
                    if (hostile) {
                        CompoundTag nbt = new CompoundTag();
                        nbt.putLong("energy", -5000L);
                        nbt.putString("fluid", "invalid:fluid");
                        nbt.putLong("amount", -999L);
                        nbt.putString("scanned", "invalid:foo");
                        nbt.putString("crop", "invalid");
                        nbt.putInt("growth", -10);
                        nbt.putInt("gain", 999);
                        nbt.putInt("resistance", -5);
                        ListTag badItems = new ListTag();
                        CompoundTag e = new CompoundTag();
                        e.putByte("Slot", (byte) -3);
                        e.putString("id", "invalid:nope");
                        e.putByte("Count", (byte) 1);
                        badItems.add(e);
                        nbt.put("Items", badItems);
                        nbt.put("BlockEntityTag", buildHostileNbt(true));
                        com.ic2port.fabric.v26.util.ItemNbt1206.set(stack, nbt);
                    }
                    long ch = ChargeableItem1201.charge(stack);
                    if (ch < 0L) {
                        failures.add("stress-adv-item: negative charge on " + id + ": " + ch);
                    }
                    if ("universal_fluid_cell".equals(id)) {
                        FluidVariant fv = FluidCellItem1201.fluid(stack);
                        if (fv == null) {
                            failures.add("stress-adv-item: null FluidVariant on universal_fluid_cell");
                        }
                        Storage<FluidVariant> st = FluidCellItem1201.storageFor(stack, ContainerItemContext.withConstant(stack));
                        if (st != null) {
                            for (StorageView<FluidVariant> v : st) {
                                if (v.getAmount() < 0L) {
                                    failures.add("stress-adv-item: negative fluid amount on universal_fluid_cell");
                                }
                            }
                        }
                    }
                    if ("tool_box".equals(id) || "containment_box".equals(id) || "cropnalyzer".equals(id)) {
                        CapturingPlayer p = new CapturingPlayer(world, pos, "adv_item_" + id);
                        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
                        item.use(world, p, InteractionHand.MAIN_HAND);
                        if (p.capturedHandler != null) p.capturedHandler.removed(p);
                    }
                    checks++;
                } catch (Throwable t) {
                    failures.add("stress-adv-item: crash on " + id + " (hostile=" + hostile + "): " + t);
                }
            }
        }
        return checks;
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private record ClickOp(ContainerInput type, int slot, int button, @Nullable List<Integer> dragSlots) {
        void apply(AbstractContainerMenu handler, CapturingPlayer player) {
            if (type == ContainerInput.QUICK_CRAFT && dragSlots != null) {
                int mask = button == 0 ? 0 : 4;
                handler.clicked(-999, mask, ContainerInput.QUICK_CRAFT, player);
                for (int ds : dragSlots) {
                    handler.clicked(ds, mask | 1, ContainerInput.QUICK_CRAFT, player);
                }
                handler.clicked(-999, mask | 2, ContainerInput.QUICK_CRAFT, player);
            } else {
                handler.clicked(slot, button, type, player);
            }
        }
    }

    private static ClickOp nextRandomOp(AbstractContainerMenu handler, Random rng) {
        int size = Math.max(1, handler.slots.size());
        int roll = rng.nextInt(100);
        if (roll < 30) {
            return new ClickOp(ContainerInput.PICKUP, pickSlot(size, rng), rng.nextBoolean() ? 0 : 1, null);
        }
        if (roll < 52) {
            return new ClickOp(ContainerInput.QUICK_MOVE, rng.nextInt(size), 0, null);
        }
        if (roll < 68) {
            int btn = rng.nextInt(10) == 0 ? 40 : rng.nextInt(9);
            return new ClickOp(ContainerInput.SWAP, rng.nextInt(size), btn, null);
        }
        if (roll < 78) {
            return new ClickOp(ContainerInput.THROW, rng.nextInt(size), rng.nextBoolean() ? 0 : 1, null);
        }
        if (roll < 86) {
            return new ClickOp(ContainerInput.PICKUP_ALL, rng.nextInt(size), 0, null);
        }
        if (roll < 96) {
            int count = 2 + rng.nextInt(3);
            List<Integer> ds = new ArrayList<>(count);
            for (int i = 0; i < count; i++) ds.add(rng.nextInt(size));
            return new ClickOp(ContainerInput.QUICK_CRAFT, -999, rng.nextBoolean() ? 0 : 1, ds);
        }
        if (roll < 98) {
            return new ClickOp(ContainerInput.CLONE, rng.nextInt(size), 2, null);
        }
        int weird = rng.nextBoolean() ? -1 : -999;
        return new ClickOp(ContainerInput.PICKUP, weird, 0, null);
    }

    private static int pickSlot(int size, Random rng) {
        return rng.nextInt(25) == 0 ? -999 : rng.nextInt(size);
    }

    private static int runRandomClicks(String label, ServerLevel world, BlockPos pos,
            CapturingPlayer player, AbstractContainerMenu handler, Container backing, int realLimit,
            boolean useDirectBacking, @Nullable Item ignoreHostNbtItem,
            Map<String, Integer> baseline, int steps, Random rng, List<String> failures) {
        int done = 0;
        for (int step = 0; step < steps; step++) {
            ClickOp op = nextRandomOp(handler, rng);
            try {
                op.apply(handler, player);
            } catch (Throwable t) {
                failures.add("fuzz-gui: crash on " + label + " step=" + step + " op=" + op + ": " + t
                        + (t.getCause() != null ? " cause=" + t.getCause() : ""));
                break;
            }
            done++;
            String countErr = checkMaxCounts(player, handler, backing);
            if (countErr != null) {
                failures.add("fuzz-gui: invalid count on " + label + " step=" + step + " op=" + op + ": " + countErr);
                break;
            }
            Map<String, Integer> now = snapshotMultiset(
                    player, handler, backing, realLimit, useDirectBacking, pos, world, ignoreHostNbtItem);
            if (!baseline.equals(now)) {
                failures.add("fuzz-gui: conservation violated on " + label + " step=" + step
                        + " op=" + op + " diff=" + diffSummary(baseline, now));
                break;
            }
        }
        return done;
    }

    private static @Nullable String checkMaxCounts(CapturingPlayer player, AbstractContainerMenu handler, Container backing) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (!st.isEmpty() && (st.getCount() < 0 || st.getCount() > st.getMaxStackSize())) {
                return "player slot " + i + " has " + st.getCount() + "/" + st.getMaxStackSize() + " " + st.getItem();
            }
        }
        ItemStack cursor = handler.getCarried();
        if (!cursor.isEmpty() && (cursor.getCount() < 0 || cursor.getCount() > cursor.getMaxStackSize())) {
            return "cursor has " + cursor.getCount() + "/" + cursor.getMaxStackSize() + " " + cursor.getItem();
        }
        for (int i = 0; i < backing.getContainerSize(); i++) {
            ItemStack st = backing.getItem(i);
            if (!st.isEmpty() && (st.getCount() < 0 || st.getCount() > st.getMaxStackSize())) {
                return "backing slot " + i + " has " + st.getCount() + "/" + st.getMaxStackSize() + " " + st.getItem();
            }
        }
        return null;
    }

    private static Map<String, Integer> snapshotMultiset(CapturingPlayer player, AbstractContainerMenu handler,
            Container backing, int realLimit, boolean useDirectBacking, BlockPos pos, ServerLevel world,
            @Nullable Item ignoreHostNbtItem) {
        Map<String, Integer> out = new TreeMap<>();
        addInventory(out, player.getInventory(), 0, player.getInventory().getContainerSize(), ignoreHostNbtItem);
        addStack(out, handler.getCarried(), ignoreHostNbtItem);
        for (ItemStack d : player.dropped) addStack(out, d, ignoreHostNbtItem);
        for (ItemEntity ie : world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6.0), e -> true)) {
            addStack(out, ie.getItem(), ignoreHostNbtItem);
        }
        if (useDirectBacking) {
            addInventory(out, backing, 0, realLimit, ignoreHostNbtItem);
        } else {
            IdentityHashMap<Container, Set<Integer>> seen = new IdentityHashMap<>();
            for (Slot s : handler.slots) {
                if (s.container == player.getInventory()) continue;
                Set<Integer> idxs = seen.computeIfAbsent(s.container, k -> new HashSet<>());
                if (idxs.add(s.getContainerSlot())) {
                    addStack(out, s.getItem(), ignoreHostNbtItem);
                }
            }
        }
        return out;
    }

    private static Map<String, Integer> snapshotTwoPlayer(CapturingPlayer p1, AbstractContainerMenu h1,
            CapturingPlayer p2, AbstractContainerMenu h2, Container backing, int realLimit, BlockPos pos, ServerLevel world) {
        Map<String, Integer> out = new TreeMap<>();
        addInventory(out, p1.getInventory(), 0, p1.getInventory().getContainerSize(), null);
        addInventory(out, p2.getInventory(), 0, p2.getInventory().getContainerSize(), null);
        addStack(out, h1.getCarried(), null);
        addStack(out, h2.getCarried(), null);
        for (ItemStack d : p1.dropped) addStack(out, d, null);
        for (ItemStack d : p2.dropped) addStack(out, d, null);
        for (ItemEntity ie : world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6.0), e -> true)) {
            addStack(out, ie.getItem(), null);
        }
        addInventory(out, backing, 0, realLimit, null);
        return out;
    }

    private static Map<String, Integer> snapshotInventoryOnly(Container inv, int from, int to) {
        Map<String, Integer> out = new TreeMap<>();
        addInventory(out, inv, from, Math.min(to, inv.getContainerSize()), null);
        return out;
    }

    private static void addInventory(Map<String, Integer> out, Container inv, int from, int to,
            @Nullable Item ignoreHostNbtItem) {
        for (int i = from; i < to; i++) {
            addStack(out, inv.getItem(i), ignoreHostNbtItem);
        }
    }

    private static void addStack(Map<String, Integer> out, ItemStack stack, @Nullable Item ignoreHostNbtItem) {
        if (stack == null || stack.isEmpty()) return;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String key;
        if (ignoreHostNbtItem != null && stack.is(ignoreHostNbtItem)) {
            key = id;
        } else {
            key = com.ic2port.fabric.v26.util.ItemNbt1206.hasNbt(stack) ? (id + com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).toString()) : id;
        }
        out.merge(key, stack.getCount(), Integer::sum);
    }

    private static String diffSummary(Map<String, Integer> before, Map<String, Integer> after) {
        Set<String> keys = new HashSet<>(before.keySet());
        keys.addAll(after.keySet());
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (String k : keys) {
            int b = before.getOrDefault(k, 0);
            int a = after.getOrDefault(k, 0);
            if (b != a) {
                if (shown++ > 0) sb.append(", ");
                sb.append(k).append(":").append(b).append("->").append(a);
                if (shown >= 6) break;
            }
        }
        return sb.toString();
    }

    private static @Nullable Container findContainerInventory(AbstractContainerMenu handler, Container playerInv) {
        for (Slot s : handler.slots) {
            if (s.container != playerInv) return s.container;
        }
        return null;
    }

    private static Map<FluidVariant, Long> snapshotFluidStorage(Storage<FluidVariant> storage) {
        Map<FluidVariant, Long> map = new java.util.LinkedHashMap<>();
        for (StorageView<FluidVariant> view : storage) {
            if (!view.isResourceBlank() && view.getAmount() > 0) {
                map.merge(view.getResource(), view.getAmount(), Long::sum);
            }
        }
        return map;
    }

    private static void seedPlayerInventory(CapturingPlayer player, boolean avoidCraftableCombos) {
        player.getInventory().clearContent();
        int s = 0;
        player.getInventory().setItem(s++, itemStackOf("iron_ore", 16));
        player.getInventory().setItem(s++, new ItemStack(Items.COBBLESTONE, 32));
        player.getInventory().setItem(s++, itemStackOf("re_battery", 1));
        player.getInventory().setItem(s++, itemStackOf("overclocker_upgrade", 4));
        player.getInventory().setItem(s++, itemStackOf("fluid_pulling_upgrade", 2));
        player.getInventory().setItem(s++, itemStackOf("universal_fluid_cell", 4));
        player.getInventory().setItem(s++, itemStackOf("industrial_tnt", 16));
        player.getInventory().setItem(s++, itemStackOf("uranium_fuel_rod", 1));
        player.getInventory().setItem(s++, itemStackOf("turning_blank", 4));
        player.getInventory().setItem(s++, itemStackOf("personal_safe", 1));
        player.getInventory().setItem(s++, new ItemStack(Items.SHULKER_BOX, 1));
        player.getInventory().setItem(s++, itemStackOf("tool_box", 1));
        player.getInventory().setItem(s++, itemStackOf("containment_box", 1));
        player.getInventory().setItem(s++, itemStackOf("mining_pipe", 16));
        player.getInventory().setItem(s++, itemStackOf("od_scanner", 1));
        player.getInventory().setItem(s++, itemStackOf("tfbp_cultivation", 1));
        player.getInventory().setItem(s++, itemStackOf("weed_ex_cell", 4));
        player.getInventory().setItem(s++, itemStackOf("memory_crystal", 1));
        player.getInventory().setItem(s++, itemStackOf("uranium_235", 8));
        if (!avoidCraftableCombos) {
            player.getInventory().setItem(s++, new ItemStack(Items.COAL, 16));
            player.getInventory().setItem(s++, new ItemStack(Items.LAPIS_LAZULI, 16));
            player.getInventory().setItem(s++, new ItemStack(Items.REDSTONE, 16));
            player.getInventory().setItem(s++, itemStackOf("forge_hammer", 1));
        }
        player.setItemInHand(InteractionHand.OFF_HAND, itemStackOf("industrial_tnt", 8));
    }

    private static Block blockOf(String id) {
        Identifier ident = Identifier.fromNamespaceAndPath("ic2port", id);
        return BuiltInRegistries.BLOCK.containsKey(ident) ? BuiltInRegistries.BLOCK.getValue(ident) : null;
    }

    private static ItemStack itemStackOf(String id, int count) {
        Item item = ModItems1201.byId(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    private static void placeClean(ServerLevel world, BlockPos pos, BlockState state) {
        world.getChunk(pos);
        world.removeBlockEntity(pos);
        world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        world.setBlock(pos, state, Block.UPDATE_ALL);
    }

    private static void clearEntitiesNear(ServerLevel world, BlockPos pos, double radius) {
        for (ItemEntity ie : world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(radius), e -> true)) {
            ie.discard();
        }
    }

    private static final class CapturingPlayer extends Player {
        @Nullable AbstractContainerMenu capturedHandler;
        final List<ItemStack> dropped = new ArrayList<>();

        CapturingPlayer(ServerLevel world, BlockPos pos, String name) {
            super(world, new GameProfile(UUID.randomUUID(), name));
            setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
            getAbilities().instabuild = false;
            getAbilities().mayBuild = true;
        }

        @Override public boolean isSpectator() { return false; }
        @Override public boolean isCreative() { return false; }
        @Override public net.minecraft.world.level.GameType gameMode() { return (false) ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL; }

        @Override public OptionalInt openMenu(@Nullable MenuProvider factory) {
            if (factory == null) return OptionalInt.empty();
            capturedHandler = factory.createMenu(1, getInventory(), this);
            return capturedHandler != null ? OptionalInt.of(1) : OptionalInt.empty();
        }

        //? if <26.3 {
        @Override public @Nullable ItemEntity drop(ItemStack stack, boolean throwRandomly, boolean retainOwnership) {
        //? } else {
        /*@Override public @Nullable ItemEntity drop(ItemStack stack, boolean throwRandomly, net.minecraft.util.Prediction prediction) {*///? }
            if (stack != null && !stack.isEmpty()) {
                dropped.add(stack.copy());
            }
            return null;
        }
    }
}
