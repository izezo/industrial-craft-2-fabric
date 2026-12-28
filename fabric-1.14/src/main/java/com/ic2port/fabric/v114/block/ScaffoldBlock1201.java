package com.ic2port.fabric.v114.block;

import com.ic2port.fabric.v114.ModItems1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityContext;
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
import com.ic2port.fabric.v114.util.Reg119;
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
/*mc-rng*/import java.util.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.IWorld;

import java.util.ArrayDeque;
import java.util.HashSet;
import net.minecraft.block.Blocks;

/** Climbable Scaffold block with stick/iron-fence reinforcement and horizontal support-radius physics. */
public final class ScaffoldBlock1201 extends Block implements Waterloggable {
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    private static final VoxelShape COLLISION_SHAPE = Block.createCuboidShape(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private static final int MAX_SUPPORT_CHECKS = 4096;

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

    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            IWorld world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(WATERLOGGED)) {
            world.getFluidTickScheduler().schedule(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    public static int maxSupportRadius(Block block) {
        String path = Reg119.BLOCK.getId(block).getPath();
        switch (path) {
    case "scaffold_wood":
return 2;
    case "scaffold_iron":
    case "scaffold_reinforced_wood":
return 5;
    case "scaffold_reinforced_iron":
return 12;
    default:
return 0;
}
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (!player.isSneaking() && held.getItem() instanceof BlockItem && ((BlockItem) (held.getItem())).getBlock() == state.getBlock()) { BlockItem bi = (BlockItem) (held.getItem()); 
            BlockPos scan = pos.up();
            while (scan.getY() < 256 && world.getBlockState(scan).getBlock() instanceof ScaffoldBlock1201) {
                scan = scan.up();
            }
            BlockState scanState = world.getBlockState(scan);
            if (scan.getY() < 256 && (scanState.isAir() || com.ic2port.fabric.v114.util.Misc116.isOf(scanState, Blocks.WATER))) {
                if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                        world, player, scan, scanState, world.isClient ? null : world.getBlockEntity(scan))) {
                    return ActionResult.FAIL;
                }
                if (!world.isClient) {
                    boolean water = world.getFluidState(scan).getFluid() == Fluids.WATER;
                    world.setBlockState(scan, state.getBlock().getDefaultState().with(WATERLOGGED, water), 3);
                    if (!player.abilities.creativeMode) held.decrement(1);
                }
                return ActionResult.SUCCESS;
            }
            return ActionResult.PASS;
        }
        String path = Reg119.BLOCK.getId(state.getBlock()).getPath();
        String reinforcedId = null;
        if ("scaffold_wood".equals(path) && com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.STICK)) {
            reinforcedId = "ic2port:scaffold_reinforced_wood";
        } else if ("scaffold_iron".equals(path) && com.ic2port.fabric.v114.util.Misc116.isOf(held, Reg119.ITEM.get(new Identifier("ic2port:iron_fence")))) {
            reinforcedId = "ic2port:scaffold_reinforced_iron";
        }
        if (reinforcedId == null) return ActionResult.PASS;
        Block target = Reg119.BLOCK.get(new Identifier(reinforcedId));
        if (target == Blocks.AIR) return ActionResult.PASS;
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
            return ActionResult.FAIL;
        }
        if (!world.isClient) {
            world.setBlockState(pos, target.getDefaultState().with(WATERLOGGED, state.get(WATERLOGGED)), 3);
            if (!player.abilities.creativeMode) held.decrement(1);
        }
        return ActionResult.SUCCESS;
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            world.getBlockTickScheduler().schedule(pos, this, 1);
        }
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos,
            Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (!world.isClient) {
            world.getBlockTickScheduler().schedule(pos, this, 1);
        }
    }

    @Override public void onScheduledTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!hasSupport(world, pos, maxSupportRadius(this))) {
            world.breakBlock(pos, true);
        }
    }

    public static boolean hasSupport(World world, BlockPos origin, int maxRadius) {
        BlockPos below = origin.down();
        if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, below)) {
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
            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, d)) {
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
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, next)) return true;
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

    private static final class SupportNode {
    private final BlockPos pos;
    private final int rem;
    private SupportNode(BlockPos pos, int rem) {
        this.pos = pos;
        this.rem = rem;
    }
    public BlockPos pos() { return this.pos; }
    public int rem() { return this.rem; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SupportNode)) return false;
        SupportNode that = (SupportNode) o;
        return java.util.Objects.equals(this.pos, that.pos) && java.util.Objects.equals(this.rem, that.rem);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.pos, this.rem); }
    @Override public String toString() { return "SupportNode[pos=" + this.pos + ", rem=" + this.rem + "]"; }
}

    @Override public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, EntityContext context) {
        return COLLISION_SHAPE;
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, EntityContext context) {
        return VoxelShapes.fullCube();
    }

    @Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (entity instanceof LivingEntity) { LivingEntity living = (LivingEntity) (entity); 
            if (living.isSneaking()) {
                Vec3d vel = living.getVelocity();
                living.setVelocity(vel.x, Math.max(vel.y, -0.05), vel.z);
                living.fallDistance = 0.0f;
            } else if (living.horizontalCollision) {
                Vec3d vel = living.getVelocity();
                living.setVelocity(vel.x, Math.max(vel.y, 0.2), vel.z);
                living.fallDistance = 0.0f;
            }
        }
    }
}
