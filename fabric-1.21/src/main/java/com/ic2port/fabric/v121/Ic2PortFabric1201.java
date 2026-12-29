package com.ic2port.fabric.v121;

import com.ic2port.fabric.v121.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v121.world.OreGeneration1201;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.recipe.Recipe;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ic2port.fabric.v121.block.Ic2SheetBlock1201;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import com.ic2port.fabric.v121.energy.CableBlock1201;
import com.ic2port.fabric.v121.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v121.fluid.ModFluids1201;
import com.ic2port.fabric.v121.item.ChainsawItem1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import com.ic2port.fabric.v121.network.PlayerKeyState1201;
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v121.special.CableAppearance1201;
import com.ic2port.fabric.v121.special.ExplosiveBlock1201;
import com.ic2port.fabric.v121.special.ExplosiveEntity1201;
import com.ic2port.fabric.v121.special.NukeBlock1201;
import com.ic2port.fabric.v121.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v121.recipe.ModernVanillaCompat121;
import com.ic2port.fabric.v121.world.Ic2LootTables1201;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import com.ic2port.fabric.v121.util.Fuel121;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.dispenser.ItemDispenserBehavior;
import net.minecraft.item.FluidModificationItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.BlockPointer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Fabric-only registration layer for the 1.20.1 adapter. */
public final class Ic2PortFabric1201 implements ModInitializer {
    public static final String MOD_ID = "ic2port";
    public static final Identifier POST_CLAIM_BREAK_PHASE = Identifier.of(MOD_ID, "post_claim_break");
    private static final ThreadLocal<Boolean> PERMISSION_PROBE_ONLY = ThreadLocal.withInitial(() -> false);
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Runs PlayerBlockBreakEvents.BEFORE as a read-only permission/claim probe without triggering side-effectful IC2 break handlers. */
    public static boolean checkBlockBreakPermission(World world,
            net.minecraft.entity.player.PlayerEntity player, BlockPos pos,
            net.minecraft.block.BlockState state,
            @org.jetbrains.annotations.Nullable net.minecraft.block.entity.BlockEntity entity) {
        if (player == null) return true;
        boolean prev = PERMISSION_PROBE_ONLY.get();
        PERMISSION_PROBE_ONLY.set(true);
        try {
            return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(world, player, pos, state, entity);
        } finally {
            if (prev) PERMISSION_PROBE_ONLY.set(true);
            else PERMISSION_PROBE_ONLY.remove();
        }
    }

    /** Centralized player world-modification guard: checks non-null player, canModifyBlocks, canPlayerModifyAt, and server-side claim veto. */
    public static boolean canModifyWorld(World world,
            @org.jetbrains.annotations.Nullable net.minecraft.entity.player.PlayerEntity player,
            BlockPos pos) {
        if (world == null || player == null || pos == null) return false;
        return canModifyWorld(world, player, pos, world.getBlockState(pos),
                world.isClient ? null : world.getBlockEntity(pos));
    }

    public static boolean canModifyWorld(World world,
            @org.jetbrains.annotations.Nullable net.minecraft.entity.player.PlayerEntity player,
            BlockPos pos, net.minecraft.block.BlockState state,
            @org.jetbrains.annotations.Nullable net.minecraft.block.entity.BlockEntity entity) {
        if (world == null || player == null || pos == null) return false;
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return false;
        if (!world.isClient) {
            return checkBlockBreakPermission(world, player, pos, state, entity);
        }
        return true;
    }

