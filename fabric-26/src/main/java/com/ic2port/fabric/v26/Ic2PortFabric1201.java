package com.ic2port.fabric.v26;

import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.world.OreGeneration1201;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ic2port.fabric.v26.block.Ic2SheetBlock1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v26.fluid.ModFluids1201;
import com.ic2port.fabric.v26.item.ChainsawItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.network.PlayerKeyState1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v26.special.CableAppearance1201;
import com.ic2port.fabric.v26.special.ExplosiveBlock1201;
import com.ic2port.fabric.v26.special.ExplosiveEntity1201;
import com.ic2port.fabric.v26.special.NukeBlock1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import com.ic2port.fabric.v26.recipe.ModernVanillaCompat26;
import com.ic2port.fabric.v26.world.Ic2LootTables1201;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
//? if <26.3 {
import net.fabricmc.fabric.api.registry.CompostableRegistry;
//? } else {
/*import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.component.Compostable;*///? }
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import com.ic2port.fabric.v26.util.Fuel121;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.Registry;
import net.minecraft.core.dispenser.BlockSource;
//? if <26.4 {
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
//? } else {
/*import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.core.Holder;
import com.mojang.serialization.MapCodec;*///? }
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.Vec3;

/** Fabric-only registration layer for the 1.20.1 adapter. */
public final class Ic2PortFabric1201 implements ModInitializer {
    public static final String MOD_ID = "ic2port";
    public static final Identifier POST_CLAIM_BREAK_PHASE = Identifier.fromNamespaceAndPath(MOD_ID, "post_claim_break");
    private static final ThreadLocal<Boolean> PERMISSION_PROBE_ONLY = ThreadLocal.withInitial(() -> false);
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Runs PlayerBlockBreakEvents.BEFORE as a read-only permission/claim probe without triggering side-effectful IC2 break handlers. */
    public static boolean checkBlockBreakPermission(Level world,
            net.minecraft.world.entity.player.Player player, BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state,
            @org.jetbrains.annotations.Nullable net.minecraft.world.level.block.entity.BlockEntity entity) {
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

    /** Centralized player world-modification guard: checks non-null player, mayBuild, mayInteract, and server-side claim veto. */
    public static boolean canModifyWorld(Level world,
            @org.jetbrains.annotations.Nullable net.minecraft.world.entity.player.Player player,
            BlockPos pos) {
        if (world == null || player == null || pos == null) return false;
        return canModifyWorld(world, player, pos, world.getBlockState(pos),
                world.isClientSide() ? null : world.getBlockEntity(pos));
    }

    public static boolean canModifyWorld(Level world,
            @org.jetbrains.annotations.Nullable net.minecraft.world.entity.player.Player player,
            BlockPos pos, net.minecraft.world.level.block.state.BlockState state,
            @org.jetbrains.annotations.Nullable net.minecraft.world.level.block.entity.BlockEntity entity) {
        if (world == null || player == null || pos == null) return false;
        if (!player.mayBuild() || !world.mayInteract(player, pos)) return false;
        if (!world.isClientSide()) {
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
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(MOD_ID, "condensator_repair"),
                CondensatorRepairRecipe1201.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(MOD_ID, "charge_transfer_shaped"),
                ChargeTransferRecipe1201.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Identifier.fromNamespaceAndPath(MOD_ID, "jetpack_attach"),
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
            boolean adminBypass = player != null && player.isCreative() && com.ic2port.fabric.v26.util.World121.hasOpPermission(player);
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
            if (player != null && (!player.mayBuild() || !world.mayInteract(player, pos))) {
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
                if (!world.isClientSide()) {
                    cable.foamed = false;
                    cable.foamColor = 0xffffff;
                    cable.cover = null;
                    cable.update();
                }
                return false;
            }
            if (!world.isClientSide() && player != null && !player.isCreative()) {
                ItemStack mainHand = player.getMainHandItem();
                if (mainHand.getItem() instanceof ChainsawItem1201 chainsaw
                        && ChainsawItem1201.isShearMode(mainHand)
                        && ChainsawItem1201.isShearableBlock(state)) {
                    long stored = ChainsawItem1201.charge(mainHand);
                    if (stored >= chainsaw.energyPerBlock()) {
                        world.removeBlock(pos, false);
                        world.levelEvent(2001, pos, Block.getId(state));
                        player.awardStat(net.minecraft.stats.Stats.BLOCK_MINED.get(state.getBlock()));
                        if (state.is(Blocks.TALL_SEAGRASS)) {
                            Block.popResource(world, pos, new ItemStack(Items.SEAGRASS, 2));
                        } else if (state.is(Blocks.TALL_GRASS)) {
                            Block.popResource(world, pos, new ItemStack(Items.SHORT_GRASS, 2));
                        } else if (state.is(Blocks.LARGE_FERN)) {
                            Block.popResource(world, pos, new ItemStack(Items.FERN, 2));
                        } else {
                            Block.popResource(world, pos, new ItemStack(state.getBlock()));
                        }
                        ChainsawItem1201.setCharge(mainHand, stored - chainsaw.energyPerBlock());
                        world.playSound(null, pos, ModSounds1201.CHAINSAW_USE,
                                SoundSource.PLAYERS, 0.45f, 0.95f + world.getRandom().nextFloat() * 0.1f);
                        return false;
                    }
                }
            }
            return true;
        });
        OreGeneration1201.registerFeatures();
        OreGeneration1201.initialize();
        Ic2LootTables1201.initialize();
        ModernVanillaCompat26.initialize();
        Ic2Advancements1201.initialize();
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(
                Ic2SheetBlock1201::onAllowDamage);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(
                ElectricArmorItem1201::absorbHit);
        // One EU transfer pass per world tick, after every machine has produced
        // or spent energy. Keeping it here avoids a per-machine cable walk.
        ServerTickEvents.END_LEVEL_TICK.register(world -> {
            WorldEnergyNetworks1201.get(world).tickAll();
            RadiationStatusEffect1201.tickWorldRadiation(world);
            for (var player : world.players()) {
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
        ServerLevelEvents.UNLOAD.register((server, world) -> {
            WorldEnergyNetworks1201.clearWorld(world);
            LogisticsBlockEntity1201.clearWorld(world);
            NukeBlock1201.clearWorld(world);
        });
        ServerChunkEvents.CHUNK_UNLOAD.register((world, chunk) ->
                WorldEnergyNetworks1201.invalidateChunk(world, chunk.getPos()));
        ServerChunkEvents.CHUNK_LOAD.register((world, chunk, generated) ->
                WorldEnergyNetworks1201.invalidateChunkAndNeighbors(world, chunk.getPos()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (!handler.player.entityTags().contains("ic2port_guide_given")) {
                handler.player.addTag("ic2port_guide_given");
                Item guideItem = ModItems1201.byId("guide_book");
                if (guideItem != null) {
                    ItemStack book = new ItemStack(guideItem);
                    if (!handler.player.getInventory().add(book)) {
                        com.ic2port.fabric.v26.util.World121.dropItem(handler.player, book, false, false);
                    }
                }
            }
        });
        ServerLifecycleEvents.SERVER_STARTING.register(server ->
                com.ic2port.fabric.v26.util.ItemNbt1206.setActiveRegistries(server.registryAccess()));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
                com.ic2port.fabric.v26.util.ItemNbt1206.setActiveRegistries(server.registryAccess());
                //? if <26.3 {
            com.ic2port.fabric.v26.util.Fuel121.setActive(server.fuelValues());
            //? } else {
            /*com.ic2port.fabric.v26.util.Fuel121.setActiveServer(server);*///? }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
                com.ic2port.fabric.v26.util.ItemNbt1206.setActiveRegistries(null);
                //? if <26.3 {
                com.ic2port.fabric.v26.util.Fuel121.setActive(null);
                //? } else {
                /*com.ic2port.fabric.v26.util.Fuel121.setActiveServer(null);*///? }
        });
        SelfTest1201.install();
    }

    private static void registerFuel(String itemId, int burnTime) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MOD_ID, itemId));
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
        //? if <26.4 {
        DefaultDispenseItemBehavior bucketBehavior = new DefaultDispenseItemBehavior() {
            private final DefaultDispenseItemBehavior fallback = new DefaultDispenseItemBehavior();

            @Override
            protected ItemStack execute(BlockSource pointer, ItemStack stack) {
                if (stack.getItem() instanceof DispensibleContainerItem fmi) {
                    BlockPos target = pointer.pos().relative(pointer.state().getValue(DispenserBlock.FACING));
                    Level world = pointer.level();
                    if (!ExplosiveBlock1201.canModifyWithoutActor(world, target)) return stack;
                    if (fmi.emptyContents(null, world, target, null)) {
                        fmi.checkExtraContent(null, world, stack, target);
                        return new ItemStack(Items.BUCKET);
                    }
                }
                return fallback.dispense(pointer, stack);
            }
        };
        for (Item bucket : ModFluids1201.BUCKETS.values()) {
            DispenserBlock.registerBehavior(bucket, bucketBehavior);
        }
        //? } else {
        /*DispenseBehavior bucketBehavior = new DispenseBehavior() {
            final MapCodec<DispenseBehavior> codec = MapCodec.unit(this);
            @Override public MapCodec<? extends DispenseBehavior> codec() { return codec; }
            @Override public DispenseBehavior.DispenseResult execute(BlockSource pointer, ItemStack stack) {
                if (stack.getItem() instanceof DispensibleContainerItem fmi) {
                    BlockPos target = pointer.pos().relative(pointer.state().getValue(DispenserBlock.FACING));
                    Level world = pointer.level();
                    if (fmi.emptyContents(null, world, target, null)) {
                        fmi.checkExtraContent(null, world, stack, target);
                        return DispenseBehavior.DispenseResult.success(new ItemStack(Items.BUCKET));
                    }
                }
                return DropItemDispenseBehavior.INSTANCE.execute(pointer, stack);
            }
        };
        Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, "ic2_bucket"), bucketBehavior.codec());
        net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents.MODIFY.register(ctx -> {
            var holder = Holder.direct(java.util.List.of(bucketBehavior));
            for (Item bucket : ModFluids1201.BUCKETS.values()) {
                ctx.modify(bucket, b -> b.set(net.minecraft.core.component.DataComponents.DISPENSE_BEHAVIOR, holder));
            }
        });*///? }

        // Dynamite & Sticky Dynamite dispenser throwing
        registerDynamiteDispenser("dynamite", false);
        registerDynamiteDispenser("sticky_dynamite", true);

        // IC2 Boats dispenser launching
        registerBoatDispenser("rubber_boat", "rubber");
        registerBoatDispenser("carbon_boat", "carbon");
        registerBoatDispenser("electric_boat", "electric");
    }

    private static void registerCompostable(String itemId, float chance) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MOD_ID, itemId));
        if (item == Items.AIR) item = ModItems1201.byId(itemId);
        if (item != null && item != Items.AIR) {
            //? if <26.3 {
            CompostableRegistry.INSTANCE.add(item, chance);
            //? } else {
            /*String providerPath = chance >= 0.99f ? "compostable/always_add_one"
                    : chance >= 0.75f ? "compostable/medium_high"
                    : chance >= 0.55f ? "compostable/medium"
                    : chance >= 0.40f ? "compostable/low_medium" : "compostable/low";
            Item target = item;
            var key = ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, Identifier.withDefaultNamespace(providerPath));
            DefaultItemComponentEvents.MODIFY.register(ctx ->
                    ctx.modify(target, b -> b.set(DataComponents.COMPOSTABLE, new Compostable(key))));*///? }
        }
    }

    private static void registerFlammable(FlammableBlockRegistry registry, String blockId, int burn, int spread) {
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(MOD_ID, blockId));
        if (block != Blocks.AIR) {
            registry.add(block, burn, spread);
        }
    }

    private static void registerDynamiteDispenser(String itemId, boolean sticky) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MOD_ID, itemId));
        if (item == Items.AIR) item = ModItems1201.byId(itemId);
        if (item == null || item == Items.AIR) return;
        //? if <26.4 {
        DispenserBlock.registerBehavior(item, new DefaultDispenseItemBehavior() {
            @Override
            protected ItemStack execute(BlockSource pointer, ItemStack stack) {
                Direction dir = pointer.state().getValue(DispenserBlock.FACING);
                if (!ExplosiveBlock1201.canModifyWithoutActor(pointer.level(), pointer.pos().relative(dir))) {
                    return stack;
                }
                Position loc = DispenserBlock.getDispensePosition(pointer);
                ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(pointer.level(),
                        new Vec3(loc.x(), loc.y(), loc.z()),
                        new Vec3(dir.getStepX(), dir.getStepY() + 0.1, dir.getStepZ()).scale(0.9),
                        2, 40, sticky, false, false);
                ent.setBlockKind(ExplosiveEntity1201.KIND_DYNAMITE);
                stack.shrink(1);
                return stack;
            }
        });
        //? } else {
        /*DispenseBehavior dynBehavior = new DispenseBehavior() {
            final MapCodec<DispenseBehavior> codec = MapCodec.unit(this);
            @Override public MapCodec<? extends DispenseBehavior> codec() { return codec; }
            @Override public DispenseBehavior.DispenseResult execute(BlockSource pointer, ItemStack stack) {
                Direction dir = pointer.state().getValue(DispenserBlock.FACING);
                if (!ExplosiveBlock1201.canModifyWithoutActor(pointer.level(), pointer.pos().relative(dir))) {
                    return DispenseBehavior.DispenseResult.failure();
                }
                Position loc = DispenserBlock.getDispensePosition(pointer);
                ExplosiveEntity1201 ent = ExplosiveBlock1201.spawn(pointer.level(),
                        new Vec3(loc.x(), loc.y(), loc.z()),
                        new Vec3(dir.getStepX(), dir.getStepY() + 0.1, dir.getStepZ()).scale(0.9),
                        2, 40, sticky, false, false);
                ent.setBlockKind(ExplosiveEntity1201.KIND_DYNAMITE);
                stack.shrink(1);
                return DispenseBehavior.DispenseResult.success(stack);
            }
        };
        Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, "dispense_" + itemId), dynBehavior.codec());
        Item targetDyn = item;
        net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents.MODIFY.register(ctx ->
                ctx.modify(targetDyn, b -> b.set(net.minecraft.core.component.DataComponents.DISPENSE_BEHAVIOR, Holder.direct(java.util.List.of(dynBehavior)))));*///? }
    }

    private static void registerBoatDispenser(String itemId, String kind) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MOD_ID, itemId));
        if (item == Items.AIR) item = ModItems1201.byId(itemId);
        if (item == null || item == Items.AIR) return;
        //? if <26.4 {
        DispenserBlock.registerBehavior(item, new DefaultDispenseItemBehavior() {
            private final DefaultDispenseItemBehavior fallback = new DefaultDispenseItemBehavior();

            @Override
            protected ItemStack execute(BlockSource pointer, ItemStack stack) {
                Direction dir = pointer.state().getValue(DispenserBlock.FACING);
                Level world = pointer.level();
                double d = world.getRandom().nextDouble() * 0.1 + 0.2;
                Vec3 center = pointer.center();
                double x = center.x() + (double) dir.getStepX() * (1.125 + d);
                double y = center.y() + (double) dir.getStepY() * 1.125;
                double z = center.z() + (double) dir.getStepZ() * (1.125 + d);
                BlockPos targetPos = pointer.pos().relative(dir);
                double yOffset;
                boolean allowLiquid = "electric".equals(kind);
                if (world.getFluidState(targetPos).is(FluidTags.WATER)
                        || (allowLiquid && world.getFluidState(targetPos).is(FluidTags.LAVA))) {
                    yOffset = 1.0;
                } else {
                    boolean belowLiquid = world.getFluidState(targetPos.below()).is(FluidTags.WATER)
                            || (allowLiquid && world.getFluidState(targetPos.below()).is(FluidTags.LAVA));
                    if (!world.getBlockState(targetPos).isAir() || !belowLiquid) {
                        return fallback.dispense(pointer, stack);
                    }
                    yOffset = 0.0;
                }
                Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
                boat.setBoatKind(kind);
                boat.setPos(x, y + yOffset, z);
                boat.setYRot(dir.toYRot());
                world.addFreshEntity(boat);
                stack.shrink(1);
                return stack;
            }
        });
        //? } else {
        /*DispenseBehavior boatBehavior = new DispenseBehavior() {
            final MapCodec<DispenseBehavior> codec = MapCodec.unit(this);
            @Override public MapCodec<? extends DispenseBehavior> codec() { return codec; }
            @Override public DispenseBehavior.DispenseResult execute(BlockSource pointer, ItemStack stack) {
                Direction dir = pointer.state().getValue(DispenserBlock.FACING);
                Level world = pointer.level();
                double d = world.getRandom().nextDouble() * 0.1 + 0.2;
                Vec3 center = pointer.center();
                double x = center.x() + (double) dir.getStepX() * (1.125 + d);
                double y = center.y() + (double) dir.getStepY() * 1.125;
                double z = center.z() + (double) dir.getStepZ() * (1.125 + d);
                BlockPos targetPos = pointer.pos().relative(dir);
                double yOffset;
                boolean allowLiquid = "electric".equals(kind);
                if (world.getFluidState(targetPos).is(FluidTags.WATER)
                        || (allowLiquid && world.getFluidState(targetPos).is(FluidTags.LAVA))) {
                    yOffset = 1.0;
                } else {
                    boolean belowLiquid = world.getFluidState(targetPos.below()).is(FluidTags.WATER)
                            || (allowLiquid && world.getFluidState(targetPos.below()).is(FluidTags.LAVA));
                    if (!world.getBlockState(targetPos).isAir() || !belowLiquid) {
                        return DropItemDispenseBehavior.INSTANCE.execute(pointer, stack);
                    }
                    yOffset = 0.0;
                }
                Ic2BoatEntity1201 boat = new Ic2BoatEntity1201(ModBlocks1201.IC2_BOAT_ENTITY, world);
                boat.setBoatKind(kind);
                boat.setPos(x, y + yOffset, z);
                boat.setYRot(dir.toYRot());
                world.addFreshEntity(boat);
                stack.shrink(1);
                return DispenseBehavior.DispenseResult.success(stack);
            }
        };
        Registry.register(BuiltInRegistries.DISPENSE_BEHAVIOR_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, "dispense_" + itemId), boatBehavior.codec());
        Item targetBoat = item;
        net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents.MODIFY.register(ctx ->
                ctx.modify(targetBoat, b -> b.set(net.minecraft.core.component.DataComponents.DISPENSE_BEHAVIOR, Holder.direct(java.util.List.of(boatBehavior)))));*///? }
    }

    private static void reportContent(net.minecraft.server.MinecraftServer server) {
        int modRecipes = 0;
        for (var recipe : com.ic2port.fabric.v26.util.Recipe121.values(server)) {
            if (MOD_ID.equals(recipe.id().identifier().getNamespace())) modRecipes++;
        }
        int blocks = 0;
        for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
            if (MOD_ID.equals(id.getNamespace())) blocks++;
        }
        int items = 0;
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            if (MOD_ID.equals(id.getNamespace())) items++;
        }
        LOGGER.info("ic2port content: blocks={}, items={}, recipes={}", blocks, items, modRecipes);
    }
}
