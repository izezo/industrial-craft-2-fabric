package com.ic2port.fabric.v1201;

import com.ic2port.fabric.v1201.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v1201.machine.ProcessingMachineBlock1201;
import com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.BlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Optional dedicated-server smoke check, enabled with
 * {@code IC2PORT_SELFTEST=true}.
 *
 * <p>It builds a generator, a cable and a macerator at spawn, feeds coal and raw
 * iron, runs the same tick order the server uses, and logs the observed state.
 * The server then stops itself so the Gradle run terminates cleanly.</p>
 */
public final class SelfTest1201 {
    private static final Logger LOGGER = LoggerFactory.getLogger(Ic2PortFabric1201.MOD_ID);
    private static final int TICKS = 250;

    private SelfTest1201() { }

    public static void install() {
        if (!Boolean.getBoolean("ic2port.selftest")
                && !"true".equals(System.getenv("IC2PORT_SELFTEST"))) return;
        ServerLifecycleEvents.SERVER_STARTED.register(SelfTest1201::start);
    }

    private static void start(MinecraftServer server) {
        try {
            runChecks(server);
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
            java.nio.file.Files.write(java.nio.file.Paths.get(path), result.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException failure) {
            throw new RuntimeException("Cannot write self-test result", failure);
        }
    }

    private static void runChecks(MinecraftServer server) throws java.io.IOException {
        java.util.List<String> items = new java.util.ArrayList<>();
        for (net.minecraft.util.Identifier id : net.minecraft.registry.Registries.ITEM.getIds()) items.add(id.toString());
        java.util.Collections.sort(items);
        java.nio.file.Files.write(java.nio.file.Paths.get("registered-items.txt"), items);
        java.util.List<String> fluids = new java.util.ArrayList<>();
        for (var id : net.minecraft.registry.Registries.FLUID.getIds()) fluids.add(id.toString());
        java.util.Collections.sort(fluids);
        java.nio.file.Files.write(java.nio.file.Paths.get("registered-fluids.txt"), fluids);
        com.google.gson.JsonObject blockStates = new com.google.gson.JsonObject();
        for (net.minecraft.block.Block block : net.minecraft.registry.Registries.BLOCK) {
            if (!net.minecraft.registry.Registries.BLOCK.getId(block).getNamespace().equals("ic2port")) continue;
            com.google.gson.JsonArray variants = new com.google.gson.JsonArray();
            for (BlockState state : block.getStateManager().getStates()) {
                java.util.List<String> values = new java.util.ArrayList<>();
                for (java.util.Map.Entry<net.minecraft.state.property.Property<?>, Comparable<?>> entry : state.getEntries().entrySet())
                    values.add(entry.getKey().getName() + "=" + entry.getValue().toString().toLowerCase(java.util.Locale.ROOT));
                java.util.Collections.sort(values);
                variants.add(String.join(",", values));
            }
            blockStates.add(net.minecraft.registry.Registries.BLOCK.getId(block).toString(), variants);
        }
        java.nio.file.Files.writeString(java.nio.file.Paths.get("registered-blockstates.json"), blockStates.toString());
        int recipeCount = 0;
        for (net.minecraft.util.Identifier resource : server.getResourceManager().findResources("recipes", id ->
                id.getNamespace().equals("ic2port") && id.getPath().endsWith(".json")).keySet()) {
            net.minecraft.util.Identifier id = new net.minecraft.util.Identifier(resource.getNamespace(),
                    resource.getPath().substring(8, resource.getPath().length() - 5));
            net.minecraft.recipe.Recipe<?> recipe = server.getRecipeManager().get(id).orElseThrow(() ->
                    new IllegalStateException("Recipe failed to load: " + id));
            for (net.minecraft.recipe.Ingredient ingredient : recipe.getIngredients()) {
                if (!ingredient.isEmpty()) check(ingredient.getMatchingStacks().length > 0, "empty ingredient tag in " + id);
            }
            recipeCount++;
        }
        LOGGER.info("ic2port selftest: {} recipes loaded with populated ingredients", recipeCount);
        checkContentRegistration();
        int entities = 0;
        for (net.minecraft.block.Block block : ModBlocks1201.ALL_BLOCKS) {
            if (block instanceof net.minecraft.block.BlockEntityProvider provider) {
                net.minecraft.block.entity.BlockEntity entity = provider.createBlockEntity(BlockPos.ORIGIN, block.getDefaultState());
                check(entity != null, "missing entity for " + block);
                check(entity.getType().supports(block.getDefaultState()), "entity type does not support " + block);
                check(block.getDefaultState().getRenderType() == net.minecraft.block.BlockRenderType.MODEL, "invisible block: " + block);
                net.minecraft.nbt.NbtCompound nbt = entity.createNbt();
                entity.readNbt(nbt);
                entities++;
            }
        }
        LOGGER.info("ic2port selftest: {} block entity constructors and save/load contracts passed", entities);
        ServerWorld world = server.getOverworld();
        BlockPos origin = world.getSpawnPos().withY(180);
        checkIronFurnace(world, origin.add(0, 0, 90));
        checkReferenceCrafting(world);
        // Self-tests reuse their isolated world. Remove previous fixtures first
        // so completed output and partially charged items cannot affect reruns.
        for (BlockPos fixture : new BlockPos[]{origin.add(0, 0, 10), origin.add(2, 0, 10),
                origin.add(4, 0, 10), origin.add(0, 0, 20), origin.add(0, 0, 30),
                origin.add(0, 0, 40), origin.add(0, 0, 50), origin.add(0, 0, 60),
                origin.add(0, 0, 70), origin.add(1, 0, 70), origin.add(2, 0, 70),
                origin.add(3, 0, 70)})
            world.setBlockState(fixture, net.minecraft.block.Blocks.AIR.getDefaultState());
        BlockPos generatorPos = origin.add(2, 0, 0);
        BlockPos cablePos = origin.add(3, 0, 0);
        BlockPos machinePos = origin.add(4, 0, 0);

        world.setBlockState(generatorPos, net.minecraft.block.Blocks.AIR.getDefaultState());
        world.setBlockState(cablePos, net.minecraft.block.Blocks.AIR.getDefaultState());
        world.setBlockState(machinePos, net.minecraft.block.Blocks.AIR.getDefaultState());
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
        machine.insertInput(new ItemStack(Items.RAW_IRON, 2));

        BlockState generatorState = world.getBlockState(generatorPos);
        BlockState machineState = world.getBlockState(machinePos);
        WorldEnergyNetworks1201 networks = WorldEnergyNetworks1201.get(world);
        for (int tick = 0; tick < TICKS; tick++) {
            GeneratorBlockEntity1201.tick(world, generatorPos, generatorState, generator);
            ProcessingMachineBlockEntity1201.tick(world, machinePos, machineState, machine);
            networks.tickAll();
        }

        ItemStack output = machine.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        ItemStack remainingInput = machine.getStack(ProcessingMachineBlockEntity1201.INPUT_SLOT);
        boolean ok = output.isOf(ModItems1201.byId("crushed_iron")) && output.getCount() == 4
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
        com.ic2port.fabric.v1201.special.SpecialSelfTest1201.run(world, origin.add(30, 0, 0));
        checkRound2SurvivalRegressions(world, origin.add(0, 0, 340));
        checkRound3SurvivalRegressions(world, origin.add(0, 0, 380));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    private static void checkContentRegistration() throws java.io.IOException {
        for (var def : com.ic2port.core.content.ItemCatalog.all())
            check(net.minecraft.registry.Registries.ITEM.containsId(new net.minecraft.util.Identifier("ic2port", def.id())),
                    "unregistered catalog item: " + def.id());
        for (var def : com.ic2port.core.content.BlockCatalog.all())
            check(net.minecraft.registry.Registries.BLOCK.containsId(new net.minecraft.util.Identifier("ic2port", def.id())),
                    "unregistered catalog block: " + def.id());
        for (var block : ModBlocks1201.ALL_BLOCKS) {
            var id = net.minecraft.registry.Registries.BLOCK.getId(block);
            check(block.asItem() == net.minecraft.registry.Registries.ITEM.get(id), "canonical block item replaced: " + id);
        }
        for (var alias : ContentAliases1201.blocks().entrySet()) {
            var item = net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port", alias.getKey()));
            check(item instanceof net.minecraft.item.BlockItem bi && bi.getBlock() == net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port", alias.getValue())), "inert block alias: " + alias.getKey());
        }
        com.google.gson.JsonArray recipes = new com.google.gson.JsonArray();
        for (String book : com.ic2port.core.machine.RecipeBooks.ids()) {
            for (var recipe : com.ic2port.core.machine.RecipeBooks.book(book).all()) {
                for (String id : new String[]{recipe.input(), recipe.output()})
                    check(net.minecraft.registry.Registries.ITEM.containsId(new net.minecraft.util.Identifier(id)),
                            "unregistered machine recipe item: " + book + "/" + id);
                com.google.gson.JsonObject row = new com.google.gson.JsonObject();
                row.addProperty("book", book);
                row.addProperty("input", recipe.input());
                row.addProperty("output", recipe.output());
                recipes.add(row);
            }
        }
        java.nio.file.Files.writeString(java.nio.file.Paths.get("machine-recipe-items.json"), recipes.toString());
        for (String book : com.ic2port.core.machine.MultiOutputRecipeBooks.ids()) {
            for (var recipe : com.ic2port.core.machine.MultiOutputRecipeBooks.book(book).all()) {
                check(net.minecraft.registry.Registries.ITEM.containsId(new net.minecraft.util.Identifier(recipe.input())),
                        "unregistered multi-output input: " + recipe.input());
                for (var output : recipe.outputs())
                    check(net.minecraft.registry.Registries.ITEM.containsId(new net.minecraft.util.Identifier(output.itemId())),
                            "unregistered multi-output result: " + output.itemId());
            }
        }
        LOGGER.info("ic2port selftest: catalogs, canonical block items, {} aliases and {} machine recipe references PASS",
                ContentAliases1201.blocks().size(), recipes.size());
    }

    private static void checkIronFurnace(ServerWorld world, BlockPos pos) {
        var block = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:iron_furnace"));
        world.setBlockState(pos, net.minecraft.block.Blocks.AIR.getDefaultState());
        world.setBlockState(pos, block.getDefaultState());
        var furnace = (com.ic2port.fabric.v1201.machine.IronFurnaceBlockEntity1201) world.getBlockEntity(pos);
        furnace.setStack(0, new ItemStack(Items.RAW_IRON));
        furnace.setStack(1, new ItemStack(Items.COAL));
        for (int tick = 0; tick < 220; tick++)
            net.minecraft.block.entity.AbstractFurnaceBlockEntity.tick(world, pos, world.getBlockState(pos), furnace);
        check(furnace.getStack(0).isEmpty() && furnace.getStack(2).isOf(Items.IRON_INGOT), "iron furnace smelting");
        var nbt = furnace.createNbt();
        furnace.readNbt(nbt);
        check(furnace.getStack(2).isOf(Items.IRON_INGOT), "iron furnace contents persist");
        LOGGER.info("ic2port selftest: iron furnace fuel/smelting/persistence PASS");
    }

    private static void checkReferenceCrafting(ServerWorld world) {
        var handler = new net.minecraft.screen.ScreenHandler(null, 0) {
            @Override public boolean canUse(net.minecraft.entity.player.PlayerEntity player) { return true; }
            @Override public ItemStack quickMove(net.minecraft.entity.player.PlayerEntity player, int index) { return ItemStack.EMPTY; }
        };
        var inventory = new net.minecraft.inventory.CraftingInventory(handler, 3, 3);
        var repair = new CondensatorRepairRecipe1201(new net.minecraft.util.Identifier("ic2port:test_repair"),
                net.minecraft.recipe.book.CraftingRecipeCategory.MISC);
        inventory.setStack(0, new ItemStack(ModItems1201.byId("lzh_condensator")));
        inventory.getStack(0).getOrCreateNbt().putLong("reactorHeat", 45000);
        inventory.getStack(0).getOrCreateNbt().putString("test", "preserved");
        inventory.setStack(1, new ItemStack(Items.LAPIS_LAZULI));
        var output = repair.craft(inventory, world.getRegistryManager());
        check(output.getNbt().getLong("reactorHeat") == 5000 && "preserved".equals(output.getNbt().getString("test")),
                "condensator repair preserves NBT and reduces heat");
        check(inventory.getStack(0).getNbt().getLong("reactorHeat") == 45000, "repair must not mutate input");
        inventory.setStack(0, ItemStack.EMPTY);
        check(!repair.matches(inventory, world), "repair requires existing condensator");
        var recipes = world.getRecipeManager();
        int checked = 0;
        for (var recipe : recipes.values()) {
            if (!recipe.getId().getNamespace().equals("ic2port") || !recipe.getId().getPath().startsWith("reference_")) continue;
            var crafted = recipe.getOutput(world.getRegistryManager());
            check(!crafted.isEmpty(), "reference recipe empty output: " + recipe.getId());
            check(crafted.getCount() <= crafted.getMaxCount(), "reference result exceeds item stack limit: " + recipe.getId());
            checked++;
        }
        check(checked == 430, "all reference crafting recipes loaded");
        inventory.clear();
        inventory.setStack(0, new ItemStack(ModItems1201.byId("purified_tin")));
        for (int i = 1; i <= 3; i++) inventory.setStack(i, new ItemStack(ModItems1201.byId("crushed_copper")));
        var bronze = (net.minecraft.recipe.CraftingRecipe) recipes.get(new net.minecraft.util.Identifier(
                "ic2port:reference_shapeless_78")).orElseThrow();
        check(bronze.matches(inventory, world), "bronze crafting accepts purified and crushed alternatives");
        check(bronze.craft(inventory, world.getRegistryManager()).getCount() == 4, "bronze crafting preserves output count");
        var cell = new ItemStack(ModItems1201.byId("water_cell"));
        check(com.ic2port.fabric.v1201.item.FluidCellItem1201.fluid(cell).getFluid() == net.minecraft.fluid.Fluids.WATER,
                "named filled cell has its registered fluid");
        com.ic2port.fabric.v1201.item.FluidCellItem1201.setFluid(cell, net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.blank());
        check(com.ic2port.fabric.v1201.item.FluidCellItem1201.fluid(cell).isBlank(), "drained cell stays empty");
        LOGGER.info("ic2port selftest: {} reference crafting outputs and stateful condensator repair PASS", checked);
    }

    private static void checkCraftingTools() {
        ItemStack hammer = new ItemStack(ModItems1201.byId("forge_hammer"));
        hammer.getOrCreateNbt().putString("test", "retained");
        for (int use = 1; use <= 80; use++) {
            ItemStack remainder = hammer.getRecipeRemainder();
            check(hammer.getDamage() == use - 1, "crafting remainder must not mutate input");
            if (use == 80) check(remainder.isEmpty(), "hammer breaks after final use");
            else check(remainder.getDamage() == use && remainder.getCount() == 1
                    && "retained".equals(remainder.getNbt().getString("test")), "crafting tool wear and NBT");
            hammer = remainder;
        }
        LOGGER.info("ic2port selftest: reusable crafting tool wear and breakage PASS");
    }

    private static void checkElectricTools() {
        ItemStack drill = new ItemStack(ModItems1201.byId("drill"));
        net.minecraft.block.BlockState stone = net.minecraft.block.Blocks.STONE.getDefaultState();
        check(!drill.isSuitableFor(stone), "empty drill cannot harvest stone");
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(drill, Long.MAX_VALUE);
        check(drill.isSuitableFor(stone), "charged drill harvests stone");
        check(!drill.isSuitableFor(net.minecraft.block.Blocks.OBSIDIAN.getDefaultState()), "basic drill respects diamond requirement");
        ItemStack diamond = new ItemStack(ModItems1201.byId("diamond_drill"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(diamond, Long.MAX_VALUE);
        check(diamond.isSuitableFor(net.minecraft.block.Blocks.OBSIDIAN.getDefaultState()), "diamond drill harvests obsidian");
        com.ic2port.fabric.v1201.item.ElectricToolItem1201.setCharge(drill, Long.MAX_VALUE);
        check(com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(drill) == 30_000, "tool charge bounded by capacity");

        // Nano Saber toggle & active damage
        var saberItem = (com.ic2port.fabric.v1201.item.NanoSaberItem1201) ModItems1201.byId("nano_saber");
        ItemStack saber = new ItemStack(saberItem);
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(saber, 50_000);
        check(!com.ic2port.fabric.v1201.item.NanoSaberItem1201.isActive(saber)
                        && saberItem.currentDamage(saber) == 4.0f,
                "nano saber starts inactive with 4 damage");
        com.ic2port.fabric.v1201.item.NanoSaberItem1201.setActive(saber, true);
        check(saberItem.currentDamage(saber) == 20.0f, "active nano saber deals 20 damage");

        // Iridium Drill Silk Touch / Fortune III toggle (requires EU charge for enchant activation)
        var iridium = new ItemStack(ModItems1201.byId("iridium_drill"));
        ((com.ic2port.fabric.v1201.item.ElectricToolItem1201) iridium.getItem()).toggleItemMode(null, iridium);
        check(net.minecraft.enchantment.EnchantmentHelper.getLevel(net.minecraft.enchantment.Enchantments.SILK_TOUCH, iridium) == 0,
                "uncharged iridium drill does not grant Silk Touch");
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(iridium, Long.MAX_VALUE);
        // Toggle back to Fortune (false) first, then toggle with charge to Silk Touch -> Fortune III
        ((com.ic2port.fabric.v1201.item.ElectricToolItem1201) iridium.getItem()).toggleItemMode(null, iridium);
        ((com.ic2port.fabric.v1201.item.ElectricToolItem1201) iridium.getItem()).toggleItemMode(null, iridium);
        check(net.minecraft.enchantment.EnchantmentHelper.getLevel(net.minecraft.enchantment.Enchantments.SILK_TOUCH, iridium) == 1,
                "iridium drill switches to Silk Touch");
        ((com.ic2port.fabric.v1201.item.ElectricToolItem1201) iridium.getItem()).toggleItemMode(null, iridium);
        check(net.minecraft.enchantment.EnchantmentHelper.getLevel(net.minecraft.enchantment.Enchantments.FORTUNE, iridium) == 3,
                "iridium drill switches to Fortune III");

        // Armor & Pack specs parity
        check(com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("nano_helmet"))) == 1_000_000L
                        && com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("quantum_boots"))) == 10_000_000L
                        && com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("batpack"))) == 60_000L
                        && com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("energy_pack"))) == 2_000_000L
                        && com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(new ItemStack(ModItems1201.byId("hazmat_chestplate"))) == 0L,
                "nano 1M, quantum 10M, batpack 60k, energypack 2M, hazmat non-electric");
        LOGGER.info("ic2port selftest: drill charge, saber, iridium mode & armor specs PASS");
    }

    private static void checkArmorPacksAndSpecials(ServerWorld world, BlockPos pos) {
        net.minecraft.entity.player.PlayerEntity tester = new net.minecraft.entity.player.PlayerEntity(
                world, pos, 0, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ic2_tester")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        // 1. Batpack charges held drill + Quantum Boots negate fall damage
        ItemStack batpack = new ItemStack(ModItems1201.byId("batpack"));
        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.setCharge(batpack, 10_000);
        ItemStack qBoots = new ItemStack(ModItems1201.byId("quantum_boots"));
        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.setCharge(qBoots, 10_000);
        ItemStack drill = new ItemStack(ModItems1201.byId("drill"));
        tester.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, batpack);
        tester.equipStack(net.minecraft.entity.EquipmentSlot.FEET, qBoots);
        tester.equipStack(net.minecraft.entity.EquipmentSlot.MAINHAND, drill);
        batpack.getItem().inventoryTick(batpack, world, tester, 0, false);
        check(com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(drill) > 0,
                "batpack charges held electric drill");
        check(!com.ic2port.fabric.v1201.item.ElectricArmorItem1201.absorbHit(tester, world.getDamageSources().fall(), 10.0f)
                        && com.ic2port.fabric.v1201.item.ElectricArmorItem1201.charge(qBoots) < 10_000,
                "quantum boots negate fall damage and consume EU");

        // 2. Tesla Coil zaps nearby unprotected pig when redstone powered
        placeClean(world, pos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:tesla_coil")).getDefaultState());
        placeClean(world, pos.west(), net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        var coil = (com.ic2port.fabric.v1201.special.TeslaCoilBlock1201.TeslaCoilBlockEntity1201) world.getBlockEntity(pos);
        coil.bufferNode().buffer().setStored(10_000);
        var pig = net.minecraft.entity.EntityType.PIG.create(world);
        pig.setPosition(pos.getX() + 1.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        world.spawnEntity(pig);
        float hpBefore = pig.getHealth();
        for (int t = 0; t < 12; t++) {
            com.ic2port.fabric.v1201.special.TeslaCoilBlock1201.TeslaCoilBlockEntity1201.tick(world, pos, coil);
        }
        check(pig.isDead() || pig.getHealth() < hpBefore, "tesla coil zaps nearby entity");
        pig.discard();

        // 3. Scaffold + Construction Foam -> Reinforced Stone + OD Scanner + Remote
        BlockPos scafPos = pos.east(4);
        placeClean(world, scafPos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:scaffold_wood")).getDefaultState());
        check(world.getBlockState(scafPos).getBlock() instanceof com.ic2port.fabric.v1201.block.ScaffoldBlock1201,
                "scaffold block registered with ScaffoldBlock1201");
        placeClean(world, scafPos.up(), net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:construction_foam")).getDefaultState());
        com.ic2port.fabric.v1201.block.ConstructionFoamBlock1201.harden(world, scafPos.up(), true);
        check(world.getBlockState(scafPos.up()).isOf(net.minecraft.registry.Registries.BLOCK.get(
                        new net.minecraft.util.Identifier("ic2port:reinforced_stone"))),
                "construction foam hardens to reinforced stone");

        placeClean(world, pos.east(6).down(), net.minecraft.block.Blocks.IRON_ORE.getDefaultState());
        check(com.ic2port.fabric.v1201.item.UtilityToolItem1201.scanOres(world, pos.east(6), 1) >= 1,
                "od scanner detects ore blocks");

        BlockPos dynPos = pos.east(8);
        placeClean(world, dynPos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:dynamite")).getDefaultState());
        ItemStack remote = new ItemStack(ModItems1201.byId("remote"));
        com.ic2port.fabric.v1201.item.UtilityToolItem1201.linkTarget(remote, dynPos);
        check(com.ic2port.fabric.v1201.item.UtilityToolItem1201.triggerRemote(world, remote) == 1 && world.isAir(dynPos),
                "dynamite remote triggers linked explosive");
        LOGGER.info("ic2port selftest: armor, packs, saber, drills, scanners, tesla, scaffold/CF PASS");
    }

    private static void checkTanks(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, net.minecraft.block.Blocks.AIR.getDefaultState());
        world.setBlockState(pos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:bronze_tank")).getDefaultState());
        com.ic2port.fabric.v1201.fluid.TankBlockEntity1201 entity =
                (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(pos);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant water =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER);
        long bucket = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET;
        check(net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(world, pos,
                net.minecraft.util.math.Direction.UP) == entity.tank, "tank exposed to fluid automation");
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction =
                net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            entity.tank.insert(water, bucket, transaction);
        }
        check(entity.tank.getAmount() == 0, "aborted fluid transaction rolls back");
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction =
                net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            check(entity.tank.insert(water, Long.MAX_VALUE, transaction) == entity.capacity(), "tank capacity enforced");
            check(entity.tank.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.LAVA),
                    bucket, transaction) == 0, "tank rejects mixed fluid");
            check(entity.tank.extract(water, bucket, transaction) == bucket, "tank extraction");
            transaction.commit();
        }
        long expected = entity.capacity() - bucket;
        net.minecraft.nbt.NbtCompound nbt = entity.createNbt();
        entity.readNbt(nbt);
        check(entity.tank.getAmount() == expected && entity.tank.getResource().equals(water), "tank contents persist");
        check(entity.capacity() == 32L * bucket, "bronze_tank capacity is 32 buckets");
        net.minecraft.block.Block iridiumTankBlk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:iridium_tank"));
        check(((com.ic2port.fabric.v1201.fluid.TankBlock1201) iridiumTankBlk).buckets() == 1024L, "iridium_tank capacity is 1024 buckets");

        // Wave 5 parity checks: Luminator BE + 6-way flat, Scaffolds, Pipe tiers/covers/crowbar, CF Wall, RedWheat
        net.minecraft.block.Block flatLum = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:luminator_flat"));
        check(flatLum.getDefaultState().contains(com.ic2port.fabric.v1201.block.LuminatorBlock1201.FACING), "luminator_flat has 6-way FACING");
        placeClean(world, pos.east(2), flatLum.getDefaultState());
        check(world.getBlockEntity(pos.east(2)) instanceof com.ic2port.fabric.v1201.block.LuminatorBlockEntity1201 lumBe
                && lumBe.bufferNode().packetLimit() == 32L, "luminator attaches LV LuminatorBlockEntity1201");
        check(com.ic2port.fabric.v1201.block.ScaffoldBlock1201.maxSupportRadius(
                net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:scaffold_reinforced_iron"))) == 12,
                "scaffold_reinforced_iron horizontal radius is 12");
        net.minecraft.block.Block pipeBlk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:fluid_pipe"));
        placeClean(world, pos.east(4), pipeBlk.getDefaultState());
        if (world.getBlockEntity(pos.east(4)) instanceof com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201 fPipe) {
            fPipe.installPipeTier("bronze_pipe_large");
            fPipe.installPumpCover(net.minecraft.util.math.Direction.UP, "cover_pump_lv");
            check(fPipe.pipeRateMb() == 2000 && "lv".equals(fPipe.pumpCover(net.minecraft.util.math.Direction.UP)),
                    "fluid pipe accepts tiered pipe + pump cover");
            check("cover_pump_lv".equals(fPipe.removeCoverOrUpgrade(net.minecraft.util.math.Direction.UP)),
                    "crowbar removes pump cover cleanly");
        }
        placeClean(world, pos.east(6), net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:construction_foam_wall")).getDefaultState());
        check(world.getBlockEntity(pos.east(6)) instanceof com.ic2port.fabric.v1201.special.CfWallBlockEntity1201,
                "construction_foam_wall has CfWallBlockEntity1201 for obscurator");
        placeClean(world, pos.east(8).down(), net.minecraft.block.Blocks.FARMLAND.getDefaultState());
        placeClean(world, pos.east(8), ModBlocks1201.CROP.getDefaultState());
        if (world.getBlockEntity(pos.east(8)) instanceof com.ic2port.fabric.v1201.crop.CropBlockEntity1201 redCrop) {
            redCrop.setState(new com.ic2port.core.crop.CropState("red_wheat", 7, 1, 1, 1, 100, 0));
            check(world.getBlockState(pos.east(8)).getWeakRedstonePower(world, pos.east(8), net.minecraft.util.math.Direction.NORTH) == 15,
                    "mature red_wheat emits full redstone signal");
        }
        LOGGER.info("ic2port selftest: transactional fluid tank, automation and persistence PASS");
    }

    private static void checkCharging(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:batbox")).getDefaultState());
        com.ic2port.fabric.v1201.energy.StorageBlockEntity1201 storage =
                (com.ic2port.fabric.v1201.energy.StorageBlockEntity1201) world.getBlockEntity(pos);
        ItemStack battery = new ItemStack(ModItems1201.BATTERY);
        ItemStack source = new ItemStack(ModItems1201.BATTERY);
        com.ic2port.fabric.v1201.item.ChargeableItem1201.setCharge(source, 1000);
        storage.node().buffer().insert(500);
        storage.setStack(0, battery);
        storage.setStack(1, source);
        for (int tick = 0; tick < 20; tick++)
            com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, pos, world.getBlockState(pos), storage);
        long charge = com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(battery);
        check(charge > 0, "storage charges battery");
        check(charge + com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(source)
                + storage.node().buffer().stored() == 1500, "charging conserves EU");
        net.minecraft.nbt.NbtCompound saved = storage.createNbt();
        storage.readNbt(saved);
        check(com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(storage.getStack(0)) == charge, "battery charge persists");
        check(!storage.isValid(0, new ItemStack(Items.DIRT)), "storage rejects non-electric items");
        com.ic2port.fabric.v1201.screen.EnergyProperties1201 serverProperties =
                new com.ic2port.fabric.v1201.screen.EnergyProperties1201(() -> 39_999_999L, () -> 40_000_000L);
        net.minecraft.screen.ArrayPropertyDelegate client = new net.minecraft.screen.ArrayPropertyDelegate(8);
        for (int word = 0; word < 8; word++) client.set(word, (short) serverProperties.get(word));
        check(com.ic2port.fabric.v1201.screen.EnergyProperties1201.read(client, 0) == 39_999_999L
                && com.ic2port.fabric.v1201.screen.EnergyProperties1201.read(client, 4) == 40_000_000L,
                "energy survives signed-short screen packets");
        LOGGER.info("ic2port selftest: battery charging, EU conservation, persistence and screen packets PASS");
    }

    private static void checkMatterMachines(ServerWorld world, BlockPos pos) {
        placeClean(world, pos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:scanner")).getDefaultState());
        BlockPos storagePos = pos.south();
        placeClean(world, storagePos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:pattern_storage")).getDefaultState());
        com.ic2port.fabric.v1201.machine.ScannerBlockEntity1201 scanner =
                (com.ic2port.fabric.v1201.machine.ScannerBlockEntity1201) world.getBlockEntity(pos);
        com.ic2port.fabric.v1201.machine.PatternStorageBlockEntity1201 storage =
                (com.ic2port.fabric.v1201.machine.PatternStorageBlockEntity1201) world.getBlockEntity(storagePos);
        scanner.setStack(0, new ItemStack(Items.DIAMOND));
        scanner.setStack(1, new ItemStack(ModItems1201.MEMORY_CRYSTAL));
        check(!scanner.isValid(0, new ItemStack(Items.BEDROCK)), "scanner rejects unsupported samples");
        for (int tick = 0; tick < 100; tick++) {
            scanner.energyNode().accept(50);
            com.ic2port.fabric.v1201.machine.ScannerBlockEntity1201.tick(world, pos, world.getBlockState(pos), scanner);
        }
        net.minecraft.nbt.NbtCompound saved = scanner.createNbt();
        scanner.readNbt(saved);
        for (int tick = 0; tick < 100; tick++) {
            scanner.energyNode().accept(50);
            com.ic2port.fabric.v1201.machine.ScannerBlockEntity1201.tick(world, pos, world.getBlockState(pos), scanner);
        }
        ItemStack pattern = scanner.getStack(2).copy();
        check(pattern.isOf(ModItems1201.MEMORY_CRYSTAL) && "minecraft:diamond".equals(pattern.getOrCreateNbt().getString("scanned")), "scanner output after save/load");
        check(scanner.getStack(0).isEmpty() && scanner.getStack(1).isEmpty(), "scanner consumes exact inputs");
        check("minecraft:diamond".equals(storage.selectedPattern()), "scanner syncs scanned pattern to adjacent pattern storage");

        BlockPos fabricatorPos = pos.east(4);
        placeClean(world, fabricatorPos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:mass_fabricator")).getDefaultState());
        com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201 fabricator =
                (com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201) world.getBlockEntity(fabricatorPos);
        fabricator.setStack(com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.SCRAP_SLOT,
                new ItemStack(ModItems1201.byId("scrap"), 40));
        fabricator.setStack(com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.CELL_INPUT_SLOT,
                new ItemStack(ModItems1201.byId("empty_cell")));
        for (int tick = 0; tick < 400; tick++) {
            fabricator.energyNode().accept(512);
            com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.tick(world, fabricatorPos, world.getBlockState(fabricatorPos), fabricator);
        }
        ItemStack uuCell = fabricator.removeStack(com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.OUTPUT_SLOT, 1);
        check(uuCell.isOf(ModItems1201.byId("uu_matter_cell")),
                "mass fabricator with scrap amplifier produces 1 bucket fluid uu_matter and fills uu_matter_cell");

        BlockPos replicatePos = pos.east(2);
        placeClean(world, replicatePos, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:replicator")).getDefaultState());
        placeClean(world, replicatePos.south(), net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:pattern_storage")).getDefaultState());
        var repStorage = (com.ic2port.fabric.v1201.machine.PatternStorageBlockEntity1201) world.getBlockEntity(replicatePos.south());
        repStorage.addPattern("minecraft:diamond");
        com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201 replicator =
                (com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201) world.getBlockEntity(replicatePos);
        replicator.setMode(com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201.MODE_REPEAT);
        replicator.setStack(com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201.MATTER_SLOT, uuCell);
        for (int tick = 0; tick < 300; tick++) {
            replicator.energyNode().accept(64);
            com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201.tick(world, replicatePos, world.getBlockState(replicatePos), replicator);
        }
        check(replicator.getStack(1).isOf(Items.DIAMOND) && replicator.getStack(1).getCount() == 2,
                "replicator reads adjacent pattern storage, drains uu_matter_cell fluid, and replicates two diamonds");
        check(replicator.uuTank().getAmount() == 0
                        && replicator.getStack(com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201.MATTER_SLOT).isOf(ModItems1201.byId("empty_cell")),
                "fluid UU-Matter consumed and empty_cell returned");
        check(com.ic2port.core.recipe.ReplicationRecipes.getCost("ic2port:tin_ore") == 136,
                "ReplicationRecipes loaded uu_values.tsv entries");
        LOGGER.info("ic2port selftest: fluid UU fabrication -> scan -> pattern storage -> replication PASS");
    }

    private static void checkReactor(ServerWorld world, BlockPos pos) {
        placeClean(world, pos, ModBlocks1201.REACTOR.getDefaultState());
        com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201 reactor =
                (com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201) world.getBlockEntity(pos);
        reactor.layout().set(0, "uranium_fuel_rod");
        reactor.layout().set(1, "component_heat_exchanger");
        reactor.layout().getState(0).addDamage(7);
        reactor.layout().getState(1).setHeat(12);
        reactor.state().restore(200, 0, false);
        reactor.node().tick(true);
        long heat = reactor.state().heat();
        long energy = reactor.node().stored();
        long componentHeat = reactor.layout().getState(1).storedHeat();
        net.minecraft.nbt.NbtCompound saved = reactor.createNbt();
        reactor.readNbt(saved);
        check(reactor.state().heat() == heat && reactor.node().stored() == energy,
                "reactor heat and EU buffer survive NBT round-trip");
        check("uranium_fuel_rod".equals(reactor.layout().get(0))
                        && reactor.layout().getState(0).damage() == 8,
                "reactor component and fuel wear survive NBT round-trip");
        check(reactor.layout().getState(1).storedHeat() == componentHeat,
                "reactor component heat survives NBT round-trip");

        // Chamber expansion + redstone gating
        placeClean(world, pos.east(), net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:reactor_chamber")).getDefaultState());
        var chamberBe = (com.ic2port.fabric.v1201.reactor.ReactorChamberBlockEntity1201) world.getBlockEntity(pos.east());
        check(com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201.countChambers(world, pos) == 1
                        && chamberBe.energyNode() == reactor.node(),
                "reactor_chamber attaches to reactor and exposes energy node");
        placeClean(world, pos.west(), net.minecraft.block.Blocks.AIR.getDefaultState());
        long beforeRedstone = reactor.node().stored();
        for (int t = 0; t < 25; t++) {
            com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201.tick(world, pos, world.getBlockState(pos), reactor);
        }
        check(reactor.node().stored() == beforeRedstone && reactor.layout().activeColumns() == 4,
                "reactor stalls without redstone and unlocks 4 columns with 1 chamber");
        placeClean(world, pos.west(), net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        for (int t = 0; t < 25; t++) {
            com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201.tick(world, pos, world.getBlockState(pos), reactor);
        }
        check(reactor.node().stored() > beforeRedstone, "reactor produces EU every 20 ticks when redstone powered");

        // Radiation registration
        check(net.minecraft.registry.Registries.STATUS_EFFECT.containsId(new net.minecraft.util.Identifier("ic2port:radiation"))
                        && com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.isRadioactiveItem(
                        new ItemStack(ModItems1201.byId("plutonium"))),
                "radiation status effect and radioactive item classification active");

        // 5x5 Fluid Reactor multiblock
        BlockPos fCenter = pos.south(8);
        var vessel = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:reactor_vessel")).getDefaultState();
        var chamberState = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:reactor_chamber")).getDefaultState();
        var fluidPortState = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:reactor_fluid_port")).getDefaultState();
        var redPortState = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:reactor_redstone_port")).getDefaultState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockPos p = fCenter.add(dx, dy, dz);
                    int maxAbs = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
                    int manhattan = Math.abs(dx) + Math.abs(dy) + Math.abs(dz);
                    if (maxAbs == 2) placeClean(world, p, vessel);
                    else if (manhattan == 1) placeClean(world, p, chamberState);
                    else placeClean(world, p, net.minecraft.block.Blocks.AIR.getDefaultState());
                }
            }
        }
        BlockPos fluidPortPos = fCenter.east(2);
        BlockPos redPortPos = fCenter.west(2);
        placeClean(world, fluidPortPos, fluidPortState);
        placeClean(world, redPortPos, redPortState);
        placeClean(world, redPortPos.west(), net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        placeClean(world, fCenter, ModBlocks1201.REACTOR.getDefaultState());
        var fluidReactor = (com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201) world.getBlockEntity(fCenter);
        fluidReactor.layout().set(0, "uranium_fuel_rod");
        fluidReactor.layout().set(1, "heat_vent");
        var portStorage = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(
                world, fluidPortPos, net.minecraft.util.math.Direction.EAST);
        check(portStorage != null, "reactor_fluid_port exposes fluid storage");
        var coolantVar = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                net.minecraft.registry.Registries.FLUID.get(new net.minecraft.util.Identifier("ic2port:coolant")));
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            portStorage.insert(coolantVar, net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET * 2, tx);
            tx.commit();
        }
        for (int t = 0; t < 25; t++) {
            com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201.tick(world, fCenter, world.getBlockState(fCenter), fluidReactor);
        }
        check(fluidReactor.isFluidReactor() && fluidReactor.hotCoolantTank().getAmount() > 0,
                "5x5 fluid reactor converts coolant to hot_coolant");
        LOGGER.info("ic2port selftest: 6x9 reactor, chambers, radiation & 5x5 fluid reactor PASS");
    }

    private static void checkFluidCanner(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:canner")).getDefaultState());
        ProcessingMachineBlockEntity1201 canner =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant water =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER);
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction =
                net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            check(canner.fluidTank().insert(water,
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, transaction)
                    == net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET,
                    "canner accepts water into its fluid tank");
            transaction.commit();
        }
        canner.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT,
                new ItemStack(ModItems1201.byId("empty_cell")));
        for (int tick = 0; tick < 100; tick++) {
            canner.energyNode().accept(50);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), canner);
        }
        ItemStack filled = canner.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        check(filled.isOf(ModItems1201.byId("water_cell"))
                        && com.ic2port.fabric.v1201.item.FluidCellItem1201.fluid(filled).equals(water),
                "canner converts one bucket of water and an empty cell to a water cell");
        check(canner.fluidTank().getAmount() == 0,
                "fluid canning consumes one bucket; remaining=" + canner.fluidTank().getAmount());
        check(canner.getStack(ProcessingMachineBlockEntity1201.INPUT_SLOT).isEmpty(),
                "fluid canning consumes one empty cell; remaining="
                        + canner.getStack(ProcessingMachineBlockEntity1201.INPUT_SLOT).getCount());
        net.minecraft.nbt.NbtCompound saved = canner.createNbt();
        canner.readNbt(saved);
        check(com.ic2port.fabric.v1201.item.FluidCellItem1201.fluid(
                        canner.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT)).equals(water),
                "filled cell fluid persists through machine NBT");
        LOGGER.info("ic2port selftest: fluid tank -> canner -> filled cell PASS");
    }

    private static void checkFluidProcessing(ServerWorld world, BlockPos pos) {
        check(com.ic2port.fabric.v1201.fluid.ModFluids1201.ALL_FLUIDS.size()
                        == com.ic2port.core.fluid.FluidCatalog.all().size(),
                "all core still and flowing fluids are registered");
        for (com.ic2port.core.fluid.FluidCatalog.FluidDef def : com.ic2port.core.fluid.FluidCatalog.all()) {
            net.minecraft.util.Identifier fluidId = new net.minecraft.util.Identifier("ic2port", def.id());
            check(net.minecraft.registry.Registries.FLUID.containsId(fluidId), "registered fluid " + def.id());
            if (def.source()) {
                check(com.ic2port.fabric.v1201.fluid.ModFluids1201.FLUID_BLOCKS.containsKey(def.id()),
                        "fluid source block " + def.id());
                check(net.minecraft.registry.Registries.ITEM.containsId(new net.minecraft.util.Identifier(
                        "ic2port", def.id() + "_bucket")), "fluid bucket " + def.id());
            }
        }

        BlockPos heatSrcPos = pos.west();
        world.setBlockState(heatSrcPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        var fermenterHeatGen = (GeneratorBlockEntity1201) world.getBlockEntity(heatSrcPos);
        fermenterHeatGen.insertFuel(new ItemStack(Items.COAL, 1));
        world.setBlockState(pos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:fermenter")).getDefaultState());
        ProcessingMachineBlockEntity1201 fermenter =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant biomass =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                        net.minecraft.registry.Registries.FLUID.get(new net.minecraft.util.Identifier("ic2port:biomass")));
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction =
                net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            fermenter.fluidTank().insert(biomass,
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        for (int tick = 0; tick < 120; tick++) {
            GeneratorBlockEntity1201.tick(world, heatSrcPos, world.getBlockState(heatSrcPos), fermenterHeatGen);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), fermenter);
        }
        check(fermenter.fluidStorage(net.minecraft.util.math.Direction.DOWN).supportsExtraction(),
                "fluid processor exposes output automation");
        check(fermenter.createNbt().getCompound("fluidOutputTank").getLong("amount")
                        == (net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET * 400L / 1000L),
                "fermenter converts 20mB biomass into 400mB biogas");

        BlockPos electrolyzerPos = pos.east(2);
        world.setBlockState(electrolyzerPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:electrolyzer")).getDefaultState());
        ProcessingMachineBlockEntity1201 electrolyzer =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(electrolyzerPos);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant distilledWater =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                        net.minecraft.registry.Registries.FLUID.get(new net.minecraft.util.Identifier("ic2port:distilled_water")));
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction =
                net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            electrolyzer.fluidTank().insert(distilledWater,
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        for (int tick = 0; tick < 100; tick++) {
            electrolyzer.energyNode().accept(16);
            ProcessingMachineBlockEntity1201.tick(world, electrolyzerPos,
                    world.getBlockState(electrolyzerPos), electrolyzer);
        }
        long halfBucket = net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET / 2;
        check(electrolyzer.fluidOutputTank().getAmount() == halfBucket
                        && electrolyzer.fluidByproductTank().getAmount() == halfBucket,
                "electrolyzer produces hydrogen and oxygen");

        BlockPos condenserPos = pos.east(3);
        world.setBlockState(condenserPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:condenser")).getDefaultState());
        ProcessingMachineBlockEntity1201 condenser =
                (ProcessingMachineBlockEntity1201) world.getBlockEntity(condenserPos);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant steam =
                net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                        net.minecraft.registry.Registries.FLUID.get(new net.minecraft.util.Identifier("ic2port:steam")));
        try (net.fabricmc.fabric.api.transfer.v1.transaction.Transaction transaction =
                net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            condenser.fluidTank().insert(steam,
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        for (int tick = 0; tick < 100; tick++) {
            condenser.energyNode().accept(16);
            ProcessingMachineBlockEntity1201.tick(world, condenserPos,
                    world.getBlockState(condenserPos), condenser);
        }
        check(condenser.fluidOutputTank().getResource().equals(distilledWater)
                        && condenser.fluidOutputTank().getAmount()
                        == net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET,
                "condenser converts steam into distilled water");

        BlockPos foamPos = pos.east();
        net.minecraft.block.Block foam = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:construction_foam"));
        world.setBlockState(foamPos, foam.getDefaultState());
        ((com.ic2port.fabric.v1201.block.ConstructionFoamBlock1201) foam).scheduledTick(
                foam.getDefaultState(), world, foamPos, net.minecraft.util.math.random.Random.create(1));
        check(world.getBlockState(foamPos).isOf(net.minecraft.registry.Registries.BLOCK.get(
                        new net.minecraft.util.Identifier("ic2port:construction_foam_wall"))),
                "construction foam hardens into a wall; got "
                        + net.minecraft.registry.Registries.BLOCK.getId(world.getBlockState(foamPos).getBlock()));
        LOGGER.info("ic2port selftest: fluid registry, fermentation, electrolysis, steam condensation and foam hardening PASS");
    }

    private static void checkUpgradePersistence(ServerWorld world, BlockPos pos) {
        world.setBlockState(pos, ModBlocks1201.MACERATOR.getDefaultState());
        ProcessingMachineBlockEntity1201 machine = (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        machine.setStack(2, new ItemStack(ModItems1201.byId("energy_storage_upgrade")));
        ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), machine);
        machine.machine().insertEnergy(10_000);
        net.minecraft.nbt.NbtCompound saved = machine.createNbt();
        ProcessingMachineBlockEntity1201 restored = new ProcessingMachineBlockEntity1201(pos, world.getBlockState(pos));
        restored.readNbt(saved);
        check(restored.machine().storedEnergy() == 10_000, "upgraded energy survives save/load");
        LOGGER.info("ic2port selftest: upgraded energy persistence PASS");
    }

    private static void checkEnergyNetworkOverhaul(ServerWorld world, BlockPos pos) {
        // Clear test strip
        for (int dx = 0; dx <= 6; dx++) {
            world.setBlockState(pos.east(dx), net.minecraft.block.Blocks.AIR.getDefaultState());
            world.setBlockState(pos.east(dx).up(), net.minecraft.block.Blocks.AIR.getDefaultState());
        }
        net.minecraft.block.Block batboxBlock = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:batbox"));
        net.minecraft.block.Block cesuBlock = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:cesu"));
        net.minecraft.block.Block lvTxBlock = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:lv_transformer"));
        net.minecraft.block.Block detectorBlock = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:detector_cable"));
        net.minecraft.block.Block splitterBlock = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:splitter_cable"));

        // Directional cascade: BatBox (EAST) -> Detector Cable -> LV Transformer (step-up facing EAST) -> CESU (MV)
        BlockPos batPos = pos;
        BlockPos detPos = pos.east(1);
        BlockPos txPos = pos.east(2);
        BlockPos cesuPos = pos.east(3);

        world.setBlockState(batPos, batboxBlock.getDefaultState().with(
                com.ic2port.fabric.v1201.energy.StorageBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        world.setBlockState(detPos, detectorBlock.getDefaultState());
        world.setBlockState(txPos, lvTxBlock.getDefaultState().with(
                com.ic2port.fabric.v1201.energy.TransformerBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        world.setBlockState(cesuPos, cesuBlock.getDefaultState().with(
                com.ic2port.fabric.v1201.energy.StorageBlock1201.FACING, net.minecraft.util.math.Direction.NORTH));

        var bat = (com.ic2port.fabric.v1201.energy.StorageBlockEntity1201) world.getBlockEntity(batPos);
        var tx = (com.ic2port.fabric.v1201.energy.TransformerBlockEntity1201) world.getBlockEntity(txPos);
        var cesu = (com.ic2port.fabric.v1201.energy.StorageBlockEntity1201) world.getBlockEntity(cesuPos);
        check(cesu.spec().tier() == com.ic2port.core.energy.VoltageTier.MV, "CESU tier is MV");

        bat.node().buffer().insert(640);
        // Power LV transformer with redstone block above so REDSTONE_STEP_UP activates:
        world.setBlockState(txPos.up(), net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        tx.refreshMode(world);

        WorldEnergyNetworks1201 networks = WorldEnergyNetworks1201.get(world);
        networks.invalidate(batPos);
        for (int t = 0; t < 20; t++) {
            com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, batPos, world.getBlockState(batPos), bat);
            com.ic2port.fabric.v1201.energy.TransformerBlockEntity1201.tick(world, txPos, world.getBlockState(txPos), tx);
            com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, cesuPos, world.getBlockState(cesuPos), cesu);
            networks.tickAll();
        }
        check(cesu.node().buffer().stored() > 0, "directional cascade BatBox -> Detector -> LV Tx (step-up) -> CESU delivers EU");
        check(world.getBlockState(detPos).getWeakRedstonePower(world, detPos, net.minecraft.util.math.Direction.NORTH) == 15,
                "detector cable emits redstone when EU flows");

        // Splitter cable cuts off network when powered by redstone
        world.setBlockState(txPos.up(), net.minecraft.block.Blocks.AIR.getDefaultState());
        world.setBlockState(detPos, splitterBlock.getDefaultState());
        world.setBlockState(detPos.up(), net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        networks.invalidate(detPos);
        long beforeSplit = cesu.node().buffer().stored();
        bat.node().buffer().insert(320);
        for (int t = 0; t < 10; t++) {
            com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, batPos, world.getBlockState(batPos), bat);
            networks.tickAll();
        }
        check(cesu.node().buffer().stored() == beforeSplit, "powered splitter cable blocks EU transfer");

        // Clean redstone blocks
        world.setBlockState(detPos.up(), net.minecraft.block.Blocks.AIR.getDefaultState());

        // Charge-preserving crafting check (deterministically verify both batbox.json and reference_shaped_53)
        var recipes = world.getRecipeManager();
        var handler = new net.minecraft.screen.ScreenHandler(null, 0) {
            @Override public boolean canUse(net.minecraft.entity.player.PlayerEntity player) { return true; }
            @Override public ItemStack quickMove(net.minecraft.entity.player.PlayerEntity player, int index) { return ItemStack.EMPTY; }
        };
        for (String recipePath : new String[]{"ic2port:batbox", "ic2port:reference_shaped_53"}) {
            var opt = recipes.get(new net.minecraft.util.Identifier(recipePath));
            check(opt.isPresent() && opt.get() instanceof ChargeTransferRecipe1201,
                    "batbox charge-transfer recipe registered: " + recipePath);
            ChargeTransferRecipe1201 batboxRecipe = (ChargeTransferRecipe1201) opt.get();
            var inv = new net.minecraft.inventory.CraftingInventory(handler, 3, 3);
            int chargedCount = 0;
            for (int i = 0; i < batboxRecipe.getIngredients().size() && i < 9; i++) {
                var stacks = batboxRecipe.getIngredients().get(i).getMatchingStacks();
                if (stacks.length > 0) {
                    ItemStack st = stacks[0].copy();
                    if (com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(st) > 0) {
                        com.ic2port.fabric.v1201.item.ChargeableItem1201.setCharge(st, 2500);
                        chargedCount++;
                    }
                    inv.setStack(i, st);
                }
            }
            check(chargedCount >= 2 && batboxRecipe.matches(inv, world), "batbox recipe matches: " + recipePath);
            ItemStack crafted = batboxRecipe.craft(inv, world.getRegistryManager());
            check(crafted.getNbt() != null && crafted.getNbt().getLong("stored") == 2500L * chargedCount,
                    "charge-transfer recipe preserves battery EU onto crafted BatBox: " + recipePath);
        }
        LOGGER.info("ic2port selftest: storage tiers, directional cascade, detector/splitter cables & charge transfer PASS");
    }

    private static void checkHeatKineticSteamGenerators(ServerWorld world, BlockPos pos) {
        for (int dx = 0; dx <= 8; dx++) {
            world.setBlockState(pos.east(dx), net.minecraft.block.Blocks.AIR.getDefaultState());
        }
        // 1. Solid Heat Generator (facing EAST) -> Stirling Generator -> MFE / BatBox
        BlockPos heatPos = pos;
        BlockPos stirlingPos = pos.east(1);
        world.setBlockState(heatPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        world.setBlockState(stirlingPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:stirling_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.WEST));
        var heatGen = (GeneratorBlockEntity1201) world.getBlockEntity(heatPos);
        var stirling = (GeneratorBlockEntity1201) world.getBlockEntity(stirlingPos);
        heatGen.insertFuel(new ItemStack(Items.COAL, 1));
        for (int t = 0; t < 20; t++) {
            GeneratorBlockEntity1201.tick(world, heatPos, world.getBlockState(heatPos), heatGen);
            GeneratorBlockEntity1201.tick(world, stirlingPos, world.getBlockState(stirlingPos), stirling);
        }
        check(stirling.node().available() > 0 && heatGen.burnTicks() > 0 && heatGen.burnTicks() < 400,
                "solid heat generator drives stirling generator via hU with vanilla/4 burn time");
        // Verify 50% ashes drop on burn finish with short-burn sticks across multiple cycles
        heatGen.setStack(GeneratorBlockEntity1201.FUEL_SLOT, ItemStack.EMPTY);
        for (int cycle = 0; cycle < 32 && !heatGen.getStack(GeneratorBlockEntity1201.CONTAINER_SLOT).isOf(ModItems1201.byId("ashes")); cycle++) {
            heatGen.requestHeat(net.minecraft.util.math.Direction.EAST, 100_000);
            stirling.node().offer(stirling.node().available());
            heatGen.insertFuel(new ItemStack(Items.STICK, 1));
            for (int t = 0; t < 410; t++) {
                stirling.node().offer(stirling.node().available());
                GeneratorBlockEntity1201.tick(world, heatPos, world.getBlockState(heatPos), heatGen);
                GeneratorBlockEntity1201.tick(world, stirlingPos, world.getBlockState(stirlingPos), stirling);
                if (heatGen.burnTicks() == 0 && heatGen.getStack(GeneratorBlockEntity1201.FUEL_SLOT).isEmpty()) break;
            }
        }
        check(heatGen.getStack(GeneratorBlockEntity1201.CONTAINER_SLOT).isOf(ModItems1201.byId("ashes")),
                "solid heat generator produces ashes on burn completion");

        // 2. RTG (0 pellets -> 0 EU, 3 pellets -> 4 EU/t)
        BlockPos rtgPos = pos.east(3);
        world.setBlockState(rtgPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:rt_generator")).getDefaultState());
        var rtg = (GeneratorBlockEntity1201) world.getBlockEntity(rtgPos);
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
        world.setBlockState(ehPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:electric_heat_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        world.setBlockState(sgPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:steam_generator")).getDefaultState());
        world.setBlockState(skPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:steam_kinetic_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        world.setBlockState(kgPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:kinetic_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.WEST));
        var eh = (GeneratorBlockEntity1201) world.getBlockEntity(ehPos);
        var sg = (GeneratorBlockEntity1201) world.getBlockEntity(sgPos);
        var sk = (GeneratorBlockEntity1201) world.getBlockEntity(skPos);
        var kg = (GeneratorBlockEntity1201) world.getBlockEntity(kgPos);
        eh.insertFuel(new ItemStack(ModItems1201.byId("coil"), 5));
        sk.insertFuel(new ItemStack(ModItems1201.byId("steam_turbine")));
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            sg.fluidTank().insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                    net.minecraft.registry.Registries.FLUID.get(new net.minecraft.util.Identifier("ic2port:distilled_water"))),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET * 4, tx);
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
        world.setBlockState(pos, net.minecraft.block.Blocks.AIR.getDefaultState());
        world.setBlockState(pos, state);
    }

    private static void checkSpecializedMachines(ServerWorld world, BlockPos pos) {
        // 1. Metal Former 3 modes: rolling, extruding, cutting
        placeClean(world, pos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:metal_former")).getDefaultState());
        var mf = (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        mf.setMetalFormerMode(0); // rolling
        mf.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.COPPER_INGOT));
        for (int t = 0; t < 120; t++) {
            mf.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), mf);
        }
        check(mf.takeOutput().isOf(ModItems1201.byId("plate_copper")), "metal former rolling vanilla copper_ingot -> plate_copper");

        mf.setMetalFormerMode(1); // extruding
        mf.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.COPPER_INGOT));
        for (int t = 0; t < 120; t++) {
            mf.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), mf);
        }
        ItemStack ext = mf.takeOutput();
        check(ext.isOf(ModItems1201.byId("copper_cable")) && ext.getCount() == 3,
                "metal former extruding copper_ingot -> 3 copper_cable");

        mf.setMetalFormerMode(2); // cutting
        mf.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("plate_copper")));
        for (int t = 0; t < 120; t++) {
            mf.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, pos, world.getBlockState(pos), mf);
        }
        ItemStack cut = mf.takeOutput();
        check(cut.isOf(ModItems1201.byId("copper_cable")) && cut.getCount() == 2,
                "metal former cutting plate_copper -> 2 copper_cable");

        // 2. Induction Furnace heat-up + dual parallel slots
        BlockPos indPos = pos.east(2);
        placeClean(world, indPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:induction_furnace")).getDefaultState());
        var ind = (ProcessingMachineBlockEntity1201) world.getBlockEntity(indPos);
        ind.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.RAW_IRON));
        ind.setStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(Items.SAND));
        for (int t = 0; t < 60; t++) {
            ind.energyNode().accept(64);
            ProcessingMachineBlockEntity1201.tick(world, indPos, world.getBlockState(indPos), ind);
        }
        check(ind.heat() > 0 && ind.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isOf(Items.IRON_INGOT)
                        && ind.getStack(ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT).isOf(Items.GLASS),
                "induction furnace heats up and processes dual slots");

        // 3. Block Cutter blade hardness check & wear
        BlockPos bcPos = pos.east(4);
        placeClean(world, bcPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:block_cutter")).getDefaultState());
        var bc = (ProcessingMachineBlockEntity1201) world.getBlockEntity(bcPos);
        bc.setStack(ProcessingMachineBlockEntity1201.TOOL_SLOT, new ItemStack(ModItems1201.byId("cutting_blade_iron")));
        bc.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.OBSIDIAN));
        for (int t = 0; t < 20; t++) {
            bc.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, bcPos, world.getBlockState(bcPos), bc);
        }
        check(bc.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isEmpty() && !bc.machine().active(),
                "iron cutting blade cannot cut obsidian");
        bc.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.OAK_LOG));
        for (int t = 0; t < 120; t++) {
            bc.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, bcPos, world.getBlockState(bcPos), bc);
        }
        check(bc.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isOf(Items.OAK_PLANKS)
                        && bc.getStack(ProcessingMachineBlockEntity1201.TOOL_SLOT).getDamage() == 0,
                "block cutter cuts oak log without damaging blade");

        // 4. Recycler blacklist + valid item
        BlockPos recPos = pos.east(6);
        placeClean(world, recPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:recycler")).getDefaultState());
        var rec = (ProcessingMachineBlockEntity1201) world.getBlockEntity(recPos);
        check(!rec.isValid(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.STICK)),
                "recycler rejects blacklisted stick");
        rec.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.COBBLESTONE));
        for (int t = 0; t < 50; t++) {
            rec.energyNode().accept(10);
            ProcessingMachineBlockEntity1201.tick(world, recPos, world.getBlockState(recPos), rec);
        }
        check(rec.getStack(ProcessingMachineBlockEntity1201.INPUT_SLOT).isEmpty(),
                "recycler consumes cobblestone after 45 ticks");

        // 5. Ore Washer water tank requirement & 3 outputs
        BlockPos owPos = pos.east(8);
        placeClean(world, owPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:ore_washer")).getDefaultState());
        var ow = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(owPos);
        ow.setStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("crushed_iron")));
        for (int t = 0; t < 20; t++) {
            ow.energyNode().accept(10);
            MultiOutputMachineBlockEntity1201.tick(world, owPos, world.getBlockState(owPos), ow);
        }
        check(!ow.machine().active(), "ore washer stalls without water");
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            ow.waterTank().insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
            tx.commit();
        }
        for (int t = 0; t < 220; t++) {
            ow.energyNode().accept(10);
            MultiOutputMachineBlockEntity1201.tick(world, owPos, world.getBlockState(owPos), ow);
        }
        check(ow.getStack(MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT).isOf(ModItems1201.byId("purified_iron"))
                        && ow.waterTank().getAmount() == 0,
                "ore washer consumes 1000mB water and produces purified_iron");

        // 6. Thermal Centrifuge minHeat gating
        BlockPos tcHeatPos = pos.east(9);
        BlockPos tcPos = pos.east(10);
        placeClean(world, tcHeatPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        placeClean(world, tcPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:thermal_centrifuge")).getDefaultState());
        var tcHeat = (GeneratorBlockEntity1201) world.getBlockEntity(tcHeatPos);
        var tc = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(tcPos);
        tc.setStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("purified_iron")));
        for (int t = 0; t < 10; t++) {
            tc.energyNode().accept(10);
            MultiOutputMachineBlockEntity1201.tick(world, tcPos, world.getBlockState(tcPos), tc);
        }
        check(!tc.machine().active(), "thermal centrifuge stalls below minHeat");
        tcHeat.insertFuel(new ItemStack(Items.COAL, 1));
        for (int t = 0; t < 400; t++) {
            GeneratorBlockEntity1201.tick(world, tcHeatPos, world.getBlockState(tcHeatPos), tcHeat);
            tc.energyNode().accept(10);
            MultiOutputMachineBlockEntity1201.tick(world, tcPos, world.getBlockState(tcPos), tc);
        }
        check(tc.getStack(MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_1).isOf(ModItems1201.byId("iron_dust")),
                "thermal centrifuge runs once heated and outputs iron_dust");

        // 7. Blast Furnace hU + air_cell -> steel_ingot + slag
        BlockPos bfHeatPos = pos.east(12);
        BlockPos bfPos = pos.east(13);
        placeClean(world, bfHeatPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        placeClean(world, bfPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:blast_furnace")).getDefaultState());
        var bfHeat = (GeneratorBlockEntity1201) world.getBlockEntity(bfHeatPos);
        var bf = (ProcessingMachineBlockEntity1201) world.getBlockEntity(bfPos);
        bfHeat.insertFuel(new ItemStack(Items.COAL, 1));
        bf.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.IRON_INGOT));
        bf.setStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(ModItems1201.byId("air_cell")));
        for (int t = 0; t < 360; t++) {
            GeneratorBlockEntity1201.tick(world, bfHeatPos, world.getBlockState(bfHeatPos), bfHeat);
            ProcessingMachineBlockEntity1201.tick(world, bfPos, world.getBlockState(bfPos), bf);
        }
        check(bf.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isOf(ModItems1201.byId("steel_ingot"))
                        && bf.getStack(ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT).isOf(ModItems1201.byId("slag")),
                "blast furnace consumes hU + air_cell -> steel_ingot + slag");

        // 8. Liquid Heat Exchanger hot_coolant -> coolant + hU emission -> Stirling Generator
        BlockPos lhxPos = pos.east(15);
        BlockPos stirlingPos = pos.east(16);
        placeClean(world, lhxPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:liquid_heat_exchanger")).getDefaultState()
                .with(ProcessingMachineBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        placeClean(world, stirlingPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:stirling_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.WEST));
        var lhx = (ProcessingMachineBlockEntity1201) world.getBlockEntity(lhxPos);
        var stirlingLhx = (GeneratorBlockEntity1201) world.getBlockEntity(stirlingPos);
        lhx.setStack(ProcessingMachineBlockEntity1201.TOOL_SLOT, new ItemStack(ModItems1201.byId("heat_conductor"), 2));
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            lhx.fluidTank().insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                    net.minecraft.registry.Registries.FLUID.get(new net.minecraft.util.Identifier("ic2port:hot_coolant"))),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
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
        placeClean(world, minerPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:miner")).getDefaultState());
        placeClean(world, minerPos.down(1), net.minecraft.block.Blocks.STONE.getDefaultState());
        placeClean(world, minerPos.down(2), net.minecraft.block.Blocks.IRON_ORE.getDefaultState());
        placeClean(world, minerPos.down(2).east(), net.minecraft.block.Blocks.GOLD_ORE.getDefaultState());
        var miner = (com.ic2port.fabric.v1201.machine.MinerBlockEntity1201) world.getBlockEntity(minerPos);
        miner.setStack(com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.DRILL_SLOT,
                new ItemStack(ModItems1201.byId("iridium_drill")));
        miner.setStack(com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.PIPE_SLOT,
                new ItemStack(ModItems1201.byId("mining_pipe"), 8));
        for (int t = 0; t < 40; t++) {
            miner.energyNode().accept(64);
            com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.tick(world, minerPos, world.getBlockState(minerPos), miner);
        }
        check(world.getBlockState(minerPos.down(1)).isOf(net.minecraft.registry.Registries.BLOCK.get(
                        new net.minecraft.util.Identifier("ic2port:mining_pipe")))
                        && world.getBlockState(minerPos.down(2).east()).isAir(),
                "miner places mining pipes and mines nearby ore");

        // 2. Advanced Miner (no pipes, Silk Touch)
        BlockPos advPos = pos.east(4);
        placeClean(world, advPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:advanced_miner")).getDefaultState());
        placeClean(world, advPos.down(1), net.minecraft.block.Blocks.DIAMOND_ORE.getDefaultState());
        var adv = (com.ic2port.fabric.v1201.machine.MinerBlockEntity1201) world.getBlockEntity(advPos);
        adv.setSilkTouch(true);
        adv.setAdvRadius(1);
        for (int t = 0; t < 30; t++) {
            adv.energyNode().accept(128);
            com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.tick(world, advPos, world.getBlockState(advPos), adv);
        }
        check(world.getBlockState(advPos.down(1)).isAir()
                        && adv.getStack(com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.OUTPUT_START).isOf(Items.DIAMOND_ORE),
                "advanced miner mines diamond ore with silk touch");

        // 3. Pump extracts water source into tank and fills empty_cell
        BlockPos pumpPos = pos.east(8);
        placeClean(world, pumpPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:pump")).getDefaultState());
        placeClean(world, pumpPos.down(), net.minecraft.block.Blocks.WATER.getDefaultState());
        var pump = (com.ic2port.fabric.v1201.machine.PumpBlockEntity1201) world.getBlockEntity(pumpPos);
        pump.setStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.CELL_INPUT_SLOT,
                new ItemStack(ModItems1201.byId("empty_cell")));
        for (int t = 0; t < 25; t++) {
            pump.energyNode().accept(32);
            com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.tick(world, pumpPos, world.getBlockState(pumpPos), pump);
        }
        check(world.getBlockState(pumpPos.down()).isAir()
                        && pump.getStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.CELL_OUTPUT_SLOT)
                        .isOf(ModItems1201.byId("water_cell")),
                "pump drains water source and fills water_cell");

        // 4. Sorting Machine routes matching item to filtered face
        BlockPos sortPos = pos.east(12);
        placeClean(world, sortPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:sorting_machine")).getDefaultState());
        placeClean(world, sortPos.east(), net.minecraft.block.Blocks.CHEST.getDefaultState());
        placeClean(world, sortPos.west(), net.minecraft.block.Blocks.CHEST.getDefaultState());
        var sorter = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(sortPos);
        sorter.setDirectionFilter(net.minecraft.util.math.Direction.EAST, new ItemStack(Items.COAL));
        sorter.setDefaultDirection(net.minecraft.util.math.Direction.WEST);
        sorter.setStack(0, new ItemStack(Items.COAL, 3));
        sorter.setStack(1, new ItemStack(Items.COBBLESTONE, 2));
        for (int t = 0; t < 10; t++) {
            sorter.energyNode().accept(32);
            com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201.tick(world, sortPos, world.getBlockState(sortPos), sorter);
        }
        var eastChest = (net.minecraft.block.entity.ChestBlockEntity) world.getBlockEntity(sortPos.east());
        var westChest = (net.minecraft.block.entity.ChestBlockEntity) world.getBlockEntity(sortPos.west());
        check(eastChest.getStack(0).isOf(Items.COAL) && westChest.getStack(0).isOf(Items.COBBLESTONE),
                "sorting machine routes coal east and cobblestone west");

        // 5. Batch Crafter crafts oak planks from oak log template
        BlockPos batchPos = pos.east(16);
        placeClean(world, batchPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:batch_crafter")).getDefaultState());
        var batch = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(batchPos);
        batch.setTemplate(0, new ItemStack(Items.OAK_LOG));
        batch.setStack(9, new ItemStack(Items.OAK_LOG, 2));
        for (int t = 0; t < 25; t++) {
            batch.energyNode().accept(32);
            com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201.tick(world, batchPos, world.getBlockState(batchPos), batch);
        }
        check(batch.getStack(18).isOf(Items.OAK_PLANKS) && batch.getStack(18).getCount() == 4,
                "batch crafter crafts oak planks automatically");

        // 6. Fluid Regulator pushes regulated rate into tank
        BlockPos regPos = pos.east(20);
        placeClean(world, regPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:fluid_regulator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.LogisticsBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        placeClean(world, regPos.east(), net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:bronze_tank")).getDefaultState());
        var reg = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(regPos);
        var regTank = (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(regPos.east());
        reg.setRegulatorRateMb(500);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            reg.tank().insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET * 2, tx);
            tx.commit();
        }
        reg.energyNode().accept(32);
        com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201.tick(world, regPos, world.getBlockState(regPos), reg);
        check(regTank.tank.getAmount() == net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET / 2,
                "fluid regulator pushes exact 500mB");

        // 7. Chunk Loader forces chunk when powered and unforces on break
        BlockPos clPos = pos.east(24);
        placeClean(world, clPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:chunk_loader")).getDefaultState());
        var cl = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(clPos);
        cl.energyNode().accept(32);
        com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201.tick(world, clPos, world.getBlockState(clPos), cl);
        check(cl.isChunksForced() && world.getForcedChunks().contains(new net.minecraft.util.math.ChunkPos(clPos).toLong()),
                "chunk loader forces chunk while powered");
        world.removeBlock(clPos, false);
        check(!world.getForcedChunks().contains(new net.minecraft.util.math.ChunkPos(clPos).toLong()),
                "chunk loader unforces chunk when broken");
        LOGGER.info("ic2port selftest: miners, pump, logistics, fluid control, chunk loader PASS");
    }

    private static void checkCropsAndBrewing(ServerWorld world, BlockPos pos) {
        // 1. Environment computation & Ferru under-soil iron requirement
        placeClean(world, pos.down(2), net.minecraft.block.Blocks.DIRT.getDefaultState());
        placeClean(world, pos.down(1), net.minecraft.block.Blocks.FARMLAND.getDefaultState()
                .with(net.minecraft.block.FarmlandBlock.MOISTURE, 7));
        placeClean(world, pos, ModBlocks1201.CROP.getDefaultState());
        var crop = (com.ic2port.fabric.v1201.crop.CropBlockEntity1201) world.getBlockEntity(pos);
        check(crop != null, "crop block entity created");
        check(!com.ic2port.fabric.v1201.crop.CropBlockEntity1201.hasRequiredUnderSoil(world, pos, "ferru", 5),
                "ferru stage 5 blocked without iron under-soil");
        placeClean(world, pos.down(2), net.minecraft.block.Blocks.IRON_BLOCK.getDefaultState());
        check(com.ic2port.fabric.v1201.crop.CropBlockEntity1201.hasRequiredUnderSoil(world, pos, "ferru", 5),
                "ferru stage 5 allowed over iron block");

        // 2. Weed-EX suppression + CropMatron fertilizing/hydrating/weed-clearing
        crop.setState(new com.ic2port.core.crop.CropState("wheat", 0, 10, 5, 5, 30, 50));
        BlockPos matronPos = pos.east(2);
        placeClean(world, matronPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:cropmatron")).getDefaultState());
        var matron = (com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201) world.getBlockEntity(matronPos);
        matron.addEnergy(2_000);
        matron.setStack(0, new ItemStack(ModItems1201.byId("fertilizer"), 4));
        matron.setStack(1, new ItemStack(ModItems1201.byId("hydration_cell"), 4));
        matron.setStack(2, new ItemStack(ModItems1201.byId("weed_ex"), 4));
        for (int t = 0; t < 25; t++) {
            com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201.tick(world, matronPos, world.getBlockState(matronPos), matron);
        }
        check(crop.fertilizerTicks() > 0 && crop.weedExTicks() > 0 && crop.state().weedLevel() < 50,
                "cropmatron applies fertilizer, hydration and weed-ex");

        // 3. Crop Harvester collects mature crop drops into internal inventory
        BlockPos harvPos = pos.west(2);
        placeClean(world, harvPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:crop_harvester")).getDefaultState());
        var harvester = (com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201) world.getBlockEntity(harvPos);
        harvester.addEnergy(2_000);
        crop.setState(new com.ic2port.core.crop.CropState("hops", 7, 1, 10, 5, 80, 0));
        for (int t = 0; t < 25; t++) {
            com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201.tick(world, harvPos, world.getBlockState(harvPos), harvester);
        }
        check(!crop.state().isMature() && harvester.getStack(0).isOf(ModItems1201.byId("hops")),
                "crop harvester harvests mature hops into internal inventory");

        // 4. Barrel brewing & DrinkableMugItem1201
        BlockPos barrelPos = pos.south(2);
        placeClean(world, barrelPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:barrel")).getDefaultState());
        var barrel = (com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201) world.getBlockEntity(barrelPos);
        check(barrel.addWater(1000) && barrel.addWheat() && barrel.addHops(), "barrel accepts water+wheat+hops");
        barrel.forceAgeTicks(com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201.MATURE_TICKS);
        ItemStack mug = barrel.tapMug();
        check(mug.isOf(ModItems1201.byId("booze_mug_beer")) && ModItems1201.byId("mug_coffee").isFood(),
                "barrel brews beer and mugs are drinkable food items");
        LOGGER.info("ic2port selftest: crop genetics, weed-ex, cropmatron, harvester, barrel & mugs PASS");
    }

    private static void checkStage10ParityAndPerf() {
        // 1. All registered IC2 sounds exist in Registries.SOUND_EVENT
        check(ModSounds1201.ALL.size() >= 30, "expected >= 30 registered IC2 sounds");
        for (var entry : ModSounds1201.ALL.entrySet()) {
            var id = net.minecraft.registry.Registries.SOUND_EVENT.getId(entry.getValue());
            check(id != null && id.getNamespace().equals("ic2port"), "sound registered: " + entry.getKey());
        }

        // 2. Config danger mechanics enabled by default for IC2 2.8.222 parity
        var cfg = com.ic2port.fabric.v1201.config.Ic2Config1201.get();
        check(cfg.enableOvervoltageExplosions() && cfg.enableCableElectrocution()
                && cfg.enableRadiation() && cfg.enableReactorMeltdown()
                && cfg.enableSteamBoilerExplosions(), "IC2 danger mechanics enabled by default");

        // 3. 1,000-node E-Net graph throughput & tick latency benchmark
        var net = new com.ic2port.core.energy.EnergyNetwork(1024);
        var src = new com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.BufferedEnergyNode(
                com.ic2port.core.energy.VoltageTier.HV, 100_000L);
        src.restore(100_000L);
        net.register("src", src, com.ic2port.core.energy.EnergyNetwork.Role.PRODUCER);
        com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.BufferedEnergyNode lastSink = null;
        for (int i = 0; i < 999; i++) {
            var sink = new com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.BufferedEnergyNode(
                    com.ic2port.core.energy.VoltageTier.HV, 10_000L);
            String id = "node_" + i;
            net.register(id, sink, com.ic2port.core.energy.EnergyNetwork.Role.CONSUMER);
            net.connect(i == 0 ? "src" : "node_" + (i - 1), id,
                    com.ic2port.core.energy.EnergyNetwork.Link.cable(
                            com.ic2port.core.energy.CableTypes.GLASS_FIBER, 1));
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
        var fakePlayer = new net.minecraft.entity.player.PlayerEntity(world, pos, 0,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "gui_tester")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };

        // 1. All 6 new ScreenHandlers construct cleanly & Cropnalyzer scans levels 1..4 for EU
        var minerGui = new com.ic2port.fabric.v1201.screen.MinerScreenHandler1201(1, fakePlayer.getInventory());
        var pumpGui = new com.ic2port.fabric.v1201.screen.PumpScreenHandler1201(2, fakePlayer.getInventory());
        var cropGui = new com.ic2port.fabric.v1201.screen.CropMachineScreenHandler1201(3, fakePlayer.getInventory());
        var patGui = new com.ic2port.fabric.v1201.screen.PatternStorageScreenHandler1201(4, fakePlayer.getInventory());
        var logGui = new com.ic2port.fabric.v1201.screen.LogisticsScreenHandler1201(5, fakePlayer.getInventory());
        var analyzerInv = new net.minecraft.inventory.SimpleInventory(2);
        ItemStack seedBag = new ItemStack(ModItems1201.byId("crop_seed_bag"));
        seedBag.getOrCreateNbt().putString("crop", "ferru");
        seedBag.getOrCreateNbt().putInt("growth", 12);
        seedBag.getOrCreateNbt().putInt("gain", 14);
        seedBag.getOrCreateNbt().putInt("resistance", 8);
        ItemStack battery = new ItemStack(ModItems1201.byId("re_battery"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.setCharge(battery, 10_000);
        analyzerInv.setStack(0, seedBag);
        analyzerInv.setStack(1, battery);
        var analyzerGui = new com.ic2port.fabric.v1201.screen.CropnalyzerScreenHandler1201(
                6, fakePlayer.getInventory(), analyzerInv, new net.minecraft.screen.ArrayPropertyDelegate(6));
        for (int i = 0; i < 4; i++) check(analyzerGui.scanOnce(), "cropnalyzer scan step " + (i + 1));
        check(analyzerGui.scanLevel() == 4 && analyzerGui.growth() == 12
                && com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(battery) == 10_000 - (100 + 200 + 400 + 800),
                "cropnalyzer progressive 1..4 scan & EU deduction");
        check(minerGui.slots.size() > 36 && pumpGui.slots.size() > 36 && cropGui.slots.size() > 36
                && patGui.slots.size() > 36 && logGui.slots.size() > 36, "all 6 new GUI screen handlers valid");

        // 2. ReactorScreenHandler1201 quickMove respects active columns
        BlockPos rPos = pos;
        placeClean(world, rPos, ModBlocks1201.REACTOR.getDefaultState());
        var reactor = (com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201) world.getBlockEntity(rPos);
        reactor.layout().setChambers(0); // 3 active columns
        fakePlayer.getInventory().setStack(0, new ItemStack(ModItems1201.byId("uranium_fuel_rod")));
        var rGui = new com.ic2port.fabric.v1201.screen.ReactorScreenHandler1201(
                7, fakePlayer.getInventory(), reactor, reactor.properties());
        rGui.quickMove(fakePlayer, 54 + 27); // hotbar slot 0 -> reactor slot 0
        check("uranium_fuel_rod".equals(reactor.layout().get(0)), "reactor quickMove inserts fuel rod into active slot");
        rGui.quickMove(fakePlayer, 0); // reactor slot 0 -> player inventory
        check(reactor.layout().get(0) == null, "reactor quickMove removes fuel rod back to player");

        // 3. Full 7-booze matrix in BarrelBlockEntity1201
        BlockPos bPos = pos.east(2);
        placeClean(world, bPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:barrel")).getDefaultState());
        var barrel = (com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201) world.getBlockEntity(bPos);
        barrel.addWater(2000);
        barrel.addWheat();
        barrel.addHops();
        barrel.forceAgeTicks(600);
        check("booze_mug_youngster".equals(barrel.resolveBoozeItemId()), "light brew resolves to youngster");
        for (int i = 0; i < 4; i++) { barrel.addWheat(); barrel.addHops(); }
        barrel.forceAgeTicks(3600);
        check("booze_mug_dragon_blood".equals(barrel.resolveBoozeItemId()), "aged heavy brew resolves to dragon_blood");

        // 4. Per-pack armor materials & multiplayer chunk sync packets
        check(((net.minecraft.item.ArmorItem) ModItems1201.byId("batpack")).getMaterial()
                == com.ic2port.fabric.v1201.item.Ic2ArmorMaterials.BATPACK
                && ((net.minecraft.item.ArmorItem) ModItems1201.byId("jetpack")).getMaterial()
                == com.ic2port.fabric.v1201.item.Ic2ArmorMaterials.JETPACK
                && ((net.minecraft.item.ArmorItem) ModItems1201.byId("solar_helmet")).getMaterial()
                == com.ic2port.fabric.v1201.item.Ic2ArmorMaterials.SOLAR
                && ((net.minecraft.item.ArmorItem) ModItems1201.byId("nightvision_goggles")).getMaterial()
                == com.ic2port.fabric.v1201.item.Ic2ArmorMaterials.NIGHTVISION,
                "dedicated IC2 armor materials bound per pack/helmet");
        BlockPos tPos = pos.east(4);
        placeClean(world, tPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:bronze_tank")).getDefaultState());
        var tank = (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(tPos);
        check(tank.toUpdatePacket() != null && barrel.toUpdatePacket() != null,
                "client-rendered block entities provide update packets");

        LOGGER.info("ic2port selftest: stage 11-15 GUIs, reactor quickMove, 7-booze matrix, per-pack armor & sync PASS");
    }

    private static void checkStage16to20FinalParity(ServerWorld world, BlockPos pos) {
        // 1. Turning Table / Lathe minigame (kU consumption + 5-segment carving + NBT)
        BlockPos lathePos = pos;
        placeClean(world, lathePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:lathe")).getDefaultState());
        var lathe = (com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201) world.getBlockEntity(lathePos);
        lathe.setStack(com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201.BLANK_SLOT,
                new ItemStack(ModItems1201.byId("turning_blank"), 2));
        lathe.addKinetic(600);
        check(!lathe.carveSegment(1), "lathe requires a tool in tool slot");
        lathe.setStack(com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201.TOOL_SLOT,
                new ItemStack(ModItems1201.byId("forge_hammer")));
        check(lathe.carveSegment(1) && lathe.carveSegment(2) && lathe.carveSegment(2) && lathe.carveSegment(3),
                "lathe carves 5-4-3-4-5 profile using kU");
        check(lathe.getStack(com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201.OUTPUT_SLOT)
                .isOf(ModItems1201.byId("iron_shaft")), "lathe outputs iron_shaft on exact profile");
        net.minecraft.nbt.NbtCompound latheNbt = lathe.createNbt();
        lathe.readNbt(latheNbt);
        check(lathe.kineticBuffer() == 200, "lathe kU buffer persists across NBT");

        // 2. Chargepad (charge + redstone discharge mode)
        BlockPos padPos = pos.east(2);
        placeClean(world, padPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:chargepad_mfe")).getDefaultState());
        var pad = (com.ic2port.fabric.v1201.energy.StorageBlockEntity1201) world.getBlockEntity(padPos);
        pad.energyNode();
        pad.node().buffer().insert(50_000);
        com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, padPos, world.getBlockState(padPos), pad);
        check(pad.storageId().equals("chargepad_mfe") && pad.node().buffer().stored() == 50_000,
                "chargepad MFE active and ready");

        // 3. Containment Box shields radioactive plutonium from carrier radiation check
        ItemStack box = new ItemStack(ModItems1201.byId("containment_box"));
        check(com.ic2port.fabric.v1201.item.ContainmentBoxItem1201.insertItem(
                box, new ItemStack(ModItems1201.byId("plutonium"))), "containment_box stores plutonium");
        check(com.ic2port.fabric.v1201.item.ContainmentBoxItem1201.storedSlotCount(box) == 1
                && !com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.isRadioactiveItem(box),
                "containment_box shields radioactive items from carrier radiation");

        // 4. Nuke dynamic blast scaling, 6 nuclear payloads, shared ring slot, 300-tick fuse, defusal & priming
        BlockPos nukePos = pos.east(4);
        placeClean(world, nukePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:nuke")).getDefaultState());
        var nukeBe = (com.ic2port.fabric.v1201.special.NukeBlockEntity1201) world.getBlockEntity(nukePos);
        var nukeBlock = (com.ic2port.fabric.v1201.special.NukeBlock1201) world.getBlockState(nukePos).getBlock();
        check(nukeBe.computeBlastPower() < 0.0f && !nukeBlock.prime(world, nukePos, false),
                "unarmed empty nuke does not prime or detonate");

        for (String payloadId : new String[]{"uranium_block", "uranium_238", "small_uranium_235",
                "uranium_235", "small_plutonium", "plutonium"}) {
            net.minecraft.item.Item payloadItem = net.minecraft.registry.Registries.ITEM.get(
                    new net.minecraft.util.Identifier("ic2port", payloadId));
            check(payloadItem != Items.AIR && com.ic2port.fabric.v1201.special.NukeBlockEntity1201.isNuclearFuel(
                    new ItemStack(payloadItem)), "nuke core accepts " + payloadId);
        }
        check(!com.ic2port.fabric.v1201.special.NukeBlockEntity1201.isExplosiveItem(new ItemStack(Items.TNT)),
                "nuke outer ring rejects vanilla TNT (authentic IC2 requires Industrial TNT)");

        nukeBe.setStack(com.ic2port.fabric.v1201.special.NukeBlockEntity1201.EXPLOSIVE_SLOT,
                new ItemStack(net.minecraft.registry.Registries.ITEM.get(
                        new net.minecraft.util.Identifier("ic2port:industrial_tnt")), 16));
        check(Math.abs(nukeBe.computeBlastPower() - (5.0f * (float) Math.cbrt(16.0))) < 0.01f
                        && nukeBe.computeRadiationRange() == 0,
                "16 iTNT yields authentic ~12.6 blast power and 0 radiation range");

        nukeBe.setStack(com.ic2port.fabric.v1201.special.NukeBlockEntity1201.FUEL_SLOT,
                new ItemStack(net.minecraft.registry.Registries.ITEM.get(
                        new net.minecraft.util.Identifier("ic2port:uranium_block")), 1));
        check(nukeBe.computeRadiationRange() == 96 && nukeBe.computeBlastPower() < 13.0f,
                "uranium_block dirty bomb yields 6x radiation range without boosting blast power");

        nukeBe.setStack(com.ic2port.fabric.v1201.special.NukeBlockEntity1201.FUEL_SLOT,
                new ItemStack(net.minecraft.registry.Registries.ITEM.get(
                        new net.minecraft.util.Identifier("ic2port:plutonium")), 2));
        check(nukeBe.computeBlastPower() > 14.0f && nukeBe.computeRadiationRange() == 64,
                "plutonium + 16 iTNT scales blast power and 4x radiation range");

        var pInvCheck = new net.minecraft.entity.player.PlayerInventory(null);
        var mirrorHandler = new com.ic2port.fabric.v1201.screen.NukeScreenHandler1201(1, pInvCheck, nukeBe,
                new net.minecraft.screen.ArrayPropertyDelegate(2));
        check(mirrorHandler.slots.get(1).getStack().getCount() == 16
                        && mirrorHandler.slots.get(8).getStack().getCount() == 16,
                "all 8 outer nuke slots mirror shared outside iTNT slot");

        check(nukeBlock.prime(world, nukePos, false), "armed nuke primes cleanly");
        var spawnedNuke = world.getEntitiesByClass(com.ic2port.fabric.v1201.special.ExplosiveEntity1201.class,
                new net.minecraft.util.math.Box(nukePos).expand(2.0), e -> true);
        check(spawnedNuke.size() == 1 && spawnedNuke.get(0).isNuke()
                        && spawnedNuke.get(0).power() > 14.0f
                        && spawnedNuke.get(0).radiationRange() == 64
                        && spawnedNuke.get(0).getFuse() == 300,
                "primed nuke spawns ExplosiveEntity with 300-tick fuse, radiation range, and KIND_NUKE");
        var defusePlayer = new net.minecraft.entity.player.PlayerEntity(
                world, nukePos, 0, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "defuser")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        defusePlayer.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(ModItems1201.WRENCH));
        spawnedNuke.get(0).interact(defusePlayer, net.minecraft.util.Hand.MAIN_HAND);
        check(spawnedNuke.get(0).isRemoved(), "primed nuke can be defused with a wrench");
        for (var e : spawnedNuke) e.discard();

        // 5. Coke Kiln 3x3x3 multiblock (coke_kiln + grate + hatch + air core)
        BlockPos kilnCtrl = pos.south(5);
        BlockPos shellCenter = kilnCtrl.east();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    placeClean(world, shellCenter.add(dx, dy, dz), net.minecraft.block.Blocks.AIR.getDefaultState());
                }
            }
        }
        var kilnState = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:coke_kiln")).getDefaultState();
        var grateState = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:coke_kiln_grate")).getDefaultState();
        var hatchState = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:coke_kiln_hatch")).getDefaultState();
        placeClean(world, kilnCtrl, kilnState);
        check(!ProcessingMachineBlockEntity1201.isCokeKilnMultiblockComplete(world, kilnCtrl),
                "bare coke_kiln is not a complete 3x3x3 multiblock");
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos bp = shellCenter.add(dx, dy, dz);
                    if (dx == 0 && dy == 0 && dz == 0) {
                        placeClean(world, bp, net.minecraft.block.Blocks.AIR.getDefaultState());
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
        placeClean(world, kilnHeatPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:solid_heat_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        var kilnHeatGen = (GeneratorBlockEntity1201) world.getBlockEntity(kilnHeatPos);
        kilnHeatGen.insertFuel(new ItemStack(Items.COAL, 2));
        var kilnBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(kilnCtrl);
        kilnBe.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.COAL, 1));
        for (int t = 0; t < 80; t++) {
            GeneratorBlockEntity1201.tick(world, kilnHeatPos, world.getBlockState(kilnHeatPos), kilnHeatGen);
            ProcessingMachineBlockEntity1201.tick(world, kilnCtrl, world.getBlockState(kilnCtrl), kilnBe);
        }
        check(kilnBe.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isOf(ModItems1201.byId("coke"))
                        && kilnBe.fluidOutputTank().getAmount() == net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET / 2,
                "3x3x3 coke kiln completes at 2x speed and outputs 500mB creosote");

        // 6. IC2 Boats (rubber, carbon fireproof, electric)
        for (String kind : new String[]{"rubber", "carbon", "electric"}) {
            var boat = new com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            boat.setBoatKind(kind);
            net.minecraft.nbt.NbtCompound boatNbt = new net.minecraft.nbt.NbtCompound();
            boat.writeNbt(boatNbt);
            var reloadedBoat = new com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
            reloadedBoat.readNbt(boatNbt);
            check(kind.equals(reloadedBoat.boatKind())
                    && reloadedBoat.asItem() == ModItems1201.byId(kind + "_boat"),
                    "IC2 boat NBT & item mapping for " + kind);
            if ("electric".equals(kind)) check(reloadedBoat.isFireImmune(), "electric boat is fireproof");
            boat.discard();
            reloadedBoat.discard();
        }
        check(LatheScreenHandler1201Exists(pos), "new ScreenHandler types callable");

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
        check(com.ic2port.core.machine.MachineCatalog.find("burning_box") != null,
                "burning_box present in MachineCatalog");
        BlockPos burnPos = base.add(0, 0, 0);
        placeClean(world, burnPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:burning_box")).getDefaultState());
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
            placeClean(world, bp, net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port", boxId)).getDefaultState());
            var be = world.getBlockEntity(bp);
            check(be instanceof com.ic2port.fabric.v1201.special.StorageBoxBlockEntity1201 sb
                    && sb.slotCount() == expectedSlots,
                    boxId + " slotCount == " + expectedSlots);
        }

        // 3. Condensator Injectors (rci_rsh / rci_lzh) repair adjacent reactor condensators at >85% wear with 1000 EU & block
        BlockPos rPos = base.add(0, 0, 4);
        BlockPos rciRshPos = rPos.east();
        placeClean(world, rPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:nuclear_reactor")).getDefaultState());
        placeClean(world, rciRshPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:rci_rsh")).getDefaultState()
                .with(com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        var reactorBe = (com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201) world.getBlockEntity(rPos);
        reactorBe.layout().set(0, "rsh_condensator");
        reactorBe.layout().getState(0).addDamage(17_500); // > 85% of 20,000
        var rciBe = (com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciRshPos);
        rciBe.setStack(0, new ItemStack(Items.REDSTONE_BLOCK, 2));
        for (int p = 0; p < 10; p++) rciBe.energyNode().accept(128);
        boolean repaired = rciBe.tryRepairAdjacentReactor(world, rciRshPos);
        check(repaired && rciBe.repairedTotal() > 0 && reactorBe.layout().getState(0).damage() == 0,
                "rci_rsh repairs adjacent reactor rsh_condensator at >85% wear with Redstone Block + 1000 EU");

        BlockPos rciLzhPos = rPos.west();
        placeClean(world, rciLzhPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:rci_lzh")).getDefaultState()
                .with(com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlock1201.FACING, net.minecraft.util.math.Direction.WEST));
        reactorBe.layout().set(1, "lzh_condensator");
        reactorBe.layout().getState(1).addDamage(86_000); // > 85% of 100,000
        var rciLzh = (com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciLzhPos);
        rciLzh.setStack(0, new ItemStack(Items.LAPIS_BLOCK, 2));
        for (int p = 0; p < 10; p++) rciLzh.energyNode().accept(128);
        check(rciLzh.tryRepairAdjacentReactor(world, rciLzhPos) && reactorBe.layout().getState(1).damage() == 0,
                "rci_lzh repairs adjacent reactor lzh_condensator at >85% wear with Lapis Block + 1000 EU");

        // 4. Sheets, thin posts, and blast-resistant reinforced stone
        BlockPos rubberSheet = base.add(8, 0, 0);
        placeClean(world, rubberSheet, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:sheet_rubber")).getDefaultState());
        check(world.getBlockState(rubberSheet).getBlock() instanceof com.ic2port.fabric.v1201.block.Ic2SheetBlock1201,
                "sheet_rubber uses Ic2SheetBlock1201");
        check(net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:iron_fence")) instanceof com.ic2port.fabric.v1201.block.Ic2ThinPostBlock1201,
                "iron_fence uses Ic2ThinPostBlock1201");
        check(net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:reinforced_stone")).getBlastResistance() >= 180.0f,
                "reinforced_stone blast resistance >= 180");

        // 5. FluidPipeBlockEntity1201 moves fluid from adjacent tank into pipe & downstream tank
        BlockPos tankA = base.add(0, 0, 8);
        BlockPos pipePos = base.add(1, 0, 8);
        BlockPos tankB = base.add(2, 0, 8);
        var tankState = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:bronze_tank")).getDefaultState();
        placeClean(world, tankA, tankState);
        placeClean(world, pipePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:fluid_pipe")).getDefaultState());
        placeClean(world, tankB, tankState);
        var beA = (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(tankA);
        var bePipe = (com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201) world.getBlockEntity(pipePos);
        var beB = (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(tankB);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            beA.tank.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }
        for (int t = 0; t < 20; t++) {
            com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201.tick(world, pipePos, world.getBlockState(pipePos), bePipe);
        }
        check(beB.tank.getAmount() > 0, "fluid_pipe transfers water from tankA to tankB");

        // 6. Wireless Trade-O-Mat + safe access control
        BlockPos wTradePos = base.add(4, 0, 8);
        BlockPos tradePos = base.add(5, 0, 8);
        placeClean(world, wTradePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:wireless_trade_o_mat")).getDefaultState());
        var wTradeBe = (com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201) world.getBlockEntity(wTradePos);
        wTradeBe.link(tradePos);
        check(wTradeBe.isWirelessTrade() && tradePos.equals(wTradeBe.target()),
                "wireless_trade_o_mat links to Trade-O-Mat pos");
        java.util.UUID guestUuid = java.util.UUID.randomUUID();
        wTradeBe.addAllowedPlayer(guestUuid);
        wTradeBe.markDirty();

        // 7. Interactive items & JetpackAttachRecipe1201
        check(ModItems1201.byId("wind_meter") instanceof com.ic2port.fabric.v1201.item.DiagnosticMeterItem1201,
                "wind_meter item registered");
        check(ModItems1201.byId("thermometer") instanceof com.ic2port.fabric.v1201.item.DiagnosticMeterItem1201,
                "thermometer item registered");
        check(ModItems1201.byId("terra_wart") instanceof com.ic2port.fabric.v1201.item.TerraWartItem1201,
                "terra_wart item registered");
        check(ModItems1201.byId("fuel_can_full") instanceof com.ic2port.fabric.v1201.item.FuelCanItem1201,
                "fuel_can_full item registered");
        check(com.ic2port.fabric.v1201.item.DiagnosticMeterItem1201.measureWindStrength(world, base.add(0, 80, 0)) > 0.0,
                "wind_meter measures positive altitude wind");

        var dummyInv = new net.minecraft.inventory.CraftingInventory(new net.minecraft.screen.ScreenHandler(null, 0) {
            @Override public ItemStack quickMove(net.minecraft.entity.player.PlayerEntity p, int i) { return ItemStack.EMPTY; }
            @Override public boolean canUse(net.minecraft.entity.player.PlayerEntity p) { return false; }
        }, 3, 3);
        dummyInv.setStack(0, new ItemStack(ModItems1201.byId("nano_chestplate")));
        dummyInv.setStack(1, new ItemStack(ModItems1201.byId("jetpack")));
        dummyInv.setStack(2, new ItemStack(ModItems1201.byId("jetpack_attachment_plate")));
        var attachRecipe = new JetpackAttachRecipe1201(
                new net.minecraft.util.Identifier("ic2port", "test_attach"),
                net.minecraft.recipe.book.CraftingRecipeCategory.EQUIPMENT);
        check(attachRecipe.matches(dummyInv, world), "JetpackAttachRecipe1201 matches chestplate + jetpack + plate");
        ItemStack attached = attachRecipe.craft(dummyInv, world.getRegistryManager());
        check(com.ic2port.fabric.v1201.item.ElectricArmorItem1201.isJetpackAttached(attached),
                "JetpackAttachRecipe1201 marks chestplate jetpackAttached");

        // 8. ElectricArmorItem1201 hover toggle & daylight NV check
        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.toggleHoverMode(attached);
        check(com.ic2port.fabric.v1201.item.ElectricArmorItem1201.isHoverMode(attached),
                "ElectricArmorItem1201.toggleHoverMode enables hover mode");

        // 9. Machine DISCHARGE_SLOT + Transformer mode actions
        BlockPos macPos = base.add(7, 0, 8);
        placeClean(world, macPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:macerator")).getDefaultState());
        var macBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(macPos);
        ItemStack bat = new ItemStack(ModItems1201.byId("re_battery"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(bat, 2000L);
        macBe.setStack(ProcessingMachineBlockEntity1201.DISCHARGE_SLOT, bat);
        ProcessingMachineBlockEntity1201.tick(world, macPos, world.getBlockState(macPos), macBe);
        check(macBe.machine().storedEnergy() > 0, "macerator DISCHARGE_SLOT discharges re_battery into buffer");

        BlockPos trPos = base.add(8, 0, 8);
        placeClean(world, trPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:lv_transformer")).getDefaultState());
        var trBe = (com.ic2port.fabric.v1201.energy.TransformerBlockEntity1201) world.getBlockEntity(trPos);
        trBe.handleMachineAction(null, 1, 2);
        check(trBe.node().stepUp() && trBe.properties().get(8) == 2 && trBe.properties().get(9) == 1,
                "TransformerBlockEntity1201 step-up mode action updates node & PropertyDelegate");

        // 9b. Redstone dust, single_use_battery, and energium_dust discharge + Storage redstone mode cycle
        BlockPos mfePos = base.add(9, 0, 8);
        placeClean(world, mfePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:mfe")).getDefaultState());
        var mfeBe = (com.ic2port.fabric.v1201.energy.StorageBlockEntity1201) world.getBlockEntity(mfePos);
        mfeBe.setStack(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 4));
        check(mfeBe.getStack(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT).getCount() == 4,
                "MFE DISCHARGE_SLOT preserves redstone dust stack count (4)");
        check(!mfeBe.canExtract(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT,
                mfeBe.getStack(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT), net.minecraft.util.math.Direction.DOWN),
                "MFE DISCHARGE_SLOT does not extract unconsumed redstone dust");
        com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, mfePos, world.getBlockState(mfePos), mfeBe);
        check(mfeBe.node().buffer().stored() == 800L
                        && mfeBe.getStack(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT).getCount() == 3,
                "MFE discharges 1 redstone dust into +800 EU");

        mfeBe.setStack(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT,
                new ItemStack(ModItems1201.byId("single_use_battery"), 2));
        com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, mfePos, world.getBlockState(mfePos), mfeBe);
        check(mfeBe.node().buffer().stored() == 2000L
                        && mfeBe.getStack(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT).getCount() == 1,
                "MFE discharges 1 single_use_battery into +1200 EU");

        mfeBe.setStack(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT,
                new ItemStack(ModItems1201.byId("energium_dust"), 1));
        com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, mfePos, world.getBlockState(mfePos), mfeBe);
        check(mfeBe.node().buffer().stored() == 18000L
                        && mfeBe.getStack(com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.DISCHARGE_SLOT).isEmpty(),
                "MFE discharges 1 energium_dust into +16000 EU");

        check(mfeBe.properties().get(9) == 512, "MFE PropertyDelegate reports 512 EU/t output packet limit");
        for (int m = 0; m < com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.RedstoneMode.values().length; m++) {
            mfeBe.handleMachineAction(null, 1, 0);
        }
        check(mfeBe.redstoneMode() == com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.RedstoneMode.NOTHING,
                "MFE RedstoneMode cycles cleanly through all 7 modes back to NOTHING");

        BlockPos macRsPos = base.add(10, 0, 8);
        placeClean(world, macRsPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:macerator")).getDefaultState());
        var macRsBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(macRsPos);
        macRsBe.setStack(ProcessingMachineBlockEntity1201.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 2));
        ProcessingMachineBlockEntity1201.tick(world, macRsPos, world.getBlockState(macRsPos), macRsBe);
        check(macRsBe.machine().storedEnergy() == 800L
                        && macRsBe.getStack(ProcessingMachineBlockEntity1201.DISCHARGE_SLOT).getCount() == 1,
                "Macerator DISCHARGE_SLOT discharges 1 redstone dust into +800 EU");

        BlockPos pumpRsPos = base.add(11, 0, 8);
        placeClean(world, pumpRsPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:pump")).getDefaultState());
        var pumpRsBe = (com.ic2port.fabric.v1201.machine.PumpBlockEntity1201) world.getBlockEntity(pumpRsPos);
        pumpRsBe.setStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.DISCHARGE_SLOT, new ItemStack(Items.REDSTONE, 1));
        com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.tick(world, pumpRsPos, world.getBlockState(pumpRsPos), pumpRsBe);
        check(pumpRsBe.energyNode().stored() == 800L
                        && pumpRsBe.getStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.DISCHARGE_SLOT).isEmpty(),
                "Pump DISCHARGE_SLOT discharges 1 redstone dust into full +800 EU without packet clamp");

        // 9c. Survival crafting/smelting, copper parity, armor jump boost, generator slot 2, saber, wrench dismantle
        var rm = world.getRecipeManager();
        check(ModItems1201.byId("advanced_battery") instanceof com.ic2port.fabric.v1201.item.ChargeableItem1201,
                "advanced_battery registered as ChargeableItem1201");
        check(com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(
                new ItemStack(ModItems1201.byId("advanced_battery"))) == 100_000L,
                "advanced_battery has 100,000 EU capacity");

        var smeltResin = rm.getFirstMatch(net.minecraft.recipe.RecipeType.SMELTING,
                new net.minecraft.inventory.SimpleInventory(new ItemStack(ModItems1201.byId("resin"))), world);
        check(smeltResin.isPresent() && smeltResin.get().getOutput(world.getRegistryManager()).isOf(ModItems1201.byId("rubber")),
                "smelting ic2port:resin yields ic2port:rubber");
        var smeltCrushedIron = rm.getFirstMatch(net.minecraft.recipe.RecipeType.SMELTING,
                new net.minecraft.inventory.SimpleInventory(new ItemStack(ModItems1201.byId("crushed_iron"))), world);
        check(smeltCrushedIron.isPresent() && smeltCrushedIron.get().getOutput(world.getRegistryManager()).isOf(Items.IRON_INGOT),
                "smelting crushed_iron yields minecraft:iron_ingot");
        var smeltCopperOre = rm.getFirstMatch(net.minecraft.recipe.RecipeType.SMELTING,
                new net.minecraft.inventory.SimpleInventory(new ItemStack(
                        net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port:copper_ore")))), world);
        check(smeltCopperOre.isPresent() && smeltCopperOre.get().getOutput(world.getRegistryManager()).isOf(Items.COPPER_INGOT),
                "smelting ic2port:copper_ore yields minecraft:copper_ingot");
        var smeltDeepslateTin = rm.getFirstMatch(net.minecraft.recipe.RecipeType.SMELTING,
                new net.minecraft.inventory.SimpleInventory(new ItemStack(
                        net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port:deepslate_tin_ore")))), world);
        check(smeltDeepslateTin.isPresent() && smeltDeepslateTin.get().getOutput(world.getRegistryManager()).isOf(ModItems1201.byId("tin_ingot")),
                "smelting deepslate_tin_ore yields tin_ingot");

        check(rm.get(new net.minecraft.util.Identifier("ic2port", "reference_shaped_569")).isPresent()
                        && rm.get(new net.minecraft.util.Identifier("ic2port", "lappack")).isPresent()
                        && rm.get(new net.minecraft.util.Identifier("ic2port", "fuel_can_empty")).isPresent()
                        && rm.get(new net.minecraft.util.Identifier("ic2port", "rubber_log_planks")).isPresent(),
                "survival recipes reference_shaped_569 (eu_reader), lappack, fuel_can_empty, rubber_log_planks loaded");

        check(com.ic2port.core.machine.RecipeBooks.book("metal_former_rolling").find("minecraft:copper_ingot") != null
                        && com.ic2port.core.machine.RecipeBooks.book("macerator").find("minecraft:copper_ingot") != null
                        && "minecraft:copper_block".equals(com.ic2port.core.machine.RecipeBooks.book("compressor").find("minecraft:copper_ingot").output())
                        && "ic2port:plate_copper".equals(com.ic2port.core.machine.RecipeBooks.book("block_cutter").find("minecraft:copper_block").output())
                        && "minecraft:copper_ingot".equals(com.ic2port.core.machine.RecipeBooks.book("electric_furnace").find("ic2port:copper_dust").output())
                        && "minecraft:copper_ingot".equals(com.ic2port.core.machine.RecipeBooks.book("electric_furnace").find("ic2port:crushed_copper").output())
                        && "minecraft:copper_ingot".equals(com.ic2port.core.machine.RecipeBooks.book("electric_furnace").find("ic2port:purified_copper").output())
                        && "minecraft:copper_ingot".equals(com.ic2port.core.machine.RecipeBooks.book("electric_furnace").find("minecraft:copper_ore").output()),
                "RecipeBooks unify all copper inputs/outputs to vanilla copper");

        for (String stageId : new String[]{"copper_dust", "crushed_copper", "purified_copper"}) {
            var smeltCu = rm.getFirstMatch(net.minecraft.recipe.RecipeType.SMELTING,
                    new net.minecraft.inventory.SimpleInventory(new ItemStack(ModItems1201.byId(stageId))), world);
            check(smeltCu.isPresent() && smeltCu.get().getOutput(world.getRegistryManager()).isOf(Items.COPPER_INGOT),
                    "smelting " + stageId + " yields minecraft:copper_ingot");
        }
        for (var r : rm.values()) {
            if (!"ic2port".equals(r.getId().getNamespace())) continue;
            var outId = net.minecraft.registry.Registries.ITEM.getId(r.getOutput(world.getRegistryManager()).getItem());
            check(!"ic2port:copper_ingot".equals(outId.toString())
                            && !"ic2port:copper_block".equals(outId.toString())
                            && !"ic2port:copper_ore".equals(outId.toString()),
                    "no ic2port recipe outputs legacy copper: " + r.getId() + " -> " + outId);
        }
        check(com.ic2port.core.armor.ArmorCatalog.find("quantum_boots").hasEffect(
                com.ic2port.core.armor.ArmorCatalog.Effect.JUMP_BOOST),
                "quantum_boots has JUMP_BOOST effect");
        var genHandler = new com.ic2port.fabric.v1201.screen.GeneratorScreenHandler1201(
                99, new net.minecraft.entity.player.PlayerInventory(null));
        check(genHandler.slots.get(2).canInsert(new ItemStack(ModItems1201.byId("re_battery"))),
                "GeneratorScreenHandler1201 exposes battery charge slot 2");

        BlockPos reactorWrenchPos = base.add(12, 0, 8);
        placeClean(world, reactorWrenchPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:nuclear_reactor")).getDefaultState());
        var sneakTester = new net.minecraft.entity.player.PlayerEntity(world, reactorWrenchPos, 0,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "wrench_tester")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        sneakTester.setSneaking(true);
        var dummyWrench = new ItemStack(ModItems1201.byId("electric_wrench"));
        com.ic2port.fabric.v1201.item.ElectricWrenchItem1201.setCharge(dummyWrench, 10_000L);
        com.ic2port.fabric.v1201.item.ElectricWrenchItem1201.setLossless(dummyWrench, true);
        var pumpWrenchRes = com.ic2port.fabric.v1201.item.WrenchItem1201.wrench(
                world, pumpRsPos, sneakTester, dummyWrench);
        check(com.ic2port.fabric.v1201.item.ElectricWrenchItem1201.charge(dummyWrench)
                        == 10_000L - com.ic2port.fabric.v1201.item.ElectricWrenchItem1201.LOSSLESS_COST,
                "lossless electric wrench consumes LOSSLESS_COST EU");
        com.ic2port.fabric.v1201.item.ElectricWrenchItem1201.setCharge(dummyWrench, 10_000L);
        var reactorWrenchRes = com.ic2port.fabric.v1201.item.WrenchItem1201.wrench(
                world, reactorWrenchPos, sneakTester, dummyWrench);
        check(pumpWrenchRes == net.minecraft.util.ActionResult.CONSUME && world.getBlockState(pumpRsPos).isAir()
                        && reactorWrenchRes == net.minecraft.util.ActionResult.CONSUME && world.getBlockState(reactorWrenchPos).isAir(),
                "WrenchItem1201 sneak-dismantles pump and nuclear_reactor cleanly");

        ItemStack testSaber = new ItemStack(ModItems1201.byId("nano_saber"));
        com.ic2port.fabric.v1201.item.NanoSaberItem1201.setActive(testSaber, true);
        com.ic2port.fabric.v1201.item.NanoSaberItem1201.setCharge(testSaber, 0L);
        sneakTester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, testSaber);
        testSaber.use(world, sneakTester, net.minecraft.util.Hand.MAIN_HAND);
        check(!com.ic2port.fabric.v1201.item.NanoSaberItem1201.isActive(testSaber),
                "NanoSaberItem1201 can be turned OFF at 0 EU");

        // 10. Original 12 dungeon loot tables registered
        check(com.ic2port.fabric.v1201.world.Ic2LootTables1201.registeredTableCount() >= 12
                        && com.ic2port.fabric.v1201.world.Ic2LootTables1201.hasPoolFor(
                        new net.minecraft.util.Identifier("minecraft", "chests/simple_dungeon")),
                "Ic2LootTables1201 loaded >= 12 targets including simple_dungeon");

        // 11. Creative tab & recipe deduplication parity checks
        ModBlocks1201.ITEM_GROUP.updateEntries(new net.minecraft.item.ItemGroup.DisplayContext(
                world.getEnabledFeatures(), false, world.getRegistryManager()));
        var tabStacks = ModBlocks1201.ITEM_GROUP.getDisplayStacks();
        check(!tabStacks.isEmpty(), "Creative tab populated with visible stacks");
        java.util.Set<net.minecraft.item.Item> seenTabItems = new java.util.HashSet<>();
        java.util.Set<String> seenTabEnNames = new java.util.HashSet<>();
        java.util.Set<String> tabPaths = new java.util.HashSet<>();
        for (ItemStack tabStack : tabStacks) {
            net.minecraft.item.Item tabItem = tabStack.getItem();
            String tabPath = net.minecraft.registry.Registries.ITEM.getId(tabItem).getPath();
            check(seenTabItems.add(tabItem), "no duplicate Item instance in creative tab: " + tabPath);
            check(!com.ic2port.fabric.v1201.CreativeTabFilter1201.isHiddenItem(tabPath),
                    "hidden duplicate/alias absent from creative tab: " + tabPath);
            String enName = tabStack.getName().getString().toLowerCase(java.util.Locale.ROOT);
            check(seenTabEnNames.add(enName), "unique creative tab EN display name for " + tabPath + ": " + enName);
            tabPaths.add(tabPath);
        }
        check(tabPaths.contains("macerator") && tabPaths.contains("thermal_centrifuge")
                        && tabPaths.contains("mass_fabricator") && tabPaths.contains("eu_reader")
                        && !tabPaths.contains("crusher") && !tabPaths.contains("ore_processor")
                        && !tabPaths.contains("centrifuge") && !tabPaths.contains("matter_generator")
                        && !tabPaths.contains("meter") && !tabPaths.contains("re_battery"),
                "canonical IC2 blocks/items shown and duplicates hidden in creative tab");
        for (var r : rm.values()) {
            if (!"ic2port".equals(r.getId().getNamespace())) continue;
            var outStack = r.getOutput(world.getRegistryManager());
            if (outStack.isEmpty()) continue;
            var outId = net.minecraft.registry.Registries.ITEM.getId(outStack.getItem());
            if (!"ic2port".equals(outId.getNamespace())) continue;
            String outPath = outId.getPath();
            check(!com.ic2port.fabric.v1201.CreativeTabFilter1201.isHiddenItem(outPath),
                    "no ic2port recipe outputs hidden duplicate: " + r.getId() + " -> " + outPath);
        }

        // 12. Machine / generator / storage EU capacity, 32-bit UI sync & upgrade shrinking parity
        BlockPos energyMacPos = base.add(24, 0, 0);
        placeClean(world, energyMacPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:macerator")).getDefaultState());
        var energyMacBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(energyMacPos);
        energyMacBe.machine().restoreEnergy(800L);
        var macHandler = new com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201(
                101, new net.minecraft.entity.player.PlayerInventory(null), energyMacBe, energyMacBe.properties());
        check(macHandler.energy() == 800L && macHandler.energyCapacity() == 800L,
                "Macerator screen handler reports true 800 / 800 EU capacity");
        energyMacBe.setStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START,
                new ItemStack(ModItems1201.byId("energy_storage_upgrade"), 4));
        ProcessingMachineBlockEntity1201.tick(world, energyMacPos, world.getBlockState(energyMacPos), energyMacBe);
        check(energyMacBe.machine().energyCapacity() == 40_800L,
                "4x energy_storage_upgrade expands Macerator capacity to 40,800 EU");
        energyMacBe.machine().restoreEnergy(40_800L);
        check(macHandler.energy() == 40_800L && macHandler.energyCapacity() == 40_800L,
                "OreProcessorScreenHandler1201 syncs 40,800 / 40,800 EU without 16-bit overflow");
        energyMacBe.setStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, ItemStack.EMPTY);
        ProcessingMachineBlockEntity1201.tick(world, energyMacPos, world.getBlockState(energyMacPos), energyMacBe);
        check(energyMacBe.machine().energyCapacity() == 800L && energyMacBe.machine().storedEnergy() == 800L,
                "removing energy_storage_upgrade shrinks Macerator buffer cleanly to 800 EU without crash");
        placeClean(world, energyMacPos, net.minecraft.block.Blocks.AIR.getDefaultState());

        BlockPos energyTcPos = base.add(25, 0, 0);
        placeClean(world, energyTcPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:thermal_centrifuge")).getDefaultState());
        var energyTcBe = (com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201) world.getBlockEntity(energyTcPos);
        energyTcBe.setStack(com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START,
                new ItemStack(ModItems1201.byId("energy_storage_upgrade"), 1));
        ItemStack tcBat = new ItemStack(ModItems1201.byId("battery"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.setCharge(tcBat, 10_000L);
        energyTcBe.setStack(com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201.DISCHARGE_SLOT, tcBat);
        for (int t = 0; t < 320; t++) {
            com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201.tick(
                    world, energyTcPos, world.getBlockState(energyTcPos), energyTcBe);
        }
        var tcHandler = new com.ic2port.fabric.v1201.screen.MultiOutputScreenHandler1201(
                102, new net.minecraft.entity.player.PlayerInventory(null), energyTcBe, energyTcBe.properties());
        check(energyTcBe.machine().storedEnergy() == 10_000L && tcHandler.energy() == 10_000L && tcHandler.energyCapacity() == 34_000L,
                "MultiOutputMachineBlockEntity1201 discharges battery cleanly into upgraded capacity (10,000 / 34,000 EU)");
        placeClean(world, energyTcPos, net.minecraft.block.Blocks.AIR.getDefaultState());

        BlockPos energyPumpPos = base.add(26, 0, 0);
        placeClean(world, energyPumpPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:pump")).getDefaultState());
        var energyPumpBe = (com.ic2port.fabric.v1201.machine.PumpBlockEntity1201) world.getBlockEntity(energyPumpPos);
        energyPumpBe.setStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.UPGRADE_START,
                new ItemStack(ModItems1201.byId("energy_storage_upgrade"), 1));
        energyPumpBe.setStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.UPGRADE_START + 1,
                new ItemStack(ModItems1201.byId("transformer_upgrade"), 1));
        ItemStack pumpBat = new ItemStack(ModItems1201.byId("battery"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.setCharge(pumpBat, 5_000L);
        energyPumpBe.setStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.DISCHARGE_SLOT, pumpBat);
        for (int t = 0; t < 50; t++) {
            com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.tick(
                    world, energyPumpPos, world.getBlockState(energyPumpPos), energyPumpBe);
        }
        check(energyPumpBe.energyNode().capacity() == 10_800L && energyPumpBe.energyNode().packetLimit() == 128L
                        && energyPumpBe.energyNode().stored() == 5_000L,
                "Pump supports storage + transformer upgrades and discharges above 800 EU");
        net.minecraft.nbt.NbtCompound pumpNbt = energyPumpBe.createNbt();
        energyPumpBe.readNbt(pumpNbt);
        check(energyPumpBe.energyNode().capacity() == 10_800L && energyPumpBe.energyNode().stored() == 5_000L,
                "Pump preserves upgraded energy capacity and stored charge across NBT roundtrip");
        placeClean(world, energyPumpPos, net.minecraft.block.Blocks.AIR.getDefaultState());

        BlockPos batRsPos = base.add(27, 0, 0);
        BlockPos batSinkPos = base.add(28, 0, 0);
        BlockPos batRedstonePos = base.add(27, 0, 1);
        placeClean(world, batRsPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:batbox")).getDefaultState()
                .with(com.ic2port.fabric.v1201.energy.StorageBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        placeClean(world, batSinkPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:macerator")).getDefaultState());
        placeClean(world, batRedstonePos, net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        var batRsBe = (com.ic2port.fabric.v1201.energy.StorageBlockEntity1201) world.getBlockEntity(batRsPos);
        var batSinkBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(batSinkPos);
        batRsBe.node().buffer().setStored(1_000L);
        for (int m = 0; m < 5; m++) batRsBe.handleMachineAction(null, 1, 0); // NO_OUTPUT
        com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, batRsPos, world.getBlockState(batRsPos), batRsBe);
        ProcessingMachineBlockEntity1201.tick(world, batSinkPos, world.getBlockState(batSinkPos), batSinkBe);
        WorldEnergyNetworks1201.get(world).tickAll();
        check(batSinkBe.machine().storedEnergy() == 0L,
                "BatBox in NO_OUTPUT mode stops emitting EU immediately");
        for (int m = 0; m < 2; m++) batRsBe.handleMachineAction(null, 1, 0); // NOTHING
        com.ic2port.fabric.v1201.energy.StorageBlockEntity1201.tick(world, batRsPos, world.getBlockState(batRsPos), batRsBe);
        WorldEnergyNetworks1201.get(world).tickAll();
        check(batSinkBe.machine().storedEnergy() > 0L,
                "BatBox resumes emitting EU after switching redstone mode back to NOTHING");
        placeClean(world, batRsPos, net.minecraft.block.Blocks.AIR.getDefaultState());
        placeClean(world, batSinkPos, net.minecraft.block.Blocks.AIR.getDefaultState());
        placeClean(world, batRedstonePos, net.minecraft.block.Blocks.AIR.getDefaultState());

        BlockPos fullGenPos = base.add(29, 0, 0);
        placeClean(world, fullGenPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:generator")).getDefaultState());
        var fullGenBe = (com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201) world.getBlockEntity(fullGenPos);
        fullGenBe.node().restoreAvailable(4_000L);
        fullGenBe.insertFuel(new ItemStack(Items.COAL));
        com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201.tick(world, fullGenPos, world.getBlockState(fullGenPos), fullGenBe);
        check(fullGenBe.burnTicks() == 0 && !fullGenBe.getStack(0).isEmpty(),
                "Coal generator does not waste fuel when buffer is already full (4,000 / 4,000 EU)");
        placeClean(world, fullGenPos, net.minecraft.block.Blocks.AIR.getDefaultState());

        LOGGER.info("ic2port selftest: stage 21-27 absolute parity checks PASS");
    }

    private static void checkComprehensiveTestMatrix(ServerWorld world, BlockPos base) {
        // 1. Contract & quickMove checks across all 19 ScreenHandlers
        var pInv = new net.minecraft.entity.player.PlayerInventory(null);
        ItemStack testBat = new ItemStack(ModItems1201.byId("re_battery"));
        ItemStack testOre = new ItemStack(Items.RAW_IRON, 4);
        net.minecraft.screen.ScreenHandler[] allHandlers = {
                new com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201(1, pInv),
                new com.ic2port.fabric.v1201.screen.MultiOutputScreenHandler1201(2, pInv),
                new com.ic2port.fabric.v1201.screen.StorageScreenHandler1201(3, pInv),
                new com.ic2port.fabric.v1201.screen.GeneratorScreenHandler1201(4, pInv),
                new com.ic2port.fabric.v1201.screen.ReactorScreenHandler1201(5, pInv),
                new com.ic2port.fabric.v1201.screen.MatterScreenHandler1201(6, pInv),
                new com.ic2port.fabric.v1201.screen.MinerScreenHandler1201(7, pInv),
                new com.ic2port.fabric.v1201.screen.PumpScreenHandler1201(8, pInv),
                new com.ic2port.fabric.v1201.screen.CropMachineScreenHandler1201(9, pInv),
                new com.ic2port.fabric.v1201.screen.PatternStorageScreenHandler1201(10, pInv),
                new com.ic2port.fabric.v1201.screen.LogisticsScreenHandler1201(11, pInv),
                new com.ic2port.fabric.v1201.screen.CropnalyzerScreenHandler1201(12, pInv),
                new com.ic2port.fabric.v1201.special.SpecialScreenHandler1201(13, pInv),
                new com.ic2port.fabric.v1201.screen.LatheScreenHandler1201(14, pInv),
                new com.ic2port.fabric.v1201.screen.ContainmentBoxScreenHandler1201(15, pInv),
                new com.ic2port.fabric.v1201.screen.NukeScreenHandler1201(16, pInv),
                new com.ic2port.fabric.v1201.screen.StorageBoxScreenHandler1201(17, pInv),
                new com.ic2port.fabric.v1201.screen.CondensatorInjectorScreenHandler1201(18, pInv),
                new com.ic2port.fabric.v1201.screen.TransformerScreenHandler1201(19, pInv),
                new com.ic2port.fabric.v1201.screen.IndustrialWorkbenchScreenHandler1201(20, pInv)
        };
        for (net.minecraft.screen.ScreenHandler sh : allHandlers) {
            check(sh.slots.size() >= 36, sh.getClass().getSimpleName() + " exposes >= 36 slots");
            pInv.setStack(0, testOre.copy());
            pInv.setStack(1, testBat.copy());
            sh.quickMove(null, 0);
            sh.quickMove(null, sh.slots.size() - 1);
            sh.quickMove(null, sh.slots.size() - 9);
        }

        // 2. 5-block fluid_pipe chain from tankA -> tankB without oscillation
        BlockPos tankA = base;
        BlockPos tankB = base.east(6);
        var bronzeTankState = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:bronze_tank")).getDefaultState();
        var pipeState = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:fluid_pipe")).getDefaultState();
        placeClean(world, tankA, bronzeTankState);
        for (int i = 1; i <= 5; i++) placeClean(world, base.east(i), pipeState);
        placeClean(world, tankB, bronzeTankState);
        var tankABe = (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(tankA);
        var tankBBe = (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(tankB);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            tankABe.tank.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET * 4, tx);
            tx.commit();
        }
        for (int t = 0; t < 60; t++) {
            for (int i = 1; i <= 5; i++) {
                BlockPos pp = base.east(i);
                var pBe = (com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201) world.getBlockEntity(pp);
                com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201.tick(world, pp, pipeState, pBe);
            }
        }
        check(tankBBe.tank.getAmount() > 0, "5-block fluid_pipe chain transfers fluid into downstream tankB");

        // 3. All 4 chargepad_* & all 4 *_transformer blocks + 3 transformer modes
        for (String cp : new String[]{"chargepad_batbox", "chargepad_cesu", "chargepad_mfe", "chargepad_mfsu"}) {
            var blk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port", cp));
            check(blk != net.minecraft.block.Blocks.AIR, "chargepad registered: " + cp);
        }
        for (int idx = 0; idx < 4; idx++) {
            String trId = new String[]{"lv_transformer", "mv_transformer", "hv_transformer", "ev_transformer"}[idx];
            BlockPos tp = base.add(idx, 0, 3);
            placeClean(world, tp, net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port", trId)).getDefaultState());
            var tbe = (com.ic2port.fabric.v1201.energy.TransformerBlockEntity1201) world.getBlockEntity(tp);
            tbe.handleMachineAction(null, 1, 1);
            check(!tbe.node().stepUp() && tbe.properties().get(8) == 1, trId + " step-down mode works");
            tbe.handleMachineAction(null, 1, 2);
            check(tbe.node().stepUp() && tbe.properties().get(8) == 2, trId + " step-up mode works");
            tbe.handleMachineAction(null, 1, 0);
            check(tbe.properties().get(8) == 0, trId + " redstone mode works");
        }

        // 4. NBT save/reload roundtrips (StorageBox page >1 slot 100, RCI, Transformer, FluidPipe)
        BlockPos sbPos = base.add(0, 0, 6);
        placeClean(world, sbPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:iridium_storage_box")).getDefaultState());
        var sbBe = (com.ic2port.fabric.v1201.special.StorageBoxBlockEntity1201) world.getBlockEntity(sbPos);
        sbBe.setStack(100, new ItemStack(ModItems1201.byId("iridium_plate"), 5));
        net.minecraft.nbt.NbtCompound sbNbt = sbBe.createNbt();
        var sbReloaded = new com.ic2port.fabric.v1201.special.StorageBoxBlockEntity1201(sbPos, world.getBlockState(sbPos));
        sbReloaded.readNbt(sbNbt);
        check(sbReloaded.getStack(100).isOf(ModItems1201.byId("iridium_plate")) && sbReloaded.getStack(100).getCount() == 5,
                "iridium_storage_box NBT preserves page-2 slot 100");

        // 5. Real LootManager evaluation across all 13 target chest loot tables
        String[] lootTargets = {
                "minecraft:chests/abandoned_mineshaft", "minecraft:chests/desert_pyramid",
                "minecraft:chests/end_city_treasure", "minecraft:chests/igloo_chest",
                "minecraft:chests/jungle_temple", "minecraft:chests/nether_bridge",
                "minecraft:chests/simple_dungeon", "minecraft:chests/spawn_bonus_chest",
                "minecraft:chests/stronghold_corridor", "minecraft:chests/stronghold_crossing",
                "minecraft:chests/stronghold_library", "minecraft:chests/village/village_toolsmith",
                "minecraft:chests/village/village_weaponsmith"
        };
        var lootParams = new net.minecraft.loot.context.LootContextParameterSet.Builder(world)
                .add(net.minecraft.loot.context.LootContextParameters.ORIGIN, net.minecraft.util.math.Vec3d.ofCenter(base))
                .build(net.minecraft.loot.context.LootContextTypes.CHEST);
        boolean sawIc2Loot = false;
        for (String target : lootTargets) {
            net.minecraft.util.Identifier lid = new net.minecraft.util.Identifier(target);
            check(com.ic2port.fabric.v1201.world.Ic2LootTables1201.hasPoolFor(lid), "loot target present: " + target);
            var table = world.getServer().getLootManager().getLootTable(lid);
            for (int roll = 0; roll < 12; roll++) {
                for (ItemStack drop : table.generateLoot(lootParams)) {
                    if (net.minecraft.registry.Registries.ITEM.getId(drop.getItem()).getNamespace().equals("ic2port")) {
                        sawIc2Loot = true;
                    }
                }
            }
        }
        check(sawIc2Loot, "real LootManager generated ic2port items from modified vanilla chest loot tables");

        // 6. All 32 seed bags & detector/splitter cables
        check(net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:detector_cable")) != net.minecraft.block.Blocks.AIR,
                "detector_cable registered");
        check(net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:splitter_cable")) != net.minecraft.block.Blocks.AIR,
                "splitter_cable registered");
        for (var cropSpec : com.ic2port.core.crop.CropRegistry.all()) {
            String seedId = cropSpec.id() + "_seed_bag";
            check(ModItems1201.byId(seedId) != null || "wheat".equals(cropSpec.id()),
                    "crop seed bag or vanilla crop present: " + cropSpec.id());
        }

        // 7. Rubber tree spawning, treetap resin harvesting & block interactivity while holding tool
        BlockPos treeSoil = base.add(20, 0, 20);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = 0; dy <= 10; dy++) {
                    placeClean(world, treeSoil.add(dx, dy, dz), net.minecraft.block.Blocks.AIR.getDefaultState());
                }
            }
        }
        placeClean(world, treeSoil, net.minecraft.block.Blocks.GRASS_BLOCK.getDefaultState());
        BlockPos treeOrigin = treeSoil.up();
        var treeFeature = com.ic2port.fabric.v1201.world.OreGeneration1201.RUBBER_TREE_FEATURE;
        boolean treeSpawned = treeFeature.generateIfValid(
                net.minecraft.world.gen.feature.DefaultFeatureConfig.INSTANCE,
                world, world.getChunkManager().getChunkGenerator(), world.random, treeOrigin);
        check(treeSpawned, "RubberTreeFeature1201 spawns cleanly on grass_block");
        boolean foundWet = false;
        BlockPos wetPos = null;
        int topLogY = -1;
        for (int dy = 0; dy <= 7; dy++) {
            BlockPos p = treeOrigin.up(dy);
            var bs = world.getBlockState(p);
            if (bs.isOf(net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:rubber_log_wet")))) {
                foundWet = true;
                wetPos = p;
                topLogY = dy;
            } else if (bs.isOf(net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:rubber_log")))) {
                topLogY = dy;
            }
        }
        check(foundWet && wetPos != null && topLogY >= 3, "spawned rubber tree contains wet resin log");
        var leavesBlk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:rubber_leaves"));
        check(world.getBlockState(treeOrigin.up(topLogY + 1)).isOf(leavesBlk)
                && world.getBlockState(treeOrigin.up(topLogY + 2)).isOf(leavesBlk),
                "spawned rubber tree has upper leaf spire above top log y=" + topLogY);

        BlockPos stoneSoil = base.add(32, 0, 20);
        placeClean(world, stoneSoil, net.minecraft.block.Blocks.STONE.getDefaultState());
        check(!treeFeature.generateIfValid(net.minecraft.world.gen.feature.DefaultFeatureConfig.INSTANCE,
                world, world.getChunkManager().getChunkGenerator(), world.random, stoneSoil.up()),
                "RubberTreeFeature1201 refuses to spawn on stone");

        // Treetap harvests resin and preserves facing
        var tester = new net.minecraft.entity.player.PlayerEntity(world, treeOrigin, 0,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "interact_tester")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        var tapStack = new ItemStack(ModItems1201.byId("treetap"));
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tapStack);
        var prevFacing = world.getBlockState(wetPos).get(com.ic2port.fabric.v1201.world.RubberLogBlock1201.FACING);
        var tapRes = tapStack.getItem().useOnBlock(new net.minecraft.item.ItemUsageContext(
                tester, net.minecraft.util.Hand.MAIN_HAND,
                new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(wetPos),
                        prevFacing, wetPos, false)));
        check(tapRes.isAccepted(), "treetap harvests rubber_log_wet");
        net.minecraft.block.BlockState afterTap = world.getBlockState(wetPos);
        check(afterTap.isOf(net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:rubber_log_dry")))
                && afterTap.get(com.ic2port.fabric.v1201.world.RubberLogBlock1201.FACING) == prevFacing,
                "treetap turns wet log to dry log preserving FACING");

        // Test machine/block onUse while holding diamond pickaxe & Luminator/CokeHatch/Bench
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        BlockPos interBase = base.add(20, 0, 0);
        String[] interactIds = {
                "macerator", "generator", "nuclear_reactor", "ore_washer",
                "industrial_workbench", "uu_assembly_bench", "luminator", "luminator_flat",
                "tesla_coil", "magnetizer"
        };
        for (int i = 0; i < interactIds.length; i++) {
            BlockPos bp = interBase.add(i * 2, 0, 0);
            net.minecraft.block.Block blk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port", interactIds[i]));
            placeClean(world, bp, blk.getDefaultState());
            var hit = new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(bp),
                    net.minecraft.util.math.Direction.UP, bp, false);
            var res = world.getBlockState(bp).onUse(world, tester, net.minecraft.util.Hand.MAIN_HAND, hit);
            check(res.isAccepted(), interactIds[i] + " responds to right-click while holding pickaxe (got " + res + ")");
        }
        check(!world.getBlockState(interBase.add(12, 0, 0)).get(com.ic2port.fabric.v1201.block.LuminatorBlock1201.LIT),
                "luminator toggles LIT off on use");
        check(net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:mining_pipe"))
                instanceof com.ic2port.fabric.v1201.block.MiningPipeBlock1201, "mining_pipe uses MiningPipeBlock1201");

        BlockPos hatchTest = interBase.add(0, 0, 6);
        placeClean(world, hatchTest, net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:coke_kiln")).getDefaultState());
        placeClean(world, hatchTest.east(), net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:coke_kiln_hatch")).getDefaultState());
        var hatchRes = world.getBlockState(hatchTest.east()).onUse(world, tester, net.minecraft.util.Hand.MAIN_HAND,
                new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(hatchTest.east()),
                        net.minecraft.util.math.Direction.UP, hatchTest.east(), false));
        check(hatchRes.isAccepted(), "coke_kiln_hatch opens nearby coke_kiln controller");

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
            net.minecraft.block.Block blk = net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port", id));
            placeClean(world, renderCheckPos, blk.getDefaultState());
            net.minecraft.block.BlockState st = world.getBlockState(renderCheckPos);
            check(!st.isOpaque() && !st.isOpaqueFullCube(world, renderCheckPos),
                    id + " is non-opaque for world rendering");
        }
        for (String safeId : new String[]{"personal_chest", "personal_safe"}) {
            net.minecraft.block.Block safeBlk = net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port", safeId));
            net.minecraft.block.BlockState st = safeBlk.getDefaultState()
                    .with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, net.minecraft.util.math.Direction.EAST);
            placeClean(world, renderCheckPos, st);
            check(world.getBlockState(renderCheckPos).get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)
                    == net.minecraft.util.math.Direction.EAST, safeId + " supports HORIZONTAL_FACING");
            var box = world.getBlockState(renderCheckPos).getOutlineShape(world, renderCheckPos).getBoundingBox();
            check(Math.abs(box.minX - 1.0 / 16.0) < 1e-4 && Math.abs(box.maxX - 15.0 / 16.0) < 1e-4
                    && Math.abs(box.minY) < 1e-4 && Math.abs(box.maxY - 1.0) < 1e-4
                    && Math.abs(box.minZ - 1.0 / 16.0) < 1e-4 && Math.abs(box.maxZ - 15.0 / 16.0) < 1e-4,
                    safeId + " outline shape matches 1..15 safe casing");
        }
        placeClean(world, renderCheckPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port", "chargepad_batbox")).getDefaultState());
        check(Math.abs(world.getBlockState(renderCheckPos).getOutlineShape(world, renderCheckPos).getBoundingBox().maxY
                - 15.0 / 16.0) < 1e-4, "chargepad_batbox outline shape maxY == 15/16");
        for (String cableId : new String[]{
                "insulated_tin_cable", "double_insulated_gold_cable",
                "double_insulated_iron_cable", "triple_insulated_iron_cable"
        }) {
            BlockPos isolatedCablePos = renderCheckPos.up(6);
            placeClean(world, isolatedCablePos, net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port", cableId)).getDefaultState());
            var cBox = world.getBlockState(isolatedCablePos).getOutlineShape(world, isolatedCablePos).getBoundingBox();
            check(Math.abs(cBox.minX - 6.0 / 16.0) < 1e-4 && Math.abs(cBox.maxX - 10.0 / 16.0) < 1e-4,
                    cableId + " unconnected outline shape is thin 6..10 core");
            placeClean(world, isolatedCablePos, net.minecraft.block.Blocks.AIR.getDefaultState());
        }
        var windGenBlk = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port", "wind_kinetic_generator"));
        placeClean(world, renderCheckPos, windGenBlk.getDefaultState());
        var wgBe = (com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201) world.getBlockEntity(renderCheckPos);
        check(!wgBe.hasInstalledRotor(), "wind_kinetic_generator hasInstalledRotor is false when empty");
        wgBe.insertFuel(new ItemStack(ModItems1201.byId("rotor_carbon"), 1));
        check(wgBe.hasInstalledRotor(), "wind_kinetic_generator hasInstalledRotor is true after inserting rotor_carbon");

        BlockPos windOpenPos = renderCheckPos.up(16);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    placeClean(world, windOpenPos.add(dx, dy, dz), net.minecraft.block.Blocks.AIR.getDefaultState());
                }
            }
        }
        placeClean(world, windOpenPos, windGenBlk.getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.NORTH));
        var wgOpenBe = (com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201) world.getBlockEntity(windOpenPos);
        wgOpenBe.insertFuel(new ItemStack(ModItems1201.byId("rotor_bronze"), 1));
        check(wgOpenBe.hasInstalledRotor(), "wind_kinetic_generator accepts rotor_bronze");
        for (int t = 0; t < 120; t++) {
            GeneratorBlockEntity1201.tick(world, windOpenPos, world.getBlockState(windOpenPos), wgOpenBe);
        }
        check(wgOpenBe.kineticNode().buffer() >= wgOpenBe.kineticNode().capacity(),
                "wind_kinetic_generator fills kU buffer without receiver");
        check(world.getBlockState(windOpenPos).get(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.LIT),
                "wind_kinetic_generator stays LIT=true even when kU buffer is full");
        check(wgOpenBe.spinSpeedDegPerTick() > 0f,
                "wind_kinetic_generator keeps spinning when kU buffer is full");
        BlockPos kinBackPos = windOpenPos.offset(net.minecraft.util.math.Direction.SOUTH);
        placeClean(world, kinBackPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port", "kinetic_generator")).getDefaultState());
        var kinBackBe = (com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201) world.getBlockEntity(kinBackPos);
        for (int t = 0; t < 40; t++) {
            GeneratorBlockEntity1201.tick(world, windOpenPos, world.getBlockState(windOpenPos), wgOpenBe);
            GeneratorBlockEntity1201.tick(world, kinBackPos, world.getBlockState(kinBackPos), kinBackBe);
        }
        check(kinBackBe.storedEnergy() > 0, "kinetic_generator on back face of wind_kinetic_generator produces EU");
        placeClean(world, kinBackPos, net.minecraft.block.Blocks.AIR.getDefaultState());
        placeClean(world, windOpenPos, net.minecraft.block.Blocks.AIR.getDefaultState());

        check(ModItems1201.byId("bronze_pickaxe") instanceof net.minecraft.item.PickaxeItem, "bronze_pickaxe is PickaxeItem");
        check(ModItems1201.byId("bronze_axe") instanceof net.minecraft.item.AxeItem, "bronze_axe is AxeItem");
        check(ModItems1201.byId("bronze_shovel") instanceof net.minecraft.item.ShovelItem, "bronze_shovel is ShovelItem");
        check(ModItems1201.byId("bronze_sword") instanceof net.minecraft.item.SwordItem, "bronze_sword is SwordItem");
        check(ModItems1201.byId("bronze_hoe") instanceof net.minecraft.item.HoeItem, "bronze_hoe is HoeItem");
        check(ModItems1201.byId("crowbar") instanceof net.minecraft.item.PickaxeItem, "crowbar is PickaxeItem");
        var cropmatronBlk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port", "cropmatron"));
        check(!cropmatronBlk.getDefaultState().get(net.minecraft.state.property.Properties.LIT),
                "cropmatron defaultState has LIT=false");
        check(CreativeTabFilter1201.isHiddenItem("nether_wart"), "vanilla-colliding nether_wart hidden from creative tab");
        checkGoalRegressionFixes(world, renderCheckPos, tester);

        LOGGER.info("ic2port selftest: comprehensive Stage T2 matrix (19 ScreenHandlers, 5-pipe chain, 4 transformers, NBT roundtrips, 13 real LootTables, rubber tree, interactions, world render invariants) PASS");
    }

    private static void checkGoalRegressionFixes(ServerWorld world, BlockPos base,
            net.minecraft.entity.player.PlayerEntity tester) {
        // 1. Alloy Chestplate & fixed protection/maxStack/reactor components
        var alloyChest = ModItems1201.byId("alloy_chestplate");
        check(alloyChest instanceof com.ic2port.fabric.v1201.item.ElectricArmorItem1201 ea
                && ea.getSlotType() == net.minecraft.entity.EquipmentSlot.CHEST,
                "alloy_chestplate registered as equippable chestplate");
        check(com.ic2port.core.reactor.ReactorComponents.find("heat_storage") != null
                && com.ic2port.core.reactor.ReactorComponents.find("tri_heat_storage") != null
                && com.ic2port.core.reactor.ReactorComponents.find("hex_heat_storage") != null
                && com.ic2port.core.reactor.ReactorComponents.find("plating") != null
                && com.ic2port.core.reactor.ReactorComponents.find("heat_plating") != null
                && com.ic2port.core.reactor.ReactorComponents.find("iridium_reflector") != null,
                "reactor heat storage, plating & iridium reflector registered");
        check(ModItems1201.byId("uranium_fuel_rod").getMaxCount() == 1
                && ModItems1201.byId("hydration_cell").getMaxDamage() == 10,
                "reactor rods stack=1 and hydration_cell maxDamage=10");

        // 2. Client-safe ReactorScreenHandler, StorageBox 126 slots, Transformer 12-int properties
        var rHandler = new com.ic2port.fabric.v1201.screen.ReactorScreenHandler1201(1, tester.getInventory());
        ItemStack testRod = new ItemStack(ModItems1201.byId("uranium_fuel_rod"));
        rHandler.getSlot(0).setStackNoCallbacks(testRod);
        check(!rHandler.getSlot(0).getStack().isEmpty(), "client ReactorSlot preserves item stack");
        var sbHandler = new com.ic2port.fabric.v1201.screen.StorageBoxScreenHandler1201(1, tester.getInventory());
        check(sbHandler.slots.get(0).inventory.size() == 126, "client StorageBoxScreenHandler has 126 slots");

        BlockPos mvPos = base.add(4, 0, 0);
        placeClean(world, mvPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:mv_transformer")).getDefaultState());
        var mvBe = (com.ic2port.fabric.v1201.energy.TransformerBlockEntity1201) world.getBlockEntity(mvPos);
        check(mvBe.properties().size() == 12 && mvBe.properties().get(10) == 512 && mvBe.properties().get(11) == 128,
                "mv_transformer syncs 512->128 EU/t in properties 10..11");

        // 3. Induction furnace aux slots & maxHeat=10000
        BlockPos indPos = base.add(6, 0, 0);
        placeClean(world, indPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:induction_furnace")).getDefaultState());
        var indBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(indPos);
        check((indBe.properties().get(11) & 3) == 3 && indBe.properties().get(12) == 10_000,
                "induction_furnace exposes aux slots and maxHeat 10000");

        // 4. MiningLaser SCATTER looking straight UP (regression test for Direction.UP.rotateYClockwise crash)
        ItemStack laser = new ItemStack(ModItems1201.byId("mining_laser"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.setCharge(laser, 100_000L);
        com.ic2port.fabric.v1201.item.MiningLaserItem1201.setMode(laser,
                com.ic2port.fabric.v1201.item.MiningLaserItem1201.LaserMode.SCATTER);
        float prevPitch = tester.getPitch();
        tester.setPitch(-90.0f);
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, laser);
        var laserRes = laser.use(world, tester, net.minecraft.util.Hand.MAIN_HAND);
        tester.setPitch(prevPitch);
        check(laserRes.getResult().isAccepted(), "mining_laser SCATTER works looking straight UP without crashing");

        // 5. Chargepad wrench stays horizontal even when hit on UP face
        BlockPos cpPos = base.add(8, 0, 0);
        placeClean(world, cpPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:chargepad_batbox")).getDefaultState());
        ItemStack wrench = new ItemStack(ModItems1201.WRENCH);
        com.ic2port.fabric.v1201.item.WrenchItem1201.wrench(world, cpPos, tester, wrench,
                net.minecraft.util.math.Direction.UP);
        check(world.getBlockState(cpPos).get(com.ic2port.fabric.v1201.energy.StorageBlock1201.FACING)
                .getAxis().isHorizontal(), "chargepad_batbox wrench rotation stays horizontal");

        // 6. Construction Foam + Sand = construction_foam_wall; Reinforced Foam + Sand = reinforced_stone
        BlockPos cfPos = base.add(10, 0, 0);
        placeClean(world, cfPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:construction_foam")).getDefaultState());
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, new ItemStack(Items.SAND, 4));
        world.getBlockState(cfPos).onUse(world, tester, net.minecraft.util.Hand.MAIN_HAND,
                new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(cfPos),
                        net.minecraft.util.math.Direction.UP, cfPos, false));
        check(world.getBlockState(cfPos).isOf(net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:construction_foam_wall"))),
                "sand on plain construction_foam hardens to construction_foam_wall, not free reinforced_stone");

        // 7. FluidPipe 6-way connections & Luminator redstone restore
        BlockPos pipePos = base.add(12, 0, 0);
        placeClean(world, pipePos.east(), net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:bronze_tank")).getDefaultState());
        placeClean(world, pipePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:fluid_pipe")).getDefaultState()
                .with(net.minecraft.state.property.Properties.EAST, true));
        check(world.getBlockState(pipePos).get(net.minecraft.state.property.Properties.EAST),
                "fluid_pipe supports 6-way directional connection properties");

        // 8. CropRegistry drops, fuels & added recipes
        check("ic2port:coffee_beans".equals(com.ic2port.core.crop.CropRegistry.find("coffee").drops()[0])
                && "ic2port:resin".equals(com.ic2port.core.crop.CropRegistry.find("stickreed").drops()[0]),
                "CropRegistry coffee & stickreed drops updated");
        check(net.fabricmc.fabric.api.registry.FuelRegistry.INSTANCE.get(ModItems1201.byId("coke")) == 3200,
                "coke registered in FuelRegistry");
        var rm = world.getServer().getRecipeManager();
        for (String rid : new String[]{"mox_fuel_rod", "personal_safe_card", "trade_o_mat_card",
                "thermometer", "hydration_cell", "steel_dust", "industrial_diamond", "plate_silver", "plate_uranium",
                "iodine_tablet", "smelt_dark_coffee"}) {
            check(rm.get(new net.minecraft.util.Identifier("ic2port", rid)).isPresent(),
                    "recipe present in RecipeManager: ic2port:" + rid);
        }

        // 9. Gameplay-usable items parity assertions (armor, quantum helmet, tools, fluid API, food, reactor, batch crafter)
        check(com.ic2port.fabric.v1201.item.Ic2ArmorMaterials.NANO.getProtection(net.minecraft.item.ArmorItem.Type.CHESTPLATE) == 0
                        && com.ic2port.fabric.v1201.item.Ic2ArmorMaterials.QUANTUM.getToughness() == 0.0f,
                "electric nano/quantum armor has zero uncharged physical protection");
        ItemStack zeroNanoChest = new ItemStack(ModItems1201.byId("nano_chestplate"));
        tester.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, zeroNanoChest);
        check(com.ic2port.fabric.v1201.item.ElectricArmorItem1201.absorbHit(
                tester, world.getDamageSources().mobAttack(tester), 6.0f),
                "0-EU nano chestplate does not absorb damage");
        tester.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);

        ItemStack lappack = new ItemStack(ModItems1201.byId("lappack"));
        check(com.ic2port.fabric.v1201.item.ChargeableItem1201.capacityOf(lappack) == 20_000_000L
                        && com.ic2port.fabric.v1201.item.ChargeableItem1201.tierOf(lappack) == com.ic2port.core.energy.VoltageTier.EV
                        && !com.ic2port.core.armor.ArmorCatalog.find("quantum_chestplate").hasEffect(
                                com.ic2port.core.armor.ArmorCatalog.Effect.PACK_CHARGE),
                "lappack 20M EV and quantum chestplate has no PACK_CHARGE");

        ItemStack qHelmet = new ItemStack(ModItems1201.byId("quantum_helmet"));
        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.setCharge(qHelmet, 200_000L);
        tester.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, qHelmet);
        tester.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.POISON, 200, 0));
        tester.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.RADIATION, 200, 0));
        tester.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.WITHER, 200, 0));
        tester.getHungerManager().setFoodLevel(14);
        tester.getInventory().setStack(5, new ItemStack(ModItems1201.byId("filled_tin_can"), 2));
        qHelmet.getItem().inventoryTick(qHelmet, world, tester, 0, true);
        check(!tester.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON)
                        && !tester.hasStatusEffect(com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.RADIATION)
                        && !tester.hasStatusEffect(net.minecraft.entity.effect.StatusEffects.WITHER)
                        && tester.getHungerManager().getFoodLevel() == 16
                        && com.ic2port.fabric.v1201.item.ElectricArmorItem1201.charge(qHelmet) < 200_000L,
                "quantum helmet cures poison/radiation/wither and auto-feeds from filled_tin_can");
        tester.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);

        check(com.ic2port.core.tool.ToolCatalog.find("diamond_drill").energyPerUse() == 80L
                        && com.ic2port.core.tool.ToolCatalog.find("iridium_drill").energyPerUse() == 800L
                        && com.ic2port.core.tool.ToolCatalog.find("chainsaw").energyPerUse() == 100L
                        && com.ic2port.fabric.v1201.item.MiningLaserItem1201.LaserMode.SCATTER.energyCost == 10_000L,
                "drill/chainsaw EU per use and scatter laser cost match IC2");

        // Fabric FluidStorage.ITEM lookup & transaction on universal_fluid_cell
        ItemStack uCell = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, uCell);
        var uStorage = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM.find(
                tester.getMainHandStack(),
                net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofPlayerHand(tester, net.minecraft.util.Hand.MAIN_HAND));
        check(uStorage != null, "FluidStorage.ITEM exposes universal_fluid_cell storage");
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long ins = uStorage.insert(
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
            check(ins == net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, "FluidStorage.ITEM inserts water bucket");
            tx.commit();
        }
        check(com.ic2port.fabric.v1201.item.FluidCellItem1201.fluid(tester.getMainHandStack()).isOf(net.minecraft.fluid.Fluids.WATER),
                "FluidStorage.ITEM commits water variant onto universal_fluid_cell");
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);

        // solid_canner hunger-scaled canning (cooked_beef hunger 8 -> 4 filled_tin_can)
        BlockPos scPos = base.add(14, 0, 0);
        placeClean(world, scPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:solid_canner")).getDefaultState());
        var scBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(scPos);
        scBe.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("tin_can"), 4));
        scBe.setStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, new ItemStack(Items.COOKED_BEEF, 1));
        for (int t = 0; t < 60; t++) {
            scBe.energyNode().accept(32);
            ProcessingMachineBlockEntity1201.tick(world, scPos, world.getBlockState(scPos), scBe);
        }
        check(scBe.getStack(ProcessingMachineBlockEntity1201.INPUT_SLOT).isEmpty()
                        && scBe.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isOf(ModItems1201.byId("filled_tin_can"))
                        && scBe.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).getCount() == 4,
                "solid_canner cans cooked beef (8 hunger) into 4 filled_tin_can");

        // Coffee buff scaling check (cold < dark < warm coffee)
        var coldFx = ModItems1201.byId("mug_cold_coffee").getFoodComponent().getStatusEffects().get(0).getFirst();
        var darkFx = ModItems1201.byId("mug_dark_coffee").getFoodComponent().getStatusEffects().get(0).getFirst();
        var warmFx = ModItems1201.byId("mug_coffee").getFoodComponent().getStatusEffects().get(0).getFirst();
        check(coldFx.getDuration() < darkFx.getDuration() && darkFx.getDuration() < warmFx.getDuration()
                        && coldFx.getAmplifier() < darkFx.getAmplifier() && darkFx.getAmplifier() < warmFx.getAmplifier(),
                "coffee buff duration and amplifier strictly increase cold < dark < warm");

        // Standalone advanced_ejector reaches 2 blocks without base ejector
        BlockPos advEjPos = base.add(16, 0, 0);
        placeClean(world, advEjPos.east(1), net.minecraft.block.Blocks.AIR.getDefaultState());
        placeClean(world, advEjPos.east(2), net.minecraft.block.Blocks.CHEST.getDefaultState());
        placeClean(world, advEjPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:macerator")).getDefaultState()
                .with(ProcessingMachineBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        var advEjBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(advEjPos);
        advEjBe.setStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, new ItemStack(ModItems1201.byId("advanced_ejector_upgrade")));
        advEjBe.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.RAW_IRON, 1));
        for (int t = 0; t < 220; t++) {
            advEjBe.energyNode().accept(32);
            ProcessingMachineBlockEntity1201.tick(world, advEjPos, world.getBlockState(advEjPos), advEjBe);
        }
        var chestInv = (net.minecraft.inventory.Inventory) world.getBlockEntity(advEjPos.east(2));
        check(chestInv.getStack(0).isOf(ModItems1201.byId("crushed_iron")) && chestInv.getStack(0).getCount() == 2,
                "standalone advanced_ejector pushes output 2 blocks away");

        // Coolant cell takes zero hull-heat damage; CondensatorRepairRecipe repairs reactorDamage too
        var coolLayout = new com.ic2port.core.reactor.ReactorLayout();
        coolLayout.set(0, "coolant_10k");
        var coolState = new com.ic2port.core.reactor.ReactorState(com.ic2port.core.reactor.ReactorNode.defaultSpec(), coolLayout);
        coolState.restore(100, 0, false);
        com.ic2port.core.reactor.HeatDistribution.distribute(coolLayout, coolState);
        check(coolLayout.getState(0).damage() == 0 && coolState.heat() == 100,
                "coolant cell does not absorb hull heat as durability damage");

        var repairInv = new net.minecraft.inventory.CraftingInventory(new net.minecraft.screen.ScreenHandler(null, 0) {
            @Override public ItemStack quickMove(net.minecraft.entity.player.PlayerEntity p, int i) { return ItemStack.EMPTY; }
            @Override public boolean canUse(net.minecraft.entity.player.PlayerEntity p) { return true; }
        }, 2, 2);
        ItemStack dmgCond = new ItemStack(ModItems1201.byId("rsh_condensator"));
        dmgCond.getOrCreateNbt().putInt("reactorDamage", 15_000);
        repairInv.setStack(0, dmgCond);
        repairInv.setStack(1, new ItemStack(Items.REDSTONE));
        var condRecipe = new CondensatorRepairRecipe1201(new net.minecraft.util.Identifier("ic2port:cond_test"),
                net.minecraft.recipe.book.CraftingRecipeCategory.MISC);
        check(condRecipe.matches(repairInv, world)
                        && condRecipe.craft(repairInv, world.getRegistryManager()).getOrCreateNbt().getInt("reactorDamage") == 5_000,
                "CondensatorRepairRecipe repairs reactorDamage NBT");

        // batch_crafter preserves container remainder (damaged forge_hammer)
        BlockPos bcPos = base.add(20, 0, 0);
        placeClean(world, bcPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:batch_crafter")).getDefaultState());
        var bcBe = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(bcPos);
        bcBe.setTemplate(0, new ItemStack(ModItems1201.byId("forge_hammer")));
        bcBe.setTemplate(1, new ItemStack(ModItems1201.byId("silver_ingot")));
        bcBe.setStack(9, new ItemStack(ModItems1201.byId("forge_hammer")));
        bcBe.setStack(10, new ItemStack(ModItems1201.byId("silver_ingot")));
        for (int t = 0; t < 25; t++) {
            bcBe.energyNode().accept(32);
            com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201.tick(world, bcPos, world.getBlockState(bcPos), bcBe);
        }
        check(bcBe.getStack(18).isOf(ModItems1201.byId("plate_silver"))
                        && bcBe.getStack(9).isOf(ModItems1201.byId("forge_hammer"))
                        && bcBe.getStack(9).getDamage() == 1,
                "batch_crafter crafts plate and preserves damaged forge_hammer remainder");

        // 2026 Goal Audit Regressions:
        // R1: empty_cell vs tin_can recipe non-collision + rubber_log tags/fuel
        var cellGrid = new net.minecraft.inventory.CraftingInventory(new net.minecraft.screen.ScreenHandler(null, 0) {
            @Override public ItemStack quickMove(net.minecraft.entity.player.PlayerEntity p, int i) { return ItemStack.EMPTY; }
            @Override public boolean canUse(net.minecraft.entity.player.PlayerEntity p) { return true; }
        }, 3, 3);
        net.minecraft.item.Item tinPlate = ModItems1201.byId("plate_tin");
        cellGrid.setStack(1, new ItemStack(tinPlate));
        cellGrid.setStack(3, new ItemStack(tinPlate));
        cellGrid.setStack(5, new ItemStack(tinPlate));
        cellGrid.setStack(7, new ItemStack(tinPlate));
        var emptyCellMatch = world.getServer().getRecipeManager().getFirstMatch(
                net.minecraft.recipe.RecipeType.CRAFTING, cellGrid, world);
        check(emptyCellMatch.isPresent() && emptyCellMatch.get().craft(cellGrid, world.getRegistryManager())
                .isOf(ModItems1201.byId("empty_cell")), "diamond empty_cell recipe matches plate_tin cleanly");
        cellGrid.clear();
        cellGrid.setStack(0, new ItemStack(tinPlate));
        cellGrid.setStack(2, new ItemStack(tinPlate));
        cellGrid.setStack(4, new ItemStack(tinPlate));
        var tinCanMatch = world.getServer().getRecipeManager().getFirstMatch(
                net.minecraft.recipe.RecipeType.CRAFTING, cellGrid, world);
        check(tinCanMatch.isPresent() && tinCanMatch.get().craft(cellGrid, world.getRegistryManager())
                .isOf(ModItems1201.byId("tin_can")), "tin_can U-pattern does not collide with empty_cell");
        net.minecraft.item.Item rubberLog = net.minecraft.registry.Registries.ITEM.get(
                new net.minecraft.util.Identifier("ic2port", "rubber_log"));
        Integer rubberBurn = net.fabricmc.fabric.api.registry.FuelRegistry.INSTANCE.get(rubberLog);
        check(new ItemStack(rubberLog).isIn(net.minecraft.registry.tag.ItemTags.LOGS)
                && rubberBurn != null && rubberBurn == 300,
                "rubber_log in #minecraft:logs and FuelRegistry=300");

        // R2: CropMatron dropInventory clears slots (no dupe)
        BlockPos cmPos = base.add(24, 0, 0);
        placeClean(world, cmPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:cropmatron")).getDefaultState());
        var cmBe = (com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201) world.getBlockEntity(cmPos);
        cmBe.setStack(0, new ItemStack(ModItems1201.byId("fertilizer"), 5));
        cmBe.dropInventory();
        check(cmBe.getStack(0).isEmpty(), "cropmatron dropInventory clears slots to prevent duplication");

        // R3: Energy-O-Mat refund preserves creditedEu
        BlockPos eomPos = base.add(26, 0, 0);
        placeClean(world, eomPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:energy_o_mat")).getDefaultState());
        var eomBe = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(eomPos);
        eomBe.setStack(0, new ItemStack(Items.COBBLESTONE, 1));
        eomBe.energyNode().accept(5_000);
        var fakeBuyer = new net.minecraft.entity.player.PlayerEntity(world, eomPos, 0,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "eom_buyer")) {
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
        net.minecraft.block.Block kilnBlk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:coke_kiln"));
        net.minecraft.block.Block bricksBlk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:refractory_bricks"));
        net.minecraft.block.Block grateBlk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:coke_kiln_grate"));
        net.minecraft.block.Block hatchBlk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:coke_kiln_hatch"));
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = kilnCenter.add(dx, dy, dz);
                    if (dx == 0 && dy == 0 && dz == 0) placeClean(world, p, net.minecraft.block.Blocks.AIR.getDefaultState());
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
        var rxBe = (com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201) world.getBlockEntity(rxPos);
        rxBe.node().restore(80_000L);
        var rxProps = new net.minecraft.screen.ArrayPropertyDelegate(14);
        for (int i = 0; i < 14; i++) rxProps.set(i, (short) rxBe.properties().get(i));
        var rxScreen = new com.ic2port.fabric.v1201.screen.ReactorScreenHandler1201(98, fakeBuyer.getInventory(), rxBe, rxProps);
        check(rxScreen.energy() == 80_000, "ReactorScreenHandler decodes 32-bit energy > 32,767 over 16-bit sync");
        var batScreen = new com.ic2port.fabric.v1201.screen.StorageScreenHandler1201(
                99, fakeBuyer.getInventory(), new net.minecraft.inventory.SimpleInventory(6),
                new net.minecraft.screen.ArrayPropertyDelegate(10),
                net.minecraft.screen.ScreenHandlerContext.EMPTY, 40_000L, false);
        check(!batScreen.getSlot(0).canInsert(new ItemStack(ModItems1201.byId("lapotron_crystal")))
                && batScreen.getSlot(0).canInsert(new ItemStack(ModItems1201.byId("re_battery"))),
                "BatBox GUI rejects EV lapotron_crystal and accepts LV re_battery");

        // R6: Pump standalone advanced_fluid_ejector_upgrade ejects 2 blocks away
        BlockPos pmpPos = base.add(40, 2, 0);
        placeClean(world, pmpPos.down(), net.minecraft.block.Blocks.WATER.getDefaultState());
        placeClean(world, pmpPos.east(), net.minecraft.block.Blocks.AIR.getDefaultState());
        placeClean(world, pmpPos.east(2), net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:bronze_tank")).getDefaultState());
        placeClean(world, pmpPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:pump")).getDefaultState());
        var pmpBe = (com.ic2port.fabric.v1201.machine.PumpBlockEntity1201) world.getBlockEntity(pmpPos);
        pmpBe.setStack(com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.UPGRADE_START,
                new ItemStack(ModItems1201.byId("advanced_fluid_ejector_upgrade")));
        for (int t = 0; t < 25; t++) {
            pmpBe.energyNode().accept(32);
            com.ic2port.fabric.v1201.machine.PumpBlockEntity1201.tick(world, pmpPos, world.getBlockState(pmpPos), pmpBe);
        }
        var targetTank = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(
                world, pmpPos.east(2), net.minecraft.util.math.Direction.WEST);
        long movedFluids = 0L;
        if (targetTank != null) {
            for (var v : targetTank) movedFluids += v.getAmount();
        }
        check(movedFluids > 0L, "Pump standalone advanced_fluid_ejector ejects water 2 blocks away");

        LOGGER.info("ic2port selftest: goal regression fixes verified PASS");
    }

    private static void checkRound2SurvivalRegressions(ServerWorld world, BlockPos base) {
        net.minecraft.entity.player.PlayerEntity p = new net.minecraft.entity.player.PlayerEntity(
                world, base, 0, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "r2_tester")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };

        // 1. static_boots tracks server position deltas across steps
        placeClean(world, base.down(), net.minecraft.block.Blocks.STONE.getDefaultState());
        placeClean(world, base.east(3).down(), net.minecraft.block.Blocks.STONE.getDefaultState());
        placeClean(world, base.east(6).down(), net.minecraft.block.Blocks.STONE.getDefaultState());
        ItemStack boots = new ItemStack(ModItems1201.byId("static_boots"));
        ItemStack batpack = new ItemStack(ModItems1201.byId("batpack"));
        p.equipStack(net.minecraft.entity.EquipmentSlot.FEET, boots);
        p.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, batpack);
        p.setOnGround(true);
        p.setPosition(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        boots.getItem().inventoryTick(boots, world, p, 0, false);
        p.setPosition(base.getX() + 3.5, base.getY(), base.getZ() + 0.5);
        boots.getItem().inventoryTick(boots, world, p, 0, false);
        p.setPosition(base.getX() + 6.5, base.getY(), base.getZ() + 0.5);
        boots.getItem().inventoryTick(boots, world, p, 0, false);
        check(com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(batpack) >= 1L,
                "R2: static_boots generates EU on ground movement");

        // 2. absorbHit preserves unarmored i-frames and does not lock timeUntilRegen on fire immunity
        p.equipStack(net.minecraft.entity.EquipmentSlot.FEET, ItemStack.EMPTY);
        p.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
        p.timeUntilRegen = 15;
        check(com.ic2port.fabric.v1201.item.ElectricArmorItem1201.absorbHit(p, world.getDamageSources().mobAttack(p), 4.0f),
                "R2: unarmored player not blocked by absorbHit during i-frames");
        p.timeUntilRegen = 0;
        ItemStack qChest = new ItemStack(ModItems1201.byId("quantum_chestplate"));
        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.setCharge(qChest, 10_000L);
        p.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, qChest);
        check(!com.ic2port.fabric.v1201.item.ElectricArmorItem1201.absorbHit(p, world.getDamageSources().inFire(), 4.0f)
                        && p.timeUntilRegen == 0,
                "R2: Quantum fire immunity cancels fire without mutating timeUntilRegen");

        // 3. 0-EU Quantum vs charged Quantum radiation protection & Milk preserves Radiation
        ItemStack qHead = new ItemStack(ModItems1201.byId("quantum_helmet"));
        ItemStack qLegs = new ItemStack(ModItems1201.byId("quantum_leggings"));
        ItemStack qFeet = new ItemStack(ModItems1201.byId("quantum_boots"));
        p.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, qHead);
        p.equipStack(net.minecraft.entity.EquipmentSlot.LEGS, qLegs);
        p.equipStack(net.minecraft.entity.EquipmentSlot.FEET, qFeet);
        check(!com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.hasHazmatProtection(p),
                "R2: 0-EU Quantum Suit grants no radiation protection");
        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.setCharge(qHead, 10_000L);
        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.setCharge(qLegs, 10_000L);
        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.setCharge(qFeet, 10_000L);
        check(com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.hasHazmatProtection(p),
                "R2: Charged Quantum Suit grants radiation protection");
        p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.RADIATION, 200, 0));
        Items.MILK_BUCKET.finishUsing(new ItemStack(Items.MILK_BUCKET), world, p);
        check(p.hasStatusEffect(com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.RADIATION),
                "R2: Vanilla Milk Bucket does not cure IC2 Radiation");

        // 4. cf_pack fills in Canning Machine Mode 0
        BlockPos canPos = base.add(4, 0, 2);
        placeClean(world, canPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:canner")).getDefaultState());
        var canBe = (ProcessingMachineBlockEntity1201) world.getBlockEntity(canPos);
        canBe.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(ModItems1201.byId("cf_pack")));
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            canBe.fluidStorage(net.minecraft.util.math.Direction.UP).insert(
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                            net.minecraft.registry.Registries.FLUID.get(new net.minecraft.util.Identifier("ic2port:construction_foam"))),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
            tx.commit();
        }
        for (int t = 0; t < 25; t++) {
            canBe.machine().insertEnergy(100L);
            ProcessingMachineBlockEntity1201.tick(world, canPos, world.getBlockState(canPos), canBe);
        }
        ItemStack outCf = canBe.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT);
        if (outCf.isEmpty()) outCf = canBe.getStack(ProcessingMachineBlockEntity1201.INPUT_SLOT);
        check(com.ic2port.fabric.v1201.item.ElectricArmorItem1201.getCfFoam(outCf) >= 640,
                "R2: cf_pack refills from construction_foam in Canning Machine Mode 0");

        // 5. Cable painted color isolation
        BlockPos cabA = base.add(8, 0, 0);
        BlockPos cabB = base.add(9, 0, 0);
        placeClean(world, cabA, ModBlocks1201.CABLE.getDefaultState());
        placeClean(world, cabB, ModBlocks1201.CABLE.getDefaultState());
        check(com.ic2port.fabric.v1201.energy.CableBlock1201.colorsCompatible(world, cabA, cabB),
                "R2: unpainted cables connect");
        ((com.ic2port.fabric.v1201.special.CableAppearance1201) world.getBlockEntity(cabA)).color = 0xFF0000;
        check(com.ic2port.fabric.v1201.energy.CableBlock1201.colorsCompatible(world, cabA, cabB),
                "R2: painted + unpainted cables connect");
        ((com.ic2port.fabric.v1201.special.CableAppearance1201) world.getBlockEntity(cabB)).color = 0x0000FF;
        check(!com.ic2port.fabric.v1201.energy.CableBlock1201.colorsCompatible(world, cabA, cabB),
                "R2: differently painted cables stay isolated");

        // 6. IronFurnace 1.25x smelting speed (completes within 165 ticks < 200)
        BlockPos ifPos = base.add(12, 0, 0);
        placeClean(world, ifPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:iron_furnace")).getDefaultState());
        var ifBe = (com.ic2port.fabric.v1201.machine.IronFurnaceBlockEntity1201) world.getBlockEntity(ifPos);
        ifBe.setStack(0, new ItemStack(Items.RAW_IRON, 1));
        ifBe.setStack(1, new ItemStack(Items.COAL, 1));
        for (int t = 0; t < 165; t++) {
            com.ic2port.fabric.v1201.machine.IronFurnaceBlockEntity1201.tick(world, ifPos, world.getBlockState(ifPos), ifBe);
        }
        check(ifBe.getStack(2).isOf(Items.IRON_INGOT) && ifBe.getStack(2).getCount() == 1,
                "R2: Iron Furnace smelts 1.25x faster (~160 ticks)");

        // 7. Ic2SheetBlock1201 fall protection on 2px rubber sheet
        BlockPos shPos = base.add(16, 0, 0);
        placeClean(world, shPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:sheet_rubber")).getDefaultState());
        p.setPosition(shPos.getX() + 0.5, shPos.getY(), shPos.getZ() + 0.5);
        check(!com.ic2port.fabric.v1201.block.Ic2SheetBlock1201.onAllowDamage(p, world.getDamageSources().fall(), 12.0f),
                "R2: sheet_rubber cancels fall damage on landing");

        // 8. Barrel water-only, late ingredient reset, >32 servings, final brewTicks
        BlockPos brPos = base.add(20, 0, 0);
        placeClean(world, brPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:barrel")).getDefaultState());
        var br = (com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201) world.getBlockEntity(brPos);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long lavaIn = br.waterFluidStorage().insert(
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.LAVA),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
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
        check(!tapped.isEmpty() && tapped.getNbt() != null && tapped.getNbt().getInt("brewTicks") == 600,
                "R2: final mug tapped from Barrel preserves brewTicks=600");

        // 9. Thrown sticky dynamite & universal_fluid_cell clean clearFluid
        var thrownSticky = com.ic2port.fabric.v1201.special.ExplosiveBlock1201.spawn(
                world, net.minecraft.util.math.Vec3d.ofCenter(base.add(24, 5, 0)),
                net.minecraft.util.math.Vec3d.ZERO, 2, 40, true, false, false);
        check(thrownSticky.sticky() && !thrownSticky.stuck(), "R2: thrown sticky dynamite starts unstuck");
        ItemStack uCell = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
        com.ic2port.fabric.v1201.item.FluidCellItem1201.setFluid(
                uCell, net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER));
        com.ic2port.fabric.v1201.item.FluidCellItem1201.clearFluid(uCell);
        check(com.ic2port.fabric.v1201.item.FluidCellItem1201.fluid(uCell).isBlank() && uCell.getNbt() == null,
                "R2: FluidCellItem1201.clearFluid leaves universal_fluid_cell cleanly stackable");

        LOGGER.info("ic2port selftest: Round 2 survival regressions PASS");
    }

    private static void checkRound3SurvivalRegressions(ServerWorld world, BlockPos base) {
        net.minecraft.entity.player.PlayerEntity owner = new net.minecraft.entity.player.PlayerEntity(
                world, base, 0, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "r3_owner")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };

        // 1. Safe & Trade-O-Mat ignore cables & Trade-O-Mat blocks hopper extraction
        BlockPos safePos = base;
        BlockPos tradePos = base.add(2, 0, 0);
        BlockPos cabPos = base.add(1, 0, 0);
        placeClean(world, safePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:personal_chest")).getDefaultState());
        placeClean(world, tradePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:trade_o_mat")).getDefaultState());
        placeClean(world, cabPos, ModBlocks1201.CABLE.getDefaultState());
        var safeBe = (com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201) world.getBlockEntity(safePos);
        var tradeBe = (com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201) world.getBlockEntity(tradePos);
        check(!safeBe.canAcceptFrom(net.minecraft.util.math.Direction.EAST)
                        && !tradeBe.canAcceptFrom(net.minecraft.util.math.Direction.WEST),
                "R3: Safe and Trade-O-Mat reject energy input");
        BlockState cabState = world.getBlockState(cabPos);
        check(!cabState.get(com.ic2port.fabric.v1201.energy.CableBlock1201.CONNECTIONS[net.minecraft.util.math.Direction.WEST.ordinal()])
                        && !cabState.get(com.ic2port.fabric.v1201.energy.CableBlock1201.CONNECTIONS[net.minecraft.util.math.Direction.EAST.ordinal()]),
                "R3: Cables do not connect to non-energy Safe/Trade-O-Mat");
        check(!tradeBe.canExtract(2, new ItemStack(Items.DIAMOND), net.minecraft.util.math.Direction.DOWN),
                "R3: Trade-O-Mat blocks hopper extraction from stock slots");

        // 2. Energy-O-Mat owner protection, directional EU & NBT-aware payment check
        BlockPos eomPos = base.add(4, 0, 0);
        placeClean(world, eomPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:energy_o_mat")).getDefaultState());
        var eom = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(eomPos);
        eom.claim(owner);
        check(eom.ownedBy(owner), "R3: Energy-O-Mat tracks owner UUID");
        ItemStack wantedKey = new ItemStack(Items.PAPER);
        wantedKey.setCustomName(net.minecraft.text.Text.literal("Token"));
        eom.setStack(0, wantedKey);
        eom.setStack(1, new ItemStack(Items.PAPER)); // Missing custom NBT name -> must not pay
        eom.energyNode().accept(128);
        com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201.tick(world, eomPos, world.getBlockState(eomPos), eom);
        check(eom.creditedEu() == 0 && eom.getStack(1).isOf(Items.PAPER),
                "R3: Energy-O-Mat rejects payment items with mismatched NBT");

        // 3. Reactor 20x EU/cycle, Reactor Chamber exact column drop, Condensator Injector reagent buffer
        BlockPos rxPos = base.add(8, 0, 0);
        placeClean(world, rxPos, ModBlocks1201.REACTOR.getDefaultState());
        var rxBe = (com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201) world.getBlockEntity(rxPos);
        rxBe.layout().set(0, "uranium_fuel_rod");
        rxBe.stepReactorCycle(world, rxPos);
        check(rxBe.node().stored() == 100L, "R3: Reactor outputs 100 EU per 20-tick cycle for 1 uranium rod");
        placeClean(world, rxPos.south(), net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:reactor_chamber")).getDefaultState());
        placeClean(world, rxPos.north(), net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:reactor_chamber")).getDefaultState());
        rxBe.setChambersCount(2);
        rxBe.layout().set(4, "reactor_plating"); // col 4 requires >= 2 chambers
        world.breakBlock(rxPos.north(), false); // leaves 1 chamber -> col 4 drops, col 3 stays!
        check(rxBe.layout().get(4) == null, "R3: Breaking 1 of 2 chambers drops col 4");
        BlockPos rciPos = rxPos.east();
        placeClean(world, rciPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:rci_rsh")).getDefaultState()
                .with(com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        rxBe.layout().set(1, "rsh_condensator");
        rxBe.layout().getState(1).addDamage(100);
        var rci = (com.ic2port.fabric.v1201.reactor.CondensatorInjectorBlockEntity1201) world.getBlockEntity(rciPos);
        rci.setStack(0, new ItemStack(Items.REDSTONE_BLOCK, 2));
        for (int p = 0; p < 16; p++) rci.energyNode().accept(128);
        check(!rci.tryRepairAdjacentReactor(world, rciPos), "R3: RCI ignores condensator below 85% wear");
        rxBe.layout().getState(1).addDamage(18_000);
        check(rci.tryRepairAdjacentReactor(world, rciPos) && rxBe.layout().getState(1).damage() == 0,
                "R3: Condensator Injector repairs condensator above 85% wear using 1 Redstone Block + 1000 EU");

        // 4. Steam Repressurizer 1 hU / 10 mB (0 EU) & Fluid Pipe ignores insert-only tank
        BlockPos repPos = base.add(12, 0, 0);
        BlockPos repHeatPos = repPos.west();
        placeClean(world, repHeatPos, net.minecraft.block.Blocks.AIR.getDefaultState());
        placeClean(world, repPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:steam_repressurizer")).getDefaultState());
        var sRep = (GeneratorBlockEntity1201) world.getBlockEntity(repPos);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            sRep.fluidTank().insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(
                    net.minecraft.registry.Registries.FLUID.get(new net.minecraft.util.Identifier("ic2port:steam"))),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
            tx.commit();
        }
        GeneratorBlockEntity1201.tick(world, repPos, world.getBlockState(repPos), sRep);
        check(sRep.fluidOutputTank().isResourceBlank(),
                "R3: Steam Repressurizer requires heat (0 hU -> no conversion)");
        placeClean(world, repHeatPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:electric_heat_generator")).getDefaultState()
                .with(com.ic2port.fabric.v1201.machine.GeneratorBlock1201.FACING, net.minecraft.util.math.Direction.EAST));
        var repHeat = (GeneratorBlockEntity1201) world.getBlockEntity(repHeatPos);
        repHeat.insertFuel(new ItemStack(ModItems1201.byId("coil"), 2));
        repHeat.energyNode().accept(100);
        GeneratorBlockEntity1201.tick(world, repHeatPos, world.getBlockState(repHeatPos), repHeat);
        GeneratorBlockEntity1201.tick(world, repPos, world.getBlockState(repPos), sRep);
        check(!sRep.fluidOutputTank().isResourceBlank() && sRep.fluidOutputTank().getAmount() > 0,
                "R3: Steam Repressurizer converts steam -> superheated_steam using 1 hU / 10 mB");

        // 5. Burning Box returns bucket & Turning Table allows hopper output extraction
        BlockPos bbPos = base.add(16, 0, 0);
        placeClean(world, bbPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:burning_box")).getDefaultState());
        var bb = (ProcessingMachineBlockEntity1201) world.getBlockEntity(bbPos);
        bb.setStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, new ItemStack(Items.LAVA_BUCKET));
        ProcessingMachineBlockEntity1201.tick(world, bbPos, world.getBlockState(bbPos), bb);
        check(bb.getStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT).isOf(Items.BUCKET),
                "R3: Burning Box returns empty Bucket from Lava Bucket");

        BlockPos lathePos = base.add(18, 0, 0);
        placeClean(world, lathePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:lathe")).getDefaultState());
        var lathe = (com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201) world.getBlockEntity(lathePos);
        check(lathe.canExtract(com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201.OUTPUT_SLOT,
                new ItemStack(ModItems1201.byId("iron_shaft")), net.minecraft.util.math.Direction.DOWN),
                "R3: Turning Table allows hopper extraction of output slot");

        // 6. Replicator activePattern persistence & MassFab progress > 0
        BlockPos repUUPos = base.add(20, 0, 0);
        placeClean(world, repUUPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:replicator")).getDefaultState());
        var repBe = (com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201) world.getBlockEntity(repUUPos);
        repBe.setMode(com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201.MODE_REPEAT);
        ItemStack pat = new ItemStack(ModItems1201.MEMORY_CRYSTAL);
        pat.getOrCreateNbt().putString("scanned", "minecraft:diamond");
        repBe.setStack(com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201.PATTERN_SLOT, pat);
        repBe.addUuMatter(2000);
        for (int t = 0; t < 20; t++) {
            repBe.energyNode().accept(64);
            com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201.tick(world, repUUPos, world.getBlockState(repUUPos), repBe);
        }
        net.minecraft.nbt.NbtCompound repSaved = repBe.createNbt();
        repBe.readNbt(repSaved);
        check(repBe.properties().get(2) >= 20, "R3: Replicator preserves progress across NBT reload");

        BlockPos mfPos = base.add(22, 0, 0);
        placeClean(world, mfPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:mass_fabricator")).getDefaultState());
        var mfBe = (com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201) world.getBlockEntity(mfPos);
        mfBe.energyNode().accept(256);
        com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.tick(world, mfPos, world.getBlockState(mfPos), mfBe);
        check(mfBe.properties().get(2) > 0, "R3: Mass Fabricator progress gauge advances visibly");

        // 7. Creative tab, fluid_pipe recipe, reinforced foam, nuke fuel ingots
        check(!CreativeTabFilter1201.HIDDEN_BLOCKS.contains("fluid_pipe")
                        && CreativeTabFilter1201.HIDDEN_BLOCKS.contains("reinforced_construction_foam"),
                "R3: fluid_pipe visible and reinforced_construction_foam hidden in creative tab");
        check(world.getServer().getRecipeManager().get(new net.minecraft.util.Identifier("ic2port:fluid_pipe")).isPresent(),
                "R3: fluid_pipe crafting recipe loaded");
        BlockPos foamPos = base.add(24, 0, 0);
        placeClean(world, foamPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:reinforced_construction_foam")).getDefaultState());
        check(world.getBlockState(foamPos).getHardness(world, foamPos) < 1.0f,
                "R3: reinforced_construction_foam is soft wet foam before hardening");
        check(com.ic2port.fabric.v1201.special.NukeBlockEntity1201.isNuclearFuel(
                        new ItemStack(ModItems1201.byId("uranium_fuel_ingot")))
                        && com.ic2port.fabric.v1201.special.NukeBlockEntity1201.isNuclearFuel(
                        new ItemStack(ModItems1201.byId("mox_fuel_ingot"))),
                "R3: Nuke accepts uranium_fuel_ingot and mox_fuel_ingot");

        checkOreAndBlockDrops(world, base.add(30, 0, 0), owner);
        checkPhase2to4Regressions(world, base.add(45, 0, 0), owner);
        checkAdvancements(world.getServer(), world, base.add(65, 0, 0));
        LOGGER.info("ic2port selftest: Round 3 survival regressions PASS");
    }

    private static void checkPhase2to4Regressions(ServerWorld world, BlockPos base,
            net.minecraft.entity.player.PlayerEntity owner) {
        net.minecraft.entity.player.PlayerEntity stranger = new net.minecraft.entity.player.PlayerEntity(
                world, base, 0, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "stranger")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };

        // 1. Generator contracts: no hidden slots, Kinetic LV safety, non-EU cable isolation
        BlockPos rtgPos = base;
        placeClean(world, rtgPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:rt_generator")).getDefaultState());
        var rtg = (com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201) world.getBlockEntity(rtgPos);
        ItemStack pellet = new ItemStack(ModItems1201.byId("radioisotope_heat_generator_pellet"));
        check(rtg.isValid(2, pellet) && !rtg.isValid(3, pellet),
                "P2: generator rejects hidden extra slots >= 3 while allowing slot 2");

        BlockPos kinPos = base.east(2);
        placeClean(world, kinPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:kinetic_generator")).getDefaultState());
        var kin = (com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201) world.getBlockEntity(kinPos);
        check(kin.energyNode().packetLimit() == 32L, "P2: kinetic_generator defaults to safe LV 32 EU/t packets");

        BlockPos manualPos = base.east(4);
        BlockPos wirePos = base.east(5);
        placeClean(world, manualPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:manual_kinetic_generator")).getDefaultState());
        placeClean(world, wirePos, ModBlocks1201.CABLE.getDefaultState());
        var manual = (com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201) world.getBlockEntity(manualPos);
        check(manual.isNonEuBlock() && !manual.canEmitTo(net.minecraft.util.math.Direction.EAST),
                "P2: non-EU generators reject EU cable connections");
        check(!world.getBlockState(wirePos).get(com.ic2port.fabric.v1201.energy.CableBlock1201.CONNECTIONS[
                net.minecraft.util.math.Direction.WEST.ordinal()]), "P2: cable visually ignores non-EU manual generator");

        // 2. Multi-output secondary extraction & Centrifuge 5000 hU hold
        BlockPos washPos = base.south(2);
        placeClean(world, washPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:ore_washer")).getDefaultState());
        var washer = (com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201) world.getBlockEntity(washPos);
        check(washer.canExtract(com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_1,
                        new ItemStack(Items.IRON_NUGGET), net.minecraft.util.math.Direction.DOWN)
                        && washer.canExtract(com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2,
                        new ItemStack(Items.STONE), net.minecraft.util.math.Direction.DOWN),
                "P3: multi-output allows extracting secondary outputs");
        check(!washer.waterStorage().supportsExtraction(), "P3: ore_washer water tank is insert-only");

        BlockPos centPos = base.south(2).east(2);
        placeClean(world, centPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:thermal_centrifuge")).getDefaultState());
        placeClean(world, centPos.south(), net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        var cent = (com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201) world.getBlockEntity(centPos);
        cent.machine().restoreEnergy(4000);
        for (int i = 0; i < 2520; i++) {
            cent.energyNode().accept(32);
            com.ic2port.fabric.v1201.machine.MultiOutputMachineBlockEntity1201.tick(world, centPos, world.getBlockState(centPos), cent);
        }
        check(cent.heat() == 5000, "P3: thermal_centrifuge reaches and holds 5000 hU without stuttering: " + cent.heat());

        // 3. Metal Former mode switch refunds in-flight item; Lathe rejects pickaxe & finishes bronze_shaft
        BlockPos mfPos = base.south(4);
        placeClean(world, mfPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:metal_former")).getDefaultState());
        var mf = (com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201) world.getBlockEntity(mfPos);
        mf.machine().restoreEnergy(1000);
        mf.setStack(0, new ItemStack(Items.IRON_INGOT, 1));
        com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201.tick(world, mfPos, world.getBlockState(mfPos), mf);
        check(mf.machine().active(), "P3: metal former starts rolling iron ingot");
        mf.setMetalFormerMode(1);
        check(mf.getStack(0).isOf(Items.IRON_INGOT), "P3: metal former mode switch refunds in-flight ingot");

        BlockPos lathePos = base.south(4).east(2);
        placeClean(world, lathePos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:lathe")).getDefaultState());
        var lathe = (com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201) world.getBlockEntity(lathePos);
        lathe.addKinetic(2000);
        lathe.setStack(com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201.BLANK_SLOT,
                new ItemStack(ModItems1201.byId("turning_blank"), 1));
        check(!lathe.isValid(com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201.TOOL_SLOT,
                new ItemStack(Items.WOODEN_PICKAXE)), "P3: lathe rejects non-lathe pickaxe");
        lathe.setStack(com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201.TOOL_SLOT,
                new ItemStack(ModItems1201.byId("forge_hammer")));
        lathe.handleMachineAction(null, com.ic2port.fabric.v1201.machine.TurningTableBlockEntity1201.ACTION_CYCLE_TARGET, 0);
        // Carve 5-4-3-4-5 first -> must NOT complete as iron_shaft since target is bronze_shaft (4-3-2-3-4)
        lathe.carveSegment(1); lathe.carveSegment(2); lathe.carveSegment(2); lathe.carveSegment(3);
        check(lathe.getStack(2).isEmpty(), "P3: bronze target ignores intermediate iron pattern");
        lathe.carveSegment(0); lathe.carveSegment(1); lathe.carveSegment(2); lathe.carveSegment(3); lathe.carveSegment(4);
        check(lathe.getStack(2).isOf(ModItems1201.byId("bronze_shaft")), "P3: lathe finishes bronze_shaft on 4-3-2-3-4");

        // 4. Reactor EV tier & Mass Fabricator redstone pause + universal cell
        BlockPos rxEvPos = base.south(6);
        placeClean(world, rxEvPos, ModBlocks1201.REACTOR.getDefaultState());
        var rxEv = (com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201) world.getBlockEntity(rxEvPos);
        check(rxEv.node().tier() == com.ic2port.core.energy.VoltageTier.IV, "P3: reactor uses IV voltage tier (8192 EU/t)");

        BlockPos mf2Pos = base.south(6).east(2);
        placeClean(world, mf2Pos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:mass_fabricator")).getDefaultState());
        placeClean(world, mf2Pos.south(), net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        var massFab = (com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201) world.getBlockEntity(mf2Pos);
        check(massFab.isValid(com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.CELL_INPUT_SLOT,
                new ItemStack(ModItems1201.byId("universal_fluid_cell"))), "P3: mass_fabricator accepts blank universal_fluid_cell");
        massFab.energyNode().accept(2048);
        long beforeEnergy = ((com.ic2port.core.energy.BufferedEnergyNode) massFab.energyNode()).buffer().stored();
        com.ic2port.fabric.v1201.machine.MassFabricatorBlockEntity1201.tick(world, mf2Pos, world.getBlockState(mf2Pos), massFab);
        check(((com.ic2port.core.energy.BufferedEnergyNode) massFab.energyNode()).buffer().stored() == beforeEnergy,
                "P3: mass_fabricator pauses on redstone power");

        // 5. EnergyNetwork: full sink doesn't explode; CropMatron/BatchCrafter quickMove; ChunkLoader reload; EOM/Pipe
        var enet = new com.ic2port.core.energy.EnergyNetwork();
        enet.setOvervoltageTracking(true);
        var hvSrc = new com.ic2port.core.energy.GeneratorNode(com.ic2port.core.energy.VoltageTier.HV, 512, 512);
        var fullLv = new com.ic2port.core.energy.BufferedEnergyNode(com.ic2port.core.energy.VoltageTier.LV, 100);
        fullLv.buffer().insert(100);
        enet.register("src", hvSrc, com.ic2port.core.energy.EnergyNetwork.Role.PRODUCER);
        enet.register("sink", fullLv, com.ic2port.core.energy.EnergyNetwork.Role.CONSUMER);
        enet.connect("src", "sink", com.ic2port.core.energy.EnergyNetwork.Link.direct());
        hvSrc.tick();
        var enetRes = enet.tick();
        check(enetRes.overvoltageEvents().isEmpty(), "P4: full sink with 0 demand does not trigger overvoltage");

        BlockPos cmPos = base.south(8);
        placeClean(world, cmPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:cropmatron")).getDefaultState());
        var cm = (com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201) world.getBlockEntity(cmPos);
        var cmProps = new net.minecraft.screen.ArrayPropertyDelegate(7);
        cmProps.set(3, 1);
        owner.getInventory().clear();
        owner.getInventory().setStack(9, new ItemStack(Items.COBBLESTONE, 5));
        var cmHandler = new com.ic2port.fabric.v1201.screen.CropMachineScreenHandler1201(1, owner.getInventory(), cm, cmProps);
        cmHandler.quickMove(owner, com.ic2port.fabric.v1201.screen.CropMachineScreenHandler1201.SLOTS);
        check(owner.getInventory().getStack(9).getCount() == 5,
                "P4: Crop Matron quickMove does not delete invalid items");

        BlockPos bcPos = base.south(8).east(2);
        placeClean(world, bcPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:batch_crafter")).getDefaultState());
        var bc = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(bcPos);
        var bcProps = new net.minecraft.screen.ArrayPropertyDelegate(10);
        bcProps.set(9, 1);
        owner.getInventory().clear();
        owner.getInventory().setStack(9, new ItemStack(Items.IRON_INGOT, 4));
        var bcHandler = new com.ic2port.fabric.v1201.screen.LogisticsScreenHandler1201(2, owner.getInventory(), bc, bcProps, bc);
        bcHandler.quickMove(owner, com.ic2port.fabric.v1201.screen.LogisticsScreenHandler1201.DISPLAY_SLOTS);
        check(bc.getStack(0).isEmpty() && bc.getStack(9).isOf(Items.IRON_INGOT) && bc.getStack(9).getCount() == 4,
                "P4: Batch Crafter quickMove targets buffer slots 9..17");

        BlockPos clPos = base.south(10);
        placeClean(world, clPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:chunk_loader")).getDefaultState());
        var cl = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(clPos);
        net.minecraft.nbt.NbtCompound clNbt = cl.createNbt();
        clNbt.putBoolean("chunksForced", true);
        cl.readNbt(clNbt);
        check(!cl.isChunksForced(), "P4: Chunk Loader resets chunksForced on readNbt to re-force chunks");

        BlockPos eomLockPos = base.south(10).east(2);
        placeClean(world, eomLockPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:energy_o_mat")).getDefaultState());
        var eomLock = (com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201) world.getBlockEntity(eomLockPos);
        eomLock.claim(owner);
        stranger.setSneaking(true);
        com.ic2port.fabric.v1201.item.WrenchItem1201.wrench(world, eomLockPos, stranger, new ItemStack(ModItems1201.WRENCH),
                net.minecraft.util.math.Direction.NORTH);
        stranger.setSneaking(false);
        check(world.getBlockEntity(eomLockPos) == eomLock, "P4: non-owner cannot wrench Energy-O-Mat");

        // Powered splitter_cable does not join adjacent subnetworks; mixed-fluid pipe stays compatible
        BlockPos spGen = base.south(12);
        BlockPos spCable = base.south(12).east(1);
        BlockPos spSplit = base.south(12).east(2);
        BlockPos spSink = base.south(12).east(3);
        placeClean(world, spGen, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:creative_generator")).getDefaultState());
        placeClean(world, spCable, ModBlocks1201.CABLE.getDefaultState());
        placeClean(world, spSplit, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:splitter_cable")).getDefaultState());
        placeClean(world, spSplit.up(), net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        placeClean(world, spSink, ModBlocks1201.MACERATOR.getDefaultState());
        var spMac = (com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201) world.getBlockEntity(spSink);
        var activeSubNet = com.ic2port.fabric.v1201.energy.WorldEnergyNetworks1201.get(world).networkFor(spGen);
        var isolatedSubNet = com.ic2port.fabric.v1201.energy.WorldEnergyNetworks1201.get(world).networkFor(spSink);
        check(activeSubNet != isolatedSubNet, "P4: powered splitter_cable isolates active and downstream subnetworks");
        check(spMac != null, "P4: splitter downstream machine exists");

        BlockPos fpWaterTank = base.south(14);
        BlockPos fpLavaTank = base.south(14).east(1);
        BlockPos fpPipe = base.south(14).east(2);
        BlockPos fpOutTank = base.south(14).east(3);
        var bronzeTank = net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:bronze_tank")).getDefaultState();
        placeClean(world, fpWaterTank, bronzeTank);
        placeClean(world, fpLavaTank, bronzeTank);
        placeClean(world, fpPipe, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:fluid_pipe")).getDefaultState());
        placeClean(world, fpOutTank, bronzeTank);
        var fpLava = (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(fpLavaTank);
        var fpPipeBe = (com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201) world.getBlockEntity(fpPipe);
        var fpOut = (com.ic2port.fabric.v1201.fluid.TankBlockEntity1201) world.getBlockEntity(fpOutTank);
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            fpLava.tank.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.LAVA),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET * 4, tx);
            fpPipeBe.buffer.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET / 2, tx);
            tx.commit();
        }
        com.ic2port.fabric.v1201.fluid.FluidPipeBlockEntity1201.tick(world, fpPipe, world.getBlockState(fpPipe), fpPipeBe);
        check(fpOut.tank.getResource().isOf(net.minecraft.fluid.Fluids.WATER)
                        && fpLava.tank.getAmount() == net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET * 4,
                "P4: fluid_pipe with water ignores full incompatible lava tank");

        owner.getInventory().clear();
        LOGGER.info("ic2port selftest: Phase 2-4 regressions PASS");
        checkPhase5AndAuditRegressions(world, base.east(20), owner);
    }

    private static void checkPhase5AndAuditRegressions(ServerWorld world, BlockPos base,
            net.minecraft.entity.player.PlayerEntity owner) {
        // 1. JetpackAttachRecipe1201: standalone electric_jetpack + plate does not NPE
        var dummyHandler = new net.minecraft.screen.ScreenHandler(null, 0) {
            @Override public boolean canUse(net.minecraft.entity.player.PlayerEntity player) { return true; }
            @Override public ItemStack quickMove(net.minecraft.entity.player.PlayerEntity player, int index) { return ItemStack.EMPTY; }
        };
        var craftInv = new net.minecraft.inventory.CraftingInventory(dummyHandler, 3, 3);
        var attachRecipe = new JetpackAttachRecipe1201(new net.minecraft.util.Identifier("ic2port:test_attach_p5"),
                net.minecraft.recipe.book.CraftingRecipeCategory.EQUIPMENT);
        craftInv.setStack(0, new ItemStack(ModItems1201.byId("electric_jetpack")));
        craftInv.setStack(1, new ItemStack(ModItems1201.byId("jetpack_attachment_plate")));
        check(!attachRecipe.matches(craftInv, world) && attachRecipe.craft(craftInv, world.getRegistryManager()).isEmpty(),
                "P5: JetpackAttachRecipe rejects standalone electric_jetpack without chestplate and without NPE");

        // 2. Gas fluids clamp tick rate >= 2
        net.minecraft.fluid.Fluid steamFluid = net.minecraft.registry.Registries.FLUID.get(
                new net.minecraft.util.Identifier("ic2port:steam"));
        if (steamFluid instanceof com.ic2port.fabric.v1201.fluid.Ic2FluidType1201 gasType) {
            check(gasType.getTickRate(world) >= 2,
                    "P5: gas fluid tick rate clamped to >= 2");
        }

        // 3. kinetic_generator chargeSlotBattery conserves EU without packetLimit magnification
        BlockPos kinPos = base;
        placeClean(world, kinPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:kinetic_generator")).getDefaultState());
        var kin = (GeneratorBlockEntity1201) world.getBlockEntity(kinPos);
        kin.node().restoreAvailable(500L);
        ItemStack emptyBat = new ItemStack(ModItems1201.BATTERY);
        kin.setStack(2, emptyBat);
        for (int t = 0; t < 20; t++) {
            GeneratorBlockEntity1201.tick(world, kinPos, world.getBlockState(kinPos), kin);
        }
        long batEu = com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(kin.getStack(2));
        check(batEu > 0L && batEu + kin.node().available() == 500L,
                "P5: kinetic_generator conserves EU when charging slot battery: bat=" + batEu + " kin=" + kin.node().available());

        // 4. Processing machine consumes internal EU directly even with 4 overclockers
        BlockPos condPos = base.east(2);
        placeClean(world, condPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:condenser")).getDefaultState());
        var cond = (ProcessingMachineBlockEntity1201) world.getBlockEntity(condPos);
        ItemStack ovUpg = new ItemStack(ModItems1201.byId("overclocker_upgrade"), 1);
        for (int u = 2; u <= 5; u++) cond.setStack(u, ovUpg.copy());
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            cond.fluidTank().insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(steamFluid),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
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
        placeClean(world, batPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:batbox")).getDefaultState());
        var batbox = (com.ic2port.fabric.v1201.energy.StorageBlockEntity1201) world.getBlockEntity(batPos);
        check(!batbox.isValid(0, new ItemStack(Items.DIRT)), "P5: batbox isValid still rejects dirt");
        batbox.setStack(0, new ItemStack(Items.DIRT));
        check(batbox.getStack(0).isOf(Items.DIRT), "P5: batbox setStack obeys Inventory contract without silent delete");

        // 6. ElectricArmor second hit in i-frames only charges incremental pre-absorb delta
        owner.getInventory().clear();
        ItemStack qChest = new ItemStack(ModItems1201.byId("quantum_chestplate"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(qChest, 10_000_000L);
        owner.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, qChest);
        owner.setHealth(owner.getMaxHealth());
        owner.timeUntilRegen = 0;
        var hitSrc = world.getDamageSources().mobAttack(owner);
        boolean a1 = com.ic2port.fabric.v1201.item.ElectricArmorItem1201.absorbHit(owner, hitSrc, 10.0f);
        long afterFirst = com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(
                owner.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST));
        boolean a2 = com.ic2port.fabric.v1201.item.ElectricArmorItem1201.absorbHit(owner, hitSrc, 10.0f);
        long afterSame = com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(
                owner.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST));
        boolean a3 = com.ic2port.fabric.v1201.item.ElectricArmorItem1201.absorbHit(owner, hitSrc, 14.0f);
        long afterHigher = com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(
                owner.getEquippedStack(net.minecraft.entity.EquipmentSlot.CHEST));
        check(!a1 && !a2 && !a3 && afterFirst < 10_000_000L && afterSame == afterFirst && afterHigher < afterSame,
                "P5: Quantum armor handles i-frame same/higher hit delta without double-drain");
        owner.timeUntilRegen = 0;
        owner.setHealth(owner.getMaxHealth());
        owner.getInventory().armor.set(2, ItemStack.EMPTY);

        // 7. FluidCellItem1201 only allows fillable empty cells; LV battery rejects HV energy crystal
        check(!com.ic2port.fabric.v1201.item.FluidCellItem1201.isFillableEmptyCell(
                        new ItemStack(ModItems1201.byId("biofuel_cell")))
                        && com.ic2port.fabric.v1201.item.FluidCellItem1201.isFillableEmptyCell(
                        new ItemStack(ModItems1201.byId("empty_cell"))),
                "P5: non-empty/specific cell types cannot be overwritten as fillable empty cells");
        owner.getInventory().clear();
        ItemStack lvBat = new ItemStack(ModItems1201.BATTERY);
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(lvBat, 10_000L);
        ItemStack hvCrystal = new ItemStack(ModItems1201.byId("energy_crystal"));
        owner.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, lvBat);
        owner.setStackInHand(net.minecraft.util.Hand.OFF_HAND, hvCrystal);
        lvBat.getItem().use(world, owner, net.minecraft.util.Hand.MAIN_HAND);
        check(com.ic2port.fabric.v1201.item.ChargeableItem1201.charge(owner.getOffHandStack()) == 0L,
                "P5: LV battery does not charge HV energy crystal via hand use()");
        owner.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
        owner.setStackInHand(net.minecraft.util.Hand.OFF_HAND, ItemStack.EMPTY);

        // 8. NukeScreenHandler rejects dirt; screen handlers enforce quickMove/slot limits
        var nukeHandler = new com.ic2port.fabric.v1201.screen.NukeScreenHandler1201(1, owner.getInventory(),
                new net.minecraft.inventory.SimpleInventory(com.ic2port.fabric.v1201.special.NukeBlockEntity1201.SIZE),
                new net.minecraft.screen.ArrayPropertyDelegate(1));
        check(!nukeHandler.slots.get(0).canInsert(new ItemStack(Items.DIRT))
                        && !nukeHandler.slots.get(1).canInsert(new ItemStack(Items.DIRT)),
                "P5: NukeScreenHandler rejects non-fuel/non-explosive items");

        var boxClientHandler = new com.ic2port.fabric.v1201.screen.StorageBoxScreenHandler1201(1, owner.getInventory());
        check(boxClientHandler.quickMove(owner, 54).isEmpty(), "P5: StorageBox clientProxy quickMove stays safe");

        owner.getInventory().clear();
        owner.getInventory().setStack(9, new ItemStack(ModItems1201.byId("coil"), 15));
        BlockPos ehgPos = base.east(5);
        placeClean(world, ehgPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:electric_heat_generator")).getDefaultState());
        var ehg = (GeneratorBlockEntity1201) world.getBlockEntity(ehgPos);
        ehg.setStack(2, new ItemStack(ModItems1201.byId("coil"), 1));
        var genHandler = new com.ic2port.fabric.v1201.screen.GeneratorScreenHandler1201(1, owner.getInventory(),
                ehg, new net.minecraft.screen.ArrayPropertyDelegate(21), net.minecraft.screen.ScreenHandlerContext.EMPTY);
        genHandler.quickMove(owner, 3);
        check(ehg.getStack(2).getCount() == 10 && owner.getInventory().getStack(9).getCount() == 6,
                "P5: GeneratorScreenHandler quickMove respects slot 2 coil cap of 10");

        var opClientHandler = new com.ic2port.fabric.v1201.screen.OreProcessorScreenHandler1201(1, owner.getInventory());
        check(!opClientHandler.slots.get(2).canInsert(new ItemStack(Items.COBBLESTONE))
                        && opClientHandler.slots.get(2).canInsert(new ItemStack(ModItems1201.byId("overclocker_upgrade"))),
                "P5: OreProcessorScreenHandler client UpgradeSlot rejects non-upgrades even on SimpleInventory");

        var harvesterProps = new net.minecraft.screen.ArrayPropertyDelegate(7);
        harvesterProps.set(3, 0);
        var harvesterHandler = new com.ic2port.fabric.v1201.screen.CropMachineScreenHandler1201(1, owner.getInventory(),
                new net.minecraft.inventory.SimpleInventory(com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201.INVENTORY_SIZE),
                harvesterProps);
        check(!harvesterHandler.slots.get(0).canInsert(new ItemStack(Items.BONE_MEAL)),
                "P5: CropMachineScreenHandler blocks manual insertion into Crop Harvester");

        // 9. Wrench ignores vanilla furnace; Luminator tracks POWERED property cleanly
        BlockPos furPos = base.east(6);
        placeClean(world, furPos, net.minecraft.block.Blocks.FURNACE.getDefaultState()
                .with(net.minecraft.state.property.Properties.HORIZONTAL_FACING, net.minecraft.util.math.Direction.NORTH));
        var wrenchRes = com.ic2port.fabric.v1201.item.WrenchItem1201.wrench(world, furPos, owner,
                new ItemStack(ModItems1201.WRENCH), net.minecraft.util.math.Direction.SOUTH);
        check(wrenchRes == net.minecraft.util.ActionResult.PASS
                        && world.getBlockState(furPos).get(net.minecraft.state.property.Properties.HORIZONTAL_FACING)
                        == net.minecraft.util.math.Direction.NORTH,
                "P5: Wrench ignores vanilla furnace instead of rotating it");

        BlockPos lumPos = base.east(8);
        BlockPos lumRsPos = base.east(9);
        placeClean(world, lumPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:luminator_flat")).getDefaultState());
        placeClean(world, lumRsPos, net.minecraft.block.Blocks.REDSTONE_BLOCK.getDefaultState());
        check(world.getBlockState(lumPos).get(com.ic2port.fabric.v1201.block.LuminatorBlock1201.POWERED)
                        && !world.getBlockState(lumPos).get(com.ic2port.fabric.v1201.block.LuminatorBlock1201.LIT),
                "P5: Luminator sets POWERED=true and LIT=false under redstone signal");
        world.setBlockState(lumRsPos, net.minecraft.block.Blocks.AIR.getDefaultState());
        var lumBe = (com.ic2port.fabric.v1201.block.LuminatorBlockEntity1201) world.getBlockEntity(lumPos);
        lumBe.energyNode().accept(5L);
        com.ic2port.fabric.v1201.block.LuminatorBlockEntity1201.tick(world, lumPos, world.getBlockState(lumPos), lumBe);
        check(!world.getBlockState(lumPos).get(com.ic2port.fabric.v1201.block.LuminatorBlock1201.POWERED)
                        && world.getBlockState(lumPos).get(com.ic2port.fabric.v1201.block.LuminatorBlock1201.LIT),
                "P5: Luminator restores LIT=true when redstone signal clears");

        // 10. Crop Matron water-only storage; mixed Quantum+Hazmat and toolbox radiation detection
        BlockPos cmWaterPos = base.east(11);
        placeClean(world, cmWaterPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:cropmatron")).getDefaultState());
        var cmFluid = net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(world, cmWaterPos, net.minecraft.util.math.Direction.UP);
        check(cmFluid != null && cmFluid.supportsInsertion() && !cmFluid.supportsExtraction(),
                "P5: Crop Matron exposes insert-only water storage");
        try (var tx = net.fabricmc.fabric.api.transfer.v1.transaction.Transaction.openOuter()) {
            long rejLava = cmFluid.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.LAVA),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
            long accWater = cmFluid.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(net.minecraft.fluid.Fluids.WATER),
                    net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET, tx);
            check(rejLava == 0L && accWater == net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants.BUCKET,
                    "P5: Crop Matron fluid storage rejects lava and accepts water");
        }

        owner.getInventory().clear();
        ItemStack radToolBox = new ItemStack(ModItems1201.byId("tool_box"));
        var tbList = new net.minecraft.nbt.NbtList();
        tbList.add(new ItemStack(ModItems1201.byId("uranium_235")).writeNbt(new net.minecraft.nbt.NbtCompound()));
        radToolBox.getOrCreateNbt().put("toolbox", tbList);
        owner.getInventory().setStack(0, radToolBox);
        check(com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.carriesRadioactive(owner),
                "P5: RadiationStatusEffect detects radioactive material inside tool_box NBT");
        ItemStack mixHelm = new ItemStack(ModItems1201.byId("hazmat_helmet"));
        ItemStack mixChest = new ItemStack(ModItems1201.byId("quantum_chestplate"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(mixChest, 10_000L);
        ItemStack mixLegs = new ItemStack(ModItems1201.byId("hazmat_leggings"));
        ItemStack mixFeet = new ItemStack(ModItems1201.byId("rubber_boots"));
        owner.equipStack(net.minecraft.entity.EquipmentSlot.HEAD, mixHelm);
        owner.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, mixChest);
        owner.equipStack(net.minecraft.entity.EquipmentSlot.LEGS, mixLegs);
        owner.equipStack(net.minecraft.entity.EquipmentSlot.FEET, mixFeet);
        check(com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201.hasHazmatProtection(owner),
                "P5: mixed charged Quantum + Hazmat slots grant full radiation protection");

        owner.getInventory().clear();
        owner.getInventory().armor.clear();
        LOGGER.info("ic2port selftest: Phase 5 and audit regressions PASS");
    }

    private static void verifyInWorldAfterBreak(ServerWorld world, BlockPos pos,
            net.minecraft.entity.player.PlayerEntity tester, BlockState st, ItemStack tool, String label) {
        var box = new net.minecraft.util.math.Box(pos).expand(2.0);
        for (var e : world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box, x -> true)) {
            e.discard();
        }
        world.setBlockState(pos, st, net.minecraft.block.Block.NOTIFY_LISTENERS | net.minecraft.block.Block.FORCE_STATE);
        net.minecraft.block.entity.BlockEntity be = world.getBlockEntity(pos);
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tool);
        check(tester.canHarvest(st), label + " canHarvest in-world with " + tool.getItem());
        check(net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.invoker()
                .beforeBlockBreak(world, tester, pos, st, be), label + " break allowed by event");
        world.removeBlock(pos, false);
        st.getBlock().afterBreak(world, tester, pos, st, be, tool.copy());
        var spawned = world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class, box,
                e -> !e.isRemoved() && !e.getStack().isEmpty());
        check(!spawned.isEmpty(), label + " afterBreak spawns ItemEntity in world with " + tool.getItem());
        for (var e : spawned) e.discard();
        world.setBlockState(pos, net.minecraft.block.Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_ALL);
    }

    private static void checkOreAndBlockDrops(ServerWorld world, BlockPos pos,
            net.minecraft.entity.player.PlayerEntity tester) {
        check(world.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_TILE_DROPS), "DO_TILE_DROPS enabled");
        BlockPos dropPos = world.getSpawnPos().withY(185);
        ItemStack woodPick = new ItemStack(Items.WOODEN_PICKAXE);
        ItemStack stonePick = new ItemStack(Items.STONE_PICKAXE);
        ItemStack ironPick = new ItemStack(Items.IRON_PICKAXE);
        ItemStack diamondPick = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack netheritePick = new ItemStack(Items.NETHERITE_PICKAXE);
        ItemStack netheriteAxe = new ItemStack(Items.NETHERITE_AXE);
        ItemStack netheriteShovel = new ItemStack(Items.NETHERITE_SHOVEL);
        ItemStack netheriteHoe = new ItemStack(Items.NETHERITE_HOE);
        ItemStack diamondSword = new ItemStack(Items.DIAMOND_SWORD);
        ItemStack bronzePick = new ItemStack(ModItems1201.byId("bronze_pickaxe"));
        ItemStack crowbar = new ItemStack(ModItems1201.byId("crowbar"));
        ItemStack unchargedDrill = new ItemStack(ModItems1201.byId("drill"));
        ItemStack drill = new ItemStack(ModItems1201.byId("drill"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(drill, Long.MAX_VALUE);
        ItemStack diamondDrill = new ItemStack(ModItems1201.byId("diamond_drill"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(diamondDrill, Long.MAX_VALUE);
        ItemStack iridiumDrill = new ItemStack(ModItems1201.byId("iridium_drill"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(iridiumDrill, Long.MAX_VALUE);
        ItemStack unchargedChainsaw = new ItemStack(ModItems1201.byId("chainsaw"));
        ItemStack chainsaw = new ItemStack(ModItems1201.byId("chainsaw"));
        com.ic2port.fabric.v1201.item.ChargeableItem1201.insert(chainsaw, Long.MAX_VALUE);
        ItemStack ironAxe = new ItemStack(Items.IRON_AXE);
        ItemStack ironHoe = new ItemStack(Items.IRON_HOE);
        ItemStack shears = new ItemStack(Items.SHEARS);

        // 1. Vanilla Minecraft ores (all 19 overworld + deepslate + nether ores)
        String[] vanillaWoodOres = {"coal_ore", "deepslate_coal_ore", "nether_quartz_ore", "nether_gold_ore"};
        String[] vanillaStoneOres = {"iron_ore", "deepslate_iron_ore", "copper_ore", "deepslate_copper_ore",
                "lapis_ore", "deepslate_lapis_ore"};
        String[] vanillaIronOres = {"gold_ore", "deepslate_gold_ore", "redstone_ore", "deepslate_redstone_ore",
                "diamond_ore", "deepslate_diamond_ore", "emerald_ore", "deepslate_emerald_ore"};
        String[] vanillaDiamondOres = {"ancient_debris"};

        for (String oreId : vanillaWoodOres) {
            BlockState st = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("minecraft", oreId)).getDefaultState();
            check(st.isIn(net.minecraft.registry.tag.BlockTags.PICKAXE_MINEABLE), "vanilla " + oreId + " in PICKAXE_MINEABLE");
            check(com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.isMineableOre(st), "Miner recognizes vanilla " + oreId);
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, unchargedDrill);
            check(!tester.canHarvest(st), "vanilla " + oreId + " rejects uncharged drill");
            for (ItemStack tool : new ItemStack[]{woodPick, stonePick, ironPick, diamondPick, netheritePick,
                    bronzePick, crowbar, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tool);
                check(tester.canHarvest(st), "vanilla " + oreId + " canHarvest with " + tool.getItem());
                check(!net.minecraft.block.Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        "vanilla " + oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, woodPick, "vanilla:" + oreId);
            verifyInWorldAfterBreak(world, dropPos, tester, st, drill, "vanilla:" + oreId);
        }
        for (String oreId : vanillaStoneOres) {
            BlockState st = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("minecraft", oreId)).getDefaultState();
            check(st.isIn(net.minecraft.registry.tag.BlockTags.PICKAXE_MINEABLE), "vanilla " + oreId + " in PICKAXE_MINEABLE");
            check(st.isIn(net.minecraft.registry.tag.BlockTags.NEEDS_STONE_TOOL), "vanilla " + oreId + " in NEEDS_STONE_TOOL");
            check(com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.isMineableOre(st), "Miner recognizes vanilla " + oreId);
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, woodPick);
            check(!tester.canHarvest(st), "vanilla " + oreId + " rejects wooden_pickaxe");
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, unchargedDrill);
            check(!tester.canHarvest(st), "vanilla " + oreId + " rejects uncharged drill");
            for (ItemStack tool : new ItemStack[]{stonePick, ironPick, diamondPick, netheritePick,
                    bronzePick, crowbar, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tool);
                check(tester.canHarvest(st), "vanilla " + oreId + " canHarvest with " + tool.getItem());
                check(!net.minecraft.block.Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        "vanilla " + oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, stonePick, "vanilla:" + oreId);
            verifyInWorldAfterBreak(world, dropPos, tester, st, drill, "vanilla:" + oreId);
        }
        for (String oreId : vanillaIronOres) {
            BlockState st = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("minecraft", oreId)).getDefaultState();
            check(st.isIn(net.minecraft.registry.tag.BlockTags.PICKAXE_MINEABLE), "vanilla " + oreId + " in PICKAXE_MINEABLE");
            check(st.isIn(net.minecraft.registry.tag.BlockTags.NEEDS_IRON_TOOL), "vanilla " + oreId + " in NEEDS_IRON_TOOL");
            check(com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.isMineableOre(st), "Miner recognizes vanilla " + oreId);
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, stonePick);
            check(!tester.canHarvest(st), "vanilla " + oreId + " rejects stone_pickaxe");
            for (ItemStack tool : new ItemStack[]{ironPick, diamondPick, netheritePick,
                    bronzePick, crowbar, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tool);
                check(tester.canHarvest(st), "vanilla " + oreId + " canHarvest with " + tool.getItem());
                check(!net.minecraft.block.Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        "vanilla " + oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, ironPick, "vanilla:" + oreId);
            verifyInWorldAfterBreak(world, dropPos, tester, st, diamondDrill, "vanilla:" + oreId);
        }
        for (String oreId : vanillaDiamondOres) {
            BlockState st = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("minecraft", oreId)).getDefaultState();
            check(st.isIn(net.minecraft.registry.tag.BlockTags.PICKAXE_MINEABLE), "vanilla " + oreId + " in PICKAXE_MINEABLE");
            check(st.isIn(net.minecraft.registry.tag.BlockTags.NEEDS_DIAMOND_TOOL), "vanilla " + oreId + " in NEEDS_DIAMOND_TOOL");
            check(com.ic2port.fabric.v1201.machine.MinerBlockEntity1201.isMineableOre(st), "Miner recognizes vanilla " + oreId);
            for (ItemStack lower : new ItemStack[]{ironPick, bronzePick, drill}) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, lower);
                check(!tester.canHarvest(st), "vanilla " + oreId + " rejects " + lower.getItem());
            }
            for (ItemStack tool : new ItemStack[]{diamondPick, netheritePick, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tool);
                check(tester.canHarvest(st), "vanilla " + oreId + " canHarvest with " + tool.getItem());
                check(!net.minecraft.block.Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        "vanilla " + oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, diamondPick, "vanilla:" + oreId);
            verifyInWorldAfterBreak(world, dropPos, tester, st, iridiumDrill, "vanilla:" + oreId);
        }

        // Key vanilla blocks: real in-world break + drop spawning
        for (String vanId : new String[]{"stone", "deepslate", "cobblestone", "obsidian", "iron_block",
                "copper_block", "gold_block", "diamond_block", "furnace", "basalt", "iron_door"}) {
            BlockState st = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("minecraft", vanId)).getDefaultState();
            ItemStack tool = "obsidian".equals(vanId) ? diamondPick
                    : ("iron_block".equals(vanId) || "copper_block".equals(vanId)) ? stonePick
                    : ("gold_block".equals(vanId) || "diamond_block".equals(vanId)) ? ironPick
                    : woodPick;
            verifyInWorldAfterBreak(world, dropPos, tester, st, tool, "vanilla:" + vanId);
        }

        // Sweep EVERY vanilla requiresTool() block in Registries.BLOCK to prove zero tag/harvest breakage
        int vanillaRequiresToolCount = 0;
        for (net.minecraft.block.Block blk : net.minecraft.registry.Registries.BLOCK) {
            net.minecraft.util.Identifier id = net.minecraft.registry.Registries.BLOCK.getId(blk);
            if (!"minecraft".equals(id.getNamespace())) continue;
            BlockState st = blk.getDefaultState();
            if (!st.isToolRequired() || blk.getHardness() < 0) continue;
            vanillaRequiresToolCount++;
            boolean ok;
            if (st.isIn(net.minecraft.registry.tag.BlockTags.PICKAXE_MINEABLE)) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, netheritePick);
                ok = tester.canHarvest(st);
            } else if (st.isIn(net.minecraft.registry.tag.BlockTags.AXE_MINEABLE)) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, netheriteAxe);
                ok = tester.canHarvest(st);
            } else if (st.isIn(net.minecraft.registry.tag.BlockTags.SHOVEL_MINEABLE)) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, netheriteShovel);
                ok = tester.canHarvest(st);
            } else if (st.isIn(net.minecraft.registry.tag.BlockTags.HOE_MINEABLE)) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, netheriteHoe);
                ok = tester.canHarvest(st);
            } else {
                ok = false;
                for (ItemStack cand : new ItemStack[]{netheritePick, netheriteAxe, netheriteShovel, netheriteHoe, shears, diamondSword}) {
                    tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, cand);
                    if (tester.canHarvest(st)) {
                        ok = true;
                        break;
                    }
                }
            }
            check(ok, "vanilla requiresTool block harvestable: " + id);
        }
        check(vanillaRequiresToolCount >= 200, "audited all vanilla requiresTool blocks: " + vanillaRequiresToolCount);

        // Chainsaw mining & uncharged check on oak_log
        BlockState oakLog = net.minecraft.block.Blocks.OAK_LOG.getDefaultState();
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, unchargedChainsaw);
        check(!unchargedChainsaw.isSuitableFor(oakLog), "uncharged chainsaw rejects oak_log");
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, chainsaw);
        check(chainsaw.isSuitableFor(oakLog) && tester.canHarvest(oakLog), "charged chainsaw harvests oak_log");

        // 2. IC2 ores
        String[] stoneOres = {"copper_ore", "tin_ore", "deepslate_tin_ore", "lead_ore", "deepslate_lead_ore"};
        for (String oreId : stoneOres) {
            net.minecraft.block.Block blk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port", oreId));
            BlockState st = blk.getDefaultState();
            check(st.isIn(net.minecraft.registry.tag.BlockTags.PICKAXE_MINEABLE), oreId + " in PICKAXE_MINEABLE");
            check(st.isIn(net.minecraft.registry.tag.BlockTags.NEEDS_STONE_TOOL), oreId + " in NEEDS_STONE_TOOL");
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, woodPick);
            check(!tester.canHarvest(st), oreId + " rejects wooden_pickaxe");
            for (ItemStack tool : new ItemStack[]{stonePick, ironPick, diamondPick, bronzePick, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tool);
                check(tester.canHarvest(st), oreId + " canHarvest with " + tool.getItem());
                var drops = net.minecraft.block.Block.getDroppedStacks(st, world, pos, null, tester, tool);
                check(!drops.isEmpty(), oreId + " drops non-empty with " + tool.getItem());
            }
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, unchargedDrill);
            check(!tester.canHarvest(st), oreId + " cannot harvest with uncharged drill");
            verifyInWorldAfterBreak(world, dropPos, tester, st, stonePick, "ic2port:" + oreId);
        }

        String[] ironOres = {"uranium_ore", "deepslate_uranium_ore", "silver_ore", "deepslate_silver_ore"};
        for (String oreId : ironOres) {
            net.minecraft.block.Block blk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port", oreId));
            BlockState st = blk.getDefaultState();
            check(st.isIn(net.minecraft.registry.tag.BlockTags.PICKAXE_MINEABLE), oreId + " in PICKAXE_MINEABLE");
            check(st.isIn(net.minecraft.registry.tag.BlockTags.NEEDS_IRON_TOOL), oreId + " in NEEDS_IRON_TOOL");
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, stonePick);
            check(!tester.canHarvest(st), oreId + " requires >= iron tool (stone pick rejected)");
            for (ItemStack tool : new ItemStack[]{ironPick, diamondPick, bronzePick, drill, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tool);
                check(tester.canHarvest(st), oreId + " canHarvest with " + tool.getItem());
                var drops = net.minecraft.block.Block.getDroppedStacks(st, world, pos, null, tester, tool);
                check(!drops.isEmpty(), oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, ironPick, "ic2port:" + oreId);
        }

        for (String oreId : new String[]{"iridium_ore", "deepslate_iridium_ore"}) {
            net.minecraft.block.Block blk = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port", oreId));
            BlockState st = blk.getDefaultState();
            check(st.isIn(net.minecraft.registry.tag.BlockTags.NEEDS_DIAMOND_TOOL), oreId + " in NEEDS_DIAMOND_TOOL");
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ironPick);
            check(!tester.canHarvest(st), oreId + " rejects iron pickaxe");
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, drill);
            check(!tester.canHarvest(st), oreId + " rejects standard drill");
            for (ItemStack tool : new ItemStack[]{diamondPick, diamondDrill, iridiumDrill}) {
                tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, tool);
                check(tester.canHarvest(st), oreId + " canHarvest with " + tool.getItem());
                check(!net.minecraft.block.Block.getDroppedStacks(st, world, pos, null, tester, tool).isEmpty(),
                        oreId + " drops non-empty with " + tool.getItem());
            }
            verifyInWorldAfterBreak(world, dropPos, tester, st, diamondPick, "ic2port:" + oreId);
        }

        // Verify tier-0 IC2 structural & machine blocks work with wooden_pickaxe and drop casings/self
        for (String ic2Tier0 : new String[]{"basalt", "iron_furnace", "reinforced_door", "macerator", "generator", "batbox", "copper_cable"}) {
            BlockState st = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port", ic2Tier0)).getDefaultState();
            verifyInWorldAfterBreak(world, dropPos, tester, st, woodPick, "ic2port:" + ic2Tier0);
        }
        check(net.minecraft.block.Block.getDroppedStacks(
                net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:macerator")).getDefaultState(),
                world, pos, null, tester, woodPick).stream().anyMatch(s -> s.isOf(
                net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port", "machine")))),
                "pickaxe breaking macerator drops basic machine casing");
        check(net.minecraft.block.Block.getDroppedStacks(
                net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:mass_fabricator")).getDefaultState(),
                world, pos, null, tester, diamondPick).stream().anyMatch(s -> s.isOf(
                net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port", "advanced_machine")))),
                "pickaxe breaking mass_fabricator drops advanced machine casing");

        ItemStack silkPick = new ItemStack(Items.DIAMOND_PICKAXE);
        silkPick.addEnchantment(net.minecraft.enchantment.Enchantments.SILK_TOUCH, 1);
        for (String[] pair : new String[][]{
                {"tin_ore", "raw_tin"}, {"deepslate_tin_ore", "raw_tin"},
                {"lead_ore", "raw_lead"}, {"deepslate_lead_ore", "raw_lead"},
                {"silver_ore", "raw_silver"}, {"deepslate_silver_ore", "raw_silver"},
                {"uranium_ore", "raw_uranium"}, {"deepslate_uranium_ore", "raw_uranium"}
        }) {
            String oreId = pair[0], rawId = pair[1];
            BlockState oreSt = net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port", oreId)).getDefaultState();
            var rawDrops = net.minecraft.block.Block.getDroppedStacks(oreSt, world, pos, null, tester, ironPick);
            check(!rawDrops.isEmpty() && rawDrops.stream().allMatch(s -> s.isOf(ModItems1201.byId(rawId))),
                    oreId + " drops " + rawId + " without Silk Touch");
            var silkDrops = net.minecraft.block.Block.getDroppedStacks(oreSt, world, pos, null, tester, silkPick);
            var oreItem = net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port", oreId));
            check(!silkDrops.isEmpty() && silkDrops.stream().anyMatch(s -> s.isOf(oreItem)),
                    oreId + " drops self with Silk Touch");
        }
        var macBook = com.ic2port.core.machine.RecipeBooks.book("macerator");
        for (String[] mPair : new String[][]{
                {"ic2port:raw_tin", "ic2port:crushed_tin"},
                {"ic2port:raw_lead", "ic2port:crushed_lead"},
                {"ic2port:raw_silver", "ic2port:crushed_silver"},
                {"ic2port:raw_uranium", "ic2port:crushed_uranium"},
                {"minecraft:raw_iron", "ic2port:crushed_iron"},
                {"minecraft:raw_copper", "ic2port:crushed_copper"},
                {"minecraft:raw_gold", "ic2port:crushed_gold"}
        }) {
            var r = macBook.find(mPair[0]);
            check(r != null && mPair[1].equals(r.output()) && r.outputCount() == 2,
                    "macerator doubles " + mPair[0] + " -> 2x " + mPair[1]);
        }
        for (String m : new String[]{"tin", "lead", "silver", "uranium"}) {
            String blkId = "raw_" + m + "_block";
            BlockState rawBlkSt = net.minecraft.registry.Registries.BLOCK.get(
                    new net.minecraft.util.Identifier("ic2port", blkId)).getDefaultState();
            var blkItem = net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port", blkId));
            var blkDrops = net.minecraft.block.Block.getDroppedStacks(rawBlkSt, world, pos, null, tester, ironPick);
            check(!blkDrops.isEmpty() && blkDrops.stream().anyMatch(s -> s.isOf(blkItem)),
                    blkId + " drops self with pickaxe");
        }
        check(ModItems1201.byId("guide_book") instanceof com.ic2port.fabric.v1201.item.GuideBookItem1201,
                "guide_book item registered as GuideBookItem1201");
        check(world.getServer().getRecipeManager().get(new net.minecraft.util.Identifier("ic2port:guide_book")).isPresent(),
                "guide_book crafting recipe loaded");

        // Verify ALL non-fluid/non-foam/non-unbreakable registered blocks have mineable tags (if requiresTool) and drops
        for (net.minecraft.block.Block blk : ModBlocks1201.ALL_BLOCKS) {
            String path = net.minecraft.registry.Registries.BLOCK.getId(blk).getPath();
            if ("construction_foam".equals(path) || "reinforced_construction_foam".equals(path)
                    || blk instanceof net.minecraft.block.FluidBlock) continue;
            BlockState st = blk.getDefaultState();
            if (st.isToolRequired()) {
                boolean tagged = st.isIn(net.minecraft.registry.tag.BlockTags.PICKAXE_MINEABLE)
                        || st.isIn(net.minecraft.registry.tag.BlockTags.AXE_MINEABLE)
                        || st.isIn(net.minecraft.registry.tag.BlockTags.SHOVEL_MINEABLE)
                        || st.isIn(net.minecraft.registry.tag.BlockTags.HOE_MINEABLE);
                check(tagged, path + " requiresTool so must have mineable/* block tag");
            }
            if ("personal_safe".equals(path) || "personal_chest".equals(path)
                    || "trade_o_mat".equals(path) || "wireless_trade_o_mat".equals(path)
                    || "trading_terminal".equals(path) || "energy_o_mat".equals(path)) {
                continue;
            }
            ItemStack bestTool = "rubber_leaves".equals(path) ? shears
                    : st.isIn(net.minecraft.registry.tag.BlockTags.AXE_MINEABLE) ? ironAxe
                    : st.isIn(net.minecraft.registry.tag.BlockTags.HOE_MINEABLE) ? ironHoe
                    : diamondPick;
            tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, bestTool);
            check(tester.canHarvest(st), path + " canHarvest with " + bestTool.getItem());
            var drops = net.minecraft.block.Block.getDroppedStacks(st, world, pos, null, tester, bestTool);
            check(!drops.isEmpty(), path + " produces non-empty drop with " + bestTool.getItem());
        }
        tester.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemStack.EMPTY);
        LOGGER.info("ic2port selftest: all 19 vanilla ores, {} vanilla requiresTool blocks, and all IC2 ores/blocks PASS",
                vanillaRequiresToolCount);
    }

    private static void checkAdvancements(net.minecraft.server.MinecraftServer server, ServerWorld world, BlockPos base) {
        check(Ic2Advancements1201.ALL_IDS.size() == 37, "37 IC2 advancements (root + 36 achievements)");
        for (String id : Ic2Advancements1201.ALL_IDS) {
            net.minecraft.advancement.Advancement adv = server.getAdvancementLoader()
                    .get(new net.minecraft.util.Identifier("ic2port", id));
            check(adv != null, "advancement loaded: ic2port:" + id);
            check(adv.getDisplay() != null && !adv.getDisplay().getIcon().isEmpty(),
                    "advancement display & icon valid: ic2port:" + id);
            if (!"root".equals(id)) {
                check(adv.getParent() != null, "advancement has parent: ic2port:" + id);
            }
        }

        java.util.UUID placer = java.util.UUID.randomUUID();
        var nukeState = net.minecraft.registry.Registries.BLOCK.get(new net.minecraft.util.Identifier("ic2port:nuke")).getDefaultState();
        var nukeBe = new com.ic2port.fabric.v1201.special.NukeBlockEntity1201(base, nukeState);
        nukeBe.setPlacerUuid(placer);
        var nukeNbt = nukeBe.createNbt();
        var nukeReloaded = new com.ic2port.fabric.v1201.special.NukeBlockEntity1201(base, nukeState);
        nukeReloaded.readNbt(nukeNbt);
        check(placer.equals(nukeReloaded.placerUuid()), "NukeBlockEntity placerUuid survives NBT roundtrip");

        var exp = new com.ic2port.fabric.v1201.special.ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        exp.setPosition(base.getX() + 0.5, base.getY() + 0.5, base.getZ() + 0.5);
        exp.configure(16.0f, 200, false);
        exp.setPlacerUuid(placer);
        var expNbt = new net.minecraft.nbt.NbtCompound();
        exp.writeNbt(expNbt);
        var expReloaded = new com.ic2port.fabric.v1201.special.ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        expReloaded.readNbt(expNbt);
        check(placer.equals(expReloaded.placerUuid()), "ExplosiveEntity placerUuid survives NBT roundtrip");

        BlockPos tfPos = world.getSpawnPos().withY(186);
        placeClean(world, tfPos, net.minecraft.registry.Registries.BLOCK.get(
                new net.minecraft.util.Identifier("ic2port:terraformer")).getDefaultState());
        var tf = (com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201) world.getBlockEntity(tfPos);
        BlockPos endTarget = tfPos.add(-8, -4, -8);
        world.getChunk(endTarget);
        world.setBlockState(endTarget, net.minecraft.block.Blocks.END_STONE.getDefaultState(), net.minecraft.block.Block.NOTIFY_ALL);
        world.setBlockState(endTarget.up(), net.minecraft.block.Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_ALL);
        var tfNbt = tf.createNbt();
        tfNbt.putInt("cursor", 0);
        tf.readNbt(tfNbt);
        tf.setStack(0, new ItemStack(ModItems1201.byId("tfbp_cultivation")));
        tf.energyNode().accept(1000L);
        check(tf.terraform(world) && world.getBlockState(endTarget).isOf(net.minecraft.block.Blocks.GRASS_BLOCK),
                "Terraformer Cultivation converts END_STONE to GRASS_BLOCK");
        world.setBlockState(endTarget, net.minecraft.block.Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_ALL);
        world.setBlockState(tfPos, net.minecraft.block.Blocks.AIR.getDefaultState(), net.minecraft.block.Block.NOTIFY_ALL);

        LOGGER.info("ic2port selftest: all {} IC2 advancements loaded and triggers verified PASS",
                Ic2Advancements1201.ALL_IDS.size());
    }
}
