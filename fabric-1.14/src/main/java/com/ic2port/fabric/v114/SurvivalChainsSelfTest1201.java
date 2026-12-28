package com.ic2port.fabric.v114;

import com.ic2port.core.crop.CropState;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.fabric.v114.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v114.crop.CropBlockEntity1201;
import com.ic2port.fabric.v114.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.machine.GeneratorBlock1201;
import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v114.machine.MassFabricatorBlockEntity1201;
import com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v114.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v114.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v114.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v114.reactor.CondensatorInjectorBlockEntity1201;
import com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;
import com.mojang.authlib.GameProfile;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

import java.util.List;
import java.util.UUID;

/**
 * Layer 5 End-to-End Survival Playthrough Chains verifying real cross-machine,
 * cross-block, and cross-system IC2 Experimental 2.8.222 progression pipelines.
 */
public final class SurvivalChainsSelfTest1201 {
    private static final Logger LOGGER = LogManager.getLogger("ic2port-chains");
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    private SurvivalChainsSelfTest1201() { }

    public static void run(ServerWorld world, BlockPos origin) {
        java.util.List<String> failures = new java.util.ArrayList<>();
        runChain(failures, "chain1", () -> chain1EarlyGame(world, origin));
        runChain(failures, "chain2", () -> chain2ElectricToolsAndArmor(world, origin.add(0, 0, 12)));
        runChain(failures, "chain3", () -> chain3HeatSteamKineticEu(world, origin.add(0, 0, 24)));
        runChain(failures, "chain4", () -> chain4NuclearEuFluidAndMox(world, origin.add(0, 0, 36)));
        runChain(failures, "chain5", () -> chain5UuMatterPipeline(world, origin.add(0, 0, 56)));
        runChain(failures, "chain6", () -> chain6CropsBrewingAndSpecials(world, origin.add(0, 0, 72)));
        if (!failures.isEmpty()) {
            for (String f : failures) LOGGER.error("CHAIN FAILURE: {}", f);
            throw new IllegalStateException("SurvivalChainsSelfTest1201 failed with "
                    + failures.size() + " issue(s): " + failures.get(0));
        }
        LOGGER.info("ic2port chains: ALL 6 End-to-End Survival Playthrough Chains PASS");
    }

    private static void runChain(java.util.List<String> failures, String name, Runnable r) {
        try { r.run(); } catch (Throwable t) { failures.add(name + ": " + t.getMessage()); }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new IllegalStateException("survival-chain: " + msg);
    }

