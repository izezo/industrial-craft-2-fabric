package com.ic2port.fabric.v114.crop;

import com.ic2port.core.crop.CropRegistry;
import com.ic2port.core.crop.CropState;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.StateManager;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.nbt.CompoundTag;

/** Crop sticks with server-authoritative planting, harvesting and breeding. */
public final class CropBlock1201 extends BlockWithEntity {
    public static final IntProperty STAGE = IntProperty.of("stage", 0, 7);
    public static final net.minecraft.state.property.BooleanProperty CROSS = net.minecraft.state.property.BooleanProperty.of("cross");
    private static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 1, 15, 12, 15);
    public CropBlock1201(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(STAGE, 0).with(CROSS, false));
    }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(STAGE, CROSS); }
    @Override public BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, EntityContext context) {
        int height = state.get(STAGE) * 2 + 2;
        return Block.createCuboidShape(1, 0, 1, 15, height, 15);
    }
    @Override public boolean canPlaceAt(BlockState state, net.minecraft.world.CollisionView world, BlockPos pos) {
        return com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(pos.down()), Blocks.FARMLAND);
    }
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighbor,
            IWorld world, BlockPos pos, BlockPos neighborPos) {
        return !canPlaceAt(state, world, pos) ? Blocks.AIR.getDefaultState()
                : super.getStateForNeighborUpdate(state, direction, neighbor, world, pos, neighborPos);
    }
    @Override public boolean emitsRedstonePower(BlockState state) { return state.get(STAGE) >= 7; }
    @Override public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        if (world.getBlockEntity(pos) instanceof CropBlockEntity1201
                && ((CropBlockEntity1201) (world.getBlockEntity(pos))).hasCrop() && "red_wheat".equals(((CropBlockEntity1201) (world.getBlockEntity(pos))).state().cropId()) && ((CropBlockEntity1201) (world.getBlockEntity(pos))).state().isMature()) { CropBlockEntity1201 crop = (CropBlockEntity1201) (world.getBlockEntity(pos)); 
            return 15;
        }
        return 0;
    }
    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) { return new CropBlockEntity1201(); }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof CropBlockEntity1201)) return ActionResult.PASS; CropBlockEntity1201 crop = (CropBlockEntity1201) (world.getBlockEntity(pos)); 
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, crop)) {
            return ActionResult.FAIL;
        }
        ItemStack held = player.getStackInHand(hand);
        if (crop.hasCrop() && com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("weeding_trowel"))) {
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
                if (!player.isCreative()) held.damage(1, player, p -> p.sendToolBreakStatus(hand));
                crop.markDirty();
                syncStage(world, pos);
            }
            return ActionResult.SUCCESS;
        }
        boolean isWeedExCell = com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("weed_ex_cell"));
        boolean isUniWeedEx = !isWeedExCell
                && com.ic2port.fabric.v114.item.FluidCellItem1201.isUniversalCell(held)
                && isWeedExFluid(com.ic2port.fabric.v114.item.FluidCellItem1201.fluid(held))
                && com.ic2port.fabric.v114.item.FluidCellItem1201.amountMb(held) > 0;
        if (com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("weed_ex"))
                || com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("weed_ex_spray"))
                || isWeedExCell || isUniWeedEx) {
            if (crop.hasCrop() && crop.state().isWeed()) return ActionResult.PASS;
            if (!world.isClient) {
                int duration = isUniWeedEx
                        ? Math.min(6000, Math.max(1, com.ic2port.fabric.v114.item.FluidCellItem1201.amountMb(held) * 6))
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
                        com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, new ItemStack(retItem));
                    }
                }
            }
            return ActionResult.SUCCESS;
        }
        if (com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("hydration_cell")) && crop.hasCrop()
                && !crop.state().isWeed() && !crop.state().isMature()) {
            if (!world.isClient) {
                crop.hydrate(6000);
                if (!player.isCreative()) {
                    if (held.getDamage() + 1 >= held.getMaxDamage()) {
                        held.decrement(1);
                        Item emptyCell = ModItems1201.byId("empty_cell");
                        if (emptyCell != null) {
                            com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, new ItemStack(emptyCell));
                        }
                    } else {
                        held.damage(1, player, p -> p.sendToolBreakStatus(hand));
                    }
                }
            }
            return ActionResult.SUCCESS;
        }
        if (com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("super_fertilizer")) && crop.hasCrop()
                && !crop.state().isWeed() && !crop.state().isMature()) {
            if (!world.isClient) {
                crop.fertilize(60, 12000);
                if (!player.isCreative()) held.decrement(1);
            }
            return ActionResult.SUCCESS;
        }
        if (com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("crop_sticks")) && !crop.hasCrop() && !crop.hasCrossStick()) {
            if (!world.isClient) { crop.setCrossStick(true); if (!player.abilities.creativeMode) held.decrement(1); }
            return ActionResult.SUCCESS;
        }
        if (crop.hasCrop() && !crop.state().isWeed() && !crop.state().isMature()
                && (com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.BONE_MEAL) || com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("fertilizer")))) {
            if (!world.isClient) { crop.fertilize(25, com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.BONE_MEAL) ? 400 : 1200); if (!player.abilities.creativeMode) held.decrement(1); }
            return ActionResult.SUCCESS;
        }
        if (crop.hasCrop() && crop.state().isMature()
                && !com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("cropnalyzer"))
                && !com.ic2port.fabric.v114.util.Misc116.isOf(held, ModItems1201.byId("crop_analyzer"))) {
            if (!world.isClient) {
                for (ItemStack drop : crop.harvest()) com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, drop);
                syncStage(world, pos);
            }
            return ActionResult.SUCCESS;
        }
        String species = species(held);
        if (!crop.hasCrop() && species != null) {
            if (!world.isClient) {
                CompoundTag data = held.getTag();
                int growth = (data != null && data.contains("growth")) ? Math.max(1, data.getInt("growth")) : 1;
                int gain = (data != null && data.contains("gain")) ? Math.max(1, data.getInt("gain")) : 1;
                int resistance = (data != null && data.contains("resistance")) ? Math.max(1, data.getInt("resistance")) : 1;
                CropState planted = new CropState(species, growth, gain, resistance);
                if (data != null && data.contains("scan")) planted.setScanLevel(data.getInt("scan"));
                crop.setState(planted);
                if (crop.hasCrossStick()) {
                    Item sticks = ModItems1201.byId("crop_sticks");
                    if (sticks != null && !player.isCreative()) {
                        com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, new ItemStack(sticks));
                    }
                    crop.setCrossStick(false);
                }
                if (!player.isCreative()) held.decrement(1);
                syncStage(world, pos);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }
    public static void syncStage(World world, BlockPos pos) {
        if (world.isClient) return;
        if (world.getBlockEntity(pos) instanceof CropBlockEntity1201) { CropBlockEntity1201 crop = (CropBlockEntity1201) (world.getBlockEntity(pos)); 
            BlockState current = world.getBlockState(pos);
            if (!current.contains(STAGE)) return;
            int stage = crop.hasCrop() ? Math.min(7, crop.state().growthStage()) : 0;
            boolean cross = crop.hasCrossStick();
            boolean needStage = current.get(STAGE) != stage;
            boolean needCross = current.contains(CROSS) && current.get(CROSS) != cross;
            if (needStage || needCross) {
                BlockState next = current.with(STAGE, stage);
                if (next.contains(CROSS)) next = next.with(CROSS, cross);
                world.setBlockState(pos, next, 3);
            }
            else if ("red_wheat".equals(crop.hasCrop() ? crop.state().cropId() : "")) {
                world.updateNeighborsAlways(pos, current.getBlock());
            }
        }
    }
    private static boolean isWeedExFluid(com.ic2port.fabric.v114.fluid.compat.FluidVariant variant) {
        if (variant == null || variant.isBlank()) return false;
        Identifier id = Reg119.FLUID.getId(variant.getFluid());
        return id != null && "ic2port".equals(id.getNamespace()) && "weed_ex".equals(id.getPath());
    }
    public static String species(ItemStack stack) {
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.WHEAT_SEEDS)) return "wheat";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.MELON_SEEDS)) return "melon";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.PUMPKIN_SEEDS)) return "pumpkin";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.SUGAR_CANE)) return "reed";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.CACTUS)) return "cactus";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.COCOA_BEANS)) return "cocoa";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.SWEET_BERRIES)) return "blackthorn";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.NETHER_WART)) return "nether_wart";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.CARROT)) return "carrot";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.POTATO)) return "potato";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.BROWN_MUSHROOM)) return "brown_mushroom";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.RED_MUSHROOM)) return "red_mushroom";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.DANDELION)) return "dandelion";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.POPPY)) return "rose";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.ORANGE_TULIP)) return "tulip";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.PINK_TULIP)) return "carnation";
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.VINE)) return "vine";
        Identifier id = Reg119.ITEM.getId(stack.getItem());
        if (!id.getNamespace().equals("ic2port")) return null;
        String path = id.getPath();
        String species = null;
        if (path.equals("crop_seed_bag")) species = stack.getTag() == null ? "" : stack.getTag().getString("crop");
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
    @Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!world.isClient && world.getBlockEntity(pos) instanceof CropBlockEntity1201) {
            CropBlockEntity1201 crop = (CropBlockEntity1201) world.getBlockEntity(pos);
            if (!crop.hasCrop() && !crop.hasCrossStick()) {
                super.onEntityCollision(state, world, pos, entity);
                return;
            }
            if (crop.hasCrop() && "cactus".equals(crop.state().cropId()) && !crop.state().isWeed()
                    && crop.state().growthStage() >= 2
                    && entity instanceof LivingEntity) {
                entity.damage(com.ic2port.fabric.v114.util.Damage119.cactus(world), 1.0f);
            }
            if (crop.hasCrop() && "venomilia".equals(crop.state().cropId()) && crop.state().isMature()
                    && entity instanceof LivingEntity
                    && !((LivingEntity) entity).isSpectator()
                    && !(entity instanceof PlayerEntity && ((PlayerEntity) entity).isCreative())
                    && !RadiationStatusEffect1201.hasHazmatProtection(((LivingEntity) (entity)))) { LivingEntity living = (LivingEntity) (entity); 
                living.addStatusEffect(new StatusEffectInstance(
                        StatusEffects.POISON, 100, 0));
            }
            int res = crop.hasCrop() ? crop.state().resistance() : 0;
            if (entity instanceof LivingEntity && !((LivingEntity) (entity)).isSpectator() && ((LivingEntity) (entity)).isSprinting()
                    && !(entity instanceof PlayerEntity && ((PlayerEntity) entity).isCreative() && ((PlayerEntity) entity).abilities.flying)
                    && world.random.nextInt(31) + 1 > res) { LivingEntity living = (LivingEntity) (entity); 
                boolean allowed;
                if (living instanceof PlayerEntity) { PlayerEntity pl = (PlayerEntity) (living); 
                    allowed = com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                            world, pl, pos, state, crop);
                } else {
                    allowed = world.getGameRules().getBoolean(GameRules.MOB_GRIEFING)
                            && !(world instanceof net.minecraft.server.world.ServerWorld
                            && com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201.isWithinSpawnProtection(
                                    (net.minecraft.server.world.ServerWorld) world, pos));
                }
                if (allowed) {
                    if (crop.hasCrop()) {
                        crop.setState(null);
                    }
                    world.breakBlock(pos, true);
                }
            }
        }
        super.onEntityCollision(state, world, pos, entity);
    }
    @Override public void onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient && player != null && player.isCreative()
                && world.getBlockEntity(pos) instanceof CropBlockEntity1201) {
            ((CropBlockEntity1201) world.getBlockEntity(pos)).setSuppressDrops(true);
        }
        super.onBreak(world, pos, state, player);
    }
    @Override public void onBlockRemoved(BlockState state, World world, BlockPos pos, BlockState next, boolean moved) {
        if (!moved && !com.ic2port.fabric.v114.util.Misc116.isOf(state, next.getBlock()) && !world.isClient && world.getBlockEntity(pos) instanceof CropBlockEntity1201) { CropBlockEntity1201 crop = (CropBlockEntity1201) (world.getBlockEntity(pos)); 
            if (!crop.shouldSuppressDrops()) {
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
        }
        super.onBlockRemoved(state, world, pos, next, moved);
    }
}
