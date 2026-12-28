package com.ic2port.fabric.v121.machine;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import com.ic2port.fabric.v121.screen.OreProcessorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.screen.MultiOutputScreenHandler1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Items;

/** Multi-output processing machine block (Ore Washing Plant, Thermal Centrifuge). */
public final class MultiOutputMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    private final String machineId;

    public MultiOutputMachineBlock1201(String machineId, Settings settings) {
        super(settings);
        this.machineId = machineId;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    public String machineId() { return machineId; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState()
                .with(FACING, context.getHorizontalPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new MultiOutputMachineBlockEntity1201(pos, state);
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    //? if <1.21.9 {
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) { return comparatorOutput121(state, world, pos); }
    //? } else {
    /*@Override public int getComparatorOutput(BlockState state, World world, BlockPos pos, net.minecraft.util.math.Direction dir) { return comparatorOutput121(state, world, pos); }*/
    //? }
    private int comparatorOutput121(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof MultiOutputMachineBlockEntity1201 m) {
            int[] slots = {
                    MultiOutputMachineBlockEntity1201.INPUT_SLOT,
                    MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT,
                    MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_1,
                    MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2
            };
            float fill = 0f;
            for (int slot : slots) {
                ItemStack s = m.getStack(slot);
                if (!s.isEmpty()) fill += (float) s.getCount() / Math.max(1, s.getMaxCount());
            }
            return fill <= 0f ? 0 : Math.min(15, 1 + (int) Math.floor(fill / slots.length * 14f));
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
                && world.getBlockEntity(pos) instanceof MultiOutputMachineBlockEntity1201 entity) {
            entity.dropInventory();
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

    //? if <1.21.2 {
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.MULTI_OUTPUT_PROCESSING_ENTITY ? null :
                (world2, pos2, state2, entity) -> MultiOutputMachineBlockEntity1201.tick(
                        world2, pos2, state2, (MultiOutputMachineBlockEntity1201) entity);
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
        if (!(world.getBlockEntity(pos) instanceof MultiOutputMachineBlockEntity1201)) return ActionResult.PASS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        MultiOutputMachineBlockEntity1201 machine = (MultiOutputMachineBlockEntity1201) world.getBlockEntity(pos);
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        boolean isUniversalWater = !held.isEmpty()
                && held.isOf(ModItems1201.byId("universal_fluid_cell"))
                && FluidCellItem1201.fluid(held).isOf(Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        boolean isFluidCellWater = !held.isEmpty()
                && held.isOf(ModItems1201.byId("fluid_cell"))
                && FluidCellItem1201.fluid(held).isOf(Fluids.WATER)
                && FluidCellItem1201.amountMb(held) > 0;
        if (!held.isEmpty() && "ore_washer".equals(machineId)
                && (held.isOf(Items.WATER_BUCKET)
                || held.isOf(ModItems1201.byId("water_cell"))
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
                    if (!player.getAbilities().creativeMode) {
                        ItemStack replacement = held.isOf(Items.WATER_BUCKET)
                                ? new ItemStack(Items.BUCKET)
                                : isUniversalWater
                                ? new ItemStack(ModItems1201.byId("universal_fluid_cell"))
                                : isFluidCellWater
                                ? new ItemStack(ModItems1201.byId("fluid_cell"))
                                : new ItemStack(ModItems1201.byId("empty_cell"));
                        held.decrement(1);
                        if (held.isEmpty()) player.setStackInHand(hand, replacement);
                        else if (!player.getInventory().insertStack(replacement)) player.dropItem(replacement, false);
                    }
                    return ActionResult.CONSUME;
                }
            }
        }
        if (held.isEmpty() && !player.isSneaking()) {
            player.openHandledScreen(new ExtendedScreenHandlerFactory<String>() {
                @Override public String getScreenOpeningData(ServerPlayerEntity sp) {
                    return machineId;
                }
                @Override public Text getDisplayName() { return state.getBlock().getName(); }
                @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inventory, PlayerEntity ignored) {
                    return new MultiOutputScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
                }
            });
            return ActionResult.CONSUME;
        }
        if (!held.isEmpty() && machine.isValid(MultiOutputMachineBlockEntity1201.INPUT_SLOT, held)) {
            ItemStack current = machine.getStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT);
            if (current.isEmpty() || (ItemStack.areItemsAndComponentsEqual(current, held)
                    && current.getCount() < Math.min(machine.getMaxCountPerStack(), current.getMaxCount()))) {
                int max = Math.min(machine.getMaxCountPerStack(), held.getMaxCount());
                int space = max - (current.isEmpty() ? 0 : current.getCount());
                int moved = Math.min(space, held.getCount());
                if (moved > 0) {
                    if (current.isEmpty()) {
                        machine.setStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, held.copyWithCount(moved));
                    } else {
                        current.increment(moved);
                        machine.markDirty();
                    }
                    if (!player.getAbilities().creativeMode) held.decrement(moved);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (!held.isEmpty() && machine.isValid(MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START, held)) {
            int upgradeEnd = MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START
                    + MultiOutputMachineBlockEntity1201.UPGRADE_SLOTS;
            for (int slot = MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START; slot < upgradeEnd; slot++) {
                if (machine.getStack(slot).isEmpty()) {
                    machine.setStack(slot, held.copyWithCount(1));
                    if (!player.getAbilities().creativeMode) held.decrement(1);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (player.isSneaking()) {
            // Extract from output slots
            for (int slot = MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT;
                    slot <= MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2; slot++) {
                ItemStack product = machine.removeStack(slot, 1);
                if (!product.isEmpty()) {
                    if (!player.getInventory().insertStack(product)) player.dropItem(product, false);
                    return ActionResult.CONSUME;
                }
            }
            return ActionResult.PASS;
        }
        player.openHandledScreen(new ExtendedScreenHandlerFactory<String>() {
            @Override public String getScreenOpeningData(ServerPlayerEntity sp) {
                return machineId;
            }
            @Override public Text getDisplayName() { return state.getBlock().getName(); }
            @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inventory, PlayerEntity ignored) {
                return new MultiOutputScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
            }
        });
        return ActionResult.CONSUME;
    }

    public static void rotateFacing(World world, BlockPos pos, PlayerEntity player) {
        BlockState state = world.getBlockState(pos);
        if (!state.contains(FACING)) return;
        Direction next = player.isSneaking()
                ? state.get(FACING).rotateYCounterclockwise()
                : state.get(FACING).rotateYClockwise();
        world.setBlockState(pos, state.with(FACING, next), Block.NOTIFY_LISTENERS);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
