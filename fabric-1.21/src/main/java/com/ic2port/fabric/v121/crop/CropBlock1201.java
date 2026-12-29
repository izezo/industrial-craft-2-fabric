package com.ic2port.fabric.v121.crop;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropState;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.StateManager;
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.NbtCompound;

/** Crop sticks with server-authoritative planting, harvesting and breeding. */
public final class CropBlock1201 extends BlockWithEntity {
    public static final com.mojang.serialization.MapCodec<CropBlock1201> CODEC = createCodec(CropBlock1201::new);
    public static final IntProperty STAGE = IntProperty.of("stage", 0, 7);
    public static final net.minecraft.state.property.BooleanProperty CROSS = net.minecraft.state.property.BooleanProperty.of("cross");
    private static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 1, 15, 12, 15);
    public CropBlock1201(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(STAGE, 0).with(CROSS, false));
    }
    @Override protected com.mojang.serialization.MapCodec<? extends BlockWithEntity> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(STAGE, CROSS); }
    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        int height = state.get(STAGE) * 2 + 2;
        return Block.createCuboidShape(1, 0, 1, 15, height, 15);
    }
    @Override public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return world.getBlockState(pos.down()).isOf(Blocks.FARMLAND);
    }
    //? if <1.21.2 {
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        return !canPlaceAt(state, world, pos) ? Blocks.AIR.getDefaultState()
                : super.getStateForNeighborUpdate(state, direction, neighbor, world, pos, neighborPos);
    }
    //? } else {
    /*@Override public BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world,
            net.minecraft.world.tick.ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighbor, net.minecraft.util.math.random.Random random) {
        return !canPlaceAt(state, world, pos) ? Blocks.AIR.getDefaultState()
                : super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighbor, random);
    }*/
    //? }
    @Override public boolean emitsRedstonePower(BlockState state) { return state.get(STAGE) >= 7; }
    @Override public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        if (world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop
                && crop.hasCrop() && "red_wheat".equals(crop.state().cropId()) && crop.state().isMature()) {
            return 15;
        }
        return 0;
    }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new CropBlockEntity1201(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, ModBlocks1201.CROP_ENTITY, CropBlockEntity1201::tick);
    }
    
    @Override
    protected net.minecraft.util.ItemActionResult onUseWithItem(
            net.minecraft.item.ItemStack held, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v121.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, BlockHitResult hit) {
        return onUse(state, world, pos, player, Hand.MAIN_HAND, hit);
    }
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop)) return ActionResult.PASS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, crop)) {
            return ActionResult.FAIL;
        }
        ItemStack held = player.getStackInHand(hand);
        if (crop.hasCrop() && held.isOf(ModItems1201.byId("weeding_trowel"))) {
            if (!crop.state().isWeed() && crop.state().weedLevel() <= 0) {
                return ActionResult.PASS;
            }
            if (!world.isClient) {
                if (crop.state().isWeed()) {
                    crop.removeCrop();
                    dropStack(world, pos, new ItemStack(ModItems1201.byId("weed")));
                } else {
                    if (crop.state().weedLevel() > 20) {
                        dropStack(world, pos, new ItemStack(ModItems1201.byId("weed")));
                    }
                    crop.state().removeWeeds();
                }
                if (!player.isCreative()) held.damage(1, player, com.ic2port.fabric.v121.util.World121.slotForHand(hand));
                crop.markDirty();
                syncStage(world, pos);
            }
            return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
        }
        boolean isWeedExCell = held.isOf(ModItems1201.byId("weed_ex_cell"));
        boolean isUniWeedEx = !isWeedExCell
                && com.ic2port.fabric.v121.item.FluidCellItem1201.isUniversalCell(held)
                && isWeedExFluid(com.ic2port.fabric.v121.item.FluidCellItem1201.fluid(held))
                && com.ic2port.fabric.v121.item.FluidCellItem1201.amountMb(held) > 0;
        if (held.isOf(ModItems1201.byId("weed_ex")) || held.isOf(ModItems1201.byId("weed_ex_spray"))
                || isWeedExCell || isUniWeedEx) {
            if (crop.hasCrop() && crop.state().isWeed()) return ActionResult.PASS;
            if (!world.isClient) {
                int duration = isUniWeedEx
                        ? Math.min(6000, Math.max(1, com.ic2port.fabric.v121.item.FluidCellItem1201.amountMb(held) * 6))
                        : 6000;
                crop.applyWeedEx(duration);
                if (!player.isCreative()) {
                    Item retItem = null;
                    if (isUniWeedEx) {
                        retItem = held.getItem();
                    } else if (isWeedExCell) {
                        retItem = ModItems1201.byId("universal_fluid_cell");
                        if (retItem == null) retItem = ModItems1201.byId("empty_cell");
                    }
                    held.decrement(1);
                    if (retItem != null) {
                        player.getInventory().offerOrDrop(new ItemStack(retItem));
                    }
                }
            }
            return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
        }
        if (held.isOf(ModItems1201.byId("hydration_cell")) && crop.hasCrop()
                && !crop.state().isWeed() && !crop.state().isMature()) {
            if (!world.isClient) {
                crop.hydrate(6000);
                if (!player.isCreative()) {
                    if (held.getDamage() + 1 >= held.getMaxDamage()) {
                        held.decrement(1);
                        Item emptyCell = ModItems1201.byId("empty_cell");
                        if (emptyCell != null) {
                            player.getInventory().offerOrDrop(new ItemStack(emptyCell));
                        }
                    } else {
                        held.damage(1, player, com.ic2port.fabric.v121.util.World121.slotForHand(hand));
                    }
                }
            }
            return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
        }
        if (held.isOf(ModItems1201.byId("super_fertilizer")) && crop.hasCrop()
                && !crop.state().isWeed() && !crop.state().isMature()) {
            if (!world.isClient) {
                crop.fertilize(60, 12000);
                if (!player.isCreative()) held.decrement(1);
            }
            return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
        }
        if (held.isOf(ModItems1201.byId("crop_sticks")) && !crop.hasCrop() && !crop.hasCrossStick()) {
            if (!world.isClient) { crop.setCrossStick(true); if (!player.getAbilities().creativeMode) held.decrement(1); }
            return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
        }
        if (crop.hasCrop() && !crop.state().isWeed() && !crop.state().isMature()
                && (held.isOf(Items.BONE_MEAL) || held.isOf(ModItems1201.byId("fertilizer")))) {
            if (!world.isClient) { crop.fertilize(25, held.isOf(Items.BONE_MEAL) ? 400 : 1200); if (!player.getAbilities().creativeMode) held.decrement(1); }
            return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
        }
        if (crop.hasCrop() && crop.state().isMature()
                && !held.isOf(ModItems1201.byId("cropnalyzer"))
                && !held.isOf(ModItems1201.byId("crop_analyzer"))) {
            if (!world.isClient) {
                for (ItemStack drop : crop.harvest()) player.getInventory().offerOrDrop(drop);
                syncStage(world, pos);
            }
            return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
        }
        String species = species(held);
        if (!crop.hasCrop() && species != null) {
            if (!world.isClient) {
                NbtCompound data = com.ic2port.fabric.v121.util.ItemNbt1206.get(held);
                int growth = (data != null && data.contains("growth")) ? Math.max(1, com.ic2port.fabric.v121.util.Nbt121.getInt(data, "growth")) : 1;
                int gain = (data != null && data.contains("gain")) ? Math.max(1, com.ic2port.fabric.v121.util.Nbt121.getInt(data, "gain")) : 1;
                int resistance = (data != null && data.contains("resistance")) ? Math.max(1, com.ic2port.fabric.v121.util.Nbt121.getInt(data, "resistance")) : 1;
                CropState planted = new CropState(species, growth, gain, resistance);
                if (data != null && data.contains("scan")) planted.setScanLevel(com.ic2port.fabric.v121.util.Nbt121.getInt(data, "scan"));
                crop.setState(planted);
                if (crop.hasCrossStick()) {
                    Item sticks = ModItems1201.byId("crop_sticks");
                    if (sticks != null && !player.isCreative()) {
                        player.getInventory().offerOrDrop(new ItemStack(sticks));
                    }
                    crop.setCrossStick(false);
                }
                if (!player.isCreative()) held.decrement(1);
                syncStage(world, pos);
            }
            return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
        }
        return ActionResult.PASS;
    }
    public static void syncStage(World world, BlockPos pos) {
        if (world.isClient) return;
        if (world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop) {
            BlockState current = world.getBlockState(pos);
            if (!current.contains(STAGE)) return;
            int stage = crop.hasCrop() ? Math.min(7, crop.state().growthStage()) : 0;
            boolean cross = crop.hasCrossStick();
            boolean needStage = current.get(STAGE) != stage;
            boolean needCross = current.contains(CROSS) && current.get(CROSS) != cross;
            if (needStage || needCross) {
                BlockState next = current.with(STAGE, stage);
                if (next.contains(CROSS)) next = next.with(CROSS, cross);
                world.setBlockState(pos, next, Block.NOTIFY_ALL);
            }
            else if ("red_wheat".equals(crop.hasCrop() ? crop.state().cropId() : "")) {
                com.ic2port.fabric.v121.util.World121.updateNeighborsAlways(world, pos, current.getBlock());
            }
        }
    }
    private static boolean isWeedExFluid(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) {
        if (variant == null || variant.isBlank()) return false;
        Identifier id = Registries.FLUID.getId(variant.getFluid());
        return id != null && "ic2port".equals(id.getNamespace()) && "weed_ex".equals(id.getPath());
    }
    public static String species(ItemStack stack) {
        if (stack.isOf(Items.WHEAT_SEEDS)) return "wheat";
        if (stack.isOf(Items.MELON_SEEDS)) return "melon";
        if (stack.isOf(Items.PUMPKIN_SEEDS)) return "pumpkin";
        if (stack.isOf(Items.SUGAR_CANE)) return "reed";
        if (stack.isOf(Items.CACTUS)) return "cactus";
        if (stack.isOf(Items.COCOA_BEANS)) return "cocoa";
        if (stack.isOf(Items.SWEET_BERRIES)) return "blackthorn";
        if (stack.isOf(Items.NETHER_WART)) return "nether_wart";
        if (stack.isOf(Items.CARROT)) return "carrot";
        if (stack.isOf(Items.POTATO)) return "potato";
        if (stack.isOf(Items.BROWN_MUSHROOM)) return "brown_mushroom";
        if (stack.isOf(Items.RED_MUSHROOM)) return "red_mushroom";
        if (stack.isOf(Items.DANDELION)) return "dandelion";
        if (stack.isOf(Items.POPPY)) return "rose";
        if (stack.isOf(Items.ORANGE_TULIP)) return "tulip";
        if (stack.isOf(Items.PINK_TULIP)) return "carnation";
        if (stack.isOf(Items.VINE)) return "vine";
        Identifier id = Registries.ITEM.getId(stack.getItem());
        if (!id.getNamespace().equals("ic2port")) return null;
        String path = id.getPath();
        String species = null;
        if (path.equals("crop_seed_bag")) species = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? "" : com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "crop");
        else if (path.endsWith("_seed_bag")) species = path.substring(0, path.length() - 9);
        else if (path.startsWith("crop_seed_") && !path.equals("crop_seed_bag_generic")) species = path.substring(10);
        else if (path.equals("hops")) species = "hops";
        else if (path.equals("coffee_beans") || path.equals("coffee")) species = "coffee";
        else if (path.equals("terra_wart")) species = "terra_wart";
        else if (path.equals("milk_wart")) species = "milk_wart";
        else if (path.equals("bobs_yer_uncle_ranks_berry")) species = "bobs_yer_uncle_ranks_berry";
        else if (path.equals("oil_berry")) species = "oil_berry";
        if ("redwheat".equals(species)) species = "red_wheat";
        return CropRegistry.find(species) == null ? null : species;
    }
    @Override public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient && player != null && player.isCreative()
                && world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop) {
            crop.setSuppressDrops(true);
        }
        return super.onBreak(world, pos, state, player);
    }
    //? if <1.21.5 {
    @Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        handleCropCollision(state, world, pos, entity);
        super.onEntityCollision(state, world, pos, entity);
    }
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!moved && !state.isOf(next.getBlock()) && !world.isClient && world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop) {
            dropCropOnBreak(world, pos, crop);
        }
        super.onStateReplaced(state, world, pos, next, moved);
    }
    //? } else if <1.21.9 {
    /*@Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler) {
        handleCropCollision(state, world, pos, entity);
        super.onEntityCollision(state, world, pos, entity, handler);
    }
    @Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? } else {
    /*@Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler, boolean bl) {
        handleCropCollision(state, world, pos, entity);
        super.onEntityCollision(state, world, pos, entity, handler, bl);
    }
    @Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    public static void dropCropOnBreak(World world, BlockPos pos, CropBlockEntity1201 crop) {
        if (crop.shouldSuppressDrops()) return;
        if (crop.hasCrop()) {
            if (crop.state().isWeed()) {
                dropStack(world, pos, new ItemStack(ModItems1201.byId("weed")));
            } else {
                dropStack(world, pos, crop.seedBag());
                for (ItemStack drop : crop.harvest()) dropStack(world, pos, drop);
            }
        }
        if (crop.hasCrossStick()) dropStack(world, pos, new ItemStack(ModItems1201.byId("crop_sticks")));
    }

    private void handleCropCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop
                && (crop.hasCrop() || crop.hasCrossStick())) {
            if (crop.hasCrop() && "cactus".equals(crop.state().cropId()) && !crop.state().isWeed()
                    && crop.state().growthStage() >= 2
                    && entity instanceof LivingEntity) {
                com.ic2port.fabric.v121.util.Damage121.damage(entity, world, world.getDamageSources().cactus(), 1.0f);
            }
            if (crop.hasCrop() && "venomilia".equals(crop.state().cropId()) && crop.state().isMature()
                    && entity instanceof LivingEntity living
                    && !living.isSpectator()
                    && !(living instanceof PlayerEntity pl && pl.isCreative())
                    && !RadiationStatusEffect1201.hasHazmatProtection(living)) {
                living.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.POISON, 100, 0));
            }
            int res = crop.hasCrop() ? crop.state().resistance() : 0;
            if (entity instanceof LivingEntity living && !living.isSpectator() && living.isSprinting()
                    && !(living instanceof PlayerEntity pl && pl.isCreative() && pl.getAbilities().flying)
                    && world.random.nextInt(31) + 1 > res) {
                boolean allowed;
                if (living instanceof PlayerEntity pl) {
                    allowed = com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                            world, pl, pos, state, crop);
                } else {
                    boolean mobGrief;
                    //? if <1.21.11 {
                    mobGrief = world instanceof net.minecraft.server.world.ServerWorld _sw && _sw.getGameRules().getBoolean(net.minecraft.world.GameRules.DO_MOB_GRIEFING);
                    //? } else {
                    /*mobGrief = world instanceof net.minecraft.server.world.ServerWorld _sw && Boolean.TRUE.equals(_sw.getGameRules().getValue(net.minecraft.world.rule.GameRules.DO_MOB_GRIEFING));*/
                    //? }
                    allowed = mobGrief && !(world instanceof net.minecraft.server.world.ServerWorld sw
                            && com.ic2port.fabric.v121.special.SpecialMachineBlockEntity1201.isWithinSpawnProtection(sw, pos));
                }
                if (allowed) {
                    if (crop.hasCrop()) {
                        crop.setState(null);
                    }
                    world.breakBlock(pos, true);
                }
            }
        }
    }
}
