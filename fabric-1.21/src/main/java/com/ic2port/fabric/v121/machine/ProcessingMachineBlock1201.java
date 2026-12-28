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
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Items;

/** Generic processing machine block; the machine id selects its core spec. */
public final class ProcessingMachineBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    private final String machineId;

    public ProcessingMachineBlock1201(String machineId, Settings settings) {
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
        return new ProcessingMachineBlockEntity1201(pos, state);
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    //? if <1.21.9 {
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) { return comparatorOutput121(state, world, pos); }
    //? } else {
    /*@Override public int getComparatorOutput(BlockState state, World world, BlockPos pos, net.minecraft.util.math.Direction dir) { return comparatorOutput121(state, world, pos); }*/
    //? }
    private int comparatorOutput121(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof ProcessingMachineBlockEntity1201 m) {
            int flags = ProcessingMachineBlockEntity1201.auxSlotFlagsFor(machineId);
            int slots = 0;
            float fill = 0f;
            int[] checked = {
                    ProcessingMachineBlockEntity1201.INPUT_SLOT,
                    ProcessingMachineBlockEntity1201.OUTPUT_SLOT,
                    ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT,
                    ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT
            };
            boolean[] active = {
                    (flags & 32) == 0,
                    (flags & 32) == 0,
                    (flags & 1) != 0,
                    (flags & 2) != 0
            };
            for (int i = 0; i < checked.length; i++) {
                if (!active[i]) continue;
                slots++;
                ItemStack s = m.getStack(checked[i]);
                if (!s.isEmpty()) fill += (float) s.getCount() / Math.max(1, s.getMaxCount());
            }
            if (slots == 0 && m.hasFluidTanks()) {
                long cap = m.fluidTank().getCapacity();
                return cap <= 0L || m.fluidTank().getAmount() <= 0L ? 0
                        : Math.min(15, 1 + (int) (m.fluidTank().getAmount() * 14L / cap));
            }
            return fill <= 0f || slots == 0 ? 0 : Math.min(15, 1 + (int) Math.floor(fill / slots * 14f));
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
                && world.getBlockEntity(pos) instanceof ProcessingMachineBlockEntity1201) {
            ((ProcessingMachineBlockEntity1201) world.getBlockEntity(pos)).dropInventory();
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
        return world.isClient || type != ModBlocks1201.PROCESSING_ENTITY ? null :
                (world2, pos2, state2, entity) -> ProcessingMachineBlockEntity1201.tick(
                        world2, pos2, state2, (ProcessingMachineBlockEntity1201) entity);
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
        if (!(world.getBlockEntity(pos) instanceof ProcessingMachineBlockEntity1201)) return ActionResult.PASS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        ProcessingMachineBlockEntity1201 machine = (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!held.isEmpty() && (held.getItem() instanceof BucketItem
                || held.isOf(Items.MILK_BUCKET)
                || (held.getItem() instanceof com.ic2port.fabric.v121.item.FluidCellItem1201
                        && ("fermenter".equals(machineId) || "electrolyzer".equals(machineId)
                                || "condenser".equals(machineId) || "solar_distiller".equals(machineId)
                                || "coke_kiln".equals(machineId) || "liquid_heat_exchanger".equals(machineId)
                                || "canner".equals(machineId) || "fluid_bottler".equals(machineId)
                                || "blast_furnace".equals(machineId) || "uu_assembly_bench".equals(machineId))))
                && machine.interactBucket(player, hand)) {
            return ActionResult.CONSUME;
        }
        if (held.isEmpty() && !player.isSneaking()) {
            player.openHandledScreen(new ExtendedScreenHandlerFactory<String>() {
                @Override public String getScreenOpeningData(ServerPlayerEntity sp) {
                    return machineId;
                }
                @Override public Text getDisplayName() { return state.getBlock().getName(); }
                @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inventory, PlayerEntity ignored) {
                    return new OreProcessorScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
                }
            });
            return ActionResult.CONSUME;
        }
        if (!held.isEmpty() && machine.isValid(ProcessingMachineBlockEntity1201.INPUT_SLOT, held)) {
            int moved = machine.insertInput(player.getAbilities().creativeMode ? held.copy() : held);
            if (moved > 0) {
                return ActionResult.CONSUME;
            }
        }
        if (!held.isEmpty() && machine.isValid(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, held)) {
            for (int slot = ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START;
                    slot < ProcessingMachineBlockEntity1201.UPGRADE_SLOT_END; slot++) {
                if (machine.getStack(slot).isEmpty()) {
                    machine.setStack(slot, held.copyWithCount(1));
                    if (!player.getAbilities().creativeMode) held.decrement(1);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (!held.isEmpty() && machine.isValid(ProcessingMachineBlockEntity1201.TOOL_SLOT, held)) {
            ItemStack current = machine.getStack(ProcessingMachineBlockEntity1201.TOOL_SLOT);
            int max = "liquid_heat_exchanger".equals(machineId) ? 10
                    : ("condenser".equals(machineId) ? 4 : Math.min(held.getMaxCount(), 64));
            if (current.isEmpty() || (ItemStack.areItemsAndComponentsEqual(current, held) && current.getCount() < max)) {
                int moved = Math.min(held.getCount(), max - (current.isEmpty() ? 0 : current.getCount()));
                if (moved > 0) {
                    if (current.isEmpty()) machine.setStack(ProcessingMachineBlockEntity1201.TOOL_SLOT, held.copyWithCount(moved));
                    else { current.increment(moved); machine.markDirty(); }
                    if (!player.getAbilities().creativeMode) held.decrement(moved);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (!held.isEmpty() && machine.isValid(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, held)) {
            ItemStack current = machine.getStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT);
            if (current.isEmpty() || (ItemStack.areItemsAndComponentsEqual(current, held) && current.getCount() < current.getMaxCount())) {
                int max = Math.min(machine.getMaxCountPerStack(), held.getMaxCount());
                int moved = Math.min(held.getCount(), max - (current.isEmpty() ? 0 : current.getCount()));
                if (moved > 0) {
                    if (current.isEmpty()) machine.setStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, held.copyWithCount(moved));
                    else { current.increment(moved); machine.markDirty(); }
                    if (!player.getAbilities().creativeMode) held.decrement(moved);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (player.isSneaking()) {
            ItemStack product = machine.collectOutput(1);
            if (!product.isEmpty()) {
                if (!player.getInventory().insertStack(product)) player.dropItem(product, false);
                return ActionResult.CONSUME;
            }
            return ActionResult.PASS;
        }
        player.openHandledScreen(new ExtendedScreenHandlerFactory<String>() {
            @Override public String getScreenOpeningData(ServerPlayerEntity sp) {
                return machineId;
            }
            @Override public Text getDisplayName() { return state.getBlock().getName(); }
            @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inventory, PlayerEntity ignored) {
                return new OreProcessorScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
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
