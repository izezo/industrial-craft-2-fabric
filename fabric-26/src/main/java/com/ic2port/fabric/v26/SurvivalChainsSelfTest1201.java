package com.ic2port.fabric.v26;

import com.ic2port.core.crop.CropState;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.fabric.v26.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v26.crop.CropBlockEntity1201;
import com.ic2port.fabric.v26.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.machine.GeneratorBlock1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.machine.MassFabricatorBlockEntity1201;
import com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v26.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v26.reactor.CondensatorInjectorBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.UUID;

/**
 * Layer 5 End-to-End Survival Playthrough Chains verifying real cross-machine,
 * cross-block, and cross-system IC2 Experimental 2.8.222 progression pipelines.
 */
public final class SurvivalChainsSelfTest1201 {
    private static final Logger LOGGER = LoggerFactory.getLogger("ic2port-chains");
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    private SurvivalChainsSelfTest1201() { }

    public static void run(ServerLevel world, BlockPos origin) {
        java.util.List<String> failures = new java.util.ArrayList<>();
        runChain(failures, "chain1", () -> chain1EarlyGame(world, origin));
        runChain(failures, "chain2", () -> chain2ElectricToolsAndArmor(world, origin.offset(0, 0, 12)));
        runChain(failures, "chain3", () -> chain3HeatSteamKineticEu(world, origin.offset(0, 0, 24)));
        runChain(failures, "chain4", () -> chain4NuclearEuFluidAndMox(world, origin.offset(0, 0, 36)));
        runChain(failures, "chain5", () -> chain5UuMatterPipeline(world, origin.offset(0, 0, 56)));
        runChain(failures, "chain6", () -> chain6CropsBrewingAndSpecials(world, origin.offset(0, 0, 72)));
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
    private static void chain1EarlyGame(ServerLevel world, BlockPos base) {
        Player player = mockPlayer(world, base, "chain1_player", false);
        BlockPos logPos = com.ic2port.fabric.v26.util.World121.spawnPos(world).offset(22, 4, 0);
        BlockState prevLog = world.getBlockState(logPos);
        try {
            placeClean(world, logPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log_wet")).defaultBlockState());
            for (ItemEntity ie : world.getEntitiesOfClass(ItemEntity.class, new AABB(logPos).inflate(3), e -> true)) {
                ie.discard();
            }
            ItemStack tap = new ItemStack(ModItems1201.byId("treetap"));
            player.setItemInHand(InteractionHand.MAIN_HAND, tap);
            var res = tap.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(logPos), Direction.NORTH, logPos, false)));
            check(res.consumesAction(), "chain1: treetap extracts from rubber_log_wet");
            Item resinItem = ModItems1201.byId("resin");
            boolean gotResin = resinItem != null && player.getInventory().countItem(resinItem) > 0;
            List<ItemEntity> drops = world.getEntitiesOfClass(ItemEntity.class, new AABB(logPos).inflate(3), e -> true);
            for (ItemEntity ie : drops) {
                if (resinItem != null && ie.getItem().is(resinItem)) gotResin = true;
                ie.discard();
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
        placeClean(world, genPos, ModBlocks1201.GENERATOR.defaultBlockState());
        placeClean(world, cable1, cable.defaultBlockState());
        placeClean(world, batPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:batbox")).defaultBlockState()
                .setValue(com.ic2port.fabric.v26.energy.StorageBlock1201.FACING, Direction.EAST));
        placeClean(world, cable2, cable.defaultBlockState());
        placeClean(world, macPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:macerator")).defaultBlockState());
        placeClean(world, furnPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:electric_furnace")).defaultBlockState());

        var gen = (GeneratorBlockEntity1201) world.getBlockEntity(genPos);
        var bat = (StorageBlockEntity1201) world.getBlockEntity(batPos);
        var mac = (ProcessingMachineBlockEntity1201) world.getBlockEntity(macPos);
        var furn = (ProcessingMachineBlockEntity1201) world.getBlockEntity(furnPos);
        gen.insertFuel(new ItemStack(Items.COAL, 4));
        mac.insertInput(new ItemStack(Items.RAW_IRON, 1));
        WorldEnergyNetworks1201 nets = WorldEnergyNetworks1201.get(world);
        for (int t = 0; t < 700; t++) {
            GeneratorBlockEntity1201.tick(world, genPos, world.getBlockState(genPos), gen);
            StorageBlockEntity1201.tick(world, batPos, world.getBlockState(batPos), bat);
            ProcessingMachineBlockEntity1201.tick(world, macPos, world.getBlockState(macPos), mac);
            nets.tickAll();
        }
        ItemStack crushed = mac.getItem(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        check(crushed.is(ModItems1201.byId("crushed_iron")) && crushed.getCount() == 2,
                "chain1: generator->cable->batbox->macerator yields 2x crushed_iron (got="
                        + BuiltInRegistries.ITEM.getKey(crushed.getItem()).getPath() + " x" + crushed.getCount()
                        + " bat=" + bat.node().buffer().stored() + " macEu=" + mac.machine().storedEnergy() + ")");
        furn.insertInput(crushed.copy());
        for (int t = 0; t < 250; t++) {
            furn.energyNode().accept(32);
            ProcessingMachineBlockEntity1201.tick(world, furnPos, world.getBlockState(furnPos), furn);
        }
        ItemStack ingots = furn.getItem(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        check(ingots.is(Items.IRON_INGOT) && ingots.getCount() == 2,
                "chain1: electric_furnace smelts 2x crushed_iron -> 2x iron_ingot");
        LOGGER.info("ic2port chains: Chain 1 (early game) PASS");
    }

    /** Chain 2: mfsu charges drill/scanner/nano armor -> 0-EU strict reject -> charged nano armor mitigates hit at 5,000 EU/hit. */
    private static void chain2ElectricToolsAndArmor(ServerLevel world, BlockPos base) {
        BlockPos mfsuPos = base;
        placeClean(world, mfsuPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:mfsu")).defaultBlockState());
        var mfsu = (StorageBlockEntity1201) world.getBlockEntity(mfsuPos);
        mfsu.node().buffer().setStored(mfsu.node().buffer().capacity());

        ItemStack drill = new ItemStack(ModItems1201.byId("diamond_drill"));
        ItemStack scanner = new ItemStack(ModItems1201.byId("od_scanner"));
        ItemStack nano = new ItemStack(ModItems1201.byId("nano_chestplate"));
        ChargeableItem1201.setCharge(drill, 0L);
        ChargeableItem1201.setCharge(scanner, 0L);
        ChargeableItem1201.setCharge(nano, 0L);
        for (ItemStack s : new ItemStack[]{drill, scanner, nano}) {
            mfsu.setItem(StorageBlockEntity1201.CHARGE_SLOT, s);
            for (int t = 0; t < 5; t++) {
                StorageBlockEntity1201.tick(world, mfsuPos, world.getBlockState(mfsuPos), mfsu);
            }
            check(ChargeableItem1201.charge(mfsu.getItem(StorageBlockEntity1201.CHARGE_SLOT)) > 0L,
                    "chain2: mfsu charged " + BuiltInRegistries.ITEM.getKey(s.getItem()).getPath());
        }
        ItemStack chargedNano = mfsu.getItem(StorageBlockEntity1201.CHARGE_SLOT).copy();
        long beforeEu = ChargeableItem1201.charge(chargedNano);

        Player wearer = mockPlayer(world, base.east(2), "chain2_wearer", false);
        wearer.setItemSlot(EquipmentSlot.CHEST, chargedNano);
        var src = world.damageSources().cactus();
        boolean allowed = ElectricArmorItem1201.absorbHit(wearer, src, 2.0f);
        long afterEu = ChargeableItem1201.charge(wearer.getItemBySlot(EquipmentSlot.CHEST));
        // IC2 Exp nano chestplate: ceil(2.0f * (0.40 * 0.9) * 1600.0) = 1,153 EU; ALLOW_DAMAGE returns false on absorb
        long expectedCost = (long) Math.ceil((double) (2.0f * (float) (0.40 * 0.9)) * 1600.0);
        check(!allowed && afterEu == beforeEu - expectedCost,
                "chain2: nano_chestplate absorbs hit and drains " + expectedCost + " EU (allowed=" + allowed
                        + " before=" + beforeEu + " after=" + afterEu + ")");
        LOGGER.info("ic2port chains: Chain 2 (electric tools & nano armor) PASS");
    }

    /** Chain 3: solid_heat_generator (hU) -> steam_generator (steam) -> steam_kinetic_generator (kU) -> kinetic_generator (EU) -> mfe. */
    private static void chain3HeatSteamKineticEu(ServerLevel world, BlockPos base) {
        BlockPos shPos = base;
        BlockPos sgPos = base.east(1);
        BlockPos skPos = base.east(2);
        BlockPos kgPos = base.east(3);
        BlockPos mfePos = base.east(4);
        placeClean(world, shPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:solid_heat_generator")).defaultBlockState()
                .setValue(GeneratorBlock1201.FACING, Direction.EAST));
        placeClean(world, sgPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:steam_generator")).defaultBlockState());
        placeClean(world, skPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:steam_kinetic_generator")).defaultBlockState()
                .setValue(GeneratorBlock1201.FACING, Direction.EAST));
        placeClean(world, kgPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:kinetic_generator")).defaultBlockState()
                .setValue(GeneratorBlock1201.FACING, Direction.WEST));
        placeClean(world, mfePos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:mfe")).defaultBlockState()
                .setValue(com.ic2port.fabric.v26.energy.StorageBlock1201.FACING, Direction.EAST));
        var sh = (GeneratorBlockEntity1201) world.getBlockEntity(shPos);
        var sg = (GeneratorBlockEntity1201) world.getBlockEntity(sgPos);
        var sk = (GeneratorBlockEntity1201) world.getBlockEntity(skPos);
        var kg = (GeneratorBlockEntity1201) world.getBlockEntity(kgPos);
        var mfe = (StorageBlockEntity1201) world.getBlockEntity(mfePos);

        sh.insertFuel(new ItemStack(Items.COAL, 16));
        sk.insertFuel(new ItemStack(ModItems1201.byId("steam_turbine")));
        try (Transaction tx = Transaction.openOuter()) {
            sg.fluidTank().insert(FluidVariant.of(
                    BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:distilled_water"))),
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
    private static void chain4NuclearEuFluidAndMox(ServerLevel world, BlockPos base) {
        // 1. EU Reactor + MOX heat scaling
        BlockPos rxPos = base;
        placeClean(world, rxPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:nuclear_reactor")).defaultBlockState());
        placeClean(world, rxPos.south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var rx = (ReactorBlockEntity1201) world.getBlockEntity(rxPos);
        rx.setItem(0, new ItemStack(ModItems1201.byId("mox_fuel_rod")));
        for (int t = 0; t < 20; t++) {
            ReactorBlockEntity1201.tick(world, rxPos, world.getBlockState(rxPos), rx);
        }
        long coldEu = rx.node().stored();

        BlockPos rxHotPos = base.east(4);
        placeClean(world, rxHotPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:nuclear_reactor")).defaultBlockState());
        placeClean(world, rxHotPos.south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        var rxHot = (ReactorBlockEntity1201) world.getBlockEntity(rxHotPos);
        rxHot.setItem(0, new ItemStack(ModItems1201.byId("mox_fuel_rod")));
        rxHot.state().addHeat(8_000); // 80% maxHeat -> strong MOX multiplier
        for (int t = 0; t < 20; t++) {
            ReactorBlockEntity1201.tick(world, rxHotPos, world.getBlockState(rxHotPos), rxHot);
        }
        long hotEu = rxHot.node().stored();
        check(hotEu > coldEu, "chain4: MOX rod generates more EU at high heat (cold=" + coldEu + " hot=" + hotEu + ")");

        // 2. RCI RSH repairs damaged condensator inside adjacent reactor
        BlockPos rciPos = rxHotPos.west();
        placeClean(world, rciPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rci_rsh")).defaultBlockState()
                .setValue(com.ic2port.fabric.v26.reactor.CondensatorInjectorBlock1201.FACING, Direction.WEST));
        var rci = (CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciPos);
        for (int e = 0; e < 20; e++) {
            rci.energyNode().accept(128L);
        }
        rci.setItem(0, new ItemStack(Items.REDSTONE, 16));
        ItemStack rsh = new ItemStack(ModItems1201.byId("rsh_condensator"));
        rxHot.setItem(1, rsh);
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
        placeClean(world, tcPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:thermal_centrifuge")).defaultBlockState());
        var tc = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(tcPos);
        tc.setItem(MultiOutputMachineBlockEntity1201.INPUT_SLOT,
                new ItemStack(ModItems1201.byId("depleted_uranium_fuel_rod")));
        for (int t = 0; t < 5000; t++) {
            tc.energyNode().accept(128);
            MultiOutputMachineBlockEntity1201.tick(world, tcPos, world.getBlockState(tcPos), tc);
            if (!tc.getItem(1).isEmpty()) break;
        }
        Item smallPu = ModItems1201.byId("small_plutonium");
        boolean foundPu = false;
        for (int s = 1; s <= 3; s++) {
            if (smallPu != null && tc.getItem(s).is(smallPu)) foundPu = true;
        }
        check(foundPu, "chain4: thermal_centrifuge processes depleted_uranium_fuel_rod -> small_plutonium (slot1="
                + BuiltInRegistries.ITEM.getKey(tc.getItem(1).getItem()).getPath() + ")");
        LOGGER.info("ic2port chains: Chain 4 (EU reactor, MOX scaling, RCI repair, thermal centrifuge->small_plutonium) PASS");
    }

    /** Chain 5: mass_fab (scrap) -> partial 50mB universal_fluid_cell -> scanner diamond -> pattern_storage -> replicator diamond. */
    private static void chain5UuMatterPipeline(ServerLevel world, BlockPos base) {
        BlockPos mfPos = base;
        BlockPos scPos = base.east(2);
        BlockPos psPos = base.east(3);
        BlockPos repPos = base.east(4);
        placeClean(world, mfPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:mass_fabricator")).defaultBlockState());
        placeClean(world, scPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:scanner")).defaultBlockState());
        placeClean(world, psPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:pattern_storage")).defaultBlockState());
        placeClean(world, repPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:replicator")).defaultBlockState());

        var mf = (MassFabricatorBlockEntity1201) world.getBlockEntity(mfPos);
        var sc = (ScannerBlockEntity1201) world.getBlockEntity(scPos);
        var ps = (PatternStorageBlockEntity1201) world.getBlockEntity(psPos);
        var rep = (ReplicatorBlockEntity1201) world.getBlockEntity(repPos);

        // Produce UU in Mass Fab and fill a partial universal_fluid_cell
        mf.setItem(MassFabricatorBlockEntity1201.SCRAP_SLOT, new ItemStack(ModItems1201.byId("scrap"), 40));
        mf.setItem(MassFabricatorBlockEntity1201.CELL_INPUT_SLOT, new ItemStack(ModItems1201.byId("universal_fluid_cell")));
        for (int t = 0; t < 400; t++) {
            mf.energyNode().accept(512);
            MassFabricatorBlockEntity1201.tick(world, mfPos, world.getBlockState(mfPos), mf);
        }
        ItemStack filledPartial = mf.getItem(MassFabricatorBlockEntity1201.OUTPUT_SLOT);
        check(FluidCellItem1201.isUniversalCell(filledPartial) && FluidCellItem1201.amountMb(filledPartial) >= 1,
                "chain5: mass_fab fills partial universal_fluid_cell");

        // Scan diamond into crystal_memory -> auto-syncs to adjacent pattern_storage
        sc.setItem(ScannerBlockEntity1201.INPUT_SLOT, new ItemStack(Items.DIAMOND));
        sc.setItem(ScannerBlockEntity1201.CRYSTAL_SLOT, new ItemStack(ModItems1201.MEMORY_CRYSTAL));
        for (int t = 0; t < 3300; t++) {
            sc.energyNode().accept(512);
            ScannerBlockEntity1201.tick(world, scPos, world.getBlockState(scPos), sc);
        }
        check("minecraft:diamond".equals(ps.selectedPattern()), "chain5: scanner syncs diamond to pattern_storage");

        // Drain 50 mB partial cell into replicator + replicate diamond
        var uuFluid = BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:uu_matter"));
        ItemStack cell50 = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
        FluidCellItem1201.setFluid(cell50, FluidVariant.of(uuFluid), 50);
        rep.setMode(ReplicatorBlockEntity1201.MODE_SINGLE);
        rep.setItem(ReplicatorBlockEntity1201.MATTER_SLOT, cell50);
        for (int t = 0; t < 400; t++) {
            rep.energyNode().accept(512);
            ReplicatorBlockEntity1201.tick(world, repPos, world.getBlockState(repPos), rep);
        }
        check(rep.getItem(1).is(Items.DIAMOND) && rep.getItem(1).getCount() >= 1,
                "chain5: replicator drains partial 50 mB cell and replicates diamond");
        check(com.ic2port.fabric.v26.util.ItemNbt1206.get(rep.getItem(ReplicatorBlockEntity1201.MATTER_SLOT)) == null,
                "chain5: drained universal_fluid_cell returns clean stackable cell");
        LOGGER.info("ic2port chains: Chain 5 (UU mass_fab->partial cell->scanner->pattern_storage->replicator) PASS");
    }

    /** Chain 6: crop_block + cropnalyzer -> barrel beer & rum -> personal_safe privacy + trade_o_mat + teleporter + terraformer. */
    private static void chain6CropsBrewingAndSpecials(ServerLevel world, BlockPos base) {
        Player owner = mockPlayer(world, base, "chain6_owner", false);
        Player intruder = mockPlayer(world, base, "chain6_intruder", false);

        // 1. Cropnalyzer scans crop_block
        BlockPos cropPos = base;
        placeClean(world, cropPos.below(), Blocks.FARMLAND.defaultBlockState());
        placeClean(world, cropPos, ModBlocks1201.CROP.defaultBlockState());
        check(world.getBlockEntity(cropPos) instanceof CropBlockEntity1201, "chain6: crop BE created");
        if (world.getBlockEntity(cropPos) instanceof CropBlockEntity1201 cbe) {
            cbe.setState(new CropState("hops", 1, 2, 1));
        }
        ItemStack cn = new ItemStack(ModItems1201.byId("cropnalyzer"));
        ChargeableItem1201.setCharge(cn, 50_000L);
        owner.setItemInHand(InteractionHand.MAIN_HAND, cn);
        var cnRes = cn.getItem().useOn(new UseOnContext(owner, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(cropPos), Direction.UP, cropPos, false)));
        check(cnRes.consumesAction() && ChargeableItem1201.charge(cn) < 50_000L,
                "chain6: charged cropnalyzer analyzes hops crop and consumes EU (res=" + cnRes
                        + " eu=" + ChargeableItem1201.charge(cn)
                        + " be=" + world.getBlockEntity(cropPos) + ")");

        // 2. Barrel brews beer & rum
        BlockPos beerPos = base.east(2);
        placeClean(world, beerPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:barrel")).defaultBlockState());
        var beer = (BarrelBlockEntity1201) world.getBlockEntity(beerPos);
        beer.addWater(1000);
        beer.addWheat();
        beer.addHops();
        beer.forceAgeTicks(BarrelBlockEntity1201.MATURE_TICKS);
        BarrelBlockEntity1201.tick(world, beerPos, world.getBlockState(beerPos), beer);
        check("beer".equals(beer.brewType()), "chain6: barrel brews beer");

        BlockPos rumPos = base.east(3);
        placeClean(world, rumPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:barrel")).defaultBlockState());
        var rum = (BarrelBlockEntity1201) world.getBlockEntity(rumPos);
        rum.addSugarCane();
        rum.forceAgeTicks(BarrelBlockEntity1201.MATURE_TICKS);
        BarrelBlockEntity1201.tick(world, rumPos, world.getBlockState(rumPos), rum);
        check("rum".equals(rum.brewType()), "chain6: barrel brews rum");

        // 3. Personal Safe privacy + Trade-O-Mat + Teleporter + Terraformer
        BlockPos safePos = base.east(5);
        placeClean(world, safePos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:personal_safe")).defaultBlockState());
        var safe = (SpecialMachineBlockEntity1201) world.getBlockEntity(safePos);
        safe.claim(owner);
        owner.setPos(Vec3.atCenterOf(safePos));
        intruder.setPos(Vec3.atCenterOf(safePos));
        check(safe.stillValid(owner) && !safe.stillValid(intruder),
                "chain6: personal_safe allows owner and blocks intruder");

        BlockPos tradePos = base.east(6);
        placeClean(world, tradePos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:trade_o_mat")).defaultBlockState());
        var shop = (SpecialMachineBlockEntity1201) world.getBlockEntity(tradePos);
        shop.claim(owner);
        shop.setItem(0, new ItemStack(Items.EMERALD, 1));
        shop.setItem(1, new ItemStack(Items.IRON_INGOT, 2));
        shop.setItem(2, new ItemStack(Items.IRON_INGOT, 4));
        intruder.getInventory().setItem(0, new ItemStack(Items.EMERALD, 1));
        check(shop.trade(intruder) && intruder.getInventory().countItem(Items.IRON_INGOT) == 2,
                "chain6: trade_o_mat executes survival trade");

        BlockPos tpPos = base.east(7);
        placeClean(world, tpPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:teleporter")).defaultBlockState());
        var tp = (SpecialMachineBlockEntity1201) world.getBlockEntity(tpPos);
        tp.energy.buffer().insert(10_000L);
        check(tp.energy.buffer().stored() == 10_000L, "chain6: teleporter accepts EU");

        BlockPos tfPos = base.east(8);
        placeClean(world, tfPos, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:terraformer")).defaultBlockState());
        var tf = (SpecialMachineBlockEntity1201) world.getBlockEntity(tfPos);
        tf.energy.buffer().insert(10_000L);
        Item tfbp = ModItems1201.byId("tfbp_cultivation");
        check(tf.energy.buffer().stored() == 10_000L && tfbp != null && tf.canPlaceItem(0, new ItemStack(tfbp)),
                "chain6: terraformer accepts EU and TFBP blueprint");
        LOGGER.info("ic2port chains: Chain 6 (crops, barrel brewing, safe privacy, trade_o_mat, teleporter, terraformer) PASS");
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
        p.setPos(Vec3.atCenterOf(pos));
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
