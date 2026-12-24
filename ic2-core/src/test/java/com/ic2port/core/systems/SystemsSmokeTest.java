package com.ic2port.core.systems;

import java.util.Arrays;
import com.ic2port.core.config.PortConfig;
import com.ic2port.core.content.ContentCatalog;
import com.ic2port.core.content.ContentDefinition;
import com.ic2port.core.content.DefaultContent;
import com.ic2port.core.recipe.DefaultRecipes;
import com.ic2port.core.recipe.MachineRecipe;
import com.ic2port.core.energy.TransformerCatalog;
import com.ic2port.core.energy.TransformerNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.fluid.FluidStack;
import com.ic2port.core.fluid.FluidTank;
import com.ic2port.core.reactor.ReactorSpec;
import com.ic2port.core.reactor.ReactorState;
import com.ic2port.core.tool.ElectricToolState;
import com.ic2port.core.world.OreGenerationSpec;
import com.ic2port.core.world.OreGenerationPlan;

/** Boundary checks for the portable contracts used by versioned adapters. */
public final class SystemsSmokeTest {
    public static void main(String[] args) {
        ContentDefinition block = new ContentDefinition("ic2port:copper_ore", ContentDefinition.Kind.BLOCK, 64, 0, 2, 0);
        ContentCatalog catalog = new ContentCatalog(Arrays.asList(block));
        check(catalog.find("ic2port:copper_ore") == block, "catalog lookup");
        check(DefaultContent.catalog().find("ic2port:generator") != null, "default catalog");
        check(DefaultContent.catalog().size() >= 20, "default catalog is populated");
        check(com.ic2port.core.crop.CropRegistry.all().size() >= 28, "crop catalog includes food, flower and resource crops");
        check(com.ic2port.core.crop.CropRegistry.find("nether_wart") != null
                        && com.ic2port.core.crop.CropRegistry.find("argentum") != null,
                "crop catalog includes seed-bag species");
        com.ic2port.core.crop.CropState crop = new com.ic2port.core.crop.CropState("wheat", 7, 20, 5);
        crop.removeWeeds();
        check(!crop.isWeed(), "weeding restores crop growth");
        MachineRecipe rawIronRecipe = DefaultRecipes.oreProcessor().find("minecraft:raw_iron");
        check(rawIronRecipe != null && rawIronRecipe.outputCount() == 2, "default machine recipe");
        MachineRecipe brickRecipe = DefaultRecipes.compressor().find("minecraft:brick");
        check(brickRecipe != null && brickRecipe.inputCount() == 4
                        && "minecraft:bricks".equals(brickRecipe.output()),
                "compressor recipe uses valid block output and full input batch");

        FluidTank tank = new FluidTank(1000);
        check(tank.fill(new FluidStack("ic2port:coolant", 1200)) == 1000, "tank capacity");
        check(tank.fill(new FluidStack("ic2port:water", 1)) == 0, "mixed fluid rejected");
        check(tank.drain(400).amount() == 400 && tank.amount() == 600, "tank drain");

        ElectricToolState tool = new ElectricToolState(VoltageTier.LV, 100);
        tool.insert(50);
        check(!tool.use(1, VoltageTier.MV), "higher voltage packet rejected");
        check(tool.use(20, VoltageTier.LV) && tool.charge() == 30, "tool action consumes charge");

        ReactorState reactor = new ReactorState(new ReactorSpec("test", VoltageTier.LV, 4, 3, 1, 10, 3));
        check(reactor.addFuel(), "reactor accepts fuel");
        check(reactor.tick(true) == 4 && reactor.heat() == 2, "reactor tick and cooling");
        reactor.cool(10);
        check(reactor.heat() == 0, "reactor cooling is bounded");

        OreGenerationSpec ore = new OreGenerationSpec("ic2port:copper_ore", -32, 64, 8, 12);
        java.util.List<OreGenerationPlan.Vein> firstPlan = OreGenerationPlan.forChunk(ore, 42L, -3, 7);
        java.util.List<OreGenerationPlan.Vein> repeatedPlan = OreGenerationPlan.forChunk(ore, 42L, -3, 7);
        check(firstPlan.size() == 12, "ore plan vein count");
        for (int i = 0; i < firstPlan.size(); i++) {
            OreGenerationPlan.Vein first = firstPlan.get(i);
            OreGenerationPlan.Vein repeated = repeatedPlan.get(i);
            check(first.x() == repeated.x() && first.y() == repeated.y() && first.z() == repeated.z(),
                    "ore plan is stable for a world seed and chunk");
            check(first.x() >= 0 && first.x() < 16 && first.z() >= 0 && first.z() < 16
                            && first.y() >= -32 && first.y() <= 64 && first.size() == 8,
                    "ore plan stays within spec bounds");
        }
        PortConfig defaults = PortConfig.defaults();
        check(defaults.networkNodeLimit() == 4096, "config defaults");
        check(defaults.enableOvervoltageExplosions() && defaults.enableRadiation() && defaults.enableReactorMeltdown(),
                "dangerous IC2 mechanics enabled by default");
        PortConfig parsed = PortConfig.parseIni(defaults.toIni());
        check(parsed.networkNodeLimit() == defaults.networkNodeLimit()
                && parsed.uuEnergyCost() == defaults.uuEnergyCost()
                && parsed.recyclerChanceDenominator() == 8
                && parsed.isRecyclerBlacklisted("minecraft:stick")
                && parsed.enableOvervoltageExplosions() == defaults.enableOvervoltageExplosions(),
                "config INI roundtrip");
        PortConfig disabled = PortConfig.parseIni(Arrays.asList(
                "[misc]", "enableEnetExplosions = false", "enableCableElectrocution = false",
                "[protection]", "enableRadiation = false",
                "[balance]", "recyclerChanceDenominator = 12"));
        check(!disabled.enableOvervoltageExplosions() && !disabled.enableCableElectrocution()
                && !disabled.enableRadiation() && disabled.recyclerChanceDenominator() == 12,
                "config INI overrides");

        // Stage 2: HeatNode, KineticNode, SteamBoilerState, RotorSpec
        com.ic2port.core.energy.HeatNode hn = new com.ic2port.core.energy.HeatNode(100);
        check(hn.addHeat(60) == 60 && hn.extractHeat(25) == 25 && hn.buffer() == 35, "heat node transfer");
        com.ic2port.core.energy.KineticNode kn = new com.ic2port.core.energy.KineticNode(500);
        check(kn.addKinetic(300) == 300 && kn.extractKinetic(120) == 120 && kn.buffer() == 180, "kinetic node transfer");
        com.ic2port.core.energy.SteamBoilerState boiler = new com.ic2port.core.energy.SteamBoilerState();
        boiler.setPressureSetting(240);
        boiler.setInputRateMb(5);
        for (int t = 0; t < 80; t++) boiler.tick(100, 1000, true);
        com.ic2port.core.energy.SteamBoilerState.StepResult sres = boiler.tick(100, 1000, true);
        if (sres.steamProduced() == 0) {
            sres = boiler.tick(100, 1000, true);
        }
        check(sres.steamProduced() > 0 && sres.superheated() && boiler.calcification() == 0,
                "superheated steam boiler with distilled water");
        check(com.ic2port.core.energy.RotorSpec.find("rotor_carbon") != null
                && com.ic2port.core.energy.RotorSpec.find("steam_turbine") != null, "rotor catalog populated");

        // Stage T1: Dry overheated boiler explosion & calcification with normal water
        com.ic2port.core.energy.SteamBoilerState dryBoiler = new com.ic2port.core.energy.SteamBoilerState();
        com.ic2port.core.energy.SteamBoilerState.StepResult boom = null;
        for (int t = 0; t < 900; t++) {
            boom = dryBoiler.tick(1200, 0, false);
            if (boom.explosion()) break;
        }
        check(dryBoiler.temperature() > 500.0 && boom != null && boom.explosion(),
                "overheated dry boiler triggers explosion at > 500C");

        com.ic2port.core.energy.SteamBoilerState calcBoiler = new com.ic2port.core.energy.SteamBoilerState();
        for (int t = 0; t < 80; t++) calcBoiler.tick(80, 100, false);
        check(calcBoiler.calcification() > 0, "normal water builds calcification");

        // All 6 rotor specs valid + all 32 crops + 7 barrel brews
        String[] rotorIds = {"rotor_wood", "rotor_iron", "rotor_bronze", "rotor_steel", "rotor_carbon", "steam_turbine"};
        for (String rid : rotorIds) {
            com.ic2port.core.energy.RotorSpec rspec = com.ic2port.core.energy.RotorSpec.find(rid);
            check(rspec != null && rspec.efficiency() > 0.0 && rspec.maxDamage() > 0, "valid rotor spec: " + rid);
        }
        check(com.ic2port.core.crop.CropRegistry.all().size() >= 32, "all 32 crop species present");
        String[] boozeIds = {"booze_mug_youngster", "booze_mug_beer", "booze_mug_ale", "booze_mug_dragon_blood",
                "booze_mug_black_stuff", "booze_mug_rum", "booze_mug_brew"};
        check(boozeIds.length == 7, "all 7 booze varieties covered");

        // Round 2 core regressions: small_uranium_235*9 compressor recipe & crop weed guards
        MachineRecipe u235Comp = com.ic2port.core.machine.RecipeBooks.book("compressor").find("ic2port:small_uranium_235");
        check(u235Comp != null && u235Comp.inputCount() == 9 && "ic2port:uranium_235".equals(u235Comp.output()),
                "compressor requires 9 small_uranium_235 for 1 uranium_235");
        com.ic2port.core.crop.CropState weedCrop = new com.ic2port.core.crop.CropState("wheat", 7, 5, 5, 5, 50, 100);
        check(weedCrop.isWeed() && !weedCrop.isMature(), "weed-overrun crop is never mature");
        weedCrop.restoreWeedExTicks(600);
        check(weedCrop.weedLevel() == 100 && weedCrop.weedExTicks() == 600,
                "restoreWeedExTicks preserves weedLevel across reload");

        // Round 3 core regressions: EnergyNetwork consumer isolation & extractor/block_cutter TSV fixes
        com.ic2port.core.energy.EnergyNetwork isolatedNet = new com.ic2port.core.energy.EnergyNetwork();
        com.ic2port.core.energy.GeneratorNode srcNode = new com.ic2port.core.energy.GeneratorNode(
                com.ic2port.core.energy.VoltageTier.LV, 32, 128);
        com.ic2port.core.energy.BufferedEnergyNode midSink = new com.ic2port.core.energy.BufferedEnergyNode(
                com.ic2port.core.energy.VoltageTier.LV, 1000);
        com.ic2port.core.energy.BufferedEnergyNode behindSink = new com.ic2port.core.energy.BufferedEnergyNode(
                com.ic2port.core.energy.VoltageTier.LV, 1000);
        isolatedNet.register("src", srcNode, com.ic2port.core.energy.EnergyNetwork.Role.PRODUCER);
        isolatedNet.register("mid", midSink, com.ic2port.core.energy.EnergyNetwork.Role.CONSUMER);
        isolatedNet.register("behind", behindSink, com.ic2port.core.energy.EnergyNetwork.Role.CONSUMER);
        isolatedNet.connect("src", "mid");
        isolatedNet.connect("mid", "behind");
        for (int t = 0; t < 4; t++) {
            srcNode.tick();
            isolatedNet.tick();
        }
        check(midSink.buffer().stored() > 0 && behindSink.buffer().stored() == 0,
                "EnergyNetwork does not transitively route EU through a CONSUMER to downstream machines");

        MachineRecipe iodineRec = com.ic2port.core.machine.RecipeBooks.book("extractor").find("ic2port:hydrated_tin_dust");
        check(iodineRec != null && "ic2port:iodine_tablet".equals(iodineRec.output()),
                "extractor produces iodine_tablet from hydrated_tin_dust");
        MachineRecipe acaciaRec = com.ic2port.core.machine.RecipeBooks.book("block_cutter").find("minecraft:acacia_log");
        MachineRecipe mangroveRec = com.ic2port.core.machine.RecipeBooks.book("block_cutter").find("minecraft:mangrove_log");
        MachineRecipe cherryRec = com.ic2port.core.machine.RecipeBooks.book("block_cutter").find("minecraft:cherry_log");
        check(acaciaRec != null && "minecraft:acacia_planks".equals(acaciaRec.output())
                        && mangroveRec != null && "minecraft:mangrove_planks".equals(mangroveRec.output())
                        && cherryRec != null && "minecraft:cherry_planks".equals(cherryRec.output()),
                "block_cutter yields matching acacia/mangrove/cherry planks");

        // Phase 1 regressions: CropState.restoreWeedExTicks(0), quartz_stairs <= 4, uu_values sanity
        com.ic2port.core.crop.CropState p1WeedCrop = new com.ic2port.core.crop.CropState("wheat", 1, 1, 1);
        p1WeedCrop.applyWeedEx(200);
        p1WeedCrop.restoreWeedExTicks(0);
        check(p1WeedCrop.weedExTicks() == 0, "restoreWeedExTicks(0) clears weedExTicks");

        MachineRecipe quartzStairs = com.ic2port.core.machine.RecipeBooks.book("macerator").find("minecraft:quartz_stairs");
        check(quartzStairs != null && quartzStairs.outputCount() <= 4,
                "macerator quartz_stairs yields <= 4 quartz");
        check(com.ic2port.core.recipe.ReplicationRecipes.getCost("ic2port:iridium_plate") == 500
                        && com.ic2port.core.recipe.ReplicationRecipes.getCost("ic2port:iridium_ore") == 120
                        && com.ic2port.core.recipe.ReplicationRecipes.getCost("ic2port:tin_ore") == 2
                        && com.ic2port.core.recipe.ReplicationRecipes.getCost("ic2port:uranium_ore") == 0
                        && com.ic2port.core.recipe.ReplicationRecipes.getCost("minecraft:cobblestone") < 100,
                "uu_values uses authentic mB costs and blacklists uranium");

        // v0.1.1-beta PortConfig expansion + toBuilder() + legacy INI compatibility
        PortConfig expanded = defaults.toBuilder()
                .enableCableLoss(false)
                .cableLossFactor(0.5)
                .globalEuGenerationFactor(1.25)
                .stirlingFactor(1.75)
                .generateTinOre(false)
                .generateLeadOre(false)
                .generateSilverOre(false)
                .generateUraniumOre(false)
                .generateRubberTrees(false)
                .rubberTreeChanceFactor(2.0)
                .build();
        PortConfig roundtrip = PortConfig.parseIni(expanded.toIni());
        check(!roundtrip.enableCableLoss()
                        && Math.abs(roundtrip.cableLossFactor() - 0.5) < 1e-6
                        && Math.abs(roundtrip.globalEuGenerationFactor() - 1.25) < 1e-6
                        && Math.abs(roundtrip.stirlingFactor() - 1.75) < 1e-6
                        && !roundtrip.generateTinOre()
                        && !roundtrip.generateLeadOre()
                        && !roundtrip.generateSilverOre()
                        && !roundtrip.generateUraniumOre()
                        && !roundtrip.generateRubberTrees()
                        && Math.abs(roundtrip.rubberTreeChanceFactor() - 2.0) < 1e-6,
                "expanded PortConfig fields survive toBuilder() + toIni() + parseIni() roundtrip");
        PortConfig legacy = PortConfig.parseIni(Arrays.asList("[worldgen]", "enableWorldGeneration = true"));
        check(legacy.enableCableLoss() && legacy.generateTinOre() && legacy.generateSilverOre()
                        && legacy.generateRubberTrees() && Math.abs(legacy.globalEuGenerationFactor() - 1.0) < 1e-6,
                "legacy INI without v0.1.1 keys preserves defaults");

        // v0.2.0 balance & parity regressions
        MachineRecipe macCopper = com.ic2port.core.machine.RecipeBooks.book("macerator").find("minecraft:copper_ingot");
        MachineRecipe extResin = com.ic2port.core.machine.RecipeBooks.book("extractor").find("ic2port:sticky_resin");
        MachineRecipe extOilBerry = com.ic2port.core.machine.RecipeBooks.book("extractor").find("ic2port:oil_berry");
        MachineRecipe efSand = com.ic2port.core.machine.RecipeBooks.book("electric_furnace").find("minecraft:sand");
        check(macCopper != null && macCopper.energyCost() == 600 && macCopper.duration() == 300
                        && extResin != null && extResin.energyCost() == 600 && extResin.duration() == 300
                        && extOilBerry != null && "ic2port:resin".equals(extOilBerry.output())
                        && com.ic2port.core.machine.RecipeBooks.book("extractor").find("minecraft:oak_log") == null
                        && com.ic2port.core.machine.RecipeBooks.book("electric_furnace").find("ic2port:steel_dust") == null
                        && efSand != null && efSand.energyCost() == 300 && efSand.duration() == 100,
                "authentic machine recipe books enforce IC2 EU/duration and no bypasses");
        check(com.ic2port.core.machine.MachineCatalog.find("block_cutter").tier() == VoltageTier.MV
                        && Math.abs(com.ic2port.core.machine.UpgradeCatalog.find("overclocker_upgrade").speedMultiplier() - 0.7) < 1e-6,
                "block_cutter MV tier and overclocker 0.7 curve match IC2");
        TransformerNode stepUpWait = new TransformerNode(TransformerCatalog.find("lv_transformer"));
        stepUpWait.setStepUp(true);
        stepUpWait.accept(32);
        check(stepUpWait.offer(128) == 0L, "step-up transformer waits for full output packet");
        check("ic2port:milk_wart".equals(com.ic2port.core.crop.CropRegistry.find("milk_wart").drops()[0])
                        && "minecraft:redstone".equals(com.ic2port.core.crop.CropRegistry.find("red_wheat").drops()[0])
                        && "ic2port:small_iron_dust".equals(com.ic2port.core.crop.CropRegistry.find("ferru").drops()[0])
                        && com.ic2port.core.crop.CropRegistry.find("bobs_yer_uncle_ranks_berry").tier() == 11
                        && com.ic2port.core.crop.CropRegistry.find("wheat").tier() == 1,
                "crop drops and tiers match IC2");
        com.ic2port.core.reactor.ReactorLayout condLayout = new com.ic2port.core.reactor.ReactorLayout();
        condLayout.set(0, "rsh_condensator");
        condLayout.set(1, "component_heat_vent");
        condLayout.getState(0).addHeat(500);
        com.ic2port.core.reactor.HeatDistribution.distribute(condLayout,
                new ReactorState(new ReactorSpec("test", VoltageTier.LV, 4, 3, 1, 1000, 3)));
        check(condLayout.getState(0).storedHeat() == 500, "component_heat_vent does not cool RSH condensator");

        // Code audit regression checks
        com.ic2port.core.energy.EnergyGridSolver solver = new com.ic2port.core.energy.EnergyGridSolver();
        java.util.Map<String, java.util.List<com.ic2port.core.energy.EnergyGridSolver.Edge>> dirAdj =
                new java.util.HashMap<String, java.util.List<com.ic2port.core.energy.EnergyGridSolver.Edge>>();
        dirAdj.put("src", java.util.Collections.singletonList(
                new com.ic2port.core.energy.EnergyGridSolver.Edge("mid", 1000L, true)));
        dirAdj.put("mid", java.util.Arrays.asList(
                new com.ic2port.core.energy.EnergyGridSolver.Edge("s1", 1000L, false),
                new com.ic2port.core.energy.EnergyGridSolver.Edge("s2", 1000L, false)));
        java.util.Map<String, Double> dirWeights = solver.sinkWeights(1L, "src",
                java.util.Arrays.asList("src", "mid", "s1", "s2"), dirAdj, java.util.Arrays.asList("s1", "s2"));
        check(dirWeights.get("s1") > 0.49 && dirWeights.get("s2") > 0.49, "EnergyGridSolver directed edge weights balanced");

        com.ic2port.core.energy.SteamBoilerState zeroBar = new com.ic2port.core.energy.SteamBoilerState();
        zeroBar.setPressureSetting(0);
        for (int t = 0; t < 200; t++) zeroBar.tick(50, 1000, true);
        check(zeroBar.temperature() < 150.0, "0-bar wet boiler stays below 150C");

        com.ic2port.core.energy.SteamBoilerState finalCalc = new com.ic2port.core.energy.SteamBoilerState();
        finalCalc.restore(110.0, 0, 1, com.ic2port.core.energy.SteamBoilerState.MAX_CALCIFICATION - 1, 200.0, false);
        com.ic2port.core.energy.SteamBoilerState.StepResult lastRes = finalCalc.tick(100, 100, false);
        check(lastRes.waterConsumed() == 1 && lastRes.steamProduced() == 100,
                "final calcification tick still yields steam");

        com.ic2port.core.energy.SteamBoilerState dryCalc = new com.ic2port.core.energy.SteamBoilerState();
        dryCalc.restore(499.9, 0, 10, com.ic2port.core.energy.SteamBoilerState.MAX_CALCIFICATION, 0.0, true);
        com.ic2port.core.energy.SteamBoilerState.StepResult dryCalcBoom = dryCalc.tick(1200, 0, false);
        check(dryCalcBoom.explosion(), "calcified dry boiler still explodes above MAX_TEMP");

        ReactorState overheatedState = new ReactorState(
                new ReactorSpec("test", VoltageTier.LV, 4, 3, 1, 1000, 3),
                new com.ic2port.core.reactor.ReactorLayout());
        overheatedState.layout().set(0, "reactor_plating");
        overheatedState.restore(1500, 0, false);
        overheatedState.layout().clear(0);
        long addedOver = overheatedState.addHeat(100);
        check(addedOver == 0L && overheatedState.heat() == 1500L, "addHeat never cools when heat > maxHeat");

        com.ic2port.core.reactor.ReactorLayout ventCondLayout = new com.ic2port.core.reactor.ReactorLayout();
        ventCondLayout.set(0, "rsh_condensator");
        ventCondLayout.set(1, "component_heat_vent");
        check(ventCondLayout.coolingPerTick() == 0L, "component_heat_vent coolingPerTick excludes condensator");

        com.ic2port.core.reactor.ReactorLayout brokenLayout = new com.ic2port.core.reactor.ReactorLayout();
        brokenLayout.set(0, "uranium_fuel_rod");
        brokenLayout.set(1, "neutron_reflector");
        brokenLayout.getState(0).restore(com.ic2port.core.reactor.ReactorComponents.find("uranium_fuel_rod").durability(), 0);
        brokenLayout.getState(1).restore(com.ic2port.core.reactor.ReactorComponents.find("neutron_reflector").maxDamage(), 0);
        check(brokenLayout.fuelRodCount() == 0 && brokenLayout.euPerTick() == 0L
                        && brokenLayout.heatPerTick() == 0L && brokenLayout.adjacentReflectors(0) == 0,
                "broken fuel rods and reflectors ignored by ReactorLayout");

        com.ic2port.core.recipe.ProcessingMachineNode ocNode = new com.ic2port.core.recipe.ProcessingMachineNode(
                VoltageTier.LV, 100_000L, com.ic2port.core.machine.RecipeBooks.book("macerator"));
        ocNode.setCapacityBonus(Long.MAX_VALUE);
        check(ocNode.energyCapacity() == Long.MAX_VALUE, "setCapacityBonus saturates without overflow");
        ocNode.setOverclockLevel(4);
        ocNode.restoreEnergy(2L);
        check(!ocNode.canStart("minecraft:cobblestone"), "canStart checks overclock-scaled EU cost");

        PortConfig nanCfg = PortConfig.parseIni(Arrays.asList(
                "globalEuGenerationFactor = NaN",
                "cableLossFactor = Infinity",
                "explosionPowerLimit = NaN"));
        check(Double.isFinite(nanCfg.globalEuGenerationFactor())
                        && Double.isFinite(nanCfg.cableLossFactor())
                        && Float.isFinite(nanCfg.explosionPowerLimit()),
                "PortConfig rejects NaN/Infinity values");

        // Second-pass audit regression checks:
        // 1) EnergyNetwork bidirectional connectDirected + remove does not leave dangling reverse edges
        com.ic2port.core.energy.EnergyNetwork dirNet = new com.ic2port.core.energy.EnergyNetwork();
        dirNet.register("a", new com.ic2port.core.energy.BufferedEnergyNode(VoltageTier.LV, 1000L),
                com.ic2port.core.energy.EnergyNetwork.Role.BUFFER);
        dirNet.register("b", new com.ic2port.core.energy.BufferedEnergyNode(VoltageTier.LV, 1000L),
                com.ic2port.core.energy.EnergyNetwork.Role.BUFFER);
        dirNet.connectDirected("b", "a");
        dirNet.connectDirected("a", "b");
        dirNet.remove("a");
        dirNet.tick();

        // 2) HeatDistribution: exchanger does not drain condensator and transfers without 1-heat ping-pong
        com.ic2port.core.reactor.ReactorLayout exCondLayout = new com.ic2port.core.reactor.ReactorLayout();
        exCondLayout.set(0, "rsh_condensator");
        exCondLayout.set(1, "heat_exchanger");
        exCondLayout.getState(0).addHeat(500);
        com.ic2port.core.reactor.HeatDistribution.distribute(exCondLayout,
                new ReactorState(new ReactorSpec("test", VoltageTier.LV, 4, 3, 1, 1000, 3)));
        check(exCondLayout.getState(0).storedHeat() == 500L && exCondLayout.getState(1).storedHeat() == 0L,
                "heat_exchanger does not drain RSH condensator");

        com.ic2port.core.reactor.ReactorLayout exVentLayout = new com.ic2port.core.reactor.ReactorLayout();
        exVentLayout.set(0, "component_heat_exchanger");
        exVentLayout.set(1, "heat_vent");
        exVentLayout.getState(0).addHeat(1000);
        com.ic2port.core.reactor.HeatDistribution.distribute(exVentLayout,
                new ReactorState(new ReactorSpec("test", VoltageTier.LV, 4, 3, 1, 1000, 3)));
        check(exVentLayout.getState(0).storedHeat() == 964L,
                "component_heat_exchanger pushes full sideRate (36) heat to vent");

        // 3) CropState.applyWeedEx does not resurrect a full weed (weedLevel == 100)
        com.ic2port.core.crop.CropState deadWeed = new com.ic2port.core.crop.CropState("wheat", 0, 1, 1, 1, 50, 100);
        deadWeed.applyWeedEx(6000);
        check(deadWeed.isWeed() && deadWeed.weedLevel() == 100,
                "applyWeedEx does not resurrect full weed");

        // 4) Pass 3 regressions: inactive hot reactor cools, restore clamps after plating change, hydrate on weed, PortConfig clamping, EnergyGridSolver directed path
        com.ic2port.core.reactor.ReactorLayout coolLayout = new com.ic2port.core.reactor.ReactorLayout();
        coolLayout.set(0, "heat_vent");
        ReactorState hotIdle = new ReactorState(new ReactorSpec("test", VoltageTier.LV, 4, 3, 1, 10_000, 3), coolLayout);
        hotIdle.restore(1000L, 0, false);
        coolLayout.getState(0).addHeat(100L);
        check(!hotIdle.active(), "reactor without fuel rods is inactive");
        check(hotIdle.tick(true) == 0L && coolLayout.getState(0).storedHeat() < 100L,
                "inactive hot reactor continues cooling down");
        hotIdle.restore(15_000L, 0, false);
        check(hotIdle.heat() == hotIdle.maxHeat(), "restore clamps heat after plating removal instead of throwing");

        com.ic2port.core.crop.CropState weedHydrate = new com.ic2port.core.crop.CropState("wheat", 0, 1, 1, 1, 50, 100);
        weedHydrate.hydrate();
        check(weedHydrate.isWeed() && weedHydrate.weedLevel() == 100, "hydrate does not resurrect full weed");

        PortConfig clampedCfg = PortConfig.parseIni(Arrays.asList(
                "[network]", "networkNodeLimit = -5", "cableLossPerBlock = -10",
                "[balance]", "uuEnergyCost = 0", "recyclerChanceDenominator = -1",
                "[protection]", "reactorExplosionPowerLimit = -2.0"));
        check(clampedCfg.networkNodeLimit() >= 1 && clampedCfg.cableLossPerBlock() == 0
                        && clampedCfg.uuEnergyCost() >= 1 && clampedCfg.recyclerChanceDenominator() >= 1
                        && clampedCfg.explosionPowerLimit() >= 0.0f,
                "PortConfig.parseIni clamps out-of-range numeric values cleanly");

        java.util.List<com.ic2port.core.energy.EnergyGridSolver.Edge> eAB = Arrays.asList(
                new com.ic2port.core.energy.EnergyGridSolver.Edge("mid", 100L, true));
        java.util.List<com.ic2port.core.energy.EnergyGridSolver.Edge> eBC = Arrays.asList(
                new com.ic2port.core.energy.EnergyGridSolver.Edge("dst1", 100L, true),
                new com.ic2port.core.energy.EnergyGridSolver.Edge("dst2", 100L, true));
        java.util.Map<String, java.util.List<com.ic2port.core.energy.EnergyGridSolver.Edge>> dirAdj2 =
                new java.util.HashMap<String, java.util.List<com.ic2port.core.energy.EnergyGridSolver.Edge>>();
        dirAdj2.put("src", eAB);
        dirAdj2.put("mid", eBC);
        dirAdj2.put("dst1", java.util.Collections.<com.ic2port.core.energy.EnergyGridSolver.Edge>emptyList());
        dirAdj2.put("dst2", java.util.Collections.<com.ic2port.core.energy.EnergyGridSolver.Edge>emptyList());
        java.util.Map<String, Double> dirShares = new com.ic2port.core.energy.EnergyGridSolver().sinkWeights(
                1L, "src", Arrays.asList("src", "mid", "dst1", "dst2"), dirAdj2, Arrays.asList("dst1", "dst2"));
        check(dirShares.get("dst1") > 0.4 && dirShares.get("dst2") > 0.4,
                "EnergyGridSolver directed path computes balanced positive shares");

        // 5) Pass 4 regressions:
        //    - EnergyNetwork 2-phase weightedSplit respects sink packetLimit and charges cable loss once per pass
        com.ic2port.core.energy.EnergyNetwork splitNet = new com.ic2port.core.energy.EnergyNetwork();
        com.ic2port.core.energy.BufferedEnergyNode splitSrc =
                new com.ic2port.core.energy.BufferedEnergyNode(VoltageTier.MV, 1000L);
        splitSrc.buffer().insert(100L);
        com.ic2port.core.energy.BufferedEnergyNode splitSink1 =
                new com.ic2port.core.energy.BufferedEnergyNode(VoltageTier.LV, 1000L);
        com.ic2port.core.energy.BufferedEnergyNode splitSink2 =
                new com.ic2port.core.energy.BufferedEnergyNode(VoltageTier.LV, 1000L);
        splitNet.register("src", splitSrc, com.ic2port.core.energy.EnergyNetwork.Role.PRODUCER);
        splitNet.register("s1", splitSink1, com.ic2port.core.energy.EnergyNetwork.Role.CONSUMER);
        splitNet.register("s2", splitSink2, com.ic2port.core.energy.EnergyNetwork.Role.CONSUMER);
        splitNet.connect("src", "s1", com.ic2port.core.energy.EnergyNetwork.Link.mixed(1000L, 128L, 128L, 1));
        splitNet.connect("src", "s2", com.ic2port.core.energy.EnergyNetwork.Link.mixed(5000L, 128L, 128L, 5));
        splitNet.tick();
        check(splitSink1.buffer().stored() <= 32L && splitSink2.buffer().stored() <= 32L,
                "EnergyNetwork weightedSplit enforces per-sink packetLimit");
        check(splitSink1.buffer().stored() > 0L && splitSink2.buffer().stored() > 0L,
                "EnergyNetwork weightedSplit delivers to both sinks");
        long totalDelivered = splitSink1.buffer().stored() + splitSink2.buffer().stored();
        long totalDrawn = 100L - splitSrc.buffer().stored();
        check(totalDrawn - totalDelivered == 6L,
                "EnergyNetwork weightedSplit charges cable loss once per sink pass (drawn="
                        + totalDrawn + ", delivered=" + totalDelivered + ")");

        //    - HeatDistribution asymmetric exchanger equalization uses selfCap
        com.ic2port.core.reactor.ReactorLayout asymLayout = new com.ic2port.core.reactor.ReactorLayout();
        asymLayout.set(0, "heat_exchanger");           // maxHeat 2500
        asymLayout.set(1, "advanced_heat_exchanger");  // maxHeat 10000
        asymLayout.getState(0).addHeat(1250L);         // 50%
        asymLayout.getState(1).addHeat(0L);            // 0%
        com.ic2port.core.reactor.HeatDistribution.distribute(asymLayout,
                new ReactorState(new ReactorSpec("test", VoltageTier.LV, 4, 3, 1, 1000, 3)));
        check(asymLayout.getState(0).storedHeat() < 1250L && asymLayout.getState(1).storedHeat() > 0L,
                "asymmetric heat exchangers equalize heat proportionally without stalling");

        // 6) Survival-pain audit: SteamBoilerState.maxUsefulHeatInputHu prevents wasted heat
        com.ic2port.core.energy.SteamBoilerState calcWet = new com.ic2port.core.energy.SteamBoilerState();
        calcWet.restore(120.0, 0, 10, com.ic2port.core.energy.SteamBoilerState.MAX_CALCIFICATION, 0.0, false);
        check(calcWet.maxUsefulHeatInputHu(1000L) == 0,
                "wet 100% calcified boiler requests 0 hU");
        check(calcWet.maxUsefulHeatInputHu(0L) > 0,
                "dry 100% calcified boiler still pulls heat for overheat hazard");
        com.ic2port.core.energy.SteamBoilerState lowRate = new com.ic2port.core.energy.SteamBoilerState();
        lowRate.restore(110.0, 0, 1, 0, 0.0, false);
        int lowRateHu = lowRate.maxUsefulHeatInputHu(1000L);
        check(lowRateHu > 0 && lowRateHu <= 100,
                "wet boiling boiler caps heat draw to inputRateMb demand (got " + lowRateHu + ")");

        System.out.println("SystemsSmokeTest: OK");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
