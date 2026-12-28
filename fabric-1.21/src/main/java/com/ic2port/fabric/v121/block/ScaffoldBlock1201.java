package com.ic2port.fabric.v121.block;

import com.ic2port.fabric.v121.ModItems1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;

import java.util.ArrayDeque;
import java.util.HashSet;
import net.minecraft.block.Blocks;

/** Climbable Scaffold block with stick/iron-fence reinforcement and horizontal support-radius physics. */
public final class ScaffoldBlock1201 extends Block implements Waterloggable {
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    private static final VoxelShape COLLISION_SHAPE = Block.createCuboidShape(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private static final int MAX_SUPPORT_CHECKS = 4096;

    private static int topYExclusive(World world) {
        //? if <1.21.2 {
        return world.getTopY();
        //? } else {
        /*return world.getTopYInclusive() + 1;*/
        //? }
    }

    public ScaffoldBlock1201(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(WATERLOGGED, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        boolean water = context.getWorld().getFluidState(context.getBlockPos()).getFluid() == Fluids.WATER;
        return getDefaultState().with(WATERLOGGED, water);
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    //? if <1.21.2 {
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(WATERLOGGED)) world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }
    //? } else {
    /*@Override public BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world,
            net.minecraft.world.tick.ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.math.random.Random random) {
        if (state.get(WATERLOGGED)) tickView.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }*/
    //? }

    public static int maxSupportRadius(Block block) {
        String path = Registries.BLOCK.getId(block).getPath();
        return switch (path) {
            case "scaffold_wood" -> 2;
            case "scaffold_iron", "scaffold_reinforced_wood" -> 5;
            case "scaffold_reinforced_iron" -> 12;
            default -> 0;
        };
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
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ActionResult.FAIL;
        if (!player.isSneaking() && held.getItem() instanceof BlockItem bi && bi.getBlock() == state.getBlock()) {
            BlockPos scan = pos.up();
            int topY = topYExclusive(world);
            while (scan.getY() < topY && world.getBlockState(scan).getBlock() instanceof ScaffoldBlock1201) {
                scan = scan.up();
            }
            BlockState scanState = world.getBlockState(scan);
            if (scan.getY() < topY && (scanState.isAir() || scanState.isOf(Blocks.WATER))) {
                if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                        world, player, scan, scanState, world.isClient ? null : world.getBlockEntity(scan))) {
                    return ActionResult.FAIL;
                }
                if (!world.isClient) {
                    boolean water = world.getFluidState(scan).getFluid() == Fluids.WATER;
                    world.setBlockState(scan, state.getBlock().getDefaultState().with(WATERLOGGED, water), Block.NOTIFY_ALL);
                    if (!player.getAbilities().creativeMode) held.decrement(1);
                }
                return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
            }
            return ActionResult.PASS;
        }
        String path = Registries.BLOCK.getId(state.getBlock()).getPath();
        String reinforcedId = null;
        if ("scaffold_wood".equals(path) && held.isOf(Items.STICK)) {
            reinforcedId = "ic2port:scaffold_reinforced_wood";
        } else if ("scaffold_iron".equals(path) && held.isOf(Registries.ITEM.get(Identifier.of("ic2port:iron_fence")))) {
            reinforcedId = "ic2port:scaffold_reinforced_iron";
        }
        if (reinforcedId == null) return ActionResult.PASS;
        Block target = Registries.BLOCK.get(Identifier.of(reinforcedId));
        if (target == Blocks.AIR) return ActionResult.PASS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        if (!world.isClient) {
            world.setBlockState(pos, target.getDefaultState().with(WATERLOGGED, state.get(WATERLOGGED)), Block.NOTIFY_ALL);
            if (!player.getAbilities().creativeMode) held.decrement(1);
        }
        return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient && !oldState.isOf(this)) {
            world.scheduleBlockTick(pos, this, 1);
        }
    }

    //? if <1.21.2 {
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (!world.isClient) {
            world.scheduleBlockTick(pos, this, 1);
        }
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!hasSupport(world, pos, maxSupportRadius(this))) {
            world.breakBlock(pos, true);
        }
    }

    public static boolean hasSupport(World world, BlockPos origin, int maxRadius) {
        BlockPos below = origin.down();
        if (world.isChunkLoaded(below)) {
            BlockState bs = world.getBlockState(below);
            if (!(bs.getBlock() instanceof ScaffoldBlock1201) && bs.isSideSolidFullSquare(world, below, Direction.UP)) {
                return true;
            }
        }
        ArrayDeque<SupportNode> queue = new ArrayDeque<>();
        java.util.HashMap<Long, Integer> bestRem = new java.util.HashMap<>();
        queue.add(new SupportNode(origin, maxRadius));
        bestRem.put(origin.asLong(), maxRadius);
        int checked = 0;
        while (!queue.isEmpty() && checked < MAX_SUPPORT_CHECKS) {
            SupportNode node = queue.poll();
            BlockPos cur = node.pos;
            if (node.rem < bestRem.getOrDefault(cur.asLong(), -1)) continue;
            checked++;
            BlockPos d = cur.down();
            if (world.isChunkLoaded(d)) {
                BlockState dState = world.getBlockState(d);
                if (dState.getBlock() instanceof ScaffoldBlock1201) {
                    int nextRem = Math.min(node.rem, maxSupportRadius(dState.getBlock()));
                    long dk = d.asLong();
                    if (nextRem >= 0 && bestRem.getOrDefault(dk, -1) < nextRem) {
                        bestRem.put(dk, nextRem);
                        queue.addFirst(new SupportNode(d, nextRem));
                    }
                } else if (dState.isSideSolidFullSquare(world, d, Direction.UP)) {
                    return true;
                }
            } else {
                return true;
            }
            if (node.rem <= 0) continue;
            for (Direction dir : HORIZONTAL) {
                BlockPos next = cur.offset(dir);
                if (!world.isChunkLoaded(next)) return true;
                BlockState nState = world.getBlockState(next);
                if (nState.getBlock() instanceof ScaffoldBlock1201) {
                    int nextRem = Math.min(node.rem - 1, maxSupportRadius(nState.getBlock()));
                    long nk = next.asLong();
                    if (nextRem >= 0 && bestRem.getOrDefault(nk, -1) < nextRem) {
                        bestRem.put(nk, nextRem);
                        queue.add(new SupportNode(next, nextRem));
                    }
                }
            }
        }
        return false;
    }

    private record SupportNode(BlockPos pos, int rem) { }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return COLLISION_SHAPE;
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return VoxelShapes.fullCube();
    }

    //? if <1.21.5 {
    @Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        handleScaffoldCollision(entity);
    }
    //? } else if <1.21.9 {
    /*@Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler) {
        handleScaffoldCollision(entity);
    }*/
    //? } else {
    /*@Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler, boolean bl) {
        handleScaffoldCollision(entity);
    }*/
    //? }

    private void handleScaffoldCollision(Entity entity) {
        if (entity instanceof LivingEntity living) {
            if (living.isSneaking()) {
                Vec3d vel = living.getVelocity();
                living.setVelocity(vel.x, Math.max(vel.y, -0.05), vel.z);
                living.onLanding();
            } else if (living.horizontalCollision) {
                Vec3d vel = living.getVelocity();
                living.setVelocity(vel.x, Math.max(vel.y, 0.2), vel.z);
                living.onLanding();
            }
        }
    }
}
