package com.ic2port.fabric.v116.machine;

import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v116.item.WrenchItem1201;
import com.ic2port.fabric.v116.screen.OreProcessorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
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
import com.ic2port.fabric.v116.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v116.item.UtilityToolItem1201;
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
                .with(FACING, context.getPlayerFacing().getOpposite())
                .with(LIT, false);
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new ProcessingMachineBlockEntity1201(getDefaultState());
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof ProcessingMachineBlockEntity1201) {
            ProcessingMachineBlockEntity1201 m = (ProcessingMachineBlockEntity1201) (world.getBlockEntity(pos));
            int sum = 0, counted = 0;
            int[] slots = {
                    ProcessingMachineBlockEntity1201.INPUT_SLOT,
                    ProcessingMachineBlockEntity1201.OUTPUT_SLOT,
                    ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT,
                    ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT
            };
            for (int slot : slots) {
                ItemStack st = m.getStack(slot);
                if (!st.isEmpty()) {
                    sum += st.getCount() * 14 / Math.max(1, st.getMaxCount());
                    counted++;
                }
            }
            if (counted > 0) return Math.min(15, 1 + sum / slots.length);
            if (m.hasFluidTanks()) {
                long cap = m.fluidTank().getCapacity() + m.fluidOutputTank().getCapacity();
                long amt = m.fluidTank().getAmount() + m.fluidOutputTank().getAmount();
                if (cap > 0 && amt > 0) return Math.min(15, 1 + (int) (amt * 14L / cap));
            }
            return 0;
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

    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v116.util.Misc116.isOf(state, newState.getBlock()) && !moved
                && world.getBlockEntity(pos) instanceof ProcessingMachineBlockEntity1201) {
            ((ProcessingMachineBlockEntity1201) world.getBlockEntity(pos)).dropInventory();
        }
        if (!com.ic2port.fabric.v116.util.Misc116.isOf(state, newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos,
            Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }


    @Override public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        if (world.isClient) return ActionResult.SUCCESS;
        if (!(world.getBlockEntity(pos) instanceof ProcessingMachineBlockEntity1201)) return ActionResult.PASS;
        if (!com.ic2port.fabric.v116.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        ProcessingMachineBlockEntity1201 machine = (ProcessingMachineBlockEntity1201) world.getBlockEntity(pos);
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!held.isEmpty() && (held.getItem() instanceof BucketItem
                || com.ic2port.fabric.v116.util.Misc116.isOf(held, Items.MILK_BUCKET)
                || (held.getItem() instanceof com.ic2port.fabric.v116.item.FluidCellItem1201
                        && ("fermenter".equals(machineId) || "electrolyzer".equals(machineId)
                                || "condenser".equals(machineId) || "solar_distiller".equals(machineId)
                                || "coke_kiln".equals(machineId) || "liquid_heat_exchanger".equals(machineId)
                                || "canner".equals(machineId) || "fluid_bottler".equals(machineId)
                                || "blast_furnace".equals(machineId) || "uu_assembly_bench".equals(machineId))))
                && machine.interactBucket(player, hand)) {
            return ActionResult.CONSUME;
        }
        if (held.isEmpty() && !player.isSneaking()) {
            player.openHandledScreen(new ExtendedScreenHandlerFactory() {
                @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                    buf.writeString(machineId);
                }
                @Override public Text getDisplayName() { return com.ic2port.fabric.v116.util.Misc116.nameOf(state.getBlock()); }
                @Override public ScreenHandler createMenu(int syncId, net.minecraft.entity.player.PlayerInventory inventory, PlayerEntity ignored) {
                    return new OreProcessorScreenHandler1201(syncId, inventory, machine, machine.properties(), machineId);
                }
            });
            return ActionResult.CONSUME;
        }
        if (!held.isEmpty() && machine.isValid(ProcessingMachineBlockEntity1201.INPUT_SLOT, held)) {
            int moved = machine.insertInput(player.abilities.creativeMode ? held.copy() : held);
            if (moved > 0) {
                return ActionResult.CONSUME;
            }
        }
        if (!held.isEmpty() && machine.isValid(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, held)) {
            for (int slot = ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START;
                    slot < ProcessingMachineBlockEntity1201.UPGRADE_SLOT_END; slot++) {
                if (machine.getStack(slot).isEmpty()) {
                    machine.setStack(slot, com.ic2port.fabric.v116.util.Misc119.copyWithCount(held, 1));
                    if (!player.abilities.creativeMode) held.decrement(1);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (!held.isEmpty() && machine.isValid(ProcessingMachineBlockEntity1201.TOOL_SLOT, held)) {
            ItemStack current = machine.getStack(ProcessingMachineBlockEntity1201.TOOL_SLOT);
            int max = "liquid_heat_exchanger".equals(machineId) ? 10
                    : ("condenser".equals(machineId) ? 4 : Math.min(held.getMaxCount(), 64));
            if (current.isEmpty() || (com.ic2port.fabric.v116.util.Misc116.canCombine(current, held) && current.getCount() < max)) {
                int moved = Math.min(held.getCount(), max - (current.isEmpty() ? 0 : current.getCount()));
                if (moved > 0) {
                    if (current.isEmpty()) machine.setStack(ProcessingMachineBlockEntity1201.TOOL_SLOT, com.ic2port.fabric.v116.util.Misc119.copyWithCount(held, moved));
                    else { current.increment(moved); machine.markDirty(); }
                    if (!player.abilities.creativeMode) held.decrement(moved);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (!held.isEmpty() && machine.isValid(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, held)) {
            ItemStack current = machine.getStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT);
            if (current.isEmpty() || (com.ic2port.fabric.v116.util.Misc116.canCombine(current, held) && current.getCount() < current.getMaxCount())) {
                int max = Math.min(machine.getMaxCountPerStack(), held.getMaxCount());
                int moved = Math.min(held.getCount(), max - (current.isEmpty() ? 0 : current.getCount()));
                if (moved > 0) {
                    if (current.isEmpty()) machine.setStack(ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT, com.ic2port.fabric.v116.util.Misc119.copyWithCount(held, moved));
                    else { current.increment(moved); machine.markDirty(); }
                    if (!player.abilities.creativeMode) held.decrement(moved);
                    return ActionResult.CONSUME;
                }
            }
        }
        if (player.isSneaking()) {
            ItemStack product = machine.collectOutput(1);
            if (!product.isEmpty()) {
                if (!player.inventory.insertStack(product)) player.dropItem(product, false);
                return ActionResult.CONSUME;
            }
            return ActionResult.PASS;
        }
        player.openHandledScreen(new ExtendedScreenHandlerFactory() {
            @Override public void writeScreenOpeningData(ServerPlayerEntity sp, PacketByteBuf buf) {
                buf.writeString(machineId);
            }
            @Override public Text getDisplayName() { return com.ic2port.fabric.v116.util.Misc116.nameOf(state.getBlock()); }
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
        world.setBlockState(pos, state.with(FACING, next), 2);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
