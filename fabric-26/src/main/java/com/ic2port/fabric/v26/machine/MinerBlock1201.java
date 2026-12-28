package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import com.ic2port.fabric.v26.screen.MinerScreenHandler1201;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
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

/** Mining machine block for standard Miner and Advanced Miner. */
public final class MinerBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final String machineId;

    public MinerBlock1201(String machineId, Properties settings) {
        super(settings);
        this.machineId = machineId;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public String machineId() { return machineId; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MinerBlockEntity1201(pos, state);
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

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.MINER_ENTITY ? null :
                (w, p, s, entity) -> MinerBlockEntity1201.tick(w, p, s, (MinerBlockEntity1201) entity);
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
        if (!(world.getBlockEntity(pos) instanceof MinerBlockEntity1201 miner)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (!held.isEmpty() && !"advanced_miner".equals(machineId)) {
            int before = held.getCount();
            for (int slot : new int[]{MinerBlockEntity1201.DRILL_SLOT, MinerBlockEntity1201.SCANNER_SLOT,
                    MinerBlockEntity1201.PIPE_SLOT}) {
                if (miner.canPlaceItem(slot, held) && miner.insertIntoSlot(slot, held) > 0) {
                    if (player.getAbilities().instabuild) held.setCount(before);
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (player.isShiftKeyDown() && "advanced_miner".equals(machineId)) {
            miner.setSilkTouch(!miner.silkTouch());
            player.sendOverlayMessage(Component.translatable("message.ic2port.miner_silk",
                    Component.translatable(miner.silkTouch() ? "message.ic2port.on" : "message.ic2port.off")));
            return InteractionResult.CONSUME;
        }
        var props = new ContainerData() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> EnergyProperties1201.low16(miner.energyNode().storedEnergy());
                    case 1 -> miner.currentY();
                    case 2 -> miner.silkTouch() ? 1 : 0;
                    case 3 -> miner.blacklistFilter() ? 1 : 0;
                    case 4 -> "advanced_miner".equals(machineId) ? 1 : 0;
                    case 5 -> EnergyProperties1201.high16(miner.energyNode().storedEnergy());
                    case 6 -> EnergyProperties1201.low16(miner.energyNode().capacity());
                    case 7 -> EnergyProperties1201.high16(miner.energyNode().capacity());
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int getCount() { return 8; }
        };
        final boolean fAdv = "advanced_miner".equals(machineId);
        player.openMenu(new ExtendedMenuProvider<Boolean>() {
            @Override public Boolean getScreenOpeningData(ServerPlayer sp) {
                return fAdv;
            }
            @Override public Component getDisplayName() { return state.getBlock().getName(); }
            @Override public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int syncId,
                    net.minecraft.world.entity.player.Inventory inv, Player p) {
                return new MinerScreenHandler1201(syncId, inv, miner, props, miner, fAdv);
            }
        });
        return InteractionResult.CONSUME;
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