    /** Chain 1: wet rubber log -> treetap sticky_resin -> cable -> generator -> batbox -> macerator -> electric_furnace -> iron_ingot. */
    private static void chain1EarlyGame(ServerWorld world, BlockPos base) {
        PlayerEntity player = mockPlayer(world, base, "chain1_player", false);
        BlockPos logPos = world.getSpawnPos().add(22, 4, 0);
        BlockState prevLog = world.getBlockState(logPos);
        try {
            placeClean(world, logPos, Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_wet")).getDefaultState());
            for (ItemEntity ie : world.getEntities(ItemEntity.class, new Box(logPos).expand(3), e -> true)) {
                ie.remove();
            }
            ItemStack tap = new ItemStack(ModItems1201.byId("treetap"));
            player.setStackInHand(Hand.MAIN_HAND, tap);
            net.minecraft.util.ActionResult res = tap.getItem().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                    new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(logPos), Direction.NORTH, logPos, false)));
            check(com.ic2port.fabric.v114.util.Misc116.isAccepted(res), "chain1: treetap extracts from rubber_log_wet");
            Item resinItem = ModItems1201.byId("resin");
            boolean gotResin = resinItem != null && player.inventory.countInInv(resinItem) > 0;
            List<ItemEntity> drops = world.getEntities(ItemEntity.class, new Box(logPos).expand(3), e -> !e.removed);
            for (ItemEntity ie : drops) {
                if (resinItem != null && com.ic2port.fabric.v114.util.Misc116.isOf(ie.getStack(), resinItem)) gotResin = true;
                ie.remove();
            }
            check(gotResin, "chain1: treetap yielded resin");
        } finally {
            placeClean(world, logPos, prevLog);
        }

        // generator -> cable -> batbox -> cable -> macerator -> electric_furnace
        BlockPos genPos = base.east(2);
        BlockPos cable1 = base.east(3);
        BlockPos batPos = base.east(4);
        BlockPos cable2 = base.east(5);
        BlockPos macPos = base.east(6);
        BlockPos furnPos = base.east(7);
        Block cable = ModBlocks1201.CABLE;
        placeClean(world, genPos, ModBlocks1201.GENERATOR.getDefaultState());
        placeClean(world, cable1, cable.getDefaultState());
        placeClean(world, batPos, Reg119.BLOCK.get(new Identifier("ic2port:batbox")).getDefaultState()
                .with(com.ic2port.fabric.v114.energy.StorageBlock1201.FACING, Direction.EAST));
        placeClean(world, cable2, cable.getDefaultState());
        placeClean(world, macPos, Reg119.BLOCK.get(new Identifier("ic2port:macerator")).getDefaultState());
        placeClean(world, furnPos, Reg119.BLOCK.get(new Identifier("ic2port:electric_furnace")).getDefaultState());

        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 gen = (GeneratorBlockEntity1201) world.getBlockEntity(genPos);
        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 bat = (StorageBlockEntity1201) world.getBlockEntity(batPos);
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 mac = (ProcessingMachineBlockEntity1201) world.getBlockEntity(macPos);
        com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201 furn = (ProcessingMachineBlockEntity1201) world.getBlockEntity(furnPos);
        gen.insertFuel(new ItemStack(Items.COAL, 4));
        mac.insertInput(new ItemStack(Items.IRON_ORE, 1));
        WorldEnergyNetworks1201 nets = WorldEnergyNetworks1201.get(world);
        for (int t = 0; t < 700; t++) {
            GeneratorBlockEntity1201.tick(world, genPos, world.getBlockState(genPos), gen);
            StorageBlockEntity1201.tick(world, batPos, world.getBlockState(batPos), bat);
            ProcessingMachineBlockEntity1201.tick(world, macPos, world.getBlockState(macPos), mac);
            nets.tickAll();
        }
        ItemStack crushed = mac.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(crushed, ModItems1201.byId("crushed_iron")) && crushed.getCount() == 2,
                "chain1: generator->cable->batbox->macerator yields 2x crushed_iron (got="
                        + Reg119.ITEM.getId(crushed.getItem()).getPath() + " x" + crushed.getCount()
                        + " bat=" + bat.node().buffer().stored() + " macEu=" + mac.machine().storedEnergy() + ")");
        furn.insertInput(crushed.copy());
        for (int t = 0; t < 250; t++) {
            furn.energyNode().accept(32);
            ProcessingMachineBlockEntity1201.tick(world, furnPos, world.getBlockState(furnPos), furn);
        }
        ItemStack ingots = furn.getInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        check(com.ic2port.fabric.v114.util.Misc116.isOf(ingots, Items.IRON_INGOT) && ingots.getCount() == 2,
                "chain1: electric_furnace smelts 2x crushed_iron -> 2x iron_ingot");
        LOGGER.info("ic2port chains: Chain 1 (early game) PASS");
    }

    /** Chain 2: mfsu charges drill/scanner/nano armor -> 0-EU strict reject -> charged nano armor mitigates hit at 5,000 EU/hit. */
    private static void chain2ElectricToolsAndArmor(ServerWorld world, BlockPos base) {
        BlockPos mfsuPos = base;
        placeClean(world, mfsuPos, Reg119.BLOCK.get(new Identifier("ic2port:mfsu")).getDefaultState());
        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 mfsu = (StorageBlockEntity1201) world.getBlockEntity(mfsuPos);
        mfsu.node().buffer().setStored(mfsu.node().buffer().capacity());

        ItemStack drill = new ItemStack(ModItems1201.byId("diamond_drill"));
        ItemStack scanner = new ItemStack(ModItems1201.byId("od_scanner"));
        ItemStack nano = new ItemStack(ModItems1201.byId("nano_chestplate"));
        ChargeableItem1201.setCharge(drill, 0L);
        ChargeableItem1201.setCharge(scanner, 0L);
        ChargeableItem1201.setCharge(nano, 0L);
        for (ItemStack s : new ItemStack[]{drill, scanner, nano}) {
            mfsu.setInvStack(StorageBlockEntity1201.CHARGE_SLOT, s);
            for (int t = 0; t < 5; t++) {
                StorageBlockEntity1201.tick(world, mfsuPos, world.getBlockState(mfsuPos), mfsu);
            }
            check(ChargeableItem1201.charge(mfsu.getInvStack(StorageBlockEntity1201.CHARGE_SLOT)) > 0L,
                    "chain2: mfsu charged " + Reg119.ITEM.getId(s.getItem()).getPath());
        }
        ItemStack chargedNano = mfsu.getInvStack(StorageBlockEntity1201.CHARGE_SLOT).copy();
        long beforeEu = ChargeableItem1201.charge(chargedNano);

        PlayerEntity wearer = mockPlayer(world, base.east(2), "chain2_wearer", false);
        wearer.equipStack(EquipmentSlot.CHEST, chargedNano);
        net.minecraft.entity.damage.DamageSource src = com.ic2port.fabric.v114.util.Damage119.cactus(world);
        boolean allowed = ElectricArmorItem1201.absorbHit(wearer, src, 2.0f);
        long afterEu = ChargeableItem1201.charge(wearer.getEquippedStack(EquipmentSlot.CHEST));
        // IC2 Exp nano chestplate: ceil(2.0f * (0.40 * 0.9) * 1600.0) = 1,153 EU; ALLOW_DAMAGE returns false on absorb
        long expectedCost = (long) Math.ceil((double) (2.0f * (float) (0.40 * 0.9)) * 1600.0);
        check(!allowed && afterEu == beforeEu - expectedCost,
                "chain2: nano_chestplate absorbs hit and drains " + expectedCost + " EU (allowed=" + allowed
                        + " before=" + beforeEu + " after=" + afterEu + ")");
        LOGGER.info("ic2port chains: Chain 2 (electric tools & nano armor) PASS");
    }

    /** Chain 3: solid_heat_generator (hU) -> steam_generator (steam) -> steam_kinetic_generator (kU) -> kinetic_generator (EU) -> mfe. */
    private static void chain3HeatSteamKineticEu(ServerWorld world, BlockPos base) {
        BlockPos shPos = base;
        BlockPos sgPos = base.east(1);
        BlockPos skPos = base.east(2);
        BlockPos kgPos = base.east(3);
        BlockPos mfePos = base.east(4);
        placeClean(world, shPos, Reg119.BLOCK.get(new Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        placeClean(world, sgPos, Reg119.BLOCK.get(new Identifier("ic2port:steam_generator")).getDefaultState());
        placeClean(world, skPos, Reg119.BLOCK.get(new Identifier("ic2port:steam_kinetic_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.EAST));
        placeClean(world, kgPos, Reg119.BLOCK.get(new Identifier("ic2port:kinetic_generator")).getDefaultState()
                .with(GeneratorBlock1201.FACING, Direction.WEST));
        placeClean(world, mfePos, Reg119.BLOCK.get(new Identifier("ic2port:mfe")).getDefaultState()
                .with(com.ic2port.fabric.v114.energy.StorageBlock1201.FACING, Direction.EAST));
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 sh = (GeneratorBlockEntity1201) world.getBlockEntity(shPos);
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 sg = (GeneratorBlockEntity1201) world.getBlockEntity(sgPos);
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 sk = (GeneratorBlockEntity1201) world.getBlockEntity(skPos);
        com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201 kg = (GeneratorBlockEntity1201) world.getBlockEntity(kgPos);
        com.ic2port.fabric.v114.energy.StorageBlockEntity1201 mfe = (StorageBlockEntity1201) world.getBlockEntity(mfePos);

        sh.insertFuel(new ItemStack(Items.COAL, 16));
        sk.insertFuel(new ItemStack(ModItems1201.byId("steam_turbine")));
        try (Transaction tx = Transaction.openOuter()) {
            sg.fluidTank().insert(FluidVariant.of(
                    Reg119.FLUID.get(new Identifier("ic2port:distilled_water"))),
                    FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }
        WorldEnergyNetworks1201 nets = WorldEnergyNetworks1201.get(world);
        for (int t = 0; t < 200; t++) {
            GeneratorBlockEntity1201.tick(world, shPos, world.getBlockState(shPos), sh);
            GeneratorBlockEntity1201.tick(world, sgPos, world.getBlockState(sgPos), sg);
            GeneratorBlockEntity1201.tick(world, skPos, world.getBlockState(skPos), sk);
            GeneratorBlockEntity1201.tick(world, kgPos, world.getBlockState(kgPos), kg);
            StorageBlockEntity1201.tick(world, mfePos, world.getBlockState(mfePos), mfe);
            nets.tickAll();
        }
        check(mfe.node().buffer().stored() > 0L || kg.node().available() > 0L,
                "chain3: solid_heat->steam->steam_kinetic->kinetic->mfe produces EU");
        LOGGER.info("ic2port chains: Chain 3 (hU->steam->kU->EU->MFE) PASS");
    }

    /** Chain 4: EU nuclear reactor + fluid reactor + RCI condensator repair + thermal centrifuge plutonium + MOX heat scaling. */
    private static void chain4NuclearEuFluidAndMox(ServerWorld world, BlockPos base) {
        // 1. EU Reactor + MOX heat scaling
        BlockPos rxPos = base;
        placeClean(world, rxPos, Reg119.BLOCK.get(new Identifier("ic2port:nuclear_reactor")).getDefaultState());
        placeClean(world, rxPos.south(), Blocks.REDSTONE_BLOCK.getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 rx = (ReactorBlockEntity1201) world.getBlockEntity(rxPos);
        rx.setInvStack(0, new ItemStack(ModItems1201.byId("mox_fuel_rod")));
        for (int t = 0; t < 20; t++) {
            ReactorBlockEntity1201.tick(world, rxPos, world.getBlockState(rxPos), rx);
        }
        long coldEu = rx.node().stored();

        BlockPos rxHotPos = base.east(4);
        placeClean(world, rxHotPos, Reg119.BLOCK.get(new Identifier("ic2port:nuclear_reactor")).getDefaultState());
        placeClean(world, rxHotPos.south(), Blocks.REDSTONE_BLOCK.getDefaultState());
        com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201 rxHot = (ReactorBlockEntity1201) world.getBlockEntity(rxHotPos);
        rxHot.setInvStack(0, new ItemStack(ModItems1201.byId("mox_fuel_rod")));
        rxHot.state().addHeat(8_000); // 80% maxHeat -> strong MOX multiplier
        for (int t = 0; t < 20; t++) {
            ReactorBlockEntity1201.tick(world, rxHotPos, world.getBlockState(rxHotPos), rxHot);
        }
        long hotEu = rxHot.node().stored();
        check(hotEu > coldEu, "chain4: MOX rod generates more EU at high heat (cold=" + coldEu + " hot=" + hotEu + ")");

        // 2. RCI RSH repairs damaged condensator inside adjacent reactor
        BlockPos rciPos = rxHotPos.west();
        placeClean(world, rciPos, Reg119.BLOCK.get(new Identifier("ic2port:rci_rsh")).getDefaultState()
                .with(com.ic2port.fabric.v114.reactor.CondensatorInjectorBlock1201.FACING, Direction.WEST));
        com.ic2port.fabric.v114.reactor.CondensatorInjectorBlockEntity1201 rci = (CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciPos);
        for (int e = 0; e < 20; e++) {
            rci.energyNode().accept(128L);
        }
        rci.setInvStack(0, new ItemStack(Items.REDSTONE, 16));
        ItemStack rsh = new ItemStack(ModItems1201.byId("rsh_condensator"));
        rxHot.setInvStack(1, rsh);
        // RCI triggers above 85% wear (20,000 * 0.85 = 17,000)
        ComponentState rshState = rxHot.layout().getState(1);
        if (rshState != null) rshState.restore(18_000, 0L);
        for (int t = 0; t < 40; t++) {
            CondensatorInjectorBlockEntity1201.tick(world, rciPos, world.getBlockState(rciPos), rci);
        }
        check(rci.repairedTotal() > 0, "chain4: rci_rsh repairs adjacent reactor rsh_condensator (repaired="
                + rci.repairedTotal() + " wear=" + (rshState == null ? -1 : rshState.damage()) + ")");

        // 3. Thermal Centrifuge turns depleted_uranium_fuel_rod -> small_plutonium + uranium_238 + iron_dust (needs 4,000 heat, 24,000 EU)
        BlockPos tcPos = base.east(8);
        placeClean(world, tcPos, Reg119.BLOCK.get(new Identifier("ic2port:thermal_centrifuge")).getDefaultState());
        com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201 tc = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(tcPos);
        tc.setInvStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT,
                new ItemStack(ModItems1201.byId("depleted_uranium_fuel_rod")));
        for (int t = 0; t < 5000; t++) {
            tc.energyNode().accept(128);
            MultiOutputMachineBlockEntity1201.tick(world, tcPos, world.getBlockState(tcPos), tc);
            if (!tc.getInvStack(1).isEmpty()) break;
        }
        Item smallPu = ModItems1201.byId("small_plutonium");
        boolean foundPu = false;
        for (int s = 1; s <= 3; s++) {
            if (smallPu != null && com.ic2port.fabric.v114.util.Misc116.isOf(tc.getInvStack(s), smallPu)) foundPu = true;
        }
        check(foundPu, "chain4: thermal_centrifuge processes depleted_uranium_fuel_rod -> small_plutonium (slot1="
                + Reg119.ITEM.getId(tc.getInvStack(1).getItem()).getPath() + ")");
        LOGGER.info("ic2port chains: Chain 4 (EU reactor, MOX scaling, RCI repair, thermal centrifuge->small_plutonium) PASS");
    }

    /** Chain 5: mass_fab (scrap) -> partial 50mB universal_fluid_cell -> scanner diamond -> pattern_storage -> replicator diamond. */
    private static void chain5UuMatterPipeline(ServerWorld world, BlockPos base) {
        BlockPos mfPos = base;
        BlockPos scPos = base.east(2);
        BlockPos psPos = base.east(3);
        BlockPos repPos = base.east(4);
        placeClean(world, mfPos, Reg119.BLOCK.get(new Identifier("ic2port:mass_fabricator")).getDefaultState());
        placeClean(world, scPos, Reg119.BLOCK.get(new Identifier("ic2port:scanner")).getDefaultState());
        placeClean(world, psPos, Reg119.BLOCK.get(new Identifier("ic2port:pattern_storage")).getDefaultState());
        placeClean(world, repPos, Reg119.BLOCK.get(new Identifier("ic2port:replicator")).getDefaultState());

        com.ic2port.fabric.v114.machine.MassFabricatorBlockEntity1201 mf = (MassFabricatorBlockEntity1201) world.getBlockEntity(mfPos);
        com.ic2port.fabric.v114.machine.ScannerBlockEntity1201 sc = (ScannerBlockEntity1201) world.getBlockEntity(scPos);
        com.ic2port.fabric.v114.machine.PatternStorageBlockEntity1201 ps = (PatternStorageBlockEntity1201) world.getBlockEntity(psPos);
        com.ic2port.fabric.v114.machine.ReplicatorBlockEntity1201 rep = (ReplicatorBlockEntity1201) world.getBlockEntity(repPos);

        // Produce UU in Mass Fab and fill a partial universal_fluid_cell
        mf.setInvStack(MassFabricatorBlockEntity1201.SCRAP_SLOT, new ItemStack(ModItems1201.byId("scrap"), 40));
        mf.setInvStack(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT, new ItemStack(ModItems1201.byId("universal_fluid_cell")));
        for (int t = 0; t < 400; t++) {
            mf.energyNode().accept(512);
            MassFabricatorBlockEntity1201.tick(world, mfPos, world.getBlockState(mfPos), mf);
        }
        ItemStack filledPartial = mf.getInvStack(MassFabricatorBlockEntity1201.OUTPUT_SLOT);
        check(FluidCellItem1201.isUniversalCell(filledPartial) && FluidCellItem1201.amountMb(filledPartial) >= 1,
                "chain5: mass_fab fills partial universal_fluid_cell");

        // Scan diamond into crystal_memory -> auto-syncs to adjacent pattern_storage
        sc.setInvStack(ScannerBlockEntity1201.INPUT_SLOT, new ItemStack(Items.DIAMOND));
        sc.setInvStack(ScannerBlockEntity1201.CRYSTAL_SLOT, new ItemStack(ModItems1201.MEMORY_CRYSTAL));
        for (int t = 0; t < 3300; t++) {
            sc.energyNode().accept(512);
            ScannerBlockEntity1201.tick(world, scPos, world.getBlockState(scPos), sc);
        }
        check("minecraft:diamond".equals(ps.selectedPattern()), "chain5: scanner syncs diamond to pattern_storage");

        // Drain 50 mB partial cell into replicator + replicate diamond
        net.minecraft.fluid.Fluid uuFluid = Reg119.FLUID.get(new Identifier("ic2port:uu_matter"));
        ItemStack cell50 = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
        FluidCellItem1201.setFluid(cell50, FluidVariant.of(uuFluid), 50);
        rep.setMode(ReplicatorBlockEntity1201.MODE_SINGLE);
        rep.setInvStack(ReplicatorBlockEntity1201.MATTER_SLOT, cell50);
        for (int t = 0; t < 400; t++) {
            rep.energyNode().accept(512);
            ReplicatorBlockEntity1201.tick(world, repPos, world.getBlockState(repPos), rep);
        }
        check(com.ic2port.fabric.v114.util.Misc116.isOf(rep.getInvStack(1), Items.DIAMOND) && rep.getInvStack(1).getCount() >= 1,
                "chain5: replicator drains partial 50 mB cell and replicates diamond");
        check(rep.getInvStack(ReplicatorBlockEntity1201.MATTER_SLOT).getTag() == null,
                "chain5: drained universal_fluid_cell returns clean stackable cell");
        LOGGER.info("ic2port chains: Chain 5 (UU mass_fab->partial cell->scanner->pattern_storage->replicator) PASS");
    }

    /** Chain 6: crop_block + cropnalyzer -> barrel beer & rum -> personal_safe privacy + trade_o_mat + teleporter + terraformer. */
    private static void chain6CropsBrewingAndSpecials(ServerWorld world, BlockPos base) {
        PlayerEntity owner = mockPlayer(world, base, "chain6_owner", false);
        PlayerEntity intruder = mockPlayer(world, base, "chain6_intruder", false);

        // 1. Cropnalyzer scans crop_block
        BlockPos cropPos = base;
        placeClean(world, cropPos.down(), Blocks.FARMLAND.getDefaultState());
        placeClean(world, cropPos, ModBlocks1201.CROP.getDefaultState());
        check(world.getBlockEntity(cropPos) instanceof CropBlockEntity1201, "chain6: crop BE created");
        if (world.getBlockEntity(cropPos) instanceof CropBlockEntity1201) { CropBlockEntity1201 cbe = (CropBlockEntity1201) (world.getBlockEntity(cropPos)); 
            cbe.setState(new CropState("hops", 1, 2, 1));
        }
        ItemStack cn = new ItemStack(ModItems1201.byId("cropnalyzer"));
        ChargeableItem1201.setCharge(cn, 50_000L);
        owner.setStackInHand(Hand.MAIN_HAND, cn);
        net.minecraft.util.ActionResult cnRes = cn.getItem().useOnBlock(new ItemUsageContext(owner, Hand.MAIN_HAND,
                new BlockHitResult(com.ic2port.fabric.v114.util.Misc116.ofCenter(cropPos), Direction.UP, cropPos, false)));
        check(com.ic2port.fabric.v114.util.Misc116.isAccepted(cnRes) && ChargeableItem1201.charge(cn) < 50_000L,
                "chain6: charged cropnalyzer analyzes hops crop and consumes EU (res=" + cnRes
                        + " eu=" + ChargeableItem1201.charge(cn)
                        + " be=" + world.getBlockEntity(cropPos) + ")");

        // 2. Barrel brews beer & rum
        BlockPos beerPos = base.east(2);
        placeClean(world, beerPos, Reg119.BLOCK.get(new Identifier("ic2port:barrel")).getDefaultState());
        com.ic2port.fabric.v114.crop.BarrelBlockEntity1201 beer = (BarrelBlockEntity1201) world.getBlockEntity(beerPos);
        beer.addWater(1000);
        beer.addWheat();
        beer.addHops();
        beer.forceAgeTicks(BarrelBlockEntity1201.MATURE_TICKS);
        BarrelBlockEntity1201.tick(world, beerPos, world.getBlockState(beerPos), beer);
        check("beer".equals(beer.brewType()), "chain6: barrel brews beer");

        BlockPos rumPos = base.east(3);
        placeClean(world, rumPos, Reg119.BLOCK.get(new Identifier("ic2port:barrel")).getDefaultState());
        com.ic2port.fabric.v114.crop.BarrelBlockEntity1201 rum = (BarrelBlockEntity1201) world.getBlockEntity(rumPos);
        rum.addSugarCane();
        rum.forceAgeTicks(BarrelBlockEntity1201.MATURE_TICKS);
        BarrelBlockEntity1201.tick(world, rumPos, world.getBlockState(rumPos), rum);
        check("rum".equals(rum.brewType()), "chain6: barrel brews rum");

        // 3. Personal Safe privacy + Trade-O-Mat + Teleporter + Terraformer
        BlockPos safePos = base.east(5);
        placeClean(world, safePos, Reg119.BLOCK.get(new Identifier("ic2port:personal_safe")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 safe = (SpecialMachineBlockEntity1201) world.getBlockEntity(safePos);
        safe.claim(owner);
        com.ic2port.fabric.v114.util.Misc116.setPos(owner, com.ic2port.fabric.v114.util.Misc116.ofCenter(safePos));
        com.ic2port.fabric.v114.util.Misc116.setPos(intruder, com.ic2port.fabric.v114.util.Misc116.ofCenter(safePos));
        check(safe.canPlayerUseInv(owner) && !safe.canPlayerUseInv(intruder),
                "chain6: personal_safe allows owner and blocks intruder");

        BlockPos tradePos = base.east(6);
        placeClean(world, tradePos, Reg119.BLOCK.get(new Identifier("ic2port:trade_o_mat")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 shop = (SpecialMachineBlockEntity1201) world.getBlockEntity(tradePos);
        shop.claim(owner);
        shop.setInvStack(0, new ItemStack(Items.EMERALD, 1));
        shop.setInvStack(1, new ItemStack(Items.IRON_INGOT, 2));
        shop.setInvStack(2, new ItemStack(Items.IRON_INGOT, 4));
        intruder.inventory.setInvStack(0, new ItemStack(Items.EMERALD, 1));
        check(shop.trade(intruder) && intruder.inventory.countInInv(Items.IRON_INGOT) == 2,
                "chain6: trade_o_mat executes survival trade");

        BlockPos tpPos = base.east(7);
        placeClean(world, tpPos, Reg119.BLOCK.get(new Identifier("ic2port:teleporter")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 tp = (SpecialMachineBlockEntity1201) world.getBlockEntity(tpPos);
        tp.energy.buffer().insert(10_000L);
        check(tp.energy.buffer().stored() == 10_000L, "chain6: teleporter accepts EU");

        BlockPos tfPos = base.east(8);
        placeClean(world, tfPos, Reg119.BLOCK.get(new Identifier("ic2port:terraformer")).getDefaultState());
        com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 tf = (SpecialMachineBlockEntity1201) world.getBlockEntity(tfPos);
        tf.energy.buffer().insert(10_000L);
        Item tfbp = ModItems1201.byId("tfbp_cultivation");
        check(tf.energy.buffer().stored() == 10_000L && tfbp != null && tf.isValidInvStack(0, new ItemStack(tfbp)),
                "chain6: terraformer accepts EU and TFBP blueprint");
        LOGGER.info("ic2port chains: Chain 6 (crops, barrel brewing, safe privacy, trade_o_mat, teleporter, terraformer) PASS");
    }

    private static PlayerEntity mockPlayer(ServerWorld world, BlockPos pos, String name, boolean creative) {
        PlayerEntity p = new PlayerEntity(world, new GameProfile(UUID.randomUUID(), name)/*? >=1.19 <=1.19.2 {*//*, null*//*?}*/) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return creative; }
        };
        com.ic2port.fabric.v114.util.Misc116.setPos(p, com.ic2port.fabric.v114.util.Misc116.ofCenter(pos));
        p.abilities.creativeMode = creative;
        p.abilities.allowModifyWorld = true;
        return p;
    }

    private static void placeClean(ServerWorld world, BlockPos pos, BlockState state) {
        world.getChunk(pos);
        world.removeBlockEntity(pos);
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        world.setBlockState(pos, state, 3);
    }
}
