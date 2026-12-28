package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.MatterScreenHandler1201;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** World, inventory and menu bindings for the three distinct matter machines. */
public final class MatterMachineBlock1201 extends ModelBlockWithEntity1201 {
    private final String machineId;

    public MatterMachineBlock1201(String machineId, Properties settings) {
        super(settings);
        this.machineId = machineId;
        registerDefaultState(getStateDefinition().any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(BlockStateProperties.LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                context.getHorizontalDirection().getOpposite()).setValue(BlockStateProperties.LIT, false);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (machineId) {
            case "mass_fabricator" -> new MassFabricatorBlockEntity1201(pos, state);
            case "scanner" -> new ScannerBlockEntity1201(pos, state);
            case "replicator" -> new ReplicatorBlockEntity1201(pos, state);
            default -> throw new IllegalStateException("Unknown matter machine: " + machineId);
        };
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        if (world.isClientSide()) return null;
        boolean supported = switch (machineId) {
            case "mass_fabricator" -> type == ModBlocks1201.MASS_FABRICATOR_ENTITY;
            case "scanner" -> type == ModBlocks1201.SCANNER_ENTITY;
            case "replicator" -> type == ModBlocks1201.REPLICATOR_ENTITY;
            default -> false;
        };
        if (!supported) return null;
        return (w, p, s, entity) -> {
            if (entity instanceof MassFabricatorBlockEntity1201 machine) MassFabricatorBlockEntity1201.tick(w, p, s, machine);
            else if (entity instanceof ScannerBlockEntity1201 machine) ScannerBlockEntity1201.tick(w, p, s, machine);
            else if (entity instanceof ReplicatorBlockEntity1201 machine) ReplicatorBlockEntity1201.tick(w, p, s, machine);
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
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (player.getItemInHand(hand).getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, player.getItemInHand(hand), hit.getDirection());
        }
        BlockEntity entity = world.getBlockEntity(pos);
        if (!(entity instanceof Container inventory)) return InteractionResult.PASS;
        if (player.getItemInHand(hand).getItem() instanceof BucketItem) {
            if (entity instanceof MassFabricatorBlockEntity1201 massFab
                    && FluidStorageUtil.interactWithFluidStorage(
                            massFab.uuStorage(), player, hand)) {
                return InteractionResult.CONSUME;
            }
            if (entity instanceof ReplicatorBlockEntity1201 rep
                    && FluidStorageUtil.interactWithFluidStorage(
                            rep.uuStorage(), player, hand)) {
                return InteractionResult.CONSUME;
            }
        }
        ContainerData properties;
        int kind;
        if (entity instanceof MassFabricatorBlockEntity1201 machine) { properties = machine.properties(); kind = 0; }
        else if (entity instanceof ScannerBlockEntity1201 machine) { properties = machine.properties(); kind = 1; }
        else if (entity instanceof ReplicatorBlockEntity1201 machine) { properties = machine.properties(); kind = 2; }
        else return InteractionResult.PASS;
        final int fKind = kind;
        final ContainerData fProps = properties;
        player.openMenu(new ExtendedMenuProvider<Integer>() {
            @Override public Integer getScreenOpeningData(ServerPlayer sp) {
                return fKind;
            }
            @Override public Component getDisplayName() { return state.getBlock().getName(); }
            @Override public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int syncId,
                    net.minecraft.world.entity.player.Inventory playerInventory, Player ignored) {
                return new MatterScreenHandler1201(syncId, playerInventory, inventory, fProps, fKind);
            }
        });
        return InteractionResult.CONSUME;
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

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block source, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, source, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, source, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block source, BlockPos sourcePos, boolean notify) {
        }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING)));
    }
}
