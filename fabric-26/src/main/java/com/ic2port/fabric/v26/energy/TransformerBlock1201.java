package com.ic2port.fabric.v26.energy;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.TransformerScreenHandler1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;

/** Generic tier transformer block with 6-way facing and step-down/step-up mode. */
public final class TransformerBlock1201 extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private final String transformerId;

    public TransformerBlock1201(String transformerId, Properties settings) {
        super(settings);
        this.transformerId = transformerId;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public String transformerId() { return transformerId; }

    //? if <26.3 {
    @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return com.mojang.serialization.MapCodec.unit(this);
    }
    //? }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite()).setValue(LIT, false);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransformerBlockEntity1201(pos, state);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && (!oldState.is(this)
                || (state.hasProperty(FACING) && oldState.hasProperty(FACING) && state.getValue(FACING) != oldState.getValue(FACING)))) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof TransformerBlockEntity1201 transformer) {
            transformer.refreshMode(world);
        }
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (world.isClientSide()) {
            return (!player.isShiftKeyDown() || (!held.isEmpty() && held.getItem() instanceof WrenchItem1201))
                    ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof TransformerBlockEntity1201 transformer)) return InteractionResult.PASS;
        player.openMenu(new SimpleMenuProvider(
                (syncId, inventory, ignored) -> new TransformerScreenHandler1201(
                        syncId, inventory, transformer.properties(), ContainerLevelAccess.create(world, pos),
                        transformer, transformer.spec()),
                state.getBlock().getName()));
        return InteractionResult.CONSUME;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModBlocks1201.TRANSFORMER_ENTITY, TransformerBlockEntity1201::tick);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
