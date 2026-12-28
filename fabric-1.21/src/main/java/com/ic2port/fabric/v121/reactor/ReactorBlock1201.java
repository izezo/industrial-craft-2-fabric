package com.ic2port.fabric.v121.reactor;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import com.ic2port.fabric.v121.screen.ReactorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;

/** Nuclear reactor block: a 3x9 component grid that produces HV power and heat. */
public final class ReactorBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    public ReactorBlock1201(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite()).with(LIT, false);
    }

    @Override public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos chamberPos = pos.offset(dir);
            if (!(world.getBlockState(chamberPos).getBlock() instanceof ReactorChamberBlock1201)) continue;
            for (Direction adj : Direction.values()) {
                BlockPos other = chamberPos.offset(adj);
                if (!other.equals(pos) && world.getBlockState(other).isOf(ModBlocks1201.REACTOR)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state,
            @org.jetbrains.annotations.Nullable net.minecraft.entity.LivingEntity placer, ItemStack itemStack) {
        super.onPlaced(world, pos, state, placer, itemStack);
        if (!world.isClient && placer instanceof PlayerEntity p
                && world.getBlockEntity(pos) instanceof ReactorBlockEntity1201 reactor) {
            reactor.setOwnerUuid(p.getUuid());
        }
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorBlockEntity1201(pos, state);
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    //? if <1.21.9 {
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) { return comparatorOutput121(state, world, pos); }
    //? } else {
    /*@Override public int getComparatorOutput(BlockState state, World world, BlockPos pos, net.minecraft.util.math.Direction dir) { return comparatorOutput121(state, world, pos); }*/
    //? }
    private int comparatorOutput121(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof ReactorBlockEntity1201 reactor) {
            long heat = reactor.state().heat();
            long maxHeat = Math.max(1L, reactor.state().maxHeat());
            return heat > 0L ? (int) Math.min(15L, 1L + (heat * 14L) / maxHeat) : 0;
        }
        return 0;
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    //? if <1.21.5 {
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !moved
                && world.getBlockEntity(pos) instanceof ReactorBlockEntity1201) {
            ((ReactorBlockEntity1201) world.getBlockEntity(pos)).dropComponents();
        }
        if (!state.isOf(newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.REACTOR_ENTITY ? null :
                (world2, pos2, state2, entity) -> ReactorBlockEntity1201.tick(
                        world2, pos2, state2, (ReactorBlockEntity1201) entity);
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
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof ReactorBlockEntity1201)) return ActionResult.PASS;
        ReactorBlockEntity1201 reactor = (ReactorBlockEntity1201) world.getBlockEntity(pos);
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held);
        }
        if (held.isEmpty()) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                            syncId, inventory, reactor, reactor.properties()),
                    state.getBlock().getName()));
            return ActionResult.CONSUME;
        }
        // Right-click with a reactor component installs it in the first free slot.
        var heldId = Registries.ITEM.getId(held.getItem());
        String id = heldId.getPath();
        if (Ic2PortFabric1201.MOD_ID.equals(heldId.getNamespace())
                && ReactorComponents.find(id) != null) {
            for (int slot = 0; slot < ReactorBlockEntity1201.SLOTS; slot++) {
                if (reactor.layout().isSlotActive(slot) && reactor.layout().get(slot) == null) {
                    reactor.layout().set(slot, id);
                    NbtCompound componentNbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(held);
                    if (componentNbt != null) {
                        reactor.layout().restoreComponentState(slot,
                                Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v121.util.Nbt121.getInt(componentNbt, "reactorDamage"))),
                                Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v121.util.Nbt121.getLong(componentNbt, "reactorHeat"))));
                    }
                    if (!player.getAbilities().creativeMode) held.decrement(1);
                    reactor.markDirty();
                    return ActionResult.CONSUME;
                }
            }
        }
        if (!player.isSneaking()) {
            player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                            syncId, inventory, reactor, reactor.properties()),
                    state.getBlock().getName()));
            return ActionResult.CONSUME;
        }
        return ActionResult.PASS;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
