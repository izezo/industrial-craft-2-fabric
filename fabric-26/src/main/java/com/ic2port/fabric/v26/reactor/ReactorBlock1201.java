package com.ic2port.fabric.v26.reactor;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.ReactorScreenHandler1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;

/** Nuclear reactor block: a 3x9 component grid that produces HV power and heat. */
public final class ReactorBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public ReactorBlock1201(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()).setValue(LIT, false);
    }

    @Override public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos chamberPos = pos.relative(dir);
            if (!(world.getBlockState(chamberPos).getBlock() instanceof ReactorChamberBlock1201)) continue;
            for (Direction adj : Direction.values()) {
                BlockPos other = chamberPos.relative(adj);
                if (!other.equals(pos) && world.getBlockState(other).is(ModBlocks1201.REACTOR)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state,
            @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack itemStack) {
        super.setPlacedBy(world, pos, state, placer, itemStack);
        if (!world.isClientSide() && placer instanceof Player p
                && world.getBlockEntity(pos) instanceof ReactorBlockEntity1201 reactor) {
            reactor.setOwnerUuid(p.getUUID());
        }
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorBlockEntity1201(pos, state);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof ReactorBlockEntity1201 reactor) {
            long heat = reactor.state().heat();
            long maxHeat = Math.max(1L, reactor.state().maxHeat());
            return heat > 0L ? (int) Math.min(15L, 1L + (heat * 14L) / maxHeat) : 0;
        }
        return 0;
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && !oldState.is(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.REACTOR_ENTITY ? null :
                (world2, pos2, state2, entity) -> ReactorBlockEntity1201.tick(
                        world2, pos2, state2, (ReactorBlockEntity1201) entity);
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
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof ReactorBlockEntity1201)) return InteractionResult.PASS;
        ReactorBlockEntity1201 reactor = (ReactorBlockEntity1201) world.getBlockEntity(pos);
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held);
        }
        if (held.isEmpty()) {
            player.openMenu(new SimpleMenuProvider(
                    (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                            syncId, inventory, reactor, reactor.properties()),
                    state.getBlock().getName()));
            return InteractionResult.CONSUME;
        }
        // Right-click with a reactor component installs it in the first free slot.
        var heldId = BuiltInRegistries.ITEM.getKey(held.getItem());
        String id = heldId.getPath();
        if (Ic2PortFabric1201.MOD_ID.equals(heldId.getNamespace())
                && ReactorComponents.find(id) != null) {
            for (int slot = 0; slot < ReactorBlockEntity1201.SLOTS; slot++) {
                if (reactor.layout().isSlotActive(slot) && reactor.layout().get(slot) == null) {
                    reactor.layout().set(slot, id);
                    CompoundTag componentNbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(held);
                    if (componentNbt != null) {
                        reactor.layout().restoreComponentState(slot,
                                Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v26.util.Nbt121.getInt(componentNbt, "reactorDamage"))),
                                Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v26.util.Nbt121.getLong(componentNbt, "reactorHeat"))));
                    }
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    reactor.setChanged();
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (!player.isShiftKeyDown()) {
            player.openMenu(new SimpleMenuProvider(
                    (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                            syncId, inventory, reactor, reactor.properties()),
                    state.getBlock().getName()));
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