    public void onInitialize() {
        Ic2Config1201.initialize();
        ModSounds1201.initialize();
        RadiationStatusEffect1201.initialize();
        ModBlocks1201.initialize();
        for (Item item : ModItems1201.ALL_ITEMS) {
            if (item instanceof FluidCellItem1201) {
                FluidStorage.ITEM.registerForItems(
                        FluidCellItem1201::storageFor, item);
            }
        }
        Ic2Packets1201.registerServerReceivers();
        Registry.register(Registries.RECIPE_SERIALIZER, Identifier.of(MOD_ID, "condensator_repair"),
                CondensatorRepairRecipe1201.SERIALIZER);
        Registry.register(Registries.RECIPE_SERIALIZER, Identifier.of(MOD_ID, "charge_transfer_shaped"),
                ChargeTransferRecipe1201.SERIALIZER);
        Registry.register(Registries.RECIPE_SERIALIZER, Identifier.of(MOD_ID, "jetpack_attach"),
                JetpackAttachRecipe1201.SERIALIZER);
        registerFuel("fuel_can_full", 1600);
        registerFuel("filled_fuel_can", 1600);
        registerFuel("coke", 3200);
        registerFuel("scrap", 350);
        registerFuel("scrap_box", 3150);
        registerFuel("resin", 400);
        registerFuel("plant_ball", 400);
        registerFuel("coal_ball", 1600);
        registerFuel("scaffold_wood", 300);
        registerFuel("scaffold_reinforced_wood", 300);
        registerFuel("wooden_storage_box", 300);
        registerFuel("barrel", 300);
        registerFuel("rubber_log", 300);
        registerFuel("rubber_log_dry", 300);
        registerFuel("rubber_log_wet", 300);
        registerVanillaWorldIntegration();
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, entity) -> {
            boolean adminBypass = player != null && player.isCreative() && com.ic2port.fabric.v121.util.World121.hasOpPermission(player);
            if (entity instanceof SpecialMachineBlockEntity1201 machine
                    && (machine.isSafe() || machine.isTrade() || machine.isWirelessTrade())) {
                return adminBypass || machine.ownedBy(player);
            }
            if (entity instanceof LogisticsBlockEntity1201 log
                    && "energy_o_mat".equals(log.machineId())) {
                return adminBypass || log.ownedBy(player);
            }
            return true;
        });
        PlayerBlockBreakEvents.BEFORE.addPhaseOrdering(
                net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, POST_CLAIM_BREAK_PHASE);
        PlayerBlockBreakEvents.BEFORE.register(POST_CLAIM_BREAK_PHASE, (world, player, pos, state, entity) -> {
            if (player != null && (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos))) {
                return false;
            }
            if (PERMISSION_PROBE_ONLY.get()) {
                return true;
            }
            if (state.getBlock() instanceof CableBlock1201
                    && entity instanceof CableAppearance1201 cable
                    && cable.foamed) {
                if (player != null && player.isCreative()) {
                    return true;
                }
                if (!world.isClient) {
                    cable.foamed = false;
                    cable.foamColor = 0xffffff;
                    cable.cover = null;
                    cable.update();
                }
                return false;
            }
            if (!world.isClient && player != null && !player.isCreative()) {
                ItemStack mainHand = player.getMainHandStack();
                if (mainHand.getItem() instanceof ChainsawItem1201 chainsaw
                        && ChainsawItem1201.isShearMode(mainHand)
                        && ChainsawItem1201.isShearableBlock(state)) {
                    long stored = ChainsawItem1201.charge(mainHand);
                    if (stored >= chainsaw.energyPerBlock()) {
                        world.removeBlock(pos, false);
                        world.syncWorldEvent(2001, pos, Block.getRawIdFromState(state));
                        player.incrementStat(net.minecraft.stat.Stats.MINED.getOrCreateStat(state.getBlock()));
                        if (state.isOf(Blocks.TALL_SEAGRASS)) {
                            Block.dropStack(world, pos, new ItemStack(Items.SEAGRASS, 2));
                        } else if (state.isOf(Blocks.TALL_GRASS)) {
                            Block.dropStack(world, pos, new ItemStack(Items.SHORT_GRASS, 2));
                        } else if (state.isOf(Blocks.LARGE_FERN)) {
                            Block.dropStack(world, pos, new ItemStack(Items.FERN, 2));
                        } else {
                            Block.dropStack(world, pos, new ItemStack(state.getBlock()));
                        }
                        ChainsawItem1201.setCharge(mainHand, stored - chainsaw.energyPerBlock());
                        world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                                SoundCategory.PLAYERS, 0.45f, 0.95f + world.random.nextFloat() * 0.1f);
                        return false;
                    }
                }
            }
            return true;
        });
        OreGeneration1201.registerFeatures();
        OreGeneration1201.initialize();
        Ic2LootTables1201.initialize();
        ModernVanillaCompat121.initialize();
        Ic2Advancements1201.initialize();
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(
                Ic2SheetBlock1201::onAllowDamage);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(
                ElectricArmorItem1201::absorbHit);
        // One EU transfer pass per world tick, after every machine has produced
        // or spent energy. Keeping it here avoids a per-machine cable walk.
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            WorldEnergyNetworks1201.get(world).tickAll();
            RadiationStatusEffect1201.tickWorldRadiation(world);
            for (var player : world.getPlayers()) {
                ElectricArmorItem1201.tickPlayerArmorServer(player);
            }
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> reportContent(server));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
            if (success) Ic2Config1201.reload();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            WorldEnergyNetworks1201.clearAll();
            PlayerKeyState1201.clearAll();
            ElectricArmorItem1201.clearAllState();
            NukeBlock1201.clearAllState();
            LogisticsBlockEntity1201.clearAllStaticState();
        });
        ServerWorldEvents.UNLOAD.register((server, world) -> {
            WorldEnergyNetworks1201.clearWorld(world);
            LogisticsBlockEntity1201.clearWorld(world);
            NukeBlock1201.clearWorld(world);
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) ->
                WorldEnergyNetworks1201.invalidateChunk(world, chunk.getPos()));
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk) ->
                WorldEnergyNetworks1201.invalidateChunkAndNeighbors(world, chunk.getPos()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!handler.player.getCommandTags().contains("ic2port_guide_given")) {
                handler.player.addCommandTag("ic2port_guide_given");
                Item guideItem = ModItems1201.byId("guide_book");
                if (guideItem != null) {
                    ItemStack book = new ItemStack(guideItem);
                    if (!handler.player.getInventory().insertStack(book)) {
                        handler.player.dropItem(book, false);
                    }
                }
            }
        });
        ServerLifecycleEvents.SERVER_STARTING.register(server ->
                com.ic2port.fabric.v121.util.ItemNbt1206.setActiveRegistries(server.getRegistryManager()));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                com.ic2port.fabric.v121.util.ItemNbt1206.setActiveRegistries(server.getRegistryManager());
                //? if >=1.21.2 {
                /*com.ic2port.fabric.v121.util.Fuel121.setActive(server.getFuelRegistry());*/
                //? }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
                com.ic2port.fabric.v121.util.ItemNbt1206.setActiveRegistries(null);
                //? if >=1.21.2 {
                /*com.ic2port.fabric.v121.util.Fuel121.setActive(null);*/
                //? }
        });
        SelfTest1201.install();
    }

    private static void registerFuel(String itemId, int burnTime) {
        Item item = Registries.ITEM.get(Identifier.of(MOD_ID, itemId));
        if (item == Items.AIR) item = ModItems1201.byId(itemId);
        if (item != null && item != Items.AIR) {
            Fuel121.add(item, burnTime);
        }
    }

    private static void registerVanillaWorldIntegration() {
        registerCompostable("rubber_sapling", 0.3f);
        registerCompostable("rubber_leaves", 0.3f);
        registerCompostable("hops", 0.65f);
        registerCompostable("coffee_beans", 0.65f);
        registerCompostable("terra_wart", 0.65f);
        registerCompostable("bio_chaff", 0.85f);
        registerCompostable("plant_ball", 0.85f);
        registerCompostable("weed", 0.3f);
        registerCompostable("milk_wart", 0.65f);
        registerCompostable("oil_berry", 0.65f);
        registerCompostable("bobs_yer_uncle_ranks_berry", 0.65f);

        FlammableBlockRegistry fire = FlammableBlockRegistry.getDefaultInstance();
        registerFlammable(fire, "rubber_log", 5, 5);
        registerFlammable(fire, "rubber_log_dry", 5, 5);
        registerFlammable(fire, "rubber_log_wet", 5, 5);
        registerFlammable(fire, "rubber_leaves", 30, 60);
        registerFlammable(fire, "scaffold_wood", 5, 20);
        registerFlammable(fire, "scaffold_reinforced_wood", 5, 20);
        registerFlammable(fire, "wooden_post", 5, 20);
        registerFlammable(fire, "sheet_resin", 30, 60);
        registerFlammable(fire, "sheet_wool", 30, 60);

        // Fluid bucket dispenser behavior matching vanilla buckets
        ItemDispenserBehavior bucketBehavior = new ItemDispenserBehavior() {
            private final ItemDispenserBehavior fallback = new ItemDispenserBehavior();

            @Override
            protected ItemStack dispenseSilently(BlockPointer pointer, ItemStack stack) {
                if (stack.getItem() instanceof FluidModificationItem fmi) {
                    BlockPos target = pointer.pos().offset(pointer.state().get(DispenserBlock.FACING));
                    World world = pointer.world();
                    if (!ExplosiveBlock1201.canModifyWithoutActor(world, target)) return stack;
                    if (fmi.placeFluid(null, world, target, null)) {
                        fmi.onEmptied(null, world, stack, target);
                        return new ItemStack(Items.BUCKET);
                    }
                }
                return fallback.dispense(pointer, stack);
            }
        };
        for (Item bucket : ModFluids1201.BUCKETS.values()) {
            DispenserBlock.registerBehavior(bucket, bucketBehavior);
        }

        // Dynamite & Sticky Dynamite dispenser throwing
        registerDynamiteDispenser("dynamite", false);
        registerDynamiteDispenser("sticky_dynamite", true);

        // IC2 Boats dispenser launching
        registerBoatDispenser("rubber_boat", "rubber");
        registerBoatDispenser("carbon_boat", "carbon");
        registerBoatDispenser("electric_boat", "electric");
    }

    private static void registerCompostable(String itemId, float chance) {
        Item item = Registries.ITEM.get(Identifier.of(MOD_ID, itemId));
        if (item == Items.AIR) item = ModItems1201.byId(itemId);
        if (item != null && item != Items.AIR) {
            CompostingChanceRegistry.INSTANCE.add(item, chance);
        }
    }

    private static void registerFlammable(FlammableBlockRegistry registry, String blockId, int burn, int spread) {
        Block block = Registries.BLOCK.get(Identifier.of(MOD_ID, blockId));
        if (block != Blocks.AIR) {
            registry.add(block, burn, spread);
        }
    }

    private static void registerDynamiteDispenser(String itemId, boolean sticky) {
        Item item = Registries.ITEM.get(Identifier.of(MOD_ID, itemId));
        if (item == Items.AIR) item = ModItems1201.byId(itemId);
        if (item == null || item == Items.AIR) return;
        DispenserBlock.registerBehavior(item, new ItemDispenserBehavior() {
            @Override
            protected ItemStack dispenseSilently(BlockPointer pointer, ItemStack stack) {
                Direction dir = pointer.state().get(DispenserBlock.FACING);
                if (!ExplosiveBlock1201.canModifyWithoutActor(pointer.world(), pointer.pos().offset(dir))) {
                    return stack;
                }
                Position loc = DispenserBlock.getOutputLocation(pointer);
                ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(pointer.world(),
                        new Vec3d(loc.getX(), loc.getY(), loc.getZ()),
                        new Vec3d(dir.getOffsetX(), dir.getOffsetY() + 0.1, dir.getOffsetZ()).multiply(0.9),
                        2, 40, sticky, false, false);
                ent.setBlockKind(ExplosiveEntity1201.KIND_DYNAMITE);
                stack.decrement(1);
                return stack;
            }
        });
    }

    private static void registerBoatDispenser(String itemId, String kind) {
        Item item = Registries.ITEM.get(Identifier.of(MOD_ID, itemId));
        if (item == Items.AIR) item = ModItems1201.byId(itemId);
        if (item == null || item == Items.AIR) return;
        DispenserBlock.registerBehavior(item, new ItemDispenserBehavior() {
            private final ItemDispenserBehavior fallback = new ItemDispenserBehavior();

            @Override
            protected ItemStack dispenseSilently(BlockPointer pointer, ItemStack stack) {
                Direction dir = pointer.state().get(DispenserBlock.FACING);
                World world = pointer.world();
                double d = world.random.nextDouble() * 0.1 + 0.2;
                Vec3d center = pointer.centerPos();
                double x = center.getX() + (double) dir.getOffsetX() * (1.125 + d);
                double y = center.getY() + (double) dir.getOffsetY() * 1.125;
                double z = center.getZ() + (double) dir.getOffsetZ() * (1.125 + d);
                BlockPos targetPos = pointer.pos().offset(dir);
                double yOffset;
                boolean allowLiquid = "electric".equals(kind);
                if (world.getFluidState(targetPos).isIn(FluidTags.WATER)
                        || (allowLiquid && world.getFluidState(targetPos).isIn(FluidTags.LAVA))) {
                    yOffset = 1.0;
                } else {
                    boolean belowLiquid = world.getFluidState(targetPos.down()).isIn(FluidTags.WATER)
                            || (allowLiquid && world.getFluidState(targetPos.down()).isIn(FluidTags.LAVA));
                    if (!world.getBlockState(targetPos).isAir() || !belowLiquid) {
                        return fallback.dispense(pointer, stack);
                    }
                    yOffset = 0.0;
                }
                Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
                boat.setBoatKind(kind);
                boat.setPosition(x, y + yOffset, z);
                boat.setYaw(dir.asRotation());
                world.spawnEntity(boat);
                stack.decrement(1);
                return stack;
            }
        });
    }

    private static void reportContent(net.minecraft.server.MinecraftServer server) {
        int modRecipes = 0;
        for (var recipe : com.ic2port.fabric.v121.util.Recipe121.values(server)) {
            //? if <1.21.2 {
            if (MOD_ID.equals(recipe.id().getNamespace())) modRecipes++;
            //? } else {
            /*if (MOD_ID.equals(recipe.id().getValue().getNamespace())) modRecipes++;*/
            //? }
        }
        int blocks = 0;
        for (Identifier id : Registries.BLOCK.getIds()) {
            if (MOD_ID.equals(id.getNamespace())) blocks++;
        }
        int items = 0;
        for (Identifier id : Registries.ITEM.getIds()) {
            if (MOD_ID.equals(id.getNamespace())) items++;
        }
        LOGGER.info("ic2port content: blocks={}, items={}, recipes={}", blocks, items, modRecipes);
    }
}
