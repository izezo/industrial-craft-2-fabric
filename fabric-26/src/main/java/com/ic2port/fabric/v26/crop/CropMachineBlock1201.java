package com.ic2port.fabric.v26.crop;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.screen.CropMachineScreenHandler1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;

/**
 * Automated crop machines: Crop Harvester and Crop Matron (cropmatron).
 */
public final class CropMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final String machineId;

    public CropMachineBlock1201(String machineId, Properties settings) {
        super(settings);
        this.machineId = machineId;
        registerDefaultState(getStateDefinition().any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public String machineId() { return machineId; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CropMachineBlockEntity1201(pos, state);
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && placer instanceof Player p
                && world.getBlockEntity(pos) instanceof CropMachineBlockEntity1201 machine) {
            machine.claim(p);
        }
    }

    @Override
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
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

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.CROP_MACHINE_ENTITY ? null :
                (w, p, s, entity) -> CropMachineBlockEntity1201.tick(w, p, s, (CropMachineBlockEntity1201) entity);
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide() && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        if (!(world.getBlockEntity(pos) instanceof CropMachineBlockEntity1201 machine)) return InteractionResult.PASS;
        if (machine.ownerUuid() == null) machine.claim(player);

        if (machine.isCropMatron() && held.is(Items.WATER_BUCKET)) {
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = machine.waterTank().insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, tx);
                if (inserted == FluidConstants.BUCKET) {
                    tx.commit();
                    if (!player.isCreative()) player.setItemInHand(hand, new ItemStack(Items.BUCKET));
                    machine.setChanged();
                    return InteractionResult.SUCCESS;
                }
            }
        }
        Item waterCell = ModItems1201.byId("water_cell");
        Item uniCell = ModItems1201.byId("universal_fluid_cell");
        boolean isUniWater = uniCell != null && FluidCellItem1201.isUniversalCell(held)
                && FluidCellItem1201.fluid(held).isOf(Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFixedWater = waterCell != null && held.is(waterCell)
                && FluidCellItem1201.fluid(held).isOf(Fluids.WATER);
        if (machine.isCropMatron() && (isFixedWater || isUniWater)) {
            long addDrops = isUniWater
                    ? (long) FluidCellItem1201.amountMb(held) * (FluidConstants.BUCKET / 1000L)
                    : FluidConstants.BUCKET;
            try (Transaction tx = Transaction.openOuter()) {
                long inserted = machine.waterTank().insert(FluidVariant.of(Fluids.WATER), addDrops, tx);
                if (inserted == addDrops) {
                    tx.commit();
                    if (!player.isCreative()) {
                        Item retItem = isUniWater ? held.getItem() : ModItems1201.byId("empty_cell");
                        held.shrink(1);
                        if (retItem != null) com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(retItem));
                    }
                    machine.setChanged();
                    return InteractionResult.SUCCESS;
                }
            }
        }
        if (machine.isCropMatron() && !held.isEmpty() && machine.acceptsSupply(held)) {
            ItemStack copy = held.copy();
            int remaining = machine.insertIntoInventory(copy);
            if (remaining < held.getCount()) {
                if (!player.isCreative()) held.setCount(remaining);
                return InteractionResult.SUCCESS;
            }
        } else if (!machine.isCropMatron() && player.isShiftKeyDown() && held.isEmpty()) {
            for (int i = 0; i < CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT; i++) {
                ItemStack stack = machine.getItem(i);
                if (!stack.isEmpty()) {
                    com.ic2port.fabric.v26.util.World121.giveBack(player, stack.copy());
                    machine.setItem(i, ItemStack.EMPTY);
                }
            }
            machine.setChanged();
            return InteractionResult.SUCCESS;
        }
        var props = new ContainerData() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> EnergyProperties1201.low16(machine.storedEnergy());
                    case 1 -> (int) (machine.waterTank().getAmount() * 1000L / FluidConstants.BUCKET);
                    case 2 -> 4000;
                    case 3 -> machine.isCropMatron() ? 1 : 0;
                    case 4 -> EnergyProperties1201.high16(machine.storedEnergy());
                    case 5 -> EnergyProperties1201.low16(machine.energyCapacity());
                    case 6 -> EnergyProperties1201.high16(machine.energyCapacity());
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int getCount() { return 7; }
        };
        final boolean fMatron = machine.isCropMatron();
        player.openMenu(new ExtendedMenuProvider<Boolean>() {
            @Override public Boolean getScreenOpeningData(ServerPlayer sp) {
                return fMatron;
            }
            @Override public Component getDisplayName() { return state.getBlock().getName(); }
            @Override public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inv, Player p) {
                return new CropMachineScreenHandler1201(syncId, inv, machine, props, fMatron);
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
