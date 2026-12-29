package com.ic2port.fabric.v26.crop;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropState;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.*;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;

/** Crop sticks with server-authoritative planting, harvesting and breeding. */
public final class CropBlock1201 extends BaseEntityBlock {
    //? if <26.3 {
    public static final com.mojang.serialization.MapCodec<CropBlock1201> CODEC = simpleCodec(CropBlock1201::new);
    //? }
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 7);
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty CROSS = net.minecraft.world.level.block.state.properties.BooleanProperty.create("cross");
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);
    public CropBlock1201(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(STAGE, 0).setValue(CROSS, false));
    }
    //? if <26.3 {
    @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    //? }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(STAGE, CROSS); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        int height = state.getValue(STAGE) * 2 + 2;
        return Block.box(1, 0, 1, 15, height, 15);
    }
    @Override public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        return world.getBlockState(pos.below()).is(Blocks.FARMLAND);
    }
    @Override public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world,
            net.minecraft.world.level.ScheduledTickAccess tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighbor, net.minecraft.util.RandomSource random) {
        return !canSurvive(state, world, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, world, tickView, pos, direction, neighborPos, neighbor, random);
    }
    @Override public boolean isSignalSource(BlockState state) { return state.getValue(STAGE) >= 7; }
    @Override public int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        if (world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop
                && crop.hasCrop() && "red_wheat".equals(crop.state().cropId()) && crop.state().isMature()) {
            return 15;
        }
        return 0;
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CropBlockEntity1201(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModBlocks1201.CROP_ENTITY, CropBlockEntity1201::tick);
    }
    
    @Override
    protected net.minecraft.world.InteractionResult useItemOn(
            net.minecraft.world.item.ItemStack held, BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v26.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos,
            Player player, BlockHitResult hit) {
        return onUse(state, world, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop)) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, crop)) {
            return InteractionResult.FAIL;
        }
        ItemStack held = player.getItemInHand(hand);
        if (crop.hasCrop() && held.is(ModItems1201.byId("weeding_trowel"))) {
            if (!crop.state().isWeed() && crop.state().weedLevel() <= 0) {
                return InteractionResult.PASS;
            }
            if (!world.isClientSide()) {
                if (crop.state().isWeed()) {
                    crop.removeCrop();
                    popResource(world, pos, new ItemStack(ModItems1201.byId("weed")));
                } else {
                    if (crop.state().weedLevel() > 20) {
                        popResource(world, pos, new ItemStack(ModItems1201.byId("weed")));
                    }
                    crop.state().removeWeeds();
                }
                if (!player.isCreative()) held.hurtAndBreak(1, player, com.ic2port.fabric.v26.util.World121.slotForHand(hand));
                crop.setChanged();
                syncStage(world, pos);
            }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        boolean isWeedExCell = held.is(ModItems1201.byId("weed_ex_cell"));
        boolean isUniWeedEx = !isWeedExCell
                && com.ic2port.fabric.v26.item.FluidCellItem1201.isUniversalCell(held)
                && isWeedExFluid(com.ic2port.fabric.v26.item.FluidCellItem1201.fluid(held))
                && com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(held) > 0;
        if (held.is(ModItems1201.byId("weed_ex")) || held.is(ModItems1201.byId("weed_ex_spray"))
                || isWeedExCell || isUniWeedEx) {
            if (crop.hasCrop() && crop.state().isWeed()) return InteractionResult.PASS;
            if (!world.isClientSide()) {
                int duration = isUniWeedEx
                        ? Math.min(6000, Math.max(1, com.ic2port.fabric.v26.item.FluidCellItem1201.amountMb(held) * 6))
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
                    held.shrink(1);
                    if (retItem != null) {
                        com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(retItem));
                    }
                }
            }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        if (held.is(ModItems1201.byId("hydration_cell")) && crop.hasCrop()
                && !crop.state().isWeed() && !crop.state().isMature()) {
            if (!world.isClientSide()) {
                crop.hydrate(6000);
                if (!player.isCreative()) {
                    if (held.getDamageValue() + 1 >= held.getMaxDamage()) {
                        held.shrink(1);
                        Item emptyCell = ModItems1201.byId("empty_cell");
                        if (emptyCell != null) {
                            com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(emptyCell));
                        }
                    } else {
                        held.hurtAndBreak(1, player, com.ic2port.fabric.v26.util.World121.slotForHand(hand));
                    }
                }
            }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        if (held.is(ModItems1201.byId("super_fertilizer")) && crop.hasCrop()
                && !crop.state().isWeed() && !crop.state().isMature()) {
            if (!world.isClientSide()) {
                crop.fertilize(60, 12000);
                if (!player.isCreative()) held.shrink(1);
            }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        if (held.is(ModItems1201.byId("crop_sticks")) && !crop.hasCrop() && !crop.hasCrossStick()) {
            if (!world.isClientSide()) { crop.setCrossStick(true); if (!player.getAbilities().instabuild) held.shrink(1); }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        if (crop.hasCrop() && !crop.state().isWeed() && !crop.state().isMature()
                && (held.is(Items.BONE_MEAL) || held.is(ModItems1201.byId("fertilizer")))) {
            if (!world.isClientSide()) { crop.fertilize(25, held.is(Items.BONE_MEAL) ? 400 : 1200); if (!player.getAbilities().instabuild) held.shrink(1); }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        if (crop.hasCrop() && crop.state().isMature()
                && !held.is(ModItems1201.byId("cropnalyzer"))
                && !held.is(ModItems1201.byId("crop_analyzer"))) {
            if (!world.isClientSide()) {
                for (ItemStack drop : crop.harvest()) com.ic2port.fabric.v26.util.World121.giveBack(player, drop);
                syncStage(world, pos);
            }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        String species = species(held);
        if (!crop.hasCrop() && species != null) {
            if (!world.isClientSide()) {
                CompoundTag data = com.ic2port.fabric.v26.util.ItemNbt1206.get(held);
                int growth = (data != null && data.contains("growth")) ? Math.max(1, com.ic2port.fabric.v26.util.Nbt121.getInt(data, "growth")) : 1;
                int gain = (data != null && data.contains("gain")) ? Math.max(1, com.ic2port.fabric.v26.util.Nbt121.getInt(data, "gain")) : 1;
                int resistance = (data != null && data.contains("resistance")) ? Math.max(1, com.ic2port.fabric.v26.util.Nbt121.getInt(data, "resistance")) : 1;
                CropState planted = new CropState(species, growth, gain, resistance);
                if (data != null && data.contains("scan")) planted.setScanLevel(com.ic2port.fabric.v26.util.Nbt121.getInt(data, "scan"));
                crop.setState(planted);
                if (crop.hasCrossStick()) {
                    Item sticks = ModItems1201.byId("crop_sticks");
                    if (sticks != null && !player.isCreative()) {
                        com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(sticks));
                    }
                    crop.setCrossStick(false);
                }
                if (!player.isCreative()) held.shrink(1);
                syncStage(world, pos);
            }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        return InteractionResult.PASS;
    }
    public static void syncStage(Level world, BlockPos pos) {
        if (world.isClientSide()) return;
        if (world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop) {
            BlockState current = world.getBlockState(pos);
            if (!current.hasProperty(STAGE)) return;
            int stage = crop.hasCrop() ? Math.min(7, crop.state().growthStage()) : 0;
            boolean cross = crop.hasCrossStick();
            boolean needStage = current.getValue(STAGE) != stage;
            boolean needCross = current.hasProperty(CROSS) && current.getValue(CROSS) != cross;
            if (needStage || needCross) {
                BlockState next = current.setValue(STAGE, stage);
                if (next.hasProperty(CROSS)) next = next.setValue(CROSS, cross);
                world.setBlock(pos, next, Block.UPDATE_ALL);
            }
            else if ("red_wheat".equals(crop.hasCrop() ? crop.state().cropId() : "")) {
                com.ic2port.fabric.v26.util.World121.updateNeighborsAlways(world, pos, current.getBlock());
            }
        }
    }
    private static boolean isWeedExFluid(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) {
        if (variant == null || variant.isBlank()) return false;
        Identifier id = BuiltInRegistries.FLUID.getKey(variant.getFluid());
        return id != null && "ic2port".equals(id.getNamespace()) && "weed_ex".equals(id.getPath());
    }
    public static String species(ItemStack stack) {
        if (stack.is(Items.WHEAT_SEEDS)) return "wheat";
        if (stack.is(Items.MELON_SEEDS)) return "melon";
        if (stack.is(Items.PUMPKIN_SEEDS)) return "pumpkin";
        if (stack.is(Items.SUGAR_CANE)) return "reed";
        if (stack.is(Items.CACTUS)) return "cactus";
        if (stack.is(Items.COCOA_BEANS)) return "cocoa";
        if (stack.is(Items.SWEET_BERRIES)) return "blackthorn";
        if (stack.is(Items.NETHER_WART)) return "nether_wart";
        if (stack.is(Items.CARROT)) return "carrot";
        if (stack.is(Items.POTATO)) return "potato";
        if (stack.is(Items.BROWN_MUSHROOM)) return "brown_mushroom";
        if (stack.is(Items.RED_MUSHROOM)) return "red_mushroom";
        if (stack.is(Items.DANDELION)) return "dandelion";
        if (stack.is(Items.POPPY)) return "rose";
        if (stack.is(Items.ORANGE_TULIP)) return "tulip";
        if (stack.is(Items.PINK_TULIP)) return "carnation";
        if (stack.is(Items.VINE)) return "vine";
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals("ic2port")) return null;
        String path = id.getPath();
        String species = null;
        if (path.equals("crop_seed_bag")) species = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? "" : com.ic2port.fabric.v26.util.Nbt121.getString(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "crop");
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
    /*@Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler) {
        handleCropCollision(state, world, pos, entity);
        super.onEntityCollision(state, world, pos, entity, handler);
    }
    @Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        super.onStateReplaced(state, world, pos, moved);
    }*/
    @Override public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity, net.minecraft.world.entity.InsideBlockEffectApplier handler, boolean bl) {
        handleCropCollision(state, world, pos, entity);
        super.entityInside(state, world, pos, entity, handler, bl);
    }
    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        if (!world.isClientSide() && player != null && player.isCreative()
                && world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop) {
            crop.setSuppressDrops(true);
        }
        return super.playerWillDestroy(world, pos, state, player);
    }
    public static void dropCropOnBreak(Level world, BlockPos pos, CropBlockEntity1201 crop) {
        if (crop.shouldSuppressDrops()) return;
        if (crop.hasCrop()) {
            if (crop.state().isWeed()) {
                popResource(world, pos, new ItemStack(ModItems1201.byId("weed")));
            } else {
                popResource(world, pos, crop.seedBag());
                for (ItemStack drop : crop.harvest()) popResource(world, pos, drop);
            }
        }
        if (crop.hasCrossStick()) popResource(world, pos, new ItemStack(ModItems1201.byId("crop_sticks")));
    }

    private void handleCropCollision(BlockState state, Level world, BlockPos pos, Entity entity) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof CropBlockEntity1201 crop
                && (crop.hasCrop() || crop.hasCrossStick())) {
            if (crop.hasCrop() && "cactus".equals(crop.state().cropId()) && !crop.state().isWeed()
                    && crop.state().growthStage() >= 2
                    && entity instanceof LivingEntity) {
                com.ic2port.fabric.v26.util.Damage121.damage(entity, world, world.damageSources().cactus(), 1.0f);
            }
            if (crop.hasCrop() && "venomilia".equals(crop.state().cropId()) && crop.state().isMature()
                    && entity instanceof LivingEntity living
                    && !living.isSpectator()
                    && !(living instanceof Player pl && pl.isCreative())
                    && !RadiationStatusEffect1201.hasHazmatProtection(living)) {
                living.addEffect(new MobEffectInstance(
                        MobEffects.POISON, 100, 0));
            }
            int res = crop.hasCrop() ? crop.state().resistance() : 0;
            if (entity instanceof LivingEntity living && !living.isSpectator() && living.isSprinting()
                    && !(living instanceof Player pl && pl.isCreative() && pl.getAbilities().flying)
                    && world.getRandom().nextInt(31) + 1 > res) {
                boolean allowed;
                if (living instanceof Player pl) {
                    allowed = com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                            world, pl, pos, state, crop);
                } else {
                    allowed = world instanceof net.minecraft.server.level.ServerLevel sw
                            && Boolean.TRUE.equals(sw.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING))
                            && !com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201.isWithinSpawnProtection(sw, pos);
                }
                if (allowed) {
                    if (crop.hasCrop()) {
                        crop.setState(null);
                    }
                    world.destroyBlock(pos, true);
                }
            }
        }
    }
}
