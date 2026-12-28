package com.ic2port.fabric.v26.energy;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.StorageScreenHandler1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Generic EU storage block (BatBox, CESU, MFE, MFSU, Chargepads). */
public final class StorageBlock1201 extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape CHARGEPAD_SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);
    private final String storageId;

    public StorageBlock1201(String storageId, Properties settings) {
        super(settings);
        this.storageId = storageId;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public String storageId() { return storageId; }

    //? if <26.3 {
    @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return com.mojang.serialization.MapCodec.unit(this);
    }
    //? }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = storageId.startsWith("chargepad_")
                ? context.getHorizontalDirection().getOpposite()
                : context.getNearestLookingDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing).setValue(LIT, false);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return storageId.startsWith("chargepad_") ? CHARGEPAD_SHAPE : super.getShape(state, world, pos, context);
    }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("stored")
                && world.getBlockEntity(pos) instanceof StorageBlockEntity1201 storage) {
            storage.node().buffer().setStored(Math.max(0,
                    Math.min(storage.spec().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "stored"))));
            storage.setChanged();
        }
    }

    @Override public List<ItemStack> getDrops(BlockState state,
            LootParams.Builder builder) {
        List<ItemStack> drops = super.getDrops(state, builder);
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof StorageBlockEntity1201 storage) {
            long stored = storage.node().buffer().stored();
            long retained = Math.round(stored * Ic2Config1201.get().energyRetainedInStorageBlockDrops());
            if (retained > 0) {
                for (ItemStack drop : drops) {
                    if (drop.is(this.asItem())) {
                        com.ic2port.fabric.v26.util.ItemNbt1206.putLong(drop, "stored", retained);
                    }
                }
            }
        }
        return drops;
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StorageBlockEntity1201(pos, state);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override public boolean isSignalSource(BlockState state) { return !storageId.startsWith("chargepad_"); }

    @Override public int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201 storage) {
            return storage.redstoneOutput();
        }
        return 0;
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201 storage) {
            long stored = storage.node().buffer().stored();
            long cap = Math.max(1L, storage.node().buffer().capacity());
            return stored > 0L ? (int) Math.min(15L, 1L + (stored * 14L) / cap) : 0;
        }
        return 0;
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
        if (!world.isClientSide() && world.getBlockEntity(pos) instanceof StorageBlockEntity1201 storage) {
            storage.refreshRedstoneOutput(world);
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
        if (held.is(ModItems1201.byId("upgrade_kit_mfsu"))) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            return (!player.isShiftKeyDown() || (!held.isEmpty() && held.getItem() instanceof WrenchItem1201))
                    ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (!(world.getBlockEntity(pos) instanceof StorageBlockEntity1201 storage)) return InteractionResult.PASS;
        player.openMenu(new SimpleMenuProvider(
                (syncId, inventory, ignored) -> new StorageScreenHandler1201(
                        syncId, inventory, storage, storage.properties(), ContainerLevelAccess.create(world, pos),
                        storage.spec().capacity(), false),
                state.getBlock().getName()));
        return InteractionResult.CONSUME;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModBlocks1201.STORAGE_ENTITY, StorageBlockEntity1201::tick);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
