package com.ic2port.fabric.v26.machine;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.OreProcessorScreenHandler1201;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.screen.MultiOutputScreenHandler1201;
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

/** Multi-output processing machine block (Ore Washing Plant, Thermal Centrifuge). */
public final class MultiOutputMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final String machineId;

    public MultiOutputMachineBlock1201(String machineId, Properties settings) {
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
        return new MultiOutputMachineBlockEntity1201(pos, state);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof MultiOutputMachineBlockEntity1201 m) {
            int[] slots = {
                    MultiOutputMachineBlockEntity1201.INPUT_SLOT,
                    MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT,
                    MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_1,
                    MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2
            };
            float fill = 0f;
            for (int slot : slots) {
                ItemStack s = m.getItem(slot);
                if (!s.isEmpty()) fill += (float) s.getCount() / Math.max(1, s.getMaxStackSize());
            }
            return fill <= 0f ? 0 : Math.min(15, 1 + (int) Math.floor(fill / slots.length * 14f));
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

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.MULTI_OUTPUT_PROCESSING_ENTITY ? null :
                (world2, pos2, state2, entity) -> MultiOutputMachineBlockEntity1201.tick(
                        world2, pos2, state2, (MultiOutputMachineBlockEntity1201) entity);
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
        if (!(world.getBlockEntity(pos) instanceof MultiOutputMachineBlockEntity1201)) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        MultiOutputMachineBlockEntity1201 machine = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(pos);
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        boolean isUniversalWater = !held.isEmpty()
                && held.is(ModItems1201.byId("universal_fluid_cell"))
                && FluidCellItem1201.fluid(held).isOf(Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFluidCellWater = !held.isEmpty()
                && held.is(ModItems1201.byId("fluid_cell"))
                && FluidCellItem1201.fluid(held).isOf(Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        if (!held.isEmpty() && "ore_washer".equals(machineId)
                && (held.is(Items.WATER_BUCKET)
                || held.is(ModItems1201.byId("water_cell"))
                || isUniversalWater
                || isFluidCellWater)) {
            try (var tx = Transaction.openOuter()) {
                long addDrops = (isUniversalWater || isFluidCellWater)
                        ? (long) FluidCellItem1201.amountMb(held) * (FluidConstants.BUCKET / 1000L)
                        : FluidConstants.BUCKET;
                long inserted = machine.waterTank().insert(
                        FluidVariant.of(Fluids.WATER),
                        addDrops, tx);
                if (inserted == addDrops) {
                    tx.commit();
                    if (!player.getAbilities().instabuild) {
                        ItemStack replacement = held.is(Items.WATER_BUCKET)
                                ? new ItemStack(Items.BUCKET)
                                : isUniversalWater
                                ? new ItemStack(ModItems1201.byId("universal_fluid_cell"))
                                : isFluidCellWater
                                ? new ItemStack(ModItems1201.byId("fluid_cell"))
                                : new ItemStack(ModItems1201.byId("empty_cell"));
                        held.shrink(1);
                        if (held.isEmpty()) player.setItemInHand(hand, replacement);
                        else if (!player.getInventory().add(replacement)) com.ic2port.fabric.v26.util.World121.dropItem(player, replacement, false);
                    }
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (held.isEmpty() && !player.isShiftKeyDown()) {
            player.openMenu(new ExtendedMenuProvider<String>() {
                @Override public String getScreenOpeningData(ServerPlayer sp) {
                    return machineId;
                }
                @Override public Component getDisplayName() { return state.getBlock().getName(); }
                @Override public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inventory, Player ignored) {
                    return new MultiOutputScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
                }
            });
            return InteractionResult.CONSUME;
        }
        if (!held.isEmpty() && machine.canPlaceItem(MultiOutputMachineBlockEntity1201.INPUT_SLOT, held)) {
            ItemStack current = machine.getItem(MultiOutputMachineBlockEntity1201.INPUT_SLOT);
            if (current.isEmpty() || (ItemStack.isSameItemSameComponents(current, held)
                    && current.getCount() < Math.min(machine.getMaxStackSize(), current.getMaxStackSize()))) {
                int max = Math.min(machine.getMaxStackSize(), held.getMaxStackSize());
                int space = max - (current.isEmpty() ? 0 : current.getCount());
                int moved = Math.min(space, held.getCount());
                if (moved > 0) {
                    if (current.isEmpty()) {
                        machine.setItem(MultiOutputMachineBlockEntity1201.INPUT_SLOT, held.copyWithCount(moved));
                    } else {
                        current.grow(moved);
                        machine.setChanged();
                    }
                    if (!player.getAbilities().instabuild) held.shrink(moved);
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (!held.isEmpty() && machine.canPlaceItem(MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START, held)) {
            int upgradeEnd = MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START
                    + MultiOutputMachineBlockEntity1201.UPGRADE_SLOTS;
            for (int slot = MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START; slot < upgradeEnd; slot++) {
                if (machine.getItem(slot).isEmpty()) {
                    machine.setItem(slot, held.copyWithCount(1));
                    if (!player.getAbilities().instabuild) held.shrink(1);
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (player.isShiftKeyDown()) {
            // Extract from output slots
            for (int slot = MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT;
                    slot <= MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2; slot++) {
                ItemStack product = machine.removeItem(slot, 1);
                if (!product.isEmpty()) {
                    if (!player.getInventory().add(product)) com.ic2port.fabric.v26.util.World121.dropItem(player, product, false);
                    return InteractionResult.CONSUME;
                }
            }
            return InteractionResult.PASS;
        }
        player.openMenu(new ExtendedMenuProvider<String>() {
            @Override public String getScreenOpeningData(ServerPlayer sp) {
                return machineId;
            }
            @Override public Component getDisplayName() { return state.getBlock().getName(); }
            @Override public AbstractContainerMenu createMenu(int syncId, net.minecraft.world.entity.player.Inventory inventory, Player ignored) {
                return new MultiOutputScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
            }
        });
        return InteractionResult.CONSUME;
    }

    public static void rotateFacing(Level world, BlockPos pos, Player player) {
        BlockState state = world.getBlockState(pos);
        if (!state.hasProperty(FACING)) return;
        Direction next = player.isShiftKeyDown()
                ? state.getValue(FACING).getCounterClockWise()
                : state.getValue(FACING).getClockWise();
        world.setBlock(pos, state.setValue(FACING, next), Block.UPDATE_CLIENTS);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
