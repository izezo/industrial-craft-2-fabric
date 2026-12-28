package com.ic2port.fabric.v26.block;

import com.ic2port.fabric.v26.ModItems1201;
import java.util.ArrayDeque;
import java.util.HashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Climbable Scaffold block with stick/iron-fence reinforcement and horizontal support-radius physics. */
public final class ScaffoldBlock1201 extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape COLLISION_SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private static final int MAX_SUPPORT_CHECKS = 4096;

    private static int topYExclusive(Level world) {
        return world.getMaxY() + 1;
    }

    public ScaffoldBlock1201(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(WATERLOGGED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(WATERLOGGED, water);
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? com.ic2port.fabric.v26.util.World121.waterSource() : super.getFluidState(state);
    }

    @Override public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world,
            net.minecraft.world.level.ScheduledTickAccess tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) tickView.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        return super.updateShape(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    public static int maxSupportRadius(Block block) {
        String path = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return switch (path) {
            case "scaffold_wood" -> 2;
            case "scaffold_iron", "scaffold_reinforced_wood" -> 5;
            case "scaffold_reinforced_iron" -> 12;
            default -> 0;
        };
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.mayBuild() || !world.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (!player.isShiftKeyDown() && held.getItem() instanceof BlockItem bi && bi.getBlock() == state.getBlock()) {
            BlockPos scan = pos.above();
            int topY = topYExclusive(world);
            while (scan.getY() < topY && world.getBlockState(scan).getBlock() instanceof ScaffoldBlock1201) {
                scan = scan.above();
            }
            BlockState scanState = world.getBlockState(scan);
            if (scan.getY() < topY && (scanState.isAir() || scanState.is(Blocks.WATER))) {
                if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                        world, player, scan, scanState, world.isClientSide() ? null : world.getBlockEntity(scan))) {
                    return InteractionResult.FAIL;
                }
                if (!world.isClientSide()) {
                    boolean water = world.getFluidState(scan).getType() == Fluids.WATER;
                    world.setBlock(scan, state.getBlock().defaultBlockState().setValue(WATERLOGGED, water), Block.UPDATE_ALL);
                    if (!player.getAbilities().instabuild) held.shrink(1);
                }
                return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
            }
            return InteractionResult.PASS;
        }
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        String reinforcedId = null;
        if ("scaffold_wood".equals(path) && held.is(Items.STICK)) {
            reinforcedId = "ic2port:scaffold_reinforced_wood";
        } else if ("scaffold_iron".equals(path) && held.is(BuiltInRegistries.ITEM.getValue(Identifier.parse("ic2port:iron_fence")))) {
            reinforcedId = "ic2port:scaffold_reinforced_iron";
        }
        if (reinforcedId == null) return InteractionResult.PASS;
        Block target = BuiltInRegistries.BLOCK.getValue(Identifier.parse(reinforcedId));
        if (target == Blocks.AIR) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClientSide() ? null : world.getBlockEntity(pos))) {
            return InteractionResult.FAIL;
        }
        if (!world.isClientSide()) {
            world.setBlock(pos, target.defaultBlockState().setValue(WATERLOGGED, state.getValue(WATERLOGGED)), Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) held.shrink(1);
        }
        return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClientSide() && !oldState.is(this)) {
            world.scheduleTick(pos, this, 1);
        }
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (!world.isClientSide()) {
            world.scheduleTick(pos, this, 1);
        }
    }

    @Override public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (!hasSupport(world, pos, maxSupportRadius(this))) {
            world.destroyBlock(pos, true);
        }
    }

    public static boolean hasSupport(Level world, BlockPos origin, int maxRadius) {
        BlockPos below = origin.below();
        if (world.hasChunkAt(below)) {
            BlockState bs = world.getBlockState(below);
            if (!(bs.getBlock() instanceof ScaffoldBlock1201) && bs.isFaceSturdy(world, below, Direction.UP)) {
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
            BlockPos d = cur.below();
            if (world.hasChunkAt(d)) {
                BlockState dState = world.getBlockState(d);
                if (dState.getBlock() instanceof ScaffoldBlock1201) {
                    int nextRem = Math.min(node.rem, maxSupportRadius(dState.getBlock()));
                    long dk = d.asLong();
                    if (nextRem >= 0 && bestRem.getOrDefault(dk, -1) < nextRem) {
                        bestRem.put(dk, nextRem);
                        queue.addFirst(new SupportNode(d, nextRem));
                    }
                } else if (dState.isFaceSturdy(world, d, Direction.UP)) {
                    return true;
                }
            } else {
                return true;
            }
            if (node.rem <= 0) continue;
            for (Direction dir : HORIZONTAL) {
                BlockPos next = cur.relative(dir);
                if (!world.hasChunkAt(next)) return true;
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

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    /*@Override public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler) {
        handleScaffoldCollision(entity);
    }*/
    @Override public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity, net.minecraft.world.entity.InsideBlockEffectApplier handler, boolean bl) {
        handleScaffoldCollision(entity);
    }

    private void handleScaffoldCollision(Entity entity) {
        if (entity instanceof LivingEntity living) {
            if (living.isShiftKeyDown()) {
                Vec3 vel = living.getDeltaMovement();
                living.setDeltaMovement(vel.x, Math.max(vel.y, -0.05), vel.z);
                living.resetFallDistance();
            } else if (living.horizontalCollision) {
                Vec3 vel = living.getDeltaMovement();
                living.setDeltaMovement(vel.x, Math.max(vel.y, 0.2), vel.z);
                living.resetFallDistance();
            }
        }
    }
}
