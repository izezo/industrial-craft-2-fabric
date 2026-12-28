package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModBlocks1201;
import net.minecraft.world.level.block.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.sounds.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.Set;

public class ExplosiveBlock1201 extends Block implements SimpleWaterloggedBlock {
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty WATERLOGGED = net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;
    static final ThreadLocal<java.util.UUID> CHAIN_PLACER = new ThreadLocal<>();
    private final float power;
    private final int fuse;
    public ExplosiveBlock1201(Properties settings, float power, int fuse) { super(settings); this.power = power; this.fuse = fuse;
        registerDefaultState(getStateDefinition().any().setValue(WATERLOGGED, false)); }
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) { builder.add(WATERLOGGED); }
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(WATERLOGGED, ctx.getLevel().getFluidState(ctx.getClickedPos()).is(net.minecraft.world.level.material.Fluids.WATER)); }
    @Override public net.minecraft.world.level.material.FluidState getFluidState(BlockState state) {
        //? if <26.4 {
        return state.getValue(WATERLOGGED) ? net.minecraft.world.level.material.Fluids.WATER.getSource(false) : super.getFluidState(state); }
        //? } else {
        /*return state.getValue(WATERLOGGED) ? net.minecraft.world.level.material.Fluids.WATER.getSource() : super.getFluidState(state); }*///? }
    @Override protected BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world, net.minecraft.world.level.ScheduledTickAccess tickView, BlockPos pos, Direction dir, BlockPos neighborPos, BlockState neighbor, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) tickView.scheduleTick(pos, net.minecraft.world.level.material.Fluids.WATER, net.minecraft.world.level.material.Fluids.WATER.getTickDelay(world));
        return super.updateShape(state, world, tickView, pos, dir, neighborPos, neighbor, random); }
    public static boolean supports(String id) { return Set.of("dynamite", "fluid_dynamite", "itnt", "industrial_tnt", "nuke").contains(id); }
    public static ExplosiveEntity1201 spawn(Level world, Vec3 position, Vec3 velocity, float power, int fuse, boolean sticky) {
        return spawn(world, position, velocity, power, fuse, sticky, sticky, false);
    }
    public static ExplosiveEntity1201 spawn(Level world, Vec3 position, Vec3 velocity, float power, int fuse,
            boolean sticky, boolean stuck, boolean underwater) {
        ExplosiveEntity1201 entity = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        entity.setPos(position); entity.setDeltaMovement(velocity);
        entity.configure(power, fuse, sticky, stuck, underwater);
        world.addFreshEntity(entity);
        world.playSound(null, position.x, position.y, position.z, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
        return entity;
    }
    protected boolean isFluidDynamite() {
        return "fluid_dynamite".equals(BuiltInRegistries.BLOCK.getKey(this).getPath());
    }
    protected byte blockKind() {
        String path = BuiltInRegistries.BLOCK.getKey(this).getPath();
        if ("fluid_dynamite".equals(path)) return ExplosiveEntity1201.KIND_FLUID_DYNAMITE;
        if ("dynamite".equals(path)) return ExplosiveEntity1201.KIND_DYNAMITE;
        return ExplosiveEntity1201.KIND_ITNT;
    }
    public boolean prime(Level world, BlockPos pos, boolean chain) {
        return prime(world, pos, chain, null);
    }
    public boolean prime(Level world, BlockPos pos, boolean chain,
            @org.jetbrains.annotations.Nullable Player actor) {
        if (world.isClientSide() || !world.getBlockState(pos).is(this)) return false;
        world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        ExplosiveEntity1201 entity = spawn(world, Vec3.atBottomCenterOf(pos), Vec3.ZERO, power,
                chain ? 10 + world.getRandom().nextInt(20) : fuse, false, false, isFluidDynamite());
        entity.setBlockKind(blockKind());
        if (actor != null) entity.setPlacer(actor);
        return true;
    }
    public static boolean hasClaimModLoaded() {
        net.fabricmc.loader.api.FabricLoader loader = net.fabricmc.loader.api.FabricLoader.getInstance();
        return loader.isModLoaded("flan") || loader.isModLoaded("goml")
                || loader.isModLoaded("openpartiesandclaims") || loader.isModLoaded("ftbchunks")
                || loader.isModLoaded("cadmus") || loader.isModLoaded("yet_another_world_protector")
                || loader.isModLoaded("yawp");
    }
    public static boolean canModifyWithoutActor(Level world, BlockPos pos) {
        if (world == null || pos == null) return false;
        if (hasClaimModLoaded()) return false;
        if (world instanceof net.minecraft.server.level.ServerLevel sw
                && SpecialMachineBlockEntity1201.isWithinSpawnProtection(sw, pos)) {
            return false;
        }
        return true;
    }
    @Override public void onPlace(BlockState state, Level world, BlockPos pos, BlockState old, boolean notify) { if (!world.isClientSide() && !old.is(this) && world.hasNeighborSignal(pos) && canModifyWithoutActor(world, pos)) prime(world, pos, false); }
    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block source, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, source, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, source, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block source, BlockPos from, boolean notify) { if (!world.isClientSide() && world.hasNeighborSignal(pos) && canModifyWithoutActor(world, pos)) prime(world, pos, false); }
    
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
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.FLINT_AND_STEEL) && !held.is(Items.FIRE_CHARGE)) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClientSide() ? null : world.getBlockEntity(pos))) {
            return InteractionResult.FAIL;
        }
        if (!world.isClientSide()) {
            if (!prime(world, pos, false, player)) return InteractionResult.FAIL;
            if (!player.isCreative()) { if (held.is(Items.FIRE_CHARGE)) held.shrink(1); else held.hurtAndBreak(1, player, com.ic2port.fabric.v26.util.World121.slotForHand(hand)); }
        }
        return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
    }
    @Override public void onProjectileHit(Level world, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (!projectile.isOnFire()) return;
        BlockPos hitPos = hit.getBlockPos();
        Player shooter = projectile.getOwner() instanceof Player p ? p : null;
        if (shooter == null) return;
        if (shooter != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                world, shooter, hitPos, state, world.getBlockEntity(hitPos))) {
            return;
        }
        prime(world, hitPos, false, shooter);
    }
    @Override public boolean dropFromExplosion(Explosion explosion) { return false; }
    @Override public void wasExploded(net.minecraft.server.level.ServerLevel world, BlockPos pos, Explosion explosion) {
        ExplosiveEntity1201 entity = spawn(world, Vec3.atBottomCenterOf(pos), Vec3.ZERO, power,
                10 + world.getRandom().nextInt(20), false, false, isFluidDynamite());
        entity.setBlockKind(blockKind());
            java.util.UUID chainPlacer = CHAIN_PLACER.get();
            if (chainPlacer != null) entity.setPlacerUuid(chainPlacer);
    }
}
