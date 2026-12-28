package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.ModBlocks1201;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.*;
import net.minecraft.sound.*;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.registry.Registries;
import java.util.Set;

public class ExplosiveBlock1201 extends Block implements Waterloggable {
    public static final net.minecraft.state.property.BooleanProperty WATERLOGGED = net.minecraft.state.property.Properties.WATERLOGGED;
    static final ThreadLocal<java.util.UUID> CHAIN_PLACER = new ThreadLocal<>();
    private final float power;
    private final int fuse;
    public ExplosiveBlock1201(Settings settings, float power, int fuse) { super(settings); this.power = power; this.fuse = fuse;
        setDefaultState(getStateManager().getDefaultState().with(WATERLOGGED, false)); }
    @Override protected void appendProperties(net.minecraft.state.StateManager.Builder<Block, BlockState> builder) { builder.add(WATERLOGGED); }
    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(WATERLOGGED, ctx.getWorld().getFluidState(ctx.getBlockPos()).getFluid() == net.minecraft.fluid.Fluids.WATER); }
    @Override public net.minecraft.fluid.FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? net.minecraft.fluid.Fluids.WATER.getStill(false) : super.getFluidState(state); }
    //? if <1.21.2 {
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction dir, BlockState neighbor, net.minecraft.world.WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(WATERLOGGED)) world.scheduleFluidTick(pos, net.minecraft.fluid.Fluids.WATER, net.minecraft.fluid.Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, dir, neighbor, world, pos, neighborPos); }
    //? } else {
    /*@Override protected BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world, net.minecraft.world.tick.ScheduledTickView tickView, BlockPos pos, Direction dir, BlockPos neighborPos, BlockState neighbor, net.minecraft.util.math.random.Random random) {
        if (state.get(WATERLOGGED)) tickView.scheduleFluidTick(pos, net.minecraft.fluid.Fluids.WATER, net.minecraft.fluid.Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, world, tickView, pos, dir, neighborPos, neighbor, random); }*///? }
    public static boolean supports(String id) { return Set.of("dynamite", "fluid_dynamite", "itnt", "industrial_tnt", "nuke").contains(id); }
    public static ExplosiveEntity1201 spawn(World world, Vec3d position, Vec3d velocity, float power, int fuse, boolean sticky) {
        return spawn(world, position, velocity, power, fuse, sticky, sticky, false);
    }
    public static ExplosiveEntity1201 spawn(World world, Vec3d position, Vec3d velocity, float power, int fuse,
            boolean sticky, boolean stuck, boolean underwater) {
        ExplosiveEntity1201 entity = new ExplosiveEntity1201(ModBlocks1201.EXPLOSIVE_ENTITY, world);
        entity.setPosition(position); entity.setVelocity(velocity);
        entity.configure(power, fuse, sticky, stuck, underwater);
        world.spawnEntity(entity);
        world.playSound(null, position.x, position.y, position.z, SoundEvents.ENTITY_TNT_PRIMED, SoundCategory.BLOCKS, 1, 1);
        return entity;
    }
    protected boolean isFluidDynamite() {
        return "fluid_dynamite".equals(Registries.BLOCK.getId(this).getPath());
    }
    protected byte blockKind() {
        String path = Registries.BLOCK.getId(this).getPath();
        if ("fluid_dynamite".equals(path)) return ExplosiveEntity1201.KIND_FLUID_DYNAMITE;
        if ("dynamite".equals(path)) return ExplosiveEntity1201.KIND_DYNAMITE;
        return ExplosiveEntity1201.KIND_ITNT;
    }
    public boolean prime(World world, BlockPos pos, boolean chain) {
        return prime(world, pos, chain, null);
    }
    public boolean prime(World world, BlockPos pos, boolean chain,
            @org.jetbrains.annotations.Nullable PlayerEntity actor) {
        if (world.isClient || !world.getBlockState(pos).isOf(this)) return false;
        world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
        ExplosiveEntity1201 entity = spawn(world, Vec3d.ofBottomCenter(pos), Vec3d.ZERO, power,
                chain ? 10 + world.random.nextInt(20) : fuse, false, false, isFluidDynamite());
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
    public static boolean canModifyWithoutActor(World world, BlockPos pos) {
        if (world == null || pos == null) return false;
        if (hasClaimModLoaded()) return false;
        if (world instanceof net.minecraft.server.world.ServerWorld sw
                && SpecialMachineBlockEntity1201.isWithinSpawnProtection(sw, pos)) {
            return false;
        }
        return true;
    }
    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) { if (!world.isClient && !old.isOf(this) && world.isReceivingRedstonePower(pos) && canModifyWithoutActor(world, pos)) prime(world, pos, false); }
    //? if <1.21.2 {
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block source, BlockPos from, boolean notify) {
        super.neighborUpdate(state, world, pos, source, from, notify);
        ic2port$neighborUpdate(state, world, pos, source, from, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block source, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, source, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, source, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block source, BlockPos from, boolean notify) { if (!world.isClient && world.isReceivingRedstonePower(pos) && canModifyWithoutActor(world, pos)) prime(world, pos, false); }
    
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
        ItemStack held = player.getStackInHand(hand);
        if (!held.isOf(Items.FLINT_AND_STEEL) && !held.isOf(Items.FIRE_CHARGE)) return ActionResult.PASS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        if (!world.isClient) {
            if (!prime(world, pos, false, player)) return ActionResult.FAIL;
            if (!player.isCreative()) { if (held.isOf(Items.FIRE_CHARGE)) held.decrement(1); else held.damage(1, player, com.ic2port.fabric.v121.util.World121.slotForHand(hand)); }
        }
        return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
    }
    @Override public void onProjectileHit(World world, BlockState state, BlockHitResult hit, ProjectileEntity projectile) {
        if (!projectile.isOnFire()) return;
        BlockPos hitPos = hit.getBlockPos();
        PlayerEntity shooter = projectile.getOwner() instanceof PlayerEntity p ? p : null;
        if (shooter == null) return;
        if (shooter != null && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                world, shooter, hitPos, state, world.getBlockEntity(hitPos))) {
            return;
        }
        prime(world, hitPos, false, shooter);
    }
    @Override public boolean shouldDropItemsOnExplosion(Explosion explosion) { return false; }
    //? if <1.21.2 {
    @Override public void onDestroyedByExplosion(World world, BlockPos pos, Explosion explosion) {
        if (!world.isClient) {
            ExplosiveEntity1201 entity = spawn(world, Vec3d.ofBottomCenter(pos), Vec3d.ZERO, power,
                    10 + world.random.nextInt(20), false, false, isFluidDynamite());
            entity.setBlockKind(blockKind());
            java.util.UUID chainPlacer = CHAIN_PLACER.get();
            if (chainPlacer != null) entity.setPlacerUuid(chainPlacer);
        }
    }
    //? } else {
    /*@Override public void onDestroyedByExplosion(net.minecraft.server.world.ServerWorld world, BlockPos pos, Explosion explosion) {
        ExplosiveEntity1201 entity = spawn(world, Vec3d.ofBottomCenter(pos), Vec3d.ZERO, power,
                10 + world.random.nextInt(20), false, false, isFluidDynamite());
        entity.setBlockKind(blockKind());
            java.util.UUID chainPlacer = CHAIN_PLACER.get();
            if (chainPlacer != null) entity.setPlacerUuid(chainPlacer);
    }*/
    //? }
}
